package com.navercorp.nid.core.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.os.Build
import androidx.browser.customtabs.CustomTabsService
import androidx.core.net.toUri
import com.navercorp.nid.core.log.NidLog
import com.navercorp.nid.oauth.NidOAuthConstants

/**
 *
 * Created on 2021.10.19
 * Updated on 2021.10.19
 *
 * @author Namhoon Kim. (namhun.kim@navercorp.com)
 *         Naver Authentication Platform Development.
 *
 * 애플리케이션 관련 유틸리티 클래스
 */
object NidApplicationUtil {
    const val TAG = "NidApplicationUtil"

    /**
     * 네이버앱 설치 여부
     */
    fun isExistNaverApp(context: Context): Boolean = isExistApplication(context, NidOAuthConstants.PACKAGE_NAME_NAVERAPP)

    /**
     * 크롬 설치 여부
     */
    fun isExistChromeApp(context: Context): Boolean = isExistApplication(context, NidOAuthConstants.PACKAGE_NAME_CHROMEAPP)

    /**
     * 특정 앱 설치 여부
     */
    fun isExistApplication(
        context: Context,
        packageName: String,
    ): Boolean {
        var intent = context.packageManager.getLaunchIntentForPackage(packageName)
        return (intent != null)
    }

    /**
     * [packageName] 앱에 [intentName] 액션을 처리할 수 있는 Activity가 있는지 여부
     */
    fun isExistIntentFilter(
        context: Context,
        packageName: String,
        intentName: String,
    ): Boolean {
        var resolveInfoList =
            context.packageManager.queryIntentActivities(
                Intent(intentName),
                PackageManager.GET_META_DATA,
            )

        resolveInfoList.forEach {
            NidLog.d(TAG, "intent filter name : $intentName")
            NidLog.d(TAG, "resolveInfo.activityInfo.packageName : ${it.activityInfo.packageName}")
            if (it.activityInfo.packageName.equals(packageName, ignoreCase = true)) {
                return true
            }
        }
        return false
    }

    fun isNotExistIntentFilter(
        context: Context,
        packageName: String,
        intentName: String,
    ): Boolean = !isExistIntentFilter(context, packageName, intentName)

    /**
     * 커스텀탭을 실행할 패키지
     * 기본 브라우저가 커스텀탭을 지원하면 기본 브라우저, 아니면 커스텀탭을 지원하는 첫 번째 앱
     */
    internal fun getCustomTabsPackageName(context: Context): String? {
        val packageManager = context.packageManager
        val browserIntent = Intent(Intent.ACTION_VIEW, "https://www.example.com".toUri())

        // 기본 브라우저 지정 여부와 관계없이 https를 여는 모든 앱
        val browserPackageList =
            packageManager
                .queryIntentActivities(browserIntent, browserQueryFlags())
                .map { it.activityInfo.packageName }
        // 그중 커스텀탭을 지원하는 앱
        val customTabsPackageList =
            packageManager
                .queryIntentServices(Intent(CustomTabsService.ACTION_CUSTOM_TABS_CONNECTION), 0)
                .map { it.serviceInfo.packageName }
                .filter { it in browserPackageList }
                .distinct()

        val defaultBrowserPackageName = getDefaultBrowserPackageName(context)
        NidLog.d(TAG, "getCustomTabsPackageName : default=$defaultBrowserPackageName, customTabs=$customTabsPackageList")

        // 기본 브라우저 우선, 기본 브라우저가 없거나 커스텀탭을 지원하지 않으면 첫 번째 지원 앱
        return defaultBrowserPackageName?.takeIf { it in customTabsPackageList } ?: customTabsPackageList.firstOrNull()
    }

    /**
     * 커스텀탭 실행 시 지정할 패키지
     * 기본 브라우저가 커스텀탭을 지원하면 지정하지 않음
     */
    internal fun getCustomTabsPackageNameToSet(context: Context): String? = getCustomTabsPackageName(context)?.takeIf { it != getDefaultBrowserPackageName(context) }

    private fun getDefaultBrowserPackageName(context: Context): String? = context.packageManager
        .resolveActivity(Intent(Intent.ACTION_VIEW, "https://www.example.com".toUri()), PackageManager.MATCH_DEFAULT_ONLY)
        ?.activityInfo
        ?.packageName

    // 기본 브라우저가 지정돼 있으면 기본 브라우저만 조회되므로 MATCH_ALL로 전체 조회 (API 23+)
    private fun browserQueryFlags(): Int = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PackageManager.MATCH_ALL else 0

    fun isCustomTabsAvailable(context: Context): Boolean = getCustomTabsPackageName(context) != null

    fun isNotCustomTabsAvailable(context: Context): Boolean = !isCustomTabsAvailable(context)

    fun getNaverAppVersion(context: Context): Long = getApplicationVersion(context, NidOAuthConstants.PACKAGE_NAME_NAVERAPP)

    private fun getApplicationVersion(
        context: Context,
        packageName: String,
    ): Long {
        val packageManager = context.packageManager

        return try {
            val packageInfo = packageManager.getPackageInfo(packageName, 0)
            if (Build.VERSION.SDK_INT >= AndroidVer.API_28_PIE) {
                packageInfo.longVersionCode
            } else {
                packageInfo.versionCode.toLong()
            }
        } catch (e: PackageManager.NameNotFoundException) {
            NidLog.d(TAG, e)
            -1
        }
    }

    fun getConnectivityManager(context: Context): ConnectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
}
