package com.navercorp.nid.oauth.activity

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.net.toUri
import androidx.lifecycle.lifecycleScope
import com.navercorp.nid.NidOAuth
import com.navercorp.nid.NidServiceLocator
import com.navercorp.nid.core.data.errorcode.NidOAuthErrorCode
import com.navercorp.nid.core.log.NidLog
import com.navercorp.nid.core.util.AndroidVer
import com.navercorp.nid.core.util.NidApplicationUtil
import com.navercorp.nid.oauth.NidOAuthConstants
import com.navercorp.nid.oauth.domain.policy.NaverAppLoginPolicy
import com.navercorp.nid.oauth.domain.usecase.SetUpOAuthInfo
import com.navercorp.nid.oauth.domain.vo.AuthorizationCodeResult
import com.navercorp.nid.oauth.domain.vo.LoginBehavior
import com.navercorp.nid.oauth.domain.vo.LoginInfo
import com.navercorp.nid.oauth.domain.vo.LoginOutcome
import com.navercorp.nid.oauth.domain.vo.LoginResultType
import com.navercorp.nid.oauth.domain.vo.NaverAppGate
import com.navercorp.nid.oauth.domain.vo.NidScope
import com.navercorp.nid.oauth.domain.vo.toScopeValue
import com.navercorp.nid.oauth.util.AppSignatureHash
import com.navercorp.nid.oauth.view.NidProgressDialog
import com.navercorp.nid.oauth.viewModel.NidOAuthBridgeViewModel
import com.nhn.android.oauth.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 *
 * Created on 2021.10.22
 * Updated on 2021.10.22
 *
 * @author Namhoon Kim. (namhun.kim@navercorp.com)
 *         Naver Authentication Platform Development.
 *
 * 네이버앱 또는 커스텀탭으로 인가 요청을 보내고 그 결과를 처리함
 */
class NidOAuthBridgeActivity : AppCompatActivity() {
    companion object {
        private const val TAG = "NidOAuthBridgeActivity"

        /**
         * 로그인 진입 Intent 생성 (extras는 [NidOAuthBridgeViewModel.parseIntent]가 파싱)
         */
        internal fun getIntent(
            context: Context,
            prompt: String? = null,
            scopes: Set<NidScope>,
            nonce: String? = null,
            resultType: LoginResultType = LoginResultType.ACCESS_TOKEN,
        ): Intent = Intent(context, NidOAuthBridgeActivity::class.java).apply {
            putExtra(NidOAuthBridgeViewModel.EXTRA_ORIENTATION, context.resources.configuration.orientation)
            prompt?.let { putExtra(NidOAuthBridgeViewModel.EXTRA_PROMPT, it) }
            putExtra(NidOAuthBridgeViewModel.EXTRA_SCOPE, scopes.toScopeValue())
            nonce?.takeIf { it.isNotEmpty() }?.let { putExtra(NidOAuthBridgeViewModel.EXTRA_NONCE, it) }
            putExtra(NidOAuthBridgeViewModel.EXTRA_RESULT_TYPE, resultType.name)
        }
    }

    private val viewModel by viewModels<NidOAuthBridgeViewModel>()

    private val setUpOAuthInfo by lazy {
        SetUpOAuthInfo(NidServiceLocator.provideOAuthRepository())
    }

    private val naverappLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            viewModel.isNotForcedFinish()

            requestLogin(result.data)
        }

    private val customTabLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            viewModel.isNotForcedFinish()

            requestLogin(result.data)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        NidLog.d(TAG, "called onCreate()")

        viewModel.parseIntent(intent)
        requestedOrientation = viewModel.orientation

        NidLog.d(TAG, "onCreate() | isLoginActivityStarted : ${viewModel.getIsLoginActivityStarted()}")

        if (!viewModel.getIsLoginActivityStarted()) {
            viewModel.startLoginActivity()
            NidLog.d(TAG, "onCreate() first init.")
            lifecycleScope.launch {
                startLoginActivity()
            }
        }
    }

    /**
     * 각 상황별로 네이버 로그인을 진행할 액티비티를 실행
     */
    private suspend fun startLoginActivity() {
        NidLog.d(TAG, "called startLoginActivity()")

        val naverAppGate = resolveNaverAppGate()

        when (NidOAuth.behavior) {
            LoginBehavior.NAVERAPP -> {
                // PKCE를 지원하지 않는 네이버앱 -> customTab으로 Fallback
                if (naverAppGate == NaverAppGate.PKCE_UNSUPPORTED) {
                    if (!tryOAuthByCustomTab()) {
                        oauthFinishWithErrorResult(NidOAuthErrorCode.NO_APP_FOR_AUTHENTICATION, "인증을 진행할 수 있는 앱이 없습니다.")
                    }
                } else if (!tryNaverAppFlow(naverAppGate)) {
                    oauthFinishWithErrorResult(NidOAuthErrorCode.NO_APP_FOR_AUTHENTICATION, "기기에 네이버앱이 없습니다.")
                }
                return
            }
            LoginBehavior.CUSTOMTABS -> {
                if (!tryOAuthByCustomTab()) {
                    // iOS와 차이, customTab 실패 + naverapp 폴백 시도
                    if (NidApplicationUtil.isNotCustomTabsAvailable(this) && tryNaverAppFlow(naverAppGate)) {
                        return
                    }
                    oauthFinishWithErrorResult(NidOAuthErrorCode.NO_APP_FOR_AUTHENTICATION, "커스텀탭을 실행할 수 없습니다.")
                }
                return
            }

            // 기본값: 네이버앱 -> 커스텀탭 지원 브라우저 순으로 시도
            LoginBehavior.DEFAULT -> {
                if (tryNaverAppFlow(naverAppGate)) return
                if (tryOAuthByCustomTab()) return
                viewModel.isNotForcedFinish()
                oauthFinishWithErrorResult(NidOAuthErrorCode.NO_APP_FOR_AUTHENTICATION, "인증을 진행할 수 있는 앱이 없습니다.")
            }
        }
    }

    /**
     * 설치된 네이버앱으로 OAuth 인가 요청을 시도할 수 있는지 판정
     * 미설치 또는 intent filter 해석 불가(패키지 가시성 제약 포함) 시 null
     */
    private fun resolveNaverAppGate(): NaverAppGate? {
        if (!NidApplicationUtil.isExistNaverApp(this)) {
            return null
        }
        if (NidApplicationUtil.isNotExistIntentFilter(this, NidOAuthConstants.PACKAGE_NAME_NAVERAPP, NidOAuthConstants.SCHEME_OAUTH_LOGIN)) {
            return null
        }

        val naverAppVersion = NidApplicationUtil.getNaverAppVersion(this)
        return NaverAppLoginPolicy.resolve(viewModel.prompt, naverAppVersion)
    }

    /**
     * gate 판정에 따라 네이버앱 관련 흐름 시도
     * - AVAILABLE: 실제 OAuth 인가 요청
     * - AUTH_TYPE_UNSUPPORTED: 마켓으로 유도
     * - PKCE_UNSUPPORTED / null(미설치·해석 불가): 시도하지 않음
     * @return 실행 여부
     */
    private suspend fun tryNaverAppFlow(naverAppGate: NaverAppGate?): Boolean = when (naverAppGate) {
        NaverAppGate.AVAILABLE -> tryOAuthByNaverapp()
        NaverAppGate.AUTH_TYPE_UNSUPPORTED -> tryNaverAppMarketUpdate()
        NaverAppGate.PKCE_UNSUPPORTED, null -> false
    }

    /**
     * 네이버 앱으로 로그인 시도
     * @return 실행 여부
     */
    private suspend fun tryOAuthByNaverapp(): Boolean {
        viewModel.clearAuthorizeParams()
        val codeChallenge = viewModel.preparePKCE()
        val state = viewModel.prepareState()
        val nonce = viewModel.prepareNonceIfNeeded()
        val redirectUri = viewModel.prepareRedirectUri(NidOAuthIntent.Type.NAVER_APP, packageName, AppSignatureHash.of(this))
        val intent =
            NidOAuthIntent
                .Builder(this)
                .setType(NidOAuthIntent.Type.NAVER_APP)
                .setPrompt(viewModel.prompt)
                .setCodeChallenge(codeChallenge)
                .setScope(viewModel.scope)
                .setNonce(nonce)
                .setState(state)
                .setRedirectUri(redirectUri)
                .build()
        return if (intent == null) {
            false
        } else {
            naverappLauncher.launch(intent)
            true
        }
    }

    /**
     * 재동의(prompt) 요청인데 네이버앱이 구버전이면 마켓으로 업데이트 유도
     * @return 마켓 실행 여부
     */
    private fun tryNaverAppMarketUpdate(): Boolean {
        val marketIntent = Intent(Intent.ACTION_VIEW, "market://details?id=${NidOAuthConstants.PACKAGE_NAME_NAVERAPP}".toUri())
        return try {
            startActivity(marketIntent)
            viewModel.isNotForcedFinish()

            val appUpdateError = NidOAuthErrorCode.NEED_APP_UPDATE
            NidOAuth.oauthLoginCallback?.onFailure(appUpdateError.code, "네이버앱 업데이트가 필요합니다.")
            setResult(RESULT_CANCELED)
            finish()
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    /**
     * 커스텀 탭으로 로그인 시도
     * @return 실행 여부
     */
    private suspend fun tryOAuthByCustomTab(): Boolean {
        viewModel.clearAuthorizeParams()
        val codeChallenge = viewModel.preparePKCE()
        val state = viewModel.prepareState()
        val nonce = viewModel.prepareNonceIfNeeded()
        val redirectUri = viewModel.prepareRedirectUri(NidOAuthIntent.Type.CUSTOM_TABS, packageName, AppSignatureHash.of(this))
        val intent =
            NidOAuthIntent
                .Builder(this)
                .setType(NidOAuthIntent.Type.CUSTOM_TABS)
                .setPrompt(viewModel.prompt)
                .setCodeChallenge(codeChallenge)
                .setScope(viewModel.scope)
                .setNonce(nonce)
                .setState(state)
                .setRedirectUri(redirectUri)
                .build()
        return if (intent == null) {
            false
        } else {
            customTabLauncher.launch(intent)
            true
        }
    }

    /**
     * 네이버앱, 커스텀탭 실행 결과 처리
     * - 로그인 결과를 가지고 AccessToken 발급 요청
     */

    private fun requestLogin(data: Intent?) = lifecycleScope.launch {
        // 프로세스 종료 후 재생성된 경우 기존 결과는 버리고 onCreate에서 authorize부터 새로 처리
        val codeVerifier = viewModel.codeVerifier
        if (codeVerifier == null) {
            NidLog.d(TAG, "requestLogin | codeVerifier is null. discard stale result, restart from authorize.")
            return@launch
        }

        if (data == null) {
            oauthFinishWithErrorResult(NidOAuthErrorCode.CLIENT_USER_CANCEL)
            return@launch
        }

        val returnedState = data.getStringExtra(NidOAuthIntent.OAUTH_RESULT_STATE)
        val code = data.getStringExtra(NidOAuthIntent.OAUTH_RESULT_CODE)
        val errorCode = data.getStringExtra(NidOAuthIntent.OAUTH_RESULT_ERROR_CODE)
        val errorDescription = data.getStringExtra(NidOAuthIntent.OAUTH_RESULT_ERROR_DESCRIPTION)

        // 보낸 state와 회신값 대조 (두 경로 공통, 부재도 불일치로 봄)
        // 인가 코드가 온 회신만 대조
        val requestedState = viewModel.state
        if (!code.isNullOrEmpty() && (requestedState.isNullOrEmpty() || requestedState != returnedState)) {
            NidLog.e(TAG, "requestLogin | state not matched. discard authorize result.")
            oauthFinishWithErrorResult(NidOAuthErrorCode.INVALID_STATE)
            return@launch
        }

        if (code.isNullOrEmpty()) {
            oauthFinishWithErrorResult(
                errCode = NidOAuthErrorCode.fromString(errorCode),
                errorDescription = errorDescription.orEmpty(),
                intent = data,
            )
            return@launch
        }

        // 두 진입 API의 차이는 인가 코드 획득 후 토큰 교환 여부뿐
        when (viewModel.resultType) {
            LoginResultType.AUTHORIZATION_CODE -> oauthFinishWithAuthorizationCode(code, codeVerifier)
            LoginResultType.ACCESS_TOKEN ->
                login(
                    LoginInfo(
                        oauthCode = code,
                        errorCode = errorCode,
                        errorDesc = errorDescription,
                        codeVerifier = codeVerifier,
                        redirectUri = viewModel.redirectUri,
                        nonce = viewModel.nonce,
                    ),
                )
        }
    }

    /**
     * 인가 코드까지만 회신하고 종료
     *
     * 토큰 교환, 저장을 하지 않아 `NidOAuth.getAccessToken()`은 null
     * 결과는 Intent로만 전달하며 연동 앱은 `Intent.toAuthorizationCodeResult()`로 꺼냄
     */
    private fun oauthFinishWithAuthorizationCode(
        authorizationCode: String,
        codeVerifier: String,
    ) {
        val result =
            AuthorizationCodeResult(
                authorizationCode = authorizationCode,
                codeVerifier = codeVerifier,
                redirectUri = viewModel.redirectUri.orEmpty(),
                nonce = viewModel.nonce,
            )

        setResult(
            RESULT_OK,
            Intent().putExtra(NidOAuthIntent.OAUTH_RESULT_AUTHORIZATION_CODE_RESULT, result),
        )
        finish()
    }

    private suspend fun login(loginInfo: LoginInfo) {
        val progressDialog = NidProgressDialog(this@NidOAuthBridgeActivity)
        progressDialog.showProgress(R.string.naveroauthlogin_string_getting_token)

        val callback = NidOAuth.oauthLoginCallback
        runCatching {
            when (val outcome = viewModel.requestLogin(loginInfo)) {
                is LoginOutcome.Failure ->
                    callback?.onFailure(outcome.error.code, outcome.description)
                        ?: setResult(RESULT_CANCELED)
                // 콜백이 없으면 launcher 경로로, 결과는 Intent extra로만 전달
                is LoginOutcome.Success ->
                    callback?.onSuccess(outcome.result) ?: setResult(
                        RESULT_OK,
                        Intent().putExtra(NidOAuthIntent.OAUTH_RESULT_LOGIN_RESULT, outcome.result),
                    )
            }
        }.onFailure { throwable ->
            if ((throwable is CancellationException).not()) {
                val unknownError = NidOAuthErrorCode.ERROR_NO_CATAGORIZED
                callback?.onFailure(unknownError.code, unknownError.description)
                    ?: setResult(RESULT_CANCELED)
            }
        }

        if (!isFinishing && !isDestroyed) {
            progressDialog.hideProgress()
            finish()
        }
    }

    /**
     * Activity Lifecycle 콜백 함수 오버라이딩
     */

    override fun onResume() {
        super.onResume()
        NidLog.d(TAG, "called onResume()")
    }

    override fun onPause() {
        super.onPause()
        NidLog.d(TAG, "called onPause()")
    }

    override fun onDestroy() {
        super.onDestroy()
        NidLog.d(TAG, "called onDestroy()")

        // 구성 변경으로 인한 재생성 시의 destroy는 강제 종료가 아니므로 실패 통보 대상에서 제외
        if (viewModel.getIsForceDestroyed() && !isChangingConfigurations) {
            val errorCode = NidOAuthErrorCode.ACTIVITY_IS_SINGLE_TASK
            setUpLastErrorInfo(
                errorCode = errorCode.code,
                errorDesc = "NidOAuthBridgeActivity is destroyed.",
            )

            NidOAuth.oauthLoginCallback?.onFailure(errorCode.code, "NidOAuthBridgeActivity is destroyed.")
            setResult(RESULT_CANCELED)
        }
    }

    /**
     * Error 저장 및 Activity 종료
     */

    /**
     * 실패 정보를 저장하고 Activity를 종료
     *
     * 같은 에러 코드로 여러 상황을 구분할 때 [errorDescription]을 지정
     *
     * 연동 앱은 콜백의 `onFailure` 또는 `NidOAuth.getLastErrorCode()`, `getLastErrorDescription()`으로 조회
     * 결과 Intent([intent])의 extras에도 같은 내용을 담음 (회신 Intent를 넘기면 원래 extras도 함께 전달)
     */
    private fun oauthFinishWithErrorResult(
        errCode: NidOAuthErrorCode,
        errorDescription: String = errCode.description,
        intent: Intent = Intent(),
    ) {
        intent.putExtra(NidOAuthIntent.OAUTH_RESULT_ERROR_CODE, errCode.code)
        intent.putExtra(NidOAuthIntent.OAUTH_RESULT_ERROR_DESCRIPTION, errorDescription)

        setUpLastErrorInfo(
            errorCode = errCode.code,
            errorDesc = errorDescription,
        )

        viewModel.isNotForcedFinish()
        NidOAuth.oauthLoginCallback?.onFailure(errCode.code, errorDescription)
        setResult(RESULT_CANCELED, intent)
        finish()
    }

    private fun setUpLastErrorInfo(
        errorCode: String,
        errorDesc: String,
    ) = CoroutineScope(Dispatchers.IO).launch {
        try {
            setUpOAuthInfo.setUpLastErrorInfo(
                errorCode = errorCode,
                errorDesc = errorDesc,
            )
        } catch (e: Exception) {
            NidLog.e(TAG, "setUpLastErrorInfo error : ${e.message}")
        }
    }

    override fun setRequestedOrientation(requestedOrientation: Int) {
        if (Build.VERSION.SDK_INT != AndroidVer.API_26_OREO) {
            super.setRequestedOrientation(requestedOrientation)
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        NidLog.d(TAG, "called onConfigurationChanged()")
    }
}
