package com.navercorp.nid.oauth.activity

import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.navercorp.nid.NidOAuth
import com.navercorp.nid.NidServiceLocator
import com.navercorp.nid.core.util.NidApplicationUtil
import com.navercorp.nid.oauth.NidOAuthConstants
import com.navercorp.nid.oauth.domain.usecase.GetClientInfo
import com.navercorp.nid.oauth.domain.usecase.GetOAuthInfo
import com.navercorp.nid.oauth.util.PKCEGenerator
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 *
 * Created on 2021.10.19
 * Updated on 2021.10.19
 *
 * @author Namhoon Kim. (namhun.kim@navercorp.com)
 *         Naver Authentication Platform Development.
 *
 * OAuth용 Intent Builder
 */
class NidOAuthIntent {
    companion object {
        // OAuth Request Intent Key
        const val OAUTH_REQUEST_CLIENT_ID = "ClientId"
        const val OAUTH_REQUEST_CALLBACK_URL = "ClientCallbackUrl"

        const val OAUTH_REQUEST_STATE = "state"

        const val OAUTH_REQUEST_CLIENT_NAME = "app_name"
        const val OAUTH_REQUEST_SDK_VERSION = "oauth_sdk_version"
        const val OAUTH_REQUEST_URL = "OAuthUrl"
        const val OAUTH_REQUEST_AGREE_FROM_URL = "agreeFormUrl"
        const val OAUTH_REQUEST_AGREE_FROM_CONTENT = "OAuthUrl"
        const val OAUTH_REQUEST_PROMPT = "prompt"
        const val OAUTH_REQUEST_CODE_CHALLENGE = "code_challenge"
        const val OAUTH_REQUEST_CODE_CHALLENGE_METHOD = "code_challenge_method"
        const val OAUTH_REQUEST_SCOPE = "scope"
        const val OAUTH_REQUEST_NONCE = "nonce"

        // OAuth Result Intent Key
        const val OAUTH_RESULT_STATE = "oauth_state"
        const val OAUTH_RESULT_CODE = "oauth_code"
        const val OAUTH_RESULT_ACCESS_TOKEN = "oauth_at"
        const val OAUTH_RESULT_ERROR_CODE = "oauth_error_code"
        const val OAUTH_RESULT_ERROR_DESCRIPTION = "oauth_error_desc"

        /**
         * 인가 코드 요청(`NidOAuth.requestAuthorizationCode`) 결과 Intent의 extra 키
         *
         * 값은 Parcelable인 `AuthorizationCodeResult`
         * launcher로 요청한 경우 이 키로 결과를 꺼냄
         */
        const val OAUTH_RESULT_AUTHORIZATION_CODE_RESULT = "oauth_authorization_code_result"

        /**
         * 로그인 요청(`NidOAuth.requestLogin`) 결과 Intent의 extra 키
         *
         * 값은 Parcelable인 `LoginResult`
         * launcher로 요청한 경우 이 키로 결과를 꺼냄
         */
        const val OAUTH_RESULT_LOGIN_RESULT = "oauth_login_result"
    }

    enum class Type {
        NAVER_APP,
        CUSTOM_TABS,
    }

    class Builder {
        private val oauthRepository by lazy {
            NidServiceLocator.provideOAuthRepository()
        }
        private val getOAuthInfo by lazy {
            GetOAuthInfo(oauthRepository)
        }
        private val getClientInfo by lazy {
            GetClientInfo(oauthRepository)
        }

        private var context: Context
        private var type: Type? = null
        private var prompt: String? = null
        private var codeChallenge: String? = null
        private var scope: String? = null
        private var nonce: String? = null
        private var state: String? = null
        private var redirectUri: String? = null

        private val mutex = Mutex()

        constructor(context: Context) {
            this.context = context
        }

        private suspend fun getIntent(state: String): Intent? = when (type) {
            Type.NAVER_APP -> {
                getNaverAppIntent(state)
            }
            Type.CUSTOM_TABS -> {
                getCustomTabsIntent(state)
            }
            else -> {
                null
            }
        }

        /**
         * 네이버앱으로 OAuth를 시도하는 경우의 intent
         *
         * 시도 가능 여부(설치, intent filter 해석, 버전 정책)는 [NidOAuthBridgeActivity]가 미리 판정함
         */
        private suspend fun getNaverAppIntent(state: String): Intent? {
            return Intent().apply {
                putExtra(OAUTH_REQUEST_CLIENT_ID, getClientInfo.getClientId())
                putExtra(OAUTH_REQUEST_CALLBACK_URL, redirectUri)
                putExtra(OAUTH_REQUEST_CLIENT_NAME, getClientInfo.getClientName())
                // 네이버앱은 state를 서버에 전달하고 회신값을 에코만 함
                // 생성과 대조는 SDK 몫이라 시도마다 새 값을 실음
                putExtra(OAUTH_REQUEST_STATE, state)
                putExtra(OAUTH_REQUEST_SDK_VERSION, NidOAuthConstants.SDK_VERSION)
                codeChallenge?.let {
                    putExtra(OAUTH_REQUEST_CODE_CHALLENGE, it)
                    putExtra(OAUTH_REQUEST_CODE_CHALLENGE_METHOD, PKCEGenerator.CODE_CHALLENGE_METHOD)
                }
                scope?.takeIf { it.isNotEmpty() }?.let { putExtra(OAUTH_REQUEST_SCOPE, it) }
                nonce?.takeIf { it.isNotEmpty() }?.let { putExtra(OAUTH_REQUEST_NONCE, it) }

                prompt?.let {
                    putExtra(OAUTH_REQUEST_PROMPT, it)
                }

                if (NidOAuth.naverappIntentFlag != -1) {
                    addFlags(NidOAuth.naverappIntentFlag)
                }

                setPackage(NidOAuthConstants.PACKAGE_NAME_NAVERAPP)
                setAction(NidOAuthConstants.SCHEME_OAUTH_LOGIN)
            }
        }

        /**
         * Custom Tabs로 OAuth를 시도하는 경우의 intent
         */
        private suspend fun getCustomTabsIntent(state: String): Intent? {
            val flag = Settings.Global.getInt(context.contentResolver, Settings.Global.ALWAYS_FINISH_ACTIVITIES, 0)
            if (flag == 1) {
                return null
            }

            if (NidApplicationUtil.isNotCustomTabsAvailable(context)) {
                return null
            }

            return Intent(context, NidOAuthCustomTabActivity::class.java).apply {
                putExtra(OAUTH_REQUEST_CLIENT_ID, getClientInfo.getClientId())
                putExtra(OAUTH_REQUEST_CALLBACK_URL, redirectUri)
                putExtra(OAUTH_REQUEST_STATE, state)
                putExtra(OAUTH_REQUEST_SDK_VERSION, NidOAuthConstants.SDK_VERSION)

                // authorize URL은 NidOAuthCustomTabActivity가 조립하므로 요청 파라미터를 extra로 전달
                codeChallenge?.takeIf { it.isNotEmpty() }?.let {
                    putExtra(OAUTH_REQUEST_CODE_CHALLENGE, it)
                    putExtra(OAUTH_REQUEST_CODE_CHALLENGE_METHOD, PKCEGenerator.CODE_CHALLENGE_METHOD)
                }
                scope?.takeIf { it.isNotEmpty() }?.let { putExtra(OAUTH_REQUEST_SCOPE, it) }
                nonce?.takeIf { it.isNotEmpty() }?.let { putExtra(OAUTH_REQUEST_NONCE, it) }

                prompt?.let {
                    putExtra(OAUTH_REQUEST_PROMPT, it)
                }

                addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION)
            }
        }

        fun setType(type: Type): Builder {
            this.type = type
            return this
        }

        fun setPrompt(prompt: String?): Builder {
            this.prompt = prompt
            return this
        }

        fun setCodeChallenge(codeChallenge: String?): Builder {
            this.codeChallenge = codeChallenge
            return this
        }

        fun setScope(scope: String?): Builder {
            this.scope = scope
            return this
        }

        fun setNonce(nonce: String?): Builder {
            this.nonce = nonce
            return this
        }

        /**
         * 인가 요청에 실을 redirect_uri (토큰 교환과 같은 값이어야 하므로 ViewModel이 확정한 값 그대로 전달)
         */
        fun setRedirectUri(redirectUri: String?): Builder {
            this.redirectUri = redirectUri
            return this
        }

        /**
         * authorize 요청에 실을 state
         */
        fun setState(state: String?): Builder {
            this.state = state
            return this
        }

        // mutex로 조립 중 dataStore 값이 변경되는 문제 예방
        suspend fun build(): Intent? = mutex.withLock {
            if (type == null) {
                return null
            }
            if (getClientInfo.getClientId().isNullOrEmpty()) {
                return null
            }
            if (type == Type.NAVER_APP && getClientInfo.getClientName().isNullOrEmpty()) {
                return null
            }
            // redirect_uri는 SDK가 주입하는 필수 값
            // 누락 시 빈 값으로 요청하지 않도록 인가를 시작하지 않음
            if (redirectUri.isNullOrEmpty()) {
                return null
            }
            // state는 권고 값이지만 SDK는 항상 생성해 회신을 대조하므로 값이 없으면 인가를 시작하지 않음
            val requestState = state
            if (requestState.isNullOrEmpty()) {
                return null
            }
            return getIntent(requestState)
        }
    }
}
