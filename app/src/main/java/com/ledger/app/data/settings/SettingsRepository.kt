package com.ledger.app.data.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "ledger_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val reminderEnabled = booleanPreferencesKey("reminder_enabled")
        val darkCard = booleanPreferencesKey("dark_summary_card")
        val baseCurrency = stringPreferencesKey("base_currency")
        val converterCurrency = stringPreferencesKey("converter_currency")
        val cachedRates = stringPreferencesKey("cached_rates")
        val ratesUpdatedAt = longPreferencesKey("rates_updated_at")
        val rateApiUrl = stringPreferencesKey("rate_api_url")
        val rateApiKey = stringPreferencesKey("rate_api_key")
        val profileName = stringPreferencesKey("profile_name")
        val profileAvatar = stringPreferencesKey("profile_avatar")
    }

    val reminderEnabled: Flow<Boolean> = context.dataStore.data.map { it[Keys.reminderEnabled] ?: true }
    val darkCard: Flow<Boolean> = context.dataStore.data.map { it[Keys.darkCard] ?: true }
    val baseCurrency: Flow<String> = context.dataStore.data.map { it[Keys.baseCurrency] ?: "CNY" }
    val converterCurrency: Flow<String> = context.dataStore.data.map { it[Keys.converterCurrency] ?: "USD" }
    val rateApiUrl: Flow<String> = context.dataStore.data.map { it[Keys.rateApiUrl] ?: "" }
    val rateApiKey: Flow<String> = context.dataStore.data.map { it[Keys.rateApiKey] ?: "" }
    val profileName: Flow<String> = context.dataStore.data.map { it[Keys.profileName] ?: "记账人" }
    val profileAvatar: Flow<String> = context.dataStore.data.map { it[Keys.profileAvatar] ?: "0" }

    suspend fun setReminderEnabled(value: Boolean) {
        context.dataStore.edit { it[Keys.reminderEnabled] = value }
    }

    suspend fun setDarkCard(value: Boolean) {
        context.dataStore.edit { it[Keys.darkCard] = value }
    }

    suspend fun setConverterCurrency(code: String) {
        context.dataStore.edit { it[Keys.converterCurrency] = code }
    }

    suspend fun setProfile(name: String, avatar: Int) {
        context.dataStore.edit {
            it[Keys.profileName] = name.trim().ifBlank { "记账人" }.take(12)
            it[Keys.profileAvatar] = avatar.coerceIn(0, 3).toString()
        }
    }

    suspend fun setRateApi(url: String, key: String) {
        context.dataStore.edit {
            it[Keys.rateApiUrl] = url.trim()
            it[Keys.rateApiKey] = key.trim()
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

}
