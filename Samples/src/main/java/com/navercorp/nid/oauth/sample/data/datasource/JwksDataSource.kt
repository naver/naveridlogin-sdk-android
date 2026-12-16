package com.navercorp.nid.oauth.sample.data.datasource

import com.navercorp.nid.oauth.sample.data.service.JwksService
import com.navercorp.nid.oauth.sample.domain.vo.JsonWebKey
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/**
 * 서명 검증에 쓸 공개키를 받아 옴
 *
 * 실제 연동 앱이라면 받은 키를 캐시하고 kid가 어긋날 때만 다시 받는 편이 나음
 * 샘플은 흐름을 그대로 보이려고 매번 받음
 */
class JwksDataSource(
    private val service: JwksService = defaultService(),
) {
    suspend fun fetchKey(kid: String): JsonWebKey? = service.requestKeys()
        .keys
        ?.firstOrNull { it.kid == kid }
        ?.let { key ->
            val modulus = key.modulus ?: return null
            val exponent = key.exponent ?: return null
            JsonWebKey(modulus = modulus, exponent = exponent)
        }

    private companion object {
        const val BASE_URL = "https://nid.naver.com/oauth2/"

        fun defaultService(): JwksService = Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(JwksService::class.java)
    }
}
