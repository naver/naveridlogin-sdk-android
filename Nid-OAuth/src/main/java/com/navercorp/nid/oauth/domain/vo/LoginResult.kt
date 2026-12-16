package com.navercorp.nid.oauth.domain.vo

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

/**
 * 로그인 성공 결과
 *
 * 실패는 콜백 `onFailure`와 `RESULT_CANCELED`로 통보함
 *
 * @property idToken openid scope를 요청했을 때만 non-null
 */
@Parcelize
data class LoginResult(
    val accessToken: String,
    val idToken: IdToken?,
) : Parcelable
