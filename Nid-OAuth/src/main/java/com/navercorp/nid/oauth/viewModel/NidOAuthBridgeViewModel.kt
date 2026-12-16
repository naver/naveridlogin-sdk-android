package com.navercorp.nid.oauth.viewModel

import android.content.Intent
import android.content.pm.ActivityInfo
import androidx.lifecycle.ViewModel
import com.navercorp.nid.NidOAuth
import com.navercorp.nid.NidServiceLocator
import com.navercorp.nid.core.log.NidLog
import com.navercorp.nid.oauth.activity.NidOAuthIntent
import com.navercorp.nid.oauth.domain.policy.RedirectUriPolicy
import com.navercorp.nid.oauth.domain.usecase.Login
import com.navercorp.nid.oauth.domain.vo.LoginInfo
import com.navercorp.nid.oauth.domain.vo.LoginOutcome
import com.navercorp.nid.oauth.domain.vo.LoginResultType
import com.navercorp.nid.oauth.domain.vo.NidScope
import com.navercorp.nid.oauth.util.OAuthRandomGenerator
import com.navercorp.nid.oauth.util.PKCEGenerator
import com.nhn.android.oauth.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class NidOAuthBridgeViewModel : ViewModel() {
    private val login by lazy {
        Login(
            oauthRepository = NidServiceLocator.provideOAuthRepository(),
        )
    }

    /**
     * 로그인 진입 Intent에서 전달된 화면 방향
     */
    var orientation: Int = DEFAULT_ORIENTATION
        private set

    /**
     * 인가 요청에 실을 prompt 값 (일반 로그인은 null, 재동의 요청이면 "consent")
     *
     * 재인증("login")은 [com.navercorp.nid.NidOAuth.isRequiredCustomTabsReAuth] 전역 플래그로 CustomTab 경로에서만 처리하므로 이 값으로 들어오지 않음
     */
    var prompt: String? = null
        private set

    /**
     * 인가 요청에 실을 scope 파라미터 값
     */
    var scope: String = ""
        private set

    /**
     * 진입 API가 요구한 결과의 형태
     *
     * [LoginResultType.ACCESS_TOKEN]은 SDK가 토큰 교환까지 수행, [LoginResultType.AUTHORIZATION_CODE]는 인가 코드까지만 회신
     * 진입 Intent에 값이 없으면 기존 진입 API로 간주해 [LoginResultType.ACCESS_TOKEN] 사용
     */
    internal var resultType: LoginResultType = LoginResultType.ACCESS_TOKEN
        private set

    /**
     * OpenID Connect 요청 검증에 사용할 nonce
     */
    var nonce: String? = null
        private set

    /**
     * 연동 앱이 주입한 nonce (미지정이면 SDK가 생성)
     *
     * 앱이 id_token의 nonce를 대조하므로 재시도로 값이 바뀌면 안 됨
     * [clearAuthorizeParams]로 지워지는 [nonce]와 분리해 보관
     */
    private var injectedNonce: String? = null

    /**
     * 로그인 진입 Intent 파싱
     *
     * @param intent [com.navercorp.nid.oauth.activity.NidOAuthBridgeActivity] 진입 Intent
     */
    fun parseIntent(intent: Intent) {
        orientation = intent.getIntExtra(EXTRA_ORIENTATION, DEFAULT_ORIENTATION)
        prompt = intent.getStringExtra(EXTRA_PROMPT)
        scope = intent.getStringExtra(EXTRA_SCOPE).orEmpty()
        injectedNonce = intent.getStringExtra(EXTRA_NONCE)
        resultType = intent.getStringExtra(EXTRA_RESULT_TYPE)
            ?.let { name -> LoginResultType.entries.firstOrNull { it.name == name } }
            ?: LoginResultType.ACCESS_TOKEN
    }

    /**
     * 토큰 교환에 사용할 PKCE code_verifier (authorize 요청마다 새로 생성)
     */
    var codeVerifier: String? = null
        private set

    /**
     * authorize 요청에 실을 PKCE code_challenge
     */
    var codeChallenge: String? = null
        private set

    /**
     * PKCE 파라미터 생성 (code_verifier는 토큰 교환 시점까지 메모리에 보관)
     */
    fun preparePKCE(): String {
        val verifier = PKCEGenerator.generateCodeVerifier()
        val challenge = PKCEGenerator.generateCodeChallenge(verifier)
        codeVerifier = verifier
        codeChallenge = challenge

        if (BuildConfig.DEBUG) {
            NidLog.d(TAG, "preparePKCE() | codeVerifier: ***, codeChallenge: $challenge")
        }

        return challenge
    }

    /**
     * OpenID Connect 요청에 사용할 nonce 확정
     *
     * 주입값이 없으면 SDK가 생성, scope에 openid가 없으면 null
     * authorize 요청에 한 번 사용한 nonce는 토큰 교환 시점까지 유지
     */
    fun prepareNonceIfNeeded(): String? {
        if (!NidScope.containsOpenIDScope(scope)) {
            nonce = null
            return null
        }

        return nonce ?: (injectedNonce?.takeIf { it.isNotEmpty() } ?: OAuthRandomGenerator.generateNonce()).also {
            nonce = it
        }
    }

    /**
     * 인가 요청에 실은 redirect_uri (토큰 교환 시 같은 값을 보내야 하므로 그대로 보관)
     */
    var redirectUri: String? = null
        private set

    /**
     * redirect_uri 확정
     *
     * authorize 요청마다 조립 시점의 값을 고정
     * 네이버앱 경로는 항상 커스텀 스킴, 커스텀탭 경로는 App Link가 있으면 App Link 사용
     *
     * @param type 인가 요청 경로
     * @param packageName 연동 앱 패키지명 (매니페스트 intent-filter의 host와 같은 값)
     * @param signatureHash 연동 앱 서명 해시 (요청마다 계산해 넘김)
     */
    fun prepareRedirectUri(
        type: NidOAuthIntent.Type,
        packageName: String,
        signatureHash: String?,
    ): String? {
        val customSchemeRedirectUri = RedirectUriPolicy.of(packageName, signatureHash)
        val prepared = when (type) {
            NidOAuthIntent.Type.NAVER_APP -> customSchemeRedirectUri
            NidOAuthIntent.Type.CUSTOM_TABS -> NidOAuth.appClaimedRedirectUri ?: customSchemeRedirectUri
        }

        if (prepared == null) {
            NidLog.e(TAG, "prepareRedirectUri() | failed to build redirect_uri. signature hash unavailable")
        }
        redirectUri = prepared
        return prepared
    }

    /**
     * authorize 요청에 실을 state (회신 대조용으로 결과 처리 시점까지 메모리에 보관)
     */
    var state: String? = null
        private set

    /**
     * state 생성 (authorize 요청마다 새로 생성)
     */
    fun prepareState(): String {
        val generated = OAuthRandomGenerator.generateState()
        state = generated

        if (BuildConfig.DEBUG) {
            NidLog.d(TAG, "prepareState() | state: $generated")
        }

        return generated
    }

    /**
     * 인가 요청 전 이전 시도의 PKCE, nonce, state 상태 초기화
     *
     * 인가 요청 수단을 전환하며 재시도할 때 이전 값이 새 요청에 실리는 것을 방지
     */
    fun clearAuthorizeParams() {
        codeVerifier = null
        codeChallenge = null
        nonce = null
        state = null
        redirectUri = null
    }

    /**
     * NidOAuthBridgeActivity 강제 종료 여부 저장
     */
    private var isForceDestroyed = true

    fun isNotForcedFinish() {
        isForceDestroyed = false
    }

    fun getIsForceDestroyed(): Boolean = isForceDestroyed

    /**
     * 로그인 Activity 시작 여부 저장
     */
    private var isLoginActivityStarted = false

    fun startLoginActivity() {
        isLoginActivityStarted = true
    }

    fun getIsLoginActivityStarted(): Boolean = isLoginActivityStarted

    internal suspend fun requestLogin(loginInfo: LoginInfo): LoginOutcome = withContext(Dispatchers.IO) {
        login(loginInfo)
    }

    companion object {
        private const val TAG = "NidOAuthBridgeViewModel"

        internal const val EXTRA_ORIENTATION = "orientation"
        internal const val EXTRA_PROMPT = "prompt"
        internal const val EXTRA_SCOPE = "scope"
        internal const val EXTRA_NONCE = "nonce"
        internal const val EXTRA_RESULT_TYPE = "result_type"

        private const val DEFAULT_ORIENTATION = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }
}
