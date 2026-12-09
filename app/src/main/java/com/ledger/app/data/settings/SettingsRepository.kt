package com.ledger.app.data.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.ledger.app.data.model.RateApiEndpoint
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "ledger_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val darkCard = booleanPreferencesKey("dark_summary_card")
        val baseCurrency = stringPreferencesKey("base_currency")
        val converterCurrency = stringPreferencesKey("converter_currency")
        val cachedRates = stringPreferencesKey("cached_rates")
        val ratesUpdatedAt = longPreferencesKey("rates_updated_at")
        val rateApiUrl = stringPreferencesKey("rate_api_url")
        val rateApiKey = stringPreferencesKey("rate_api_key")
        val profileName = stringPreferencesKey("profile_name")
        val profileAvatar = stringPreferencesKey("profile_avatar")
        val profileAvatarImage = stringPreferencesKey("profile_avatar_image")
        val profileAvatarScale = stringPreferencesKey("profile_avatar_scale")
        val rateApis = stringPreferencesKey("rate_apis")
        val googleEmail = stringPreferencesKey("google_email")
        val googleName = stringPreferencesKey("google_display_name")
        val googleAvatar = stringPreferencesKey("google_avatar_url")
        val lastBackupAt = longPreferencesKey("drive_last_backup_at")
        val proUnlocked = booleanPreferencesKey("pro_unlocked")
        /** 未买断用户已用掉的本地导出次数（上限 5） */
        val localExportUsed = intPreferencesKey("quota_local_export_used")
        /** 未买断用户已用掉的网盘上传次数（上限 1） */
        val driveUploadUsed = intPreferencesKey("quota_drive_upload_used")
        /** 导出后是否自动按年月日上传到 Google Drive */
        val autoUploadExport = booleanPreferencesKey("auto_upload_export")
    }

    val darkCard: Flow<Boolean> = context.dataStore.data.map { it[Keys.darkCard] ?: true }
    val baseCurrency: Flow<String> = context.dataStore.data.map { it[Keys.baseCurrency] ?: "CNY" }
    val converterCurrency: Flow<String> = context.dataStore.data.map { it[Keys.converterCurrency] ?: "USD" }
    val rateApiUrl: Flow<String> = context.dataStore.data.map { it[Keys.rateApiUrl] ?: "" }
    // API Key 在磁盘上是密文，读出时解密；旧版本留下的明文会被原样返回并兼容使用。
    val rateApiKey: Flow<String> = context.dataStore.data.map { SecretVault.unseal(it[Keys.rateApiKey] ?: "") }
    val profileName: Flow<String> = context.dataStore.data.map { it[Keys.profileName] ?: "记账人" }
    val profileAvatar: Flow<String> = context.dataStore.data.map { it[Keys.profileAvatar] ?: "0" }
    val profileAvatarImage: Flow<String> = context.dataStore.data.map { it[Keys.profileAvatarImage] ?: "" }
    val profileAvatarScale: Flow<Float> = context.dataStore.data.map { (it[Keys.profileAvatarScale] ?: "1.0").toFloatOrNull() ?: 1.0f }
    // Google 登录后保存的账号信息（邮箱 / 昵称 / 头像地址），退出登录时清空
    val googleEmail: Flow<String> = context.dataStore.data.map { it[Keys.googleEmail] ?: "" }
    val googleName: Flow<String> = context.dataStore.data.map { it[Keys.googleName] ?: "" }
    val googleAvatar: Flow<String> = context.dataStore.data.map { it[Keys.googleAvatar] ?: "" }
    /** 本地测试开关：模拟已购买 Pro（后续接 Google Play 买断时替换为真实权益校验） */
    val proUnlocked: Flow<Boolean> = context.dataStore.data.map { it[Keys.proUnlocked] ?: false }
    /** 本地导出已用次数（未买断用户上限 5 次，买断后不限制） */
    val localExportUsed: Flow<Int> = context.dataStore.data.map { it[Keys.localExportUsed] ?: 0 }
    /** 网盘上传已用次数（未买断用户上限 1 次，买断后不限制） */
    val driveUploadUsed: Flow<Int> = context.dataStore.data.map { it[Keys.driveUploadUsed] ?: 0 }
    /** 导出后自动上传网盘开关（默认关，需手动打开） */
    val autoUploadExport: Flow<Boolean> = context.dataStore.data.map { it[Keys.autoUploadExport] ?: false }
    /** 最近一次成功备份到 Drive 的时间（毫秒）；0 表示从未备份 */
    val lastBackupAt: Flow<Long> = context.dataStore.data.map { it[Keys.lastBackupAt] ?: 0L }
    val rateApis: Flow<List<RateApiEndpoint>> = context.dataStore.data.map { prefs ->
        val saved = decodeApis(prefs[Keys.rateApis].orEmpty())
        if (saved.isNotEmpty()) saved
        else {
            val legacyUrl = prefs[Keys.rateApiUrl].orEmpty().trim()
            if (legacyUrl.isBlank()) emptyList()
            else listOf(
                RateApiEndpoint(
                    id = "legacy",
                    name = "默认接口",
                    url = legacyUrl,
                    key = SecretVault.unseal(prefs[Keys.rateApiKey].orEmpty()),
                    enabled = true
                )
            )
        }
    }

    suspend fun setGoogleAccount(email: String, name: String, avatar: String) {
        context.dataStore.edit {
            it[Keys.googleEmail] = email
            it[Keys.googleName] = name
            it[Keys.googleAvatar] = avatar
        }
    }

    suspend fun setProUnlocked(value: Boolean) {
        context.dataStore.edit { it[Keys.proUnlocked] = value }
    }

    suspend fun setLocalExportUsed(value: Int) {
        context.dataStore.edit { it[Keys.localExportUsed] = value.coerceAtLeast(0) }
    }

    suspend fun setDriveUploadUsed(value: Int) {
        context.dataStore.edit { it[Keys.driveUploadUsed] = value.coerceAtLeast(0) }
    }

    suspend fun setAutoUploadExport(value: Boolean) {
        context.dataStore.edit { it[Keys.autoUploadExport] = value }
    }

    suspend fun setLastBackupAt(value: Long) {
        context.dataStore.edit { it[Keys.lastBackupAt] = value }
    }

    suspend fun clearGoogleAccount() {
        context.dataStore.edit {
            it.remove(Keys.googleEmail)
            it.remove(Keys.googleName)
            it.remove(Keys.googleAvatar)
        }
    }

    suspend fun setDarkCard(value: Boolean) {
        context.dataStore.edit { it[Keys.darkCard] = value }
    }

    suspend fun setConverterCurrency(code: String) {
        context.dataStore.edit { it[Keys.converterCurrency] = code }
    }

    suspend fun setProfile(name: String, avatar: Int, imagePath: String = "", scale: Float = 1.0f) {
        val previousImage = context.dataStore.data.first()[Keys.profileAvatarImage].orEmpty()
        context.dataStore.edit {
            it[Keys.profileName] = name.trim().ifBlank { "记账人" }.take(12)
            it[Keys.profileAvatar] = avatar.coerceIn(0, 3).toString()
            it[Keys.profileAvatarImage] = imagePath
            it[Keys.profileAvatarScale] = scale.coerceIn(1.0f, 2.5f).toString()
        }
        if (previousImage.isNotBlank() && previousImage != imagePath) {
            deleteAvatarFile(previousImage)
        }
    }

    private fun deleteAvatarFile(path: String) {
        val root = runCatching { context.filesDir.canonicalFile }.getOrNull() ?: return
        runCatching {
            val file = File(path).canonicalFile
            if (file.path.startsWith(root.path + File.separator)) file.delete()
        }
    }

    suspend fun setRateApis(list: List<RateApiEndpoint>) {
        val normalized = normalizeApis(list)
        context.dataStore.edit {
            it[Keys.rateApis] = encodeApis(normalized)
            // 兼容旧版本读取字段：保留第一个接口
            it[Keys.rateApiUrl] = normalized.firstOrNull()?.url.orEmpty()
            it[Keys.rateApiKey] = SecretVault.seal(normalized.firstOrNull()?.key.orEmpty())
        }
    }

    private fun encodeApis(list: List<RateApiEndpoint>): String {
        val array = JSONArray()
        list.forEach { api ->
            array.put(JSONObject().apply {
                put("id", api.id)
                put("name", api.name)
                put("url", api.url)
                put("key", SecretVault.seal(api.key))
                put("enabled", api.enabled)
            })
        }
        return array.toString()
    }

    private fun decodeApis(raw: String): List<RateApiEndpoint> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            var hasActive = false
            val parsed = buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val url = obj.optString("url").trim()
                    if (url.isBlank()) continue
                    // 旧数据没有 enabled 字段：第一个接口默认启用，其余关闭
                    val enabled = if (obj.has("enabled")) obj.optBoolean("enabled") else !hasActive
                    if (enabled) hasActive = true
                    add(
                        RateApiEndpoint(
                            id = obj.optString("id").ifBlank { "api-$i" },
                            name = obj.optString("name"),
                            url = url,
                            key = SecretVault.unseal(obj.optString("key")),
                            enabled = enabled
                        )
                    )
                }
            }
            normalizeApis(parsed)
        }.getOrDefault(emptyList())
    }

    private fun normalizeApis(list: List<RateApiEndpoint>): List<RateApiEndpoint> {
        if (list.isEmpty()) return list
        // 允许多个接口同时启用，刷新时按顺序逐个尝试，前一个失败才会轮到下一个；
        // 只有一个都不启用时才默认启用第一个，避免整页汇率空白。
        if (list.none { it.enabled }) {
            return list.mapIndexed { index, api -> api.copy(enabled = index == 0) }
        }
        return list
    }

    suspend fun setRateApi(url: String, key: String) {
        context.dataStore.edit {
            it[Keys.rateApiUrl] = url.trim()
            it[Keys.rateApiKey] = SecretVault.seal(key.trim())
        }
    }

    suspend fun saveCachedRates(rates: Map<String, Double>, updatedAt: Long) {
        val text = rates.entries.joinToString(";") { "${it.key}=${it.value}" }
        context.dataStore.edit {
            it[Keys.cachedRates] = text
            it[Keys.ratesUpdatedAt] = updatedAt
        }
    }

    suspend fun cachedRates(): Map<String, Double>? {
        val text = context.dataStore.data.first()[Keys.cachedRates] ?: return null
        if (text.isBlank()) return null
        return text.split(";").mapNotNull { part ->
            val code = part.substringBefore("=")
            val value = part.substringAfter("=").toDoubleOrNull()
            if (code.isBlank() || value == null) null else code to value
        }.toMap()
    }

    suspend fun ratesUpdatedAt(): Long = context.dataStore.data.first()[Keys.ratesUpdatedAt] ?: 0L

    /** 清空全部设置，并删除自定义头像文件；调用后所有设置回到首次安装默认值。 */
    suspend fun clearAll() {
        val prefs = context.dataStore.data.first()
        val avatarPath = prefs[Keys.profileAvatarImage].orEmpty()
        context.dataStore.edit { it.clear() }
        val root = runCatching { context.filesDir.canonicalFile }.getOrNull()
        if (root != null && avatarPath.isNotBlank()) {
            runCatching {
                val file = File(avatarPath).canonicalFile
                if (file.path.startsWith(root.path + File.separator)) file.delete()
            }
        }
        runCatching {
            context.filesDir.listFiles { file -> file.name.startsWith("profile_avatar_") }?.forEach { it.delete() }
        }
    }

}
