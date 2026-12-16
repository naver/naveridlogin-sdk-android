package com.navercorp.nid.core.data.dto

import androidx.annotation.Keep
import com.google.gson.annotations.SerializedName

/**
 * 실패 응답 본문
 *
 * 서버마다 에러 필드명이 달라 [SerializedName.alternate]로 함께 받음
 *
 * - `error`, `error_description`: nid.naver.com (token, revoke)
 * - `errorCode`, `errorMessage`: openapi.naver.com (프로필 조회)
 */
@Keep
internal data class NidOAuthErrorResponse(
    @SerializedName(value = "error", alternate = ["errorCode"])
    val error: String?,
    @SerializedName(value = "error_description", alternate = ["errorMessage"])
    val errorDescription: String?,
)
