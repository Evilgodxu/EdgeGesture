package com.edgegesture.evilgodxu.data.repository

import android.content.SharedPreferences
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first

// 尚未处理的待更新安装包信息，持久化后可在冷启动时恢复提示
data class PendingUpdateRecord(
    val version: String,
    val downloadUrl: String,
    val changelog: String,
    val sha256: String,
)

// 版本号与下载地址齐全才视为有效待更新，缺失任一项按无待更新处理
internal fun pendingUpdateOf(
    version: String?,
    url: String?,
    changelog: String?,
    sha256: String?,
): PendingUpdateRecord? {
    val trimmedVersion = version?.trim().orEmpty()
    val trimmedUrl = url?.trim().orEmpty()
    if (trimmedVersion.isBlank() || trimmedUrl.isBlank()) return null
    return PendingUpdateRecord(
        version = trimmedVersion,
        downloadUrl = trimmedUrl,
        changelog = changelog.orEmpty(),
        sha256 = sha256.orEmpty(),
    )
}

// 更新检查记录仓库契约：最近一次检查日期、忽略的版本与持久化待更新
interface UpdateCheckRepository {

    suspend fun lastCheckDay(): String?

    suspend fun ignoredVersion(): String?

    // 同一次 edit 原子写入检查日与待更新信息；pending 为 null 表示本次检查无可用更新
    suspend fun recordCheck(day: String, pending: PendingUpdateRecord?)

    suspend fun pendingUpdate(): PendingUpdateRecord?

    suspend fun clearPendingUpdate()
}

// DataStore 实现：与设置共用同一份 DataStore；
// 旧版本把检查记录存在 SharedPreferences，首次访问时一次性搬过来，避免升级后丢失记录
class DataStoreUpdateCheckRepository(
    private val dataStore: DataStore<Preferences>,
    private val legacyPreferences: SharedPreferences? = null,
) : UpdateCheckRepository {

    override suspend fun lastCheckDay(): String? = read()[LAST_CHECK_DAY]

    override suspend fun ignoredVersion(): String? = read()[IGNORED_VERSION]

    override suspend fun recordCheck(day: String, pending: PendingUpdateRecord?) {
        dataStore.edit { preferences ->
            preferences[LAST_CHECK_DAY] = day
            writePending(preferences, pending)
        }
    }

    override suspend fun pendingUpdate(): PendingUpdateRecord? {
        val prefs = read()
        return pendingUpdateOf(
            version = prefs[PENDING_VERSION],
            url = prefs[PENDING_URL],
            changelog = prefs[PENDING_CHANGELOG],
            sha256 = prefs[PENDING_SHA256],
        )
    }

    override suspend fun clearPendingUpdate() {
        dataStore.edit { preferences ->
            writePending(preferences, null)
        }
    }

    private fun writePending(preferences: androidx.datastore.preferences.core.MutablePreferences, pending: PendingUpdateRecord?) {
        if (pending == null) {
            preferences.remove(PENDING_VERSION)
            preferences.remove(PENDING_URL)
            preferences.remove(PENDING_CHANGELOG)
            preferences.remove(PENDING_SHA256)
        } else {
            preferences[PENDING_VERSION] = pending.version
            preferences[PENDING_URL] = pending.downloadUrl
            preferences[PENDING_CHANGELOG] = pending.changelog
            preferences[PENDING_SHA256] = pending.sha256
        }
    }

    private suspend fun read(): Preferences {
        migrateLegacyPreferencesOnce()
        return dataStore.data.first()
    }

    private suspend fun migrateLegacyPreferencesOnce() {
        val legacy = legacyPreferences ?: return
        dataStore.edit { preferences ->
            if (preferences[LEGACY_MIGRATED] == true) return@edit
            legacy.getString(LEGACY_LAST_CHECK_DAY, null)?.let { preferences[LAST_CHECK_DAY] = it }
            legacy.getString(LEGACY_IGNORED_VERSION, null)?.let { preferences[IGNORED_VERSION] = it }
            preferences[LEGACY_MIGRATED] = true
        }
    }

    private companion object {
        val LAST_CHECK_DAY = stringPreferencesKey("last_check_day")
        val IGNORED_VERSION = stringPreferencesKey("ignored_version")
        val PENDING_VERSION = stringPreferencesKey("pending_update_version")
        val PENDING_URL = stringPreferencesKey("pending_update_url")
        val PENDING_CHANGELOG = stringPreferencesKey("pending_update_changelog")
        val PENDING_SHA256 = stringPreferencesKey("pending_update_sha256")
        val LEGACY_MIGRATED = booleanPreferencesKey("update_legacy_migrated")

        // 旧 SharedPreferences（update_prefs）中的键名
        const val LEGACY_LAST_CHECK_DAY = "last_check_day"
        const val LEGACY_IGNORED_VERSION = "ignored_version"
    }
}
