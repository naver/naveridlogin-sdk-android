package com.navercorp.nid.oauth.sample.domain.vo

import com.navercorp.nid.oauth.domain.vo.LoginBehavior
import com.navercorp.nid.oauth.domain.vo.NidScope
import com.navercorp.nid.oauth.sample.domain.type.ResultChannel

/**
 * 설정 화면에서 고르는 값들
 *
 * @property showsApiPath 각 행 아래에 엔드포인트를 적을지
 * @property customScope 쉼표로 나눠 여러 개를 넣을 수 있음
 * @property nonce 비우면 SDK가 만들어 실음
 */
data class SampleSettings(
    val loginBehavior: LoginBehavior = LoginBehavior.DEFAULT,
    val resultChannel: ResultChannel = ResultChannel.CALLBACK,
    val showsApiPath: Boolean = true,
    val includesProfileScope: Boolean = true,
    val includesOpenIdScope: Boolean = false,
    val customScope: String = "",
    val nonce: String = "",
) {
    /** 아무것도 안 고르면 SDK 기본값과 같은 profile만 보냄 */
    fun toLoginOptions(): LoginOptions {
        val scopes = buildSet {
            if (includesProfileScope) add(NidScope.Profile)
            if (includesOpenIdScope) add(NidScope.OpenID)
            customScope
                .split(",")
                .map(String::trim)
                .filter(String::isNotEmpty)
                .mapTo(this) { NidScope.Custom(it) }
        }

        return LoginOptions(
            scopes = scopes.ifEmpty { setOf(NidScope.Profile) },
            nonce = nonce.trim().ifEmpty { null },
        )
    }
}
