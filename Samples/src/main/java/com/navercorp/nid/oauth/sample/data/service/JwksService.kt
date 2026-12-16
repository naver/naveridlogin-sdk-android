package com.navercorp.nid.oauth.sample.data.service

import com.navercorp.nid.oauth.sample.data.dto.JwksResponse
import retrofit2.http.GET

interface JwksService {
    @GET("jwks")
    suspend fun requestKeys(): JwksResponse
}
