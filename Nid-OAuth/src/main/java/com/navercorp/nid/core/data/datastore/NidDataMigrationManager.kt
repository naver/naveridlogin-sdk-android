package com.navercorp.nid.core.data.datastore

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import androidx.core.content.edit
import com.navercorp.nid.core.log.NidLog
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean

internal class NidDataMigrationManager(
    private val localDataSource: OAuthLocalDataSource,
    private val contextProvider: () -> Context,
    private val sharedPrefsFactory: (Context) -> SharedPreferences,
    private val encryptedPrefsFactory: (Context) -> SharedPreferences,
) {
    private val appContext: Context
        get() = contextProvider()

    /**
     * 마이그레이션 진행 중 여부
     */
    private val _isMigrating = AtomicBoolean(false)
    val isMigrating: Boolean
        get() = _isMigrating.get()

    /**
     * 레거시 저장소에서 NidDataStore로 마이그레이션
     * 실패해도 OAuth를 다시 진행하면 되므로 별도 처리 없음
     *
     * 우선순위: EncryptedPreferences > SharedPreferences, 둘 다 없으면 스킵
     */
    suspend fun migrateDataFromLegacyStores() {
        // dataStore에 core data가 이미 있으면 마이그레이션 완료 상태
        if (!isMigrationNeeded()) {
            NidLog.i(TAG, "Already migrated to DataStore")
            return
        }

        try {
            val hasSharedPreferences = hasDataInSharedPreferences()
            val hasEncryptedPreferences = hasDataInEncryptedPreferences()

            if (!hasSharedPreferences && !hasEncryptedPreferences) {
                NidLog.i(TAG, "No legacy data found to migrate")
                return
            }

            _isMigrating.set(true)

            if (hasEncryptedPreferences) {
                val encryptedPrefs = encryptedPrefsFactory(appContext)
                migrateFromSharedPreferencesToDataStore(encryptedPrefs, ENCRYPTED_OAUTH_LOGIN_PREF_NAME)
                clearPreferencesData(encryptedPrefs)
            } else {
                val sharedPrefs = sharedPrefsFactory(appContext)
                migrateFromSharedPreferencesToDataStore(sharedPrefs, OLD_OAUTH_LOGIN_PREF_NAME)
                clearPreferencesData(sharedPrefs)
            }

            NidLog.i(TAG, "Migration completed successfully")
            _isMigrating.set(false)
        } catch (e: Exception) {
            NidLog.e(TAG, "Migration failed: ${e.message}")
            _isMigrating.set(false)
        } finally {
            // 성공 여부와 상관없이 기존 SharedPreferences 파일 모두 삭제
            deleteOldSharedPreferences()
        }
    }

    /**
     * SharedPreferences에 마이그레이션할 데이터가 있는지 여부
     */
    private fun hasDataInSharedPreferences(): Boolean {
        return try {
            getSharedPreferencesFile(OLD_OAUTH_LOGIN_PREF_NAME) ?: return false
            val sharedPrefs = sharedPrefsFactory(appContext)
            val allData = sharedPrefs.all
            allData.isNotEmpty() && allData.any { it.value != null }
        } catch (e: Exception) {
            NidLog.w(TAG, "Failed to check SharedPreferences data: ${e.message}")
            false
        }
    }

    /**
     * EncryptedPreferences에 마이그레이션할 데이터가 있는지 여부
     */
    private fun hasDataInEncryptedPreferences(): Boolean {
        return try {
            getSharedPreferencesFile(ENCRYPTED_OAUTH_LOGIN_PREF_NAME) ?: return false
            val encryptedPrefs = encryptedPrefsFactory(appContext)
            val allData = encryptedPrefs.all
            allData.isNotEmpty() && allData.any { it.value != null }
        } catch (e: Exception) {
            NidLog.w(TAG, "Failed to check EncryptedPreferences data: ${e.message}")
            false
        }
    }

    /**
     * SharedPreferences에서 DataStore로 마이그레이션
     */
    private suspend fun migrateFromSharedPreferencesToDataStore(
        prefs: SharedPreferences,
        prefName: String,
    ) {
        try {
            val allData = prefs.all

            if (allData.isEmpty()) return

            for ((key, value) in allData) {
                if (value == null) continue

                val isMigrationSuccess = migrationItemWithRetry(key, value)
                if (!isMigrationSuccess) {
                    throw Exception("Failed to migrate key: $key after $DEFAULT_TRY_COUNT attempts")
                }
            }
        } catch (e: Exception) {
            NidLog.w(TAG, "Failed to migrate from $prefName sharedPreferences: ${e.message}")
            throw e
        }
    }

    /**
     * 단일 아이템 마이그레이션 (최대 3번 시도)
     *
     * @return 마이그레이션 성공 여부
     */
    private suspend fun migrationItemWithRetry(
        key: String,
        value: Any,
    ): Boolean {
        repeat(DEFAULT_TRY_COUNT) {
            try {
                saveData(key, value)
                NidLog.i(TAG, "Successfully migrated key: $key, value: $value")
                return true
            } catch (e: Exception) {
                NidLog.w(TAG, "Migration failed for key: $key, error: ${e.message}, attempts left: ${DEFAULT_TRY_COUNT - it - 1}")
            }
        }
        return false
    }

    /**
     * 기존 SharedPreferences 파일 삭제
     */
    private fun deleteOldSharedPreferences() {
        try {
            deleteLegacyStore(OLD_OAUTH_LOGIN_PREF_NAME)
            deleteLegacyStore(ENCRYPTED_OAUTH_LOGIN_PREF_NAME)
            NidLog.i(TAG, "successfully delete old SharedPreferences files")
        } catch (e: Exception) {
            NidLog.w(TAG, "Failed to delete old sharedPreferences: ${e.message}")
        }
    }

    /**
     * Preferences 데이터 삭제
     */
    private fun clearPreferencesData(prefs: SharedPreferences) {
        try {
            prefs.edit { clear() }
        } catch (e: Exception) {
            NidLog.w(TAG, "Failed to clear sharedPreferences data: ${e.message}")
            throw e
        }
    }

    /**
     * SharedPreferences 파일 삭제
     */
    private fun deleteLegacyStore(prefName: String) {
        try {
            val prefsFile = getSharedPreferencesFile(prefName) ?: return

            val isDelete =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    appContext.deleteSharedPreferences(prefName)
                } else {
                    prefsFile.delete()
                }

            if (isDelete) {
                NidLog.i(TAG, "$prefName sharedPreferences file deleted successfully")
            } else {
                NidLog.w(TAG, "Failed to delete $prefName sharedPreferences file")
            }
        } catch (e: Exception) {
            NidLog.w(TAG, "Failed to delete $prefName sharedPreferences file: ${e.message}")
            throw e
        }
    }

    /**
     * NidDataStore에 데이터 저장 (String, Int, Long, Boolean, Float, Double 지원)
     */
    private suspend fun saveData(
        key: String,
        value: Any?,
    ) {
        when (value) {
            is String -> localDataSource.save(key, value)
            is Int -> localDataSource.save(key, value)
            is Long -> localDataSource.save(key, value)
            is Boolean -> localDataSource.save(key, value)
            is Float -> localDataSource.save(key, value)
            is Double -> localDataSource.save(key, value)
            else -> {
                NidLog.w(TAG, "Unsupported data type for key: $key")
                throw Exception("Failed to save data for key: $key")
            }
        }
    }

    /**
     * SharedPreferences 파일 반환, 없으면 null
     */
    private fun getSharedPreferencesFile(prefName: String): File? {
        val sharedPrefsDir = File(appContext.applicationInfo.dataDir, "shared_prefs")
        val prefFile = File(sharedPrefsDir, "$prefName.xml")
        return if (prefFile.exists()) prefFile else null
    }

    /**
     * 마이그레이션 필요 여부
     * CoreClientInfo 키 중 하나라도 NidDataStore에 없으면 필요
     */
    private suspend fun isMigrationNeeded(): Boolean = try {
        CoreClientInfo.entries.any {
            localDataSource.load(it.key, null).isNullOrEmpty()
        }
    } catch (_: Exception) {
        false
    }

    companion object {
        private const val TAG = "NidDataMigrationManager"
        private const val DEFAULT_TRY_COUNT = 3

        /**
         * SharedPreferences 파일 이름
         */
        internal const val OLD_OAUTH_LOGIN_PREF_NAME = "NaverOAuthLoginPreferenceData"
        internal const val ENCRYPTED_OAUTH_LOGIN_PREF_NAME = "NaverOAuthLoginEncryptedPreferenceData"

        /**
         * dataStore 마이그레이션 필요 여부를 판단하는 core data key
         */
        private enum class CoreClientInfo(
            val key: String,
        ) {
            CLIENT_ID("CLIENT_ID"),
            CLIENT_NAME("CLIENT_NAME"),
        }
    }
}
