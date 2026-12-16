package com.navercorp.nid.oauth.sample.domain.vo

/**
 * 서명 검증에 쓸 RSA 공개키
 *
 * @property modulus JWK의 `n` (base64url)
 * @property exponent JWK의 `e` (base64url)
 */
data class JsonWebKey(
    val modulus: String,
    val exponent: String,
)
