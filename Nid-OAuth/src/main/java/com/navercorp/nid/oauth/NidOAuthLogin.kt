package com.navercorp.nid.oauth

import com.navercorp.nid.NidOAuth
import com.navercorp.nid.oauth.util.NidOAuthCallback
import com.navercorp.nid.profile.domain.vo.NidProfile
import com.navercorp.nid.profile.domain.vo.NidProfileMap
import com.navercorp.nid.profile.util.NidProfileCallback

class NidOAuthLogin {
    @Deprecated(
        message = "This method will be removed from v6.1.0. Use NidOAuth.disconnect(callback) instead.",
        replaceWith = ReplaceWith("NidOAuth.disconnect(callback)"),
    )
    fun callDeleteTokenApi(callback: NidOAuthCallback) {
        NidOAuth.disconnect(callback)
    }

    @Deprecated(
        message = "This method will be removed from v6.1.0. Use NidOAuth.getUserProfile(accessToken, callback) instead.",
        replaceWith = ReplaceWith("NidOAuth.getUserProfile(accessToken, callback)"),
    )
    fun callProfileApi(
        accessToken: String,
        callback: NidProfileCallback<NidProfile>,
    ) {
        NidOAuth.getUserProfile(accessToken, callback)
    }

    @Deprecated(
        message = "This method will be removed from v6.1.0. Use NidOAuth.getUserProfileMap(accessToken, callback) instead.",
        replaceWith = ReplaceWith("NidOAuth.getUserProfileMap(accessToken, callback)"),
    )
    fun getProfileMap(
        accessToken: String,
        callback: NidProfileCallback<NidProfileMap>,
    ) {
        NidOAuth.getUserProfileMap(accessToken, callback)
    }

    companion object {
        const val TAG = "NidOAuthLogin"
    }
}
