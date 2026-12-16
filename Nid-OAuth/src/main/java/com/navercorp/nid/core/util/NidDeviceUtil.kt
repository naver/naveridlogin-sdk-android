package com.navercorp.nid.core.util

import android.os.Build
import com.navercorp.nid.NidOAuth
import java.net.URLEncoder
import java.util.Locale

/**
 *
 * Created on 2021.10.19
 * Updated on 2021.10.19
 *
 * @author Namhoon Kim. (namhun.kim@navercorp.com)
 *         Naver Authentication Platform Development.
 *
 * 기기 관련 유틸리티 클래스
 */
object NidDeviceUtil {
    /**
     * 현재 기기의 locale 반환
     */
    fun getSystemLocale(): Locale {
        val context = NidOAuth.getApplicationContext()

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            context.resources.configuration.locales
                .get(0)
        } else {
            context.resources.configuration.locale
        }
    }

    /**
     * 현재 기기에 지정된 언어값 반환
     */
    fun getLocale(): String {
        var systemLocale = getSystemLocale()
        if (systemLocale.toString().isEmpty()) {
            return "ko_KR"
        }

        var locale = systemLocale.toString()

        // toString에 #로 추가 정보가 붙는 경우 {language code}_{country code}로 처리
        var encodedLocale = URLEncoder.encode(locale, "utf-8")
        if (!locale.equals(encodedLocale, ignoreCase = true)) {
            locale = "${systemLocale.language}_${systemLocale.country}"
        }
        return locale
    }

    fun isKorean(): Boolean = getSystemLocale().language.startsWith("ko")
}
