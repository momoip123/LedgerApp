package com.ledger.app.data.drive

import com.ledger.app.data.local.TransactionEntity
import com.ledger.app.data.model.CurrencyInfo
import com.ledger.app.data.model.ExportQuota
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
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
    /** 正文按二进制流提交，避免 Drive 试图把 JSON 当元数据解析 */
    private val binaryType = "application/octet-stream".toMediaType()

    data class RemoteFile(val id: String, val modifiedTime: Long)

    /** 按文件名查找，找不到返回 null */
    fun findFile(token: String, name: String): RemoteFile? {
        val url = "https://www.googleapis.com/drive/v3/files".toHttpUrl().newBuilder()
            .addQueryParameter("spaces", "appDataFolder")
            .addQueryParameter("q", "name='$name' and trashed=false")
            .addQueryParameter("fields", "files(id,name,modifiedTime)")
            .addQueryParameter("pageSize", "1")
            .build()
        val body = execute(get(token, url.toString()))
        val files = JSONObject(body).optJSONArray("files") ?: return null
        if (files.length() == 0) return null
        val first = files.getJSONObject(0)
        return RemoteFile(
            id = first.optString("id"),
            modifiedTime = parseTime(first.optString("modifiedTime"))
        )
    }

    fun download(token: String, fileId: String): String {
        val url = "https://www.googleapis.com/drive/v3/files/$fileId?alt=media"
        return execute(get(token, url))
    }

    /** 没有 fileId 就新建，有就原地更新，返回文件 id */
    fun upload(token: String, name: String, content: String, fileId: String?): String {
        return if (fileId.isNullOrBlank()) create(token, name, content) else {
            val url = "https://www.googleapis.com/upload/drive/v3/files/$fileId?uploadType=media"
            execute(patch(token, url, content.toRequestBody(binaryType)))
            fileId
        }
    }

    /**
     * 新建文件改成两步：
     * 1) POST /drive/v3/files 只写元数据（名字 + parents=appDataFolder）拿到 id；
     * 2) PATCH /upload/drive/v3/files/{id}?uploadType=media 写正文。
     * 不用 multipart：OkHttp 4 的 MultipartBody.Part 会拒绝自带 Content-Type 的零件
     * （IllegalArgumentException: Unexpected header: Content-Type）。
     */
    private fun create(token: String, name: String, content: String): String {
        val metadata = JSONObject().apply {
            put("name", name)
            put("parents", JSONArray().put("appDataFolder"))
        }.toString()
        val createRequest = Request.Builder()
            .url("https://www.googleapis.com/drive/v3/files?fields=id,name")
            .addHeader("Authorization", "Bearer ${requireToken(token)}")
            .post(metadata.toRequestBody(jsonType))
            .build()
        val response = execute(createRequest)
        val id = JSONObject(response).optString("id")
        if (id.isBlank()) throw IllegalStateException("Drive 创建文件后未返回 file id: ${response.take(300)}")
        val mediaUrl = "https://www.googleapis.com/upload/drive/v3/files/$id?uploadType=media"
        execute(patch(token, mediaUrl, content.toRequestBody(binaryType)))
        return id
    }

    private fun requireToken(token: String?): String {
        if (token.isNullOrBlank()) {
            throw IllegalStateException("Drive accessToken 为空，授权可能已失效")
        }
        return token
    }

    private fun get(token: String, url: String): Request = Request.Builder()
        .url(url)
        .addHeader("Authorization", "Bearer ${requireToken(token)}")
        .get()
        .build()

    private fun patch(token: String, url: String, body: okhttp3.RequestBody): Request = Request.Builder()
        .url(url)
        .addHeader("Authorization", "Bearer ${requireToken(token)}")
        .patch(body)
        .build()

    /**
     * 出错时抛出带 HTTP 状态码和响应体的 IOException，方便界面把真实原因展示出来，
     * 不再像以前那样吞掉错误只返回 null。
     */
    private fun execute(request: Request): String {
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code} ${response.message} ${request.method} ${request.url}: ${body.take(600)}")
            }
            return body
        }
    }

    private fun parseTime(raw: String?): Long =
        if (raw.isNullOrBlank()) 0L else runCatching {
            java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US)
                .apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
                .parse(raw)?.time ?: 0L
        }.getOrDefault(0L)

    // ---- 业务读写 ----

    suspend fun readQuota(token: String): ExportQuota = withContext(Dispatchers.IO) {
        val file = findFile(token, ExportQuota.FILE_NAME) ?: return@withContext ExportQuota()
        ExportQuota.fromJson(download(token, file.id))
    }

    suspend fun readQuotaWithFile(token: String): Pair<ExportQuota, String?> = withContext(Dispatchers.IO) {
        val file = findFile(token, ExportQuota.FILE_NAME) ?: return@withContext ExportQuota() to null
        ExportQuota.fromJson(download(token, file.id)) to file.id
    }

    suspend fun writeQuota(token: String, quota: ExportQuota, fileId: String?): Boolean =
        withContext(Dispatchers.IO) {
            upload(token, ExportQuota.FILE_NAME, quota.toJson(), fileId)
            true
        }

    suspend fun writeBackup(token: String, payload: String): Long? = withContext(Dispatchers.IO) {
        val file = findFile(token, BACKUP_FILE)
        upload(token, BACKUP_FILE, payload, file?.id)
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
