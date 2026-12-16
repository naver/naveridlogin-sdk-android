package com.navercorp.nid.core.base

import com.google.gson.Gson
import com.navercorp.nid.core.base.NidApiResult.Companion.handleException
import com.navercorp.nid.core.base.NidApiResult.Companion.handleHttpError
import com.navercorp.nid.core.base.NidApiResult.Success
import com.navercorp.nid.core.data.dto.NidOAuthErrorResponse
import com.navercorp.nid.core.data.errorcode.NidOAuthErrorCode
import com.navercorp.nid.core.exception.NoConnectivityException
import com.navercorp.nid.core.log.NidLog
import retrofit2.Response
import java.net.SocketException
import java.net.SocketTimeoutException
import javax.net.ssl.SSLException
import javax.net.ssl.SSLHandshakeException
import javax.net.ssl.SSLKeyException
import javax.net.ssl.SSLPeerUnverifiedException
import javax.net.ssl.SSLProtocolException

/**
 * API 통신 결과를 나타내는 sealed interface
 *
 * - Success: API 통신 성공
 * - Failure: API 통신 실패 (잘못된 결과, HTTP Status Code 4XX, 5XX)
 * - Exception: API 통신 중 예외 발생 (네트워크 오류, 타임아웃 등)
 */

private const val TAG = "NidApiResult"

private val errorBodyParser = Gson()

internal sealed interface NidApiResult<T> {
    class Success<T>(
        val data: T,
    ) : NidApiResult<T>

    class Failure<T>(
        val nidOAuthErrorCode: NidOAuthErrorCode,
        val nidOAuthErrorDes: String,
    ) : NidApiResult<T>

    class Exception<T>(
        val nidOAuthErrorCode: NidOAuthErrorCode,
        val nidOAuthErrorDes: String,
    ) : NidApiResult<T>

    companion object {
        private const val HTTP_STATUS_CODE_400 = 400
        private const val HTTP_STATUS_CODE_401 = 401
        private const val HTTP_STATUS_CODE_500 = 500
        private const val HTTP_STATUS_CODE_503 = 503

        /**
         * 예외 handling
         */
        fun <T> handleException(throwable: Throwable): NidApiResult<T> = when (throwable) {
            is NoConnectivityException, is SocketTimeoutException, is SocketException ->
                Exception(
                    NidOAuthErrorCode.CLIENT_ERROR_CONNECTION_ERROR,
                    NidOAuthErrorCode.CLIENT_ERROR_CONNECTION_ERROR.description,
                )

            is SSLPeerUnverifiedException, is SSLProtocolException, is SSLKeyException, is SSLHandshakeException, is SSLException ->
                Exception(
                    NidOAuthErrorCode.CLIENT_ERROR_CERTIFICATION_ERROR,
                    NidOAuthErrorCode.CLIENT_ERROR_CERTIFICATION_ERROR.description,
                )

            else ->
                Exception(
                    NidOAuthErrorCode.ERROR_NO_CATAGORIZED,
                    NidOAuthErrorCode.ERROR_NO_CATAGORIZED.description,
                )
        }

        /**
         * 서버 통신 실패 handling
         */
        fun <T> handleHttpError(
            statusCode: Int,
            statusMessage: String,
        ): NidApiResult<T> = when (statusCode) {
            HTTP_STATUS_CODE_400 ->
                Failure(
                    NidOAuthErrorCode.SERVER_ERROR_INVALID_REQUEST,
                    statusMessage,
                )
            HTTP_STATUS_CODE_401 ->
                Failure(
                    NidOAuthErrorCode.SERVER_ERROR_UNAUTHORIZED_CLIENT,
                    statusMessage,
                )
            // 그 외 4xx는 Failure
            in HTTP_STATUS_CODE_400 until HTTP_STATUS_CODE_500 ->
                Failure(
                    NidOAuthErrorCode.ERROR_NO_CATAGORIZED,
                    statusMessage,
                )
            // 5xx는 Exception
            HTTP_STATUS_CODE_500 ->
                Exception(
                    NidOAuthErrorCode.SERVER_ERROR_SERVER_ERROR,
                    NidOAuthErrorCode.SERVER_ERROR_SERVER_ERROR.description,
                )
            HTTP_STATUS_CODE_503 ->
                Exception(
                    NidOAuthErrorCode.SERVER_ERROR_TEMPORARILY_UNAVAILABLE,
                    NidOAuthErrorCode.SERVER_ERROR_TEMPORARILY_UNAVAILABLE.description,
                )
            else ->
                Exception(
                    NidOAuthErrorCode.ERROR_NO_CATAGORIZED,
                    statusMessage,
                )
        }
    }
}

/**
 * Retrofit2 Response를 NidApiResult로 변환
 */
internal suspend fun <T> handleApiResult(execute: suspend () -> Response<T>): NidApiResult<T> = try {
    val response = execute()
    val body = response.body()

    if (response.isSuccessful && body != null) {
        // status code 2XX, 3XX && body != null -> 성공 처리
        Success(body)
    } else {
        // status code 4XX, 5XX || body == null -> 실패 처리
        response.toFailure()
    }
} catch (e: Exception) {
    NidLog.e(TAG, "handleResult() - catch ${e.javaClass.simpleName}")
    handleException(e)
}

/**
 * 실패 응답을 NidApiResult로 변환
 */
private fun <R> Response<*>.toFailure(): NidApiResult<R> {
    val errorResponse =
        runCatching {
            errorBody()
                ?.string()
                ?.takeIf { it.isNotBlank() }
                ?.let { errorBodyParser.fromJson(it, NidOAuthErrorResponse::class.java) }
        }.getOrElse { throwable ->
            NidLog.w(TAG, "toFailure() - errorBody parsing failed. ${throwable.javaClass.simpleName}")
            null
        }

    val error = errorResponse?.error
    return if (error.isNullOrEmpty()) {
        handleHttpError(code(), message())
    } else {
        NidLog.d(TAG, "toFailure() - error: $error")
        NidApiResult.Failure(
            NidOAuthErrorCode.fromString(error),
            errorResponse.errorDescription.orEmpty(),
        )
    }
}
