package com.navercorp.nid.oauth.sample.data.datasource

import android.content.Context
import android.content.Intent
import androidx.activity.result.ActivityResultLauncher
import com.navercorp.nid.NidOAuth
import com.navercorp.nid.core.data.errorcode.NidOAuthErrorCode
import com.navercorp.nid.oauth.domain.vo.LoginResult
import com.navercorp.nid.oauth.domain.vo.NidOAuthLoginState
import com.navercorp.nid.oauth.domain.vo.NidScope
import com.navercorp.nid.oauth.sample.domain.exception.NidFailure
import com.navercorp.nid.oauth.sample.domain.vo.LoginOptions
import com.navercorp.nid.oauth.util.NidLoginCallback
import com.navercorp.nid.oauth.util.NidOAuthCallback
import com.navercorp.nid.profile.domain.vo.NidProfile
import com.navercorp.nid.profile.domain.vo.NidProfileMap
import com.navercorp.nid.profile.util.NidProfileCallback
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** 샘플앱에서 SDK를 직접 부르는 곳은 여기 하나임 */
class OAuthDataSource {
    val accessToken: String?
        get() = NidOAuth.getAccessToken()

    val expiresAt: Long
        get() = NidOAuth.getExpiresAt()

    val tokenType: String?
        get() = NidOAuth.getTokenType()

    val state: NidOAuthLoginState
        get() = NidOAuth.getState()

    fun requestLogin(
        context: Context,
        launcher: ActivityResultLauncher<Intent>,
        options: LoginOptions,
    ) {
        requireReady()
        NidOAuth.requestLogin(context, launcher, options.scopes, options.nonce)
    }

    fun repromptPermissions(
        context: Context,
        launcher: ActivityResultLauncher<Intent>,
        options: LoginOptions,
    ) {
        requireReady()
        NidOAuth.repromptPermissions(context, launcher, options.scopes, options.nonce)
    }

    suspend fun requestLogin(
        context: Context,
        options: LoginOptions,
    ): LoginResult = authorize(options) { scopes, nonce, callback ->
        NidOAuth.requestLogin(context, callback, scopes, nonce)
    }

    suspend fun repromptPermissions(
        context: Context,
        options: LoginOptions,
    ): LoginResult = authorize(options) { scopes, nonce, callback ->
        NidOAuth.repromptPermissions(context, callback, scopes, nonce)
    }

    /**
     * SDK에 전용 API가 없음
     * 인가 요청에 `prompt=login`을 싣는 전역 플래그를 켠 채 로그인을 부름
     *
     * 플래그는 브리지 Activity가 authorize URL을 조립할 때 읽히므로 그때까지 켜 둬야 함
     * 켜 둔 채로 두면 이후 일반 로그인까지 재인증이 되므로 반드시 [endReauthentication]으로 되돌림
     */
    suspend fun reauthenticate(
        context: Context,
        options: LoginOptions,
    ): LoginResult = try {
        NidOAuth.isRequiredCustomTabsReAuth = true
        requestLogin(context, options)
    } finally {
        endReauthentication()
    }

    fun reauthenticate(
        context: Context,
        launcher: ActivityResultLauncher<Intent>,
        options: LoginOptions,
    ) {
        NidOAuth.isRequiredCustomTabsReAuth = true
        requestLogin(context, launcher, options)
    }

    /** launcher 경로는 즉시 반환하므로 결과가 돌아온 뒤에야 되돌릴 수 있음 */
    fun endReauthentication() {
        NidOAuth.isRequiredCustomTabsReAuth = false
    }

    suspend fun logout() = suspendCancellableCoroutine { continuation ->
        NidOAuth.logout(continuation.asOAuthCallback())
    }

    suspend fun disconnect() = suspendCancellableCoroutine { continuation ->
        NidOAuth.disconnect(continuation.asOAuthCallback())
    }

    suspend fun getUserProfile(accessToken: String): NidProfile = suspendCancellableCoroutine { continuation ->
        NidOAuth.getUserProfile(accessToken, continuation.asProfileCallback())
    }

    suspend fun getUserProfileMap(accessToken: String): NidProfileMap = suspendCancellableCoroutine { continuation ->
        NidOAuth.getUserProfileMap(accessToken, continuation.asProfileCallback())
    }

    private suspend fun authorize(
        options: LoginOptions,
        request: (Set<NidScope>, String?, NidLoginCallback) -> Unit,
    ): LoginResult {
        requireReady()

        return suspendCancellableCoroutine { continuation ->
            request(options.scopes, options.nonce, continuation.asLoginCallback())
        }
    }

    /**
     * 인가 API는 SDK가 준비되지 않으면 콜백을 부르지 않고 반환함([NidOAuth]의 `isReadyForOAuth`)
     * 그대로 감싸면 continuation이 재개되지 않으므로 부르기 전에 끊음
     */
    private fun requireReady() {
        val currentState = state
        if (currentState == NidOAuthLoginState.NEED_INIT || currentState == NidOAuthLoginState.OAUTH_DATA_INITIALIZING) {
            throw NidFailure(
                errorCode = NidOAuthErrorCode.SDK_IS_NOT_INITIALIZED.code,
                errorDescription = "SDK 가 아직 준비되지 않았다 (state=$currentState)",
            )
        }
    }
}

private fun CancellableContinuation<LoginResult>.asLoginCallback(): NidLoginCallback = object : NidLoginCallback {
    override fun onSuccess(result: LoginResult) {
        if (isActive) resume(result)
    }

    override fun onFailure(
        errorCode: String,
        errorDesc: String,
    ) {
        if (isActive) resumeWithException(NidFailure(errorCode, errorDesc))
    }
}

private fun CancellableContinuation<Unit>.asOAuthCallback(): NidOAuthCallback = object : NidOAuthCallback {
    override fun onSuccess() {
        if (isActive) resume(Unit)
    }

    override fun onFailure(
        errorCode: String,
        errorDesc: String,
    ) {
        if (isActive) resumeWithException(NidFailure(errorCode, errorDesc))
    }
}

private fun <T> CancellableContinuation<T>.asProfileCallback(): NidProfileCallback<T> = object : NidProfileCallback<T> {
    override fun onSuccess(result: T) {
        if (isActive) resume(result)
    }

    override fun onFailure(
        errorCode: String,
        errorDesc: String,
    ) {
        if (isActive) resumeWithException(NidFailure(errorCode, errorDesc))
    }
}
