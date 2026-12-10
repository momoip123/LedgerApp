package com.ledger.app.data.drive

import com.ledger.app.data.local.TransactionEntity
import com.ledger.app.data.model.CurrencyInfo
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
import javax.net.ssl.SSLException

/**
 * Google Drive 读写：
 * - appDataFolder（隐藏目录）：账本备份 ledger_backup.json（旧数据继续沿用，不迁移不删除）
 * - 可见目录：Pro 导出文件自动上传到「记账本导出/YYYY年/MM月/」
 */
class DriveRepository {

    private val client = OkHttpClient.Builder()
        .retryOnConnectionFailure(true)
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val jsonType = "application/json; charset=UTF-8".toMediaType()
    private val binaryType = "application/octet-stream".toMediaType()

    private val folderMime = "application/vnd.google-apps.folder"

    data class RemoteFile(val id: String, val modifiedTime: Long)

    /** 云盘里的一个账单文件（「记账本导出/YYYY年/MM月」下） */
    data class DriveExportFile(
        val id: String,
        val name: String,
        val modifiedTime: Long,
        val size: Long
    ) {
        val importable: Boolean
            get() = name.endsWith(".csv", true) || name.endsWith(".xlsx", true)
    }

    // ---------- 基础请求 ----------

    private fun requireToken(token: String?): String {
        if (token.isNullOrBlank()) {
            throw IllegalStateException("Drive accessToken 为空，授权可能已失效")
        }
        return token
    }

    /** HTTP 业务错误（4xx/5xx），不重试，直接把状态码和响应体抛给界面 */
    class DriveHttpException(message: String) : IOException(message)

    /**
     * 执行请求：SSL 握手被断开、连接被重置、超时等网络异常自动重试（最多 2 次重试），
     * 每次重试前清空连接池强制重建链；HTTP 4xx/5xx 不重试。
     */
    private fun execute(request: Request): String {
        var lastError: IOException? = null
        for (attempt in 0 until MAX_ATTEMPTS) {
            try {
                client.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        throw DriveHttpException(
                            "HTTP ${response.code} ${response.message} ${request.method} ${request.url}: ${body.take(600)}"
                        )
                    }
                    return body
                }
            } catch (e: DriveHttpException) {
                throw e
            } catch (e: SSLException) {
                lastError = e
            } catch (e: IOException) {
                lastError = e
            }
            if (attempt < MAX_ATTEMPTS - 1) {
                client.connectionPool.evictAll()
                runCatching { Thread.sleep(500L * (attempt + 1)) }
            }
        }
        throw lastError ?: IOException("Drive 请求失败：未知网络错误")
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

    private fun postJson(token: String, url: String, json: String): Request = Request.Builder()
        .url(url)
        .addHeader("Authorization", "Bearer ${requireToken(token)}")
        .post(json.toRequestBody(jsonType))
        .build()

    // ---------- appDataFolder（旧备份，继续可用） ----------

    fun findFile(token: String, name: String, spaces: String = "appDataFolder"): RemoteFile? {
        val url = "https://www.googleapis.com/drive/v3/files".toHttpUrl().newBuilder()
            .addQueryParameter("spaces", spaces)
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

    /** 下载二进制文件（xlsx 是 zip，不能按字符串读），网络异常同样重试最多 2 次 */
    fun downloadBytes(token: String, fileId: String): ByteArray {
        val url = "https://www.googleapis.com/drive/v3/files/$fileId?alt=media"
        var lastError: IOException? = null
        for (attempt in 0 until MAX_ATTEMPTS) {
            try {
                client.newCall(get(token, url)).execute().use { response ->
                    val bytes = response.body?.bytes() ?: ByteArray(0)
                    if (!response.isSuccessful) {
                        throw DriveHttpException(
                            "HTTP ${response.code} ${response.message} 下载文件: " +
                                bytes.toString(Charsets.UTF_8).take(400)
                        )
                    }
                    return bytes
                }
            } catch (e: DriveHttpException) {
                throw e
            } catch (e: IOException) {
                lastError = e
            }
            if (attempt < MAX_ATTEMPTS - 1) {
                client.connectionPool.evictAll()
                runCatching { Thread.sleep(500L * (attempt + 1)) }
            }
        }
        throw lastError ?: IOException("Drive 下载失败：未知网络错误")
    }

    /** appDataFolder 里新建/更新文件（旧备份仍写这里） */
    fun uploadToAppData(token: String, name: String, content: String, fileId: String?): String {
        return if (fileId.isNullOrBlank()) {
            createFile(token, name, content, parentId = "appDataFolder", toAppData = true)
        } else {
            val url = "https://www.googleapis.com/upload/drive/v3/files/$fileId?uploadType=media"
            execute(patch(token, url, content.toRequestBody(binaryType)))
            fileId
        }
    }

    /**
     * 两步创建：POST 元数据拿 id，再 PATCH 正文。
     * 不用 multipart：OkHttp 4 的 MultipartBody.Part 拒绝自带 Content-Type 的零件。
     */
    private fun createFile(
        token: String,
        name: String,
        content: String,
        parentId: String,
        toAppData: Boolean = false,
        mimeType: String? = null
    ): String {
        val metadata = JSONObject().apply {
            put("name", name)
            put("parents", JSONArray().put(parentId))
            if (mimeType != null) put("mimeType", mimeType)
        }.toString()
        val response = execute(
            postJson(token, "https://www.googleapis.com/drive/v3/files?fields=id,name", metadata)
        )
        val id = JSONObject(response).optString("id")
        if (id.isBlank()) throw IllegalStateException("Drive 创建文件后未返回 file id: ${response.take(300)}")
        // 文件夹只有元数据，没有正文
        if (mimeType == folderMime && content.isEmpty()) return id
        val mediaUrl = "https://www.googleapis.com/upload/drive/v3/files/$id?uploadType=media"
        execute(patch(token, mediaUrl, content.toRequestBody(binaryType)))
        return id
    }

    private fun parseTime(raw: String?): Long =
        if (raw.isNullOrBlank()) 0L else runCatching {
            java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", java.util.Locale.US)
                .apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }
                .parse(raw)?.time ?: 0L
        }.getOrDefault(0L)

    // ---------- 账本备份（appDataFolder） ----------

    suspend fun writeBackup(token: String, payload: String): Long = withContext(Dispatchers.IO) {
        val file = findFile(token, BACKUP_FILE)
        if (file != null) {
            // 云端已有同名文件：先确认是不是本 App 写的，避免覆盖别的应用的数据
            val existing = runCatching { download(token, file.id) }.getOrNull()
            if (!existing.isNullOrBlank() && !isOwnBackup(existing)) {
                throw IllegalStateException(
                    "云端已存在同名文件但不是记账本写的，已中止以防覆盖：${existing.take(80)}"
                )
            }
        }
        uploadToAppData(token, BACKUP_FILE, payload, file?.id)
        val refreshed = findFile(token, BACKUP_FILE)
            ?: throw IllegalStateException("上传后找不到备份文件")
        val written = download(token, refreshed.id)
        if (!isOwnBackup(written)) {
            throw IllegalStateException("回读校验失败，云端内容不是记账本备份：${written.take(80)}")
        }
        refreshed.modifiedTime.takeIf { it > 0 } ?: System.currentTimeMillis()
    }

    private fun isOwnBackup(raw: String): Boolean = runCatching {
        val json = JSONObject(raw)
        val app = json.optString("app")
        json.optJSONArray("transactions") != null && (app == APP_DISPLAY_NAME || app == LEGACY_APP_NAME)
    }.getOrDefault(false)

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
            put("app", APP_DISPLAY_NAME)
            put("appPackage", APP_PACKAGE)
            put("exportedAt", System.currentTimeMillis())
            put("count", transactions.size)
            put("transactions", items)
            put("customCurrencies", currencies)
        }.toString()
    }

    // ---------- appDataFolder：恢复备份 ----------

    /** 下载最新 ledger_backup.json；没有备份返回 null，内容不是本 App 写的则抛异常 */
    suspend fun downloadLatestBackup(token: String): Pair<Long, String>? = withContext(Dispatchers.IO) {
        val file = findFile(token, BACKUP_FILE) ?: return@withContext null
        val raw = download(token, file.id)
        if (!isOwnBackup(raw)) {
            throw IllegalStateException("云端备份不是记账本写的，已中止恢复：${raw.take(80)}")
        }
        (file.modifiedTime.takeIf { it > 0 } ?: System.currentTimeMillis()) to raw
    }

    // ---------- 可见目录：Pro 导出文件按年月归档 ----------

    /** 找到/创建「记账本导出 / YYYY年 / MM月」，返回 MM月 文件夹 id */
    suspend fun ensureExportFolder(token: String, year: Int, month: Int): String = withContext(Dispatchers.IO) {
        val root = ensureFolder(token, ROOT_FOLDER, parentId = "root")
        val yearFolder = ensureFolder(token, "${year}年", parentId = root)
        ensureFolder(token, "%02d月".format(month), parentId = yearFolder)
    }

    private fun ensureFolder(token: String, name: String, parentId: String): String {
        val url = "https://www.googleapis.com/drive/v3/files".toHttpUrl().newBuilder()
            .addQueryParameter("q", "name='$name' and mimeType='$folderMime' and trashed=false and '$parentId' in parents")
            .addQueryParameter("fields", "files(id,name)")
            .addQueryParameter("spaces", "drive")
            .addQueryParameter("pageSize", "1")
            .build()
        val found = JSONObject(execute(get(token, url.toString()))).optJSONArray("files")
        if (found != null && found.length() > 0) {
            val id = found.getJSONObject(0).optString("id")
            if (id.isNotBlank()) return id
        }
        return createFile(token, name, "", parentId, mimeType = folderMime)
    }

    /** 上传导出文件到指定文件夹（二进制正文），返回 file id */
    suspend fun uploadExportFile(
        token: String,
        folderId: String,
        fileName: String,
        bytes: ByteArray
    ): String = withContext(Dispatchers.IO) {
        val metadata = JSONObject().apply {
            put("name", fileName)
            put("parents", JSONArray().put(folderId))
        }.toString()
        val response = execute(
            postJson(token, "https://www.googleapis.com/drive/v3/files?fields=id,name", metadata)
        )
        val id = JSONObject(response).optString("id")
        if (id.isBlank()) throw IllegalStateException("Drive 创建文件后未返回 file id: ${response.take(300)}")
        execute(
            patch(
                token,
                "https://www.googleapis.com/upload/drive/v3/files/$id?uploadType=media",
                bytes.toRequestBody(binaryType)
            )
        )
        id
    }

    // ---------- 可见目录：列出历史导出，供「从 Google 云盘导入」 ----------

    /** 只查找不创建：返回名为 name 的子文件夹 id */
    private fun findChildFolder(token: String, name: String, parentId: String): String? {
        val url = "https://www.googleapis.com/drive/v3/files".toHttpUrl().newBuilder()
            .addQueryParameter("q", "name='$name' and mimeType='$folderMime' and trashed=false and '$parentId' in parents")
            .addQueryParameter("fields", "files(id,name)")
            .addQueryParameter("spaces", "drive")
            .addQueryParameter("pageSize", "10")
            .build()
        val files = JSONObject(execute(get(token, url.toString()))).optJSONArray("files") ?: return null
        if (files.length() == 0) return null
        return files.getJSONObject(0).optString("id").takeIf { it.isNotBlank() }
    }

    private fun listChildren(token: String, parentId: String, mimeTypeFilter: String?): List<JSONObject> {
        val url = "https://www.googleapis.com/drive/v3/files".toHttpUrl().newBuilder()
            .addQueryParameter("q", "'$parentId' in parents and trashed=false" +
                if (mimeTypeFilter != null) " and mimeType='$mimeTypeFilter'" else "")
            .addQueryParameter("fields", "files(id,name,mimeType,size,modifiedTime)")
            .addQueryParameter("spaces", "drive")
            .addQueryParameter("pageSize", "200")
            .addQueryParameter("orderBy", "modifiedTime desc")
            .build()
        val files = JSONObject(execute(get(token, url.toString()))).optJSONArray("files") ?: return emptyList()
        return (0 until files.length()).map { files.getJSONObject(it) }
    }

    /**
     * 汇总「记账本导出/YYYY年/MM月」下的所有账单文件，按修改时间倒序。
     * 目录层级不深（根 -> 年 -> 月），逐层查询即可，不做递归。
     */
    suspend fun listExportFiles(token: String, limit: Int = 120): List<DriveExportFile> =
        withContext(Dispatchers.IO) {
            val rootId = findChildFolder(token, ROOT_FOLDER, "root") ?: return@withContext emptyList()
            val result = mutableListOf<DriveExportFile>()
            for (yearFolder in listChildren(token, rootId, folderMime)) {
                val yearId = yearFolder.optString("id")
                if (yearId.isBlank()) continue
                for (monthFolder in listChildren(token, yearId, folderMime)) {
                    val monthId = monthFolder.optString("id")
                    if (monthId.isBlank()) continue
                    for (file in listChildren(token, monthId, null)) {
                        if (file.optString("mimeType") == folderMime) continue
                        val name = file.optString("name")
                        if (name.isBlank()) continue
                        result += DriveExportFile(
                            id = file.optString("id"),
                            name = name,
                            modifiedTime = parseTime(file.optString("modifiedTime")),
                            size = file.optString("size").toLongOrNull() ?: 0L
                        )
                    }
                }
            }
            result.sortedByDescending { it.modifiedTime }.take(limit)
        }

    companion object {
        const val BACKUP_FILE = "ledger_backup.json"
        const val ROOT_FOLDER = "记账本导出"
        /** 与 strings.xml 的 app_name 保持一致 */
        const val APP_DISPLAY_NAME = "记账本"
        const val APP_PACKAGE = "com.ledger.app"
        private const val LEGACY_APP_NAME = "LedgerApp"
        /** 总尝试次数（含首次），即最多重试 2 次 */
        private const val MAX_ATTEMPTS = 3
    }
}
