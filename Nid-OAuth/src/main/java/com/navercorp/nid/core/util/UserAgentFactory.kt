package com.navercorp.nid.core.util

import android.content.pm.PackageManager
import android.os.Build
import com.navercorp.nid.NidOAuth
import com.navercorp.nid.core.log.NidLog

/**
 *
 * Created on 2021.09.16
 * Updated on 2021.09.16
 *
 * @author Namhoon Kim. (namhun.kim@navercorp.com)
 *         Naver Authentication Platform Development.
 *
 * 네아로 SDK에서 사용할 User-Agent 생성
 */
object UserAgentFactory {
    private const val TAG = "UserAgentFactory"

    /**
     * UserAgent 생성
     */
    fun create(): String {
        // Android Version
        val versionInfo = "Android/${Build.VERSION.RELEASE}".refine()

        // Device Model Name
        val modelInfo = "Model/${Build.MODEL}".refine()

        // Application
        val appInfo = generateAppInfo()

        if (appInfo.isNullOrEmpty()) {
            return "$versionInfo $modelInfo"
        }

        // 네아로SDK
        val sdkInfo = "OAuthLoginMod/${NidOAuth.getVersion()}".refine()
        return "$versionInfo $modelInfo $appInfo $sdkInfo"
    }

    private fun generateAppInfo(): String? {
        var appInfo: String? = null
        try {
            val context = NidOAuth.getApplicationContext()
            val packageManger = context.packageManager
            val packageInfo =
                packageManger.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_GIDS or PackageManager.GET_SIGNATURES or PackageManager.GET_META_DATA,
                )
            var appId: String = ""
            packageInfo.applicationInfo?.loadDescription(packageManger)?.let {
                appId =
                    if (it.matches(Regex("^[a-zA-Z0-9]*\$"))) {
                        ",appId:$it"
                    } else {
                        ""
                    }
            }

            val versionCode =
                if (Build.VERSION.SDK_INT >= AndroidVer.API_28_PIE) {
                    packageInfo.longVersionCode
                } else {
                    packageInfo.versionCode.toLong()
                }

            appInfo = "${context.packageName}/${packageInfo.versionName}($versionCode,uid:${packageInfo.applicationInfo?.uid}$appId)".refine()
        } catch (e: PackageManager.NameNotFoundException) {
            appInfo = null
            NidLog.e(TAG, e)
        }
        return appInfo
    }
}

fun String.refine(): String = this.replace("\\s".toRegex(), "")
