package com.navercorp.nid.oauth.ext

import android.content.Intent
import android.os.Build
import com.navercorp.nid.oauth.activity.NidOAuthIntent
import com.navercorp.nid.oauth.domain.vo.AuthorizationCodeResult
import com.navercorp.nid.oauth.domain.vo.LoginResult

/**
 * 결과 Intent에서 로그인 결과를 꺼냄
 *
 * `NidOAuth.requestLogin(context, launcher)`로 요청한 뒤 `ActivityResult.data`를 그대로 넘김
 * 실패 원인은 `NidOAuth.getLastErrorCode()`, `getLastErrorDescription()`으로 조회
 *
 * @return 로그인에 실패했거나 결과가 없으면 null
 */
@Suppress("DEPRECATION")
fun Intent?.toLoginResult(): LoginResult? {
    this ?: return null

    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        getParcelableExtra(
            NidOAuthIntent.OAUTH_RESULT_LOGIN_RESULT,
            LoginResult::class.java,
        )
    } else {
        getParcelableExtra(NidOAuthIntent.OAUTH_RESULT_LOGIN_RESULT)
    }
}

/**
 * 결과 Intent에서 인가 코드 결과를 꺼냄
 *
 * `NidOAuth.requestAuthorizationCode`로 요청한 뒤 `ActivityResult.data`를 그대로 넘김
 * 실패 원인은 `NidOAuth.getLastErrorCode()`, `getLastErrorDescription()`으로 조회
 *
 * @return 인가에 실패했거나 결과가 없으면 null
 */
@Suppress("DEPRECATION")
fun Intent?.toAuthorizationCodeResult(): AuthorizationCodeResult? {
    this ?: return null

    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        getParcelableExtra(
            NidOAuthIntent.OAUTH_RESULT_AUTHORIZATION_CODE_RESULT,
            AuthorizationCodeResult::class.java,
        )
    } else {
        getParcelableExtra(NidOAuthIntent.OAUTH_RESULT_AUTHORIZATION_CODE_RESULT)
    }
}

/**
 * 인가 요청 회신 파라미터 조회
 *
 * [android.net.Uri.getQueryParameter]가 퍼센트 디코딩하므로 따로 디코딩하지 않음
 * 계층 구조가 아닌 URI([android.net.Uri.isOpaque])는 쿼리 조회 시 예외가 나므로 "값 없음"으로 처리
 *
 * @return 없거나 비어 있으면 null
 */
internal fun Intent.callbackParameter(key: String): String? = data?.runCatching { getQueryParameter(key) }
    ?.getOrNull()
    ?.takeIf { it.isNotEmpty() }
