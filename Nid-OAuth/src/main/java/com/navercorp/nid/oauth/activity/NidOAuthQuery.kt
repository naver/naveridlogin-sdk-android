package com.navercorp.nid.oauth.activity

import com.navercorp.nid.NidOAuth
import com.navercorp.nid.NidServiceLocator
import com.navercorp.nid.core.util.NidDeviceUtil
import com.navercorp.nid.core.util.NidNetworkUtil
import com.navercorp.nid.oauth.NidOAuthConstants
import com.navercorp.nid.oauth.domain.usecase.GetClientInfo
import com.navercorp.nid.oauth.domain.vo.NidScope
import com.navercorp.nid.oauth.util.PKCEGenerator
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.UnsupportedEncodingException
import java.net.URLEncoder

/**
 *
 * Created on 2021.10.20
 * Updated on 2021.10.20
 *
 * @author Namhoon Kim. (namhun.kim@navercorp.com)
 *         Naver Authentication Platform Development.
 *
 * OAuth 인증을 위한 Query를 생성하는 클래스
 */
internal class NidOAuthQuery {
    enum class Method {
        CUSTOM_TABS,
    }

    companion object {
        const val REQUEST_AUTHORIZE_URL = "https://nid.naver.com/oauth2/authorize?"
    }

    class Builder {
        private val oauthRepository by lazy {
            NidServiceLocator.provideOAuthRepository()
        }
        private val getClientInfo by lazy {
            GetClientInfo(oauthRepository)
        }

        private var method: Method? = null
        private var locale = NidDeviceUtil.getLocale()
        private var network = NidNetworkUtil.getType()
        private var version = NidOAuthConstants.SDK_VERSION
        private var prompt: String? = null
        private var scope: String? = null
        private var nonce: String? = null
        private var codeChallenge: String? = null
        private var codeChallengeMethod: String? = null
        private var state: String? = null
        private var redirectUri: String? = null

        private val mutex = Mutex()

        fun setMethod(method: Method): Builder {
            this.method = method
            return this
        }

        fun setPrompt(prompt: String?): Builder {
            this.prompt = prompt
            return this
        }

        /**
         * 인가 요청에 실을 scope 파라미터 값
         */
        fun setScope(scope: String?): Builder {
            this.scope = scope
            return this
        }

        /**
         * OpenID Connect 요청에 실을 nonce (scope에 openid가 없으면 싣지 않음)
         */
        fun setNonce(nonce: String?): Builder {
            this.nonce = nonce
            return this
        }

        /**
         * PKCE 파라미터 (code_challenge는 method와 짝이므로 함께 지정)
         *
         * @param codeChallengeMethod 미지정 시 [PKCEGenerator.CODE_CHALLENGE_METHOD] 사용
         */
        fun setCodeChallenge(
            codeChallenge: String?,
            codeChallengeMethod: String? = null,
        ): Builder {
            this.codeChallenge = codeChallenge
            this.codeChallengeMethod = codeChallengeMethod
            return this
        }

        /**
         * authorize 요청에 실을 state (회신 대조에 사용)
         */
        fun setState(state: String?): Builder {
            this.state = state
            return this
        }

        /**
         * 인가 요청에 실을 redirect_uri (토큰 교환과 같은 값이어야 하므로 ViewModel이 확정한 값 그대로 전달)
         */
        fun setRedirectUri(redirectUri: String?): Builder {
            this.redirectUri = redirectUri
            return this
        }

        private suspend fun generateQuery(): String = when (method) {
            Method.CUSTOM_TABS -> generateCustomTabsOAuthQuery()
            else -> generateCustomTabsOAuthQuery()
        }

        // mutex로 조립 중 dataStore 값이 변경되는 문제 예방
        private suspend fun generateCustomTabsOAuthQuery(): String = mutex.withLock {
            val parameters: MutableMap<String, String?> =
                hashMapOf(
                    "client_id" to getClientInfo.getClientId(),
                    "inapp_view" to "custom_tab",
                    "response_type" to "code",
                    "oauth_os" to "android",
                    "version" to "android-$version",
                    "locale" to locale,
                    "redirect_uri" to redirectUri,
                    "state" to state,
                )
            parameters["network"] = network

            scope?.takeIf { it.isNotEmpty() }?.let { parameters["scope"] = it }
            nonce
                ?.takeIf { it.isNotEmpty() && NidScope.containsOpenIDScope(scope.orEmpty()) }
                ?.let { parameters["nonce"] = it }
            codeChallenge?.takeIf { it.isNotEmpty() }?.let {
                parameters["code_challenge"] = it
                parameters["code_challenge_method"] =
                    codeChallengeMethod?.takeIf { method -> method.isNotEmpty() }
                        ?: PKCEGenerator.CODE_CHALLENGE_METHOD
            }

            val promptValue = when {
                prompt == NidOAuthConstants.PROMPT_CONSENT -> NidOAuthConstants.PROMPT_CONSENT
                NidOAuth.isRequiredCustomTabsReAuth -> NidOAuthConstants.PROMPT_LOGIN
                else -> null
            }
            promptValue?.let { parameters["prompt"] = it }

            return "$REQUEST_AUTHORIZE_URL${parametersToQuery(parameters)}"
        }

        private fun parametersToQuery(parameters: Map<String, String?>): String {
            var keys = parameters.keys
            var query = StringBuilder()
            keys.forEach { key ->
                var value = parameters[key]
                if (query.isNotEmpty()) {
                    query.append("&")
                }
                query.append("$key=")
                try {
                    query.append(encode(value))
                } catch (e: UnsupportedEncodingException) {
                    query.append(value)
                }
            }
            return query.toString()
        }

        private fun encode(s: String?): String = if (s == null) {
            ""
        } else {
            URLEncoder
                .encode(s, "UTF-8") // OAuth encodes some characters differently:
                .replace("+", "%20")
                .replace("*", "%2A")
                .replace("%7E", "~")
        }

        suspend fun build() = generateQuery()
    }
}
