package com.navercorp.nid.oauth.activity

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.net.toUri
import androidx.lifecycle.lifecycleScope
import com.navercorp.nid.NidOAuth
import com.navercorp.nid.core.data.errorcode.NidOAuthErrorCode
import com.navercorp.nid.core.log.NidLog
import com.navercorp.nid.core.util.NidApplicationUtil
import com.navercorp.nid.oauth.ext.callbackParameter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class NidOAuthCustomTabActivity : AppCompatActivity() {
    companion object {
        const val TAG = "NidOAuthCustomTabActivity"

        const val SAVE_CUSTOM_TAB_OPEN = "isCustomTabOpen"
        const val ACTION_NAVER_CUSTOM_TAB = "ACTION_NAVER_3RDPARTY_CUSTOM_TAB"
        private const val CUSTOM_TAB_CANCEL_DELAY = 500L

        private const val PARAM_CODE = "code"
        private const val PARAM_STATE = "state"
        private const val PARAM_ERROR = "error"
        private const val PARAM_ERROR_DESCRIPTION = "error_description"

        // CustomTabsIntent.EXTRA_SEND_TO_EXTERNAL_DEFAULT_HANDLER (androidx.browser 1.7.0+)
        private const val EXTRA_SEND_TO_EXTERNAL_HANDLER = "android.support.customtabs.extra.SEND_TO_EXTERNAL_HANDLER"
    }

    private var isCustomTabOpen = false
    private var isCalledNewIntent = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        NidLog.d(TAG, "called onCreate()")
    }

    override fun onResume() {
        super.onResume()

        if (isCustomTabOpen) {
            CoroutineScope(Dispatchers.Main).launch {
                delay(CUSTOM_TAB_CANCEL_DELAY)
                if (!isCalledNewIntent) {
                    responseError(null, NidOAuthErrorCode.CLIENT_USER_CANCEL.code, NidOAuthErrorCode.CLIENT_USER_CANCEL.description)
                }
            }
            return
        }
        openCustomTab()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(SAVE_CUSTOM_TAB_OPEN, isCustomTabOpen)
    }

    override fun onRestoreInstanceState(savedInstanceState: Bundle) {
        super.onRestoreInstanceState(savedInstanceState)
        isCustomTabOpen = savedInstanceState.getBoolean(SAVE_CUSTOM_TAB_OPEN, false)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        isCalledNewIntent = true

        val code = intent.callbackParameter(PARAM_CODE)
        val state = intent.callbackParameter(PARAM_STATE)
        val error = intent.callbackParameter(PARAM_ERROR)
        val errorDescription = intent.callbackParameter(PARAM_ERROR_DESCRIPTION)

        if (!code.isNullOrEmpty() || !error.isNullOrEmpty()) {
            responseResult(state, code, error, errorDescription)
        } else {
            responseError(state, error, errorDescription)
        }
    }

    private fun openCustomTab() {
        isCustomTabOpen = true

        if (NidOAuth.isInitialized().not()) {
            responseError(null, NidOAuthErrorCode.SDK_IS_NOT_INITIALIZED.code, NidOAuthErrorCode.SDK_IS_NOT_INITIALIZED.description)
            return
        }

        // 인가 파라미터는 NidOAuthBridgeActivity가 extra로 넘김
        // 호출부는 extra 적재까지만 보장하므로 여기서 한 번 더 확인
        val redirectUri = intent.getStringExtra(NidOAuthIntent.OAUTH_REQUEST_CALLBACK_URL)
        if (redirectUri.isNullOrEmpty()) {
            responseError(
                null,
                NidOAuthErrorCode.CLIENT_ERROR_NO_CALLBACKURL.code,
                NidOAuthErrorCode.CLIENT_ERROR_NO_CALLBACKURL.description,
            )
            return
        }

        lifecycleScope.launch {
            val oauthUrl =
                NidOAuthQuery
                    .Builder()
                    .setMethod(NidOAuthQuery.Method.CUSTOM_TABS)
                    .setPrompt(intent.getStringExtra(NidOAuthIntent.OAUTH_REQUEST_PROMPT))
                    .setScope(intent.getStringExtra(NidOAuthIntent.OAUTH_REQUEST_SCOPE))
                    .setState(intent.getStringExtra(NidOAuthIntent.OAUTH_REQUEST_STATE))
                    .setNonce(intent.getStringExtra(NidOAuthIntent.OAUTH_REQUEST_NONCE))
                    .setRedirectUri(redirectUri)
                    .setCodeChallenge(
                        codeChallenge = intent.getStringExtra(NidOAuthIntent.OAUTH_REQUEST_CODE_CHALLENGE),
                        codeChallengeMethod = intent.getStringExtra(NidOAuthIntent.OAUTH_REQUEST_CODE_CHALLENGE_METHOD),
                    )
                    .build()

            val customTabsIntent =
                CustomTabsIntent
                    .Builder()
                    .setShowTitle(true)
                    .build()

            // 기본 브라우저가 커스텀탭을 지원하지 않으면 커스텀탭 지원 앱으로 지정해 실행
            // 패키지를 지정하면 Chrome이 redirect를 앱링크로 넘기지 않으므로 외부 앱 전달을 허용
            NidApplicationUtil.getCustomTabsPackageNameToSet(this@NidOAuthCustomTabActivity)?.let {
                customTabsIntent.intent.setPackage(it)
                customTabsIntent.intent.putExtra(EXTRA_SEND_TO_EXTERNAL_HANDLER, true)
            }
            try {
                customTabsIntent.launchUrl(this@NidOAuthCustomTabActivity, oauthUrl.toUri())
            } catch (e: ActivityNotFoundException) {
                NidLog.e(TAG, e)
                responseError(
                    null,
                    NidOAuthErrorCode.NO_APP_FOR_AUTHENTICATION.code,
                    NidOAuthErrorCode.NO_APP_FOR_AUTHENTICATION.description,
                )
            }
        }
    }

    private fun responseResult(
        state: String?,
        code: String?,
        error: String?,
        errorDescription: String?,
    ) {
        val intent =
            Intent().apply {
                putExtra(NidOAuthIntent.OAUTH_RESULT_STATE, state)
                putExtra(NidOAuthIntent.OAUTH_RESULT_CODE, code)
                putExtra(NidOAuthIntent.OAUTH_RESULT_ERROR_CODE, error)
                putExtra(NidOAuthIntent.OAUTH_RESULT_ERROR_DESCRIPTION, errorDescription)
            }
        returnResult(intent)
    }

    private fun responseError(
        state: String?,
        error: String?,
        errorDescription: String?,
    ) {
        val intent =
            Intent().apply {
                putExtra(NidOAuthIntent.OAUTH_RESULT_STATE, state)
                putExtra(NidOAuthIntent.OAUTH_RESULT_ERROR_CODE, error)
                putExtra(NidOAuthIntent.OAUTH_RESULT_ERROR_DESCRIPTION, errorDescription)
            }
        returnResult(intent)
    }

    private fun returnResult(data: Intent) {
        data.action = ACTION_NAVER_CUSTOM_TAB

        setResult(RESULT_OK, data)
        finish()
    }
}
