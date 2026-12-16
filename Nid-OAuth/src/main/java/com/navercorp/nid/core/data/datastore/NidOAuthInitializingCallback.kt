package com.navercorp.nid.core.data.datastore

/**
 * NidOAuth 초기화 완료(성공 혹은 실패) 후 호출되는 Callback
 */
interface NidOAuthInitializingCallback {
    fun onSuccess()

    fun onFailure(e: Exception)
}
