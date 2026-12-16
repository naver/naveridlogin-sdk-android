package com.navercorp.nid.oauth.sample.data.datasource

import android.content.Context
import androidx.core.content.edit
import com.navercorp.nid.oauth.sample.domain.vo.SampleSettings

/**
 * 설정값을 SharedPreferences에 통째로 읽고 씀
 */
class AppSettings(
    context: Context,
) {
    private val preferences =
        context.applicationContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun read(): SampleSettings = with(preferences) {
        val defaults = SampleSettings()
        SampleSettings(
            loginBehavior = getString(KEY_BEHAVIOR, null).toEnumOr(defaults.loginBehavior),
            resultChannel = getString(KEY_CHANNEL, null).toEnumOr(defaults.resultChannel),
            showsApiPath = getBoolean(KEY_SHOWS_API_PATH, defaults.showsApiPath),
            includesProfileScope = getBoolean(KEY_SCOPE_PROFILE, defaults.includesProfileScope),
            includesOpenIdScope = getBoolean(KEY_SCOPE_OPENID, defaults.includesOpenIdScope),
            customScope = getString(KEY_SCOPE_CUSTOM, null).orEmpty(),
            nonce = getString(KEY_NONCE, null).orEmpty(),
        )
    }

    fun write(settings: SampleSettings) = preferences.edit {
        putString(KEY_BEHAVIOR, settings.loginBehavior.name)
        putString(KEY_CHANNEL, settings.resultChannel.name)
        putBoolean(KEY_SHOWS_API_PATH, settings.showsApiPath)
        putBoolean(KEY_SCOPE_PROFILE, settings.includesProfileScope)
        putBoolean(KEY_SCOPE_OPENID, settings.includesOpenIdScope)
        putString(KEY_SCOPE_CUSTOM, settings.customScope)
        putString(KEY_NONCE, settings.nonce)
    }

    /** 저장된 이름이 더 이상 없는 항목이면 기본값으로 떨어뜨림 */
    private inline fun <reified T : Enum<T>> String?.toEnumOr(default: T): T = enumValues<T>()
        .firstOrNull { it.name == this }
        ?: default

    private companion object {
        const val PREFERENCES_NAME = "sample.settings"
        const val KEY_BEHAVIOR = "loginBehavior"
        const val KEY_CHANNEL = "resultChannel"
        const val KEY_SHOWS_API_PATH = "showsApiPath"
        const val KEY_SCOPE_PROFILE = "scopeProfile"
        const val KEY_SCOPE_OPENID = "scopeOpenId"
        const val KEY_SCOPE_CUSTOM = "customScope"
        const val KEY_NONCE = "nonce"
    }
}
