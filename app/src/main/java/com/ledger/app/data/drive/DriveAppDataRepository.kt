package com.ledger.app.data.drive

import com.ledger.app.data.local.TransactionEntity
import com.ledger.app.data.model.CurrencyInfo
import com.ledger.app.data.model.ExportQuota
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Headers
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Google Drive appDataFolder 读写。
 * 只使用 drive.appdata 作用域与 spaces=appDataFolder，文件对用户不可见，也不会出现在「我的云端硬盘」。
 */
class DriveAppDataRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val jsonType = "application/json; charset=UTF-8".toMediaType()

    data class RemoteFile(val id: String, val modifiedTime: Long)

    /** 按文件名查找，找不到返回 null */
    fun findFile(token: String, name: String): RemoteFile? {
        val url = "https://www.googleapis.com/drive/v3/files".toHttpUrl().newBuilder()
            .addQueryParameter("spaces", "appDataFolder")
            .addQueryParameter("q", "name='$name' and trashed=false")
            .addQueryParameter("fields", "files(id,name,modifiedTime)")
            .addQueryParameter("pageSize", "1")
            .build()
        val body = execute(get(token, url.toString())) ?: return null
        val files = JSONObject(body).optJSONArray("files") ?: return null
        if (files.length() == 0) return null
        val first = files.getJSONObject(0)
        return RemoteFile(
            id = first.optString("id"),
            modifiedTime = parseTime(first.optString("modifiedTime"))
        )
    }

    fun download(token: String, fileId: String): String? {
        val url = "https://www.googleapis.com/drive/v3/files/$fileId?alt=media"
        return execute(get(token, url))
    }

    /** 没有 fileId 就新建，有就原地更新，返回文件 id */
    fun upload(token: String, name: String, content: String, fileId: String?): String? {
        return if (fileId.isNullOrBlank()) create(token, name, content) else {
            val url = "https://www.googleapis.com/upload/drive/v3/files/$fileId?uploadType=media"
            execute(patch(token, url, content.toRequestBody(jsonType)))?.let { fileId }
        }
    }

    private fun create(token: String, name: String, content: String): String? {
        val metadata = JSONObject().apply {
            put("name", name)
            put("parents", JSONArray().put("appDataFolder"))
        }.toString()
        val body = MultipartBody.Builder().setType("multipart/related".toMediaType())
            .addPart(Headers.headersOf("Content-Type", "application/json; charset=UTF-8"), metadata.toRequestBody(jsonType))
            .addPart(Headers.headersOf("Content-Type", "application/json; charset=UTF-8"), content.toRequestBody(jsonType))
            .build()
        val request = Request.Builder()
            .url("https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id,name")
            .addHeader("Authorization", "Bearer $token")
            .post(body)
            .build()
        val response = execute(request) ?: return null
        return JSONObject(response).optString("id").ifBlank { null }
    }

    private fun get(token: String, url: String): Request = Request.Builder()
        .url(url)
        .addHeader("Authorization", "Bearer $token")
        .get()
        .build()

    private fun patch(token: String, url: String, body: okhttp3.RequestBody): Request = Request.Builder()
        .url(url)
        .addHeader("Authorization", "Bearer $token")
        .patch(body)
        .build()

    private fun execute(request: Request): String? = runCatching {
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@use null
            response.body?.string()
        }
    }.getOrNull()

    private fun parseTime(raw: String?): Long =
        if (raw.isNullOrBlank()) 0L else runCatching {
            java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US)
                .apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
                .parse(raw)?.time ?: 0L
        }.getOrDefault(0L)

    // ---- 业务读写 ----

    suspend fun readQuota(token: String): ExportQuota = withContext(Dispatchers.IO) {
        val file = findFile(token, ExportQuota.FILE_NAME) ?: return@withContext ExportQuota()
        val raw = download(token, file.id)
        ExportQuota.fromJson(raw)
    }

    suspend fun readQuotaWithFile(token: String): Pair<ExportQuota, String?> = withContext(Dispatchers.IO) {
        val file = findFile(token, ExportQuota.FILE_NAME) ?: return@withContext ExportQuota() to null
        ExportQuota.fromJson(download(token, file.id)) to file.id
    }

    suspend fun writeQuota(token: String, quota: ExportQuota, fileId: String?): Boolean =
        withContext(Dispatchers.IO) {
            upload(token, ExportQuota.FILE_NAME, quota.toJson(), fileId) != null
        }

    suspend fun writeBackup(token: String, payload: String): Long? = withContext(Dispatchers.IO) {
        val file = findFile(token, BACKUP_FILE)
        val id = upload(token, BACKUP_FILE, payload, file?.id) ?: return@withContext null
        val refreshed = findFile(token, BACKUP_FILE)
        refreshed?.modifiedTime?.takeIf { it > 0 } ?: System.currentTimeMillis()
    }

    fun buildBackupPayload(
        transactions: List<TransactionEntity>,
        customCurrencies: List<CurrencyInfo>
    ): String {
        val items = JSONArray()
        transactions.forEach { item ->
            items.put(JSONObject().apply {
                put("id", item.id)
                put("title", item.title)
                put("note", item.note)
                put("amountMinor", item.amountMinor)
                put("currency", item.currency)
                put("cnyPerUnit", item.cnyPerUnit)
                put("cnyCents", item.cnyCents)
                put("type", item.type)
                put("category", item.category)
                put("occurredAt", item.occurredAt)
                put("quoteCurrency", item.quoteCurrency)
                put("quoteAmountMinor", item.quoteAmountMinor)
                put("dualCurrency", item.dualCurrency)
            })
        }
        val currencies = JSONArray()
        customCurrencies.forEach { c ->
            currencies.put(JSONObject().apply {
                put("code", c.code)
                put("name", c.name)
                put("symbol", c.symbol)
                put("cnyPerUnit", c.cnyPerUnit)
            })
        }
        return JSONObject().apply {
            put("schema", 1)
            put("app", "LedgerApp")
            put("exportedAt", System.currentTimeMillis())
            put("count", transactions.size)
            put("transactions", items)
            put("customCurrencies", currencies)
        }.toString()
    }

    companion object {
        const val BACKUP_FILE = "ledger_backup.json"
    }
}
