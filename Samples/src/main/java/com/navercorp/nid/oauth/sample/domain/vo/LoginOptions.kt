package com.navercorp.nid.oauth.sample.domain.vo

import com.navercorp.nid.oauth.domain.vo.NidScope

data class LoginOptions(
    val scopes: Set<NidScope> = setOf(NidScope.Profile),
    val nonce: String? = null,
)
