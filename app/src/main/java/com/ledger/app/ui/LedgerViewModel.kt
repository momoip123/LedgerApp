package com.ledger.app.ui

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.IntentSender
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ledger.app.LedgerApplication
import com.ledger.app.data.local.TransactionEntity
import com.ledger.app.data.BillFileIO
import com.ledger.app.data.auth.GoogleSignInClient
import com.ledger.app.data.billing.TipBilling
import com.ledger.app.data.billing.TipProduct
import com.ledger.app.data.billing.TipProducts
import com.ledger.app.data.drive.DriveRepository
import com.ledger.app.data.drive.DriveAuthClient
import com.ledger.app.data.drive.DriveAuthResult
import com.ledger.app.data.model.Category
import com.ledger.app.data.model.CurrencyInfo
import com.ledger.app.data.model.RateApiEndpoint
import com.ledger.app.data.model.TransactionType
import com.ledger.app.data.model.allCategories
import com.ledger.app.data.model.monthRange
import com.ledger.app.data.repository.RateState
import com.ledger.app.data.repository.TransactionRepository
import com.ledger.app.data.settings.SettingsRepository
import com.ledger.app.ui.i18n.I18n
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class MonthStats(
    val expenseCents: Long = 0,
    val incomeCents: Long = 0,
    val lastMonthExpenseCents: Long = 0
) {
    val compareText: String
        get() = if (lastMonthExpenseCents <= 0) "环比 --" else {
            val delta = (expenseCents - lastMonthExpenseCents) * 100.0 / lastMonthExpenseCents
            val rounded = Math.round(delta).toInt()
            "环比 ${if (rounded <= 0) "" else "+"}${rounded}%"
        }
}

data class DailyTrendPoint(val label: String, val expenseCents: Long)

data class LedgerState(
    val transactions: List<TransactionEntity> = emptyList(),
    val month: MonthStats = MonthStats(),
    val categoryTotals: Map<String, Long> = emptyMap(),
    val trend: List<DailyTrendPoint> = emptyList(),
    val rates: RateState = RateState(),
    val customCurrencies: List<CurrencyInfo> = emptyList(),
    val darkCard: Boolean = true,
    val converterCurrency: String = "USD",
    val rateApiUrl: String = "",
    val rateApiKey: String = "",
    val rateApis: List<RateApiEndpoint> = emptyList(),
    val googleEmail: String = "",
    val googleName: String = "",
    val googleAvatar: String = "",
    /** 导出后自动上传网盘开关 */
    val autoUploadExport: Boolean = false,
    /** 最近一次备份成功时间（毫秒），0 表示从未备份 */
    val lastBackupAt: Long = 0L,
    /** Drive 访问是否已就绪（拿到过访问令牌） */
    val driveReady: Boolean = false,
    /** 正在备份/同步 */
    val driveSyncing: Boolean = false,
    /** 是否已支持过开发者（本地持久化的纪念徽章） */
    val supporter: Boolean = false
) {
    val monthCount: Int
        get() {
            val range = monthRange()
            return transactions.count { it.occurredAt >= range.first && it.occurredAt < range.second }
        }
    val monthExpense: Long get() = month.expenseCents
    val monthIncome: Long get() = month.incomeCents
    val totalExpenseAllTime: Long get() = transactions.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.cnyCents }
}

private const val TOKEN_TTL_MS = 50 * 60 * 1000L

/** 打赏页状态 */
data class TipUi(
    val products: List<TipProduct> = emptyList(),
    val loading: Boolean = false,
    val buying: Boolean = false,
    val error: String? = null,
    val justThanked: Boolean = false
)

/** 从云端恢复备份后交给界面确认的预览信息 */
data class RestorePreview(
    val backupAt: Long,
    val transactionCount: Int,
    val currencyCount: Int,
    val payload: String
)

class LedgerViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as LedgerApplication).container
    private val transactions: TransactionRepository = container.transactionRepository
    private val settings: SettingsRepository = container.settingsRepository
    private val currencyRepo = container.currencyRepository

    // ---------- Google Drive ----------
    private val driveRepo = DriveRepository()
    private var hostActivity: Activity? = null
    @Volatile private var driveToken: String? = null
    @Volatile private var driveTokenAt = 0L

    private data class SettingsSnapshot(
        val darkCard: Boolean,
        val converter: String,
        val rateApiUrl: String,
        val rateApiKey: String,
        val rateApis: List<RateApiEndpoint> = emptyList(),
        val googleEmail: String = "",
        val googleName: String = "",
        val googleAvatar: String = "",
        val supporter: Boolean = false
    )

    private val coreSettingsFlow = combine(
        settings.darkCard,
        settings.converterCurrency,
        settings.rateApiUrl,
        settings.rateApiKey
    ) { dark, converter, url, key ->
        SettingsSnapshot(dark, converter, url, key)
    }
    private val googleFlow = combine(
        settings.googleEmail,
        settings.googleName,
        settings.googleAvatar
    ) { email, name, avatar ->
        listOf(email, name, avatar)
    }
    private val settingsFlow = combine(
        coreSettingsFlow,
        googleFlow,
        settings.rateApis,
        settings.supporter
    ) { snapshot, google, apis, supporter ->
        snapshot.copy(
            googleEmail = google[0],
            googleName = google[1],
            googleAvatar = google[2],
            rateApis = apis,
            supporter = supporter
        )
    }

    init {
        viewModelScope.launch {
            currencyRepo.restoreCache()
            // App 打开即按「我的 → 汇率 API」拉取；停留期间每 15 分钟自动刷新
            while (true) {
                currencyRepo.refresh()
                delay(15 * 60 * 1000L)
            }
        }
        observeAutoBackup()
    }

    private data class DriveUi(
        val lastBackupAt: Long = 0L,
        val autoUpload: Boolean = false,
        val ready: Boolean = false,
        val syncing: Boolean = false
    )

    private val driveReadyFlow = MutableStateFlow(false)
    private val driveSyncingFlow = MutableStateFlow(false)

    private val autoUploadFlow = settings.autoUploadExport

    /** 最近一次本地导出的文件信息（用于手动上传），名称/大小/时间 + 缓存文件 */
    private data class PendingExport(val name: String, val size: Long, val at: Long, val label: String, val ext: String)
    private val pendingExportFlow = MutableStateFlow<PendingExport?>(null)

    private val driveUiFlow = combine(
        settings.lastBackupAt,
        autoUploadFlow,
        driveReadyFlow,
        driveSyncingFlow
    ) { at, auto, ready, syncing ->
        DriveUi(
            lastBackupAt = at,
            autoUpload = auto,
            ready = ready,
            syncing = syncing
        )
    }

    val state: StateFlow<LedgerState> = combine(
        transactions.transactions,
        currencyRepo.state,
        currencyRepo.customCurrencies,
        settingsFlow,
        driveUiFlow
    ) { list, rates, custom, settingsTriple, drive ->
        buildState(list, rates, custom, settingsTriple, drive)
    }.flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LedgerState())

    private fun buildState(
        list: List<TransactionEntity>,
        rates: RateState,
        custom: List<CurrencyInfo>,
        settings: SettingsSnapshot,
        drive: DriveUi
    ): LedgerState {
        val (rangeStart, rangeEnd) = monthRange()
        val (lastStart, lastEnd) = monthRange(-1)
        val trendRanges = (5 downTo 0).map { offset -> monthRange(-offset) }
        val trendLabels = trendRanges.map { (start, _) ->
            SimpleDateFormat("M月", Locale.CHINA).format(Date(start))
        }
        val trendSums = LongArray(trendRanges.size)

        var expense = 0L
        var income = 0L
        var lastExpense = 0L
        val categoryTotals = HashMap<String, Long>()

        // 只遍历一次全部数据，避免导入大文件后多次全表扫描造成卡顿
        for (item in list) {
            val at = item.occurredAt
            val isExpense = item.type == TransactionType.EXPENSE.name
            if (at in rangeStart until rangeEnd) {
                if (isExpense) {
                    expense += item.cnyCents
                    categoryTotals[item.category] = (categoryTotals[item.category] ?: 0L) + item.cnyCents
                } else if (item.type == TransactionType.INCOME.name) {
                    income += item.cnyCents
                }
            }
            if (isExpense && at in lastStart until lastEnd) {
                lastExpense += item.cnyCents
            }
            if (isExpense) {
                for (i in trendRanges.indices) {
                    val (start, end) = trendRanges[i]
                    if (at in start until end) trendSums[i] += item.cnyCents
                }
            }
        }

        val trend = trendRanges.indices.map { i ->
            DailyTrendPoint(label = trendLabels[i], expenseCents = trendSums[i])
        }

        return LedgerState(
            transactions = list,
            month = MonthStats(expense, income, lastExpense),
            categoryTotals = categoryTotals,
            trend = trend,
            rates = rates,
            customCurrencies = custom,
            darkCard = settings.darkCard,
            converterCurrency = settings.converter,
            rateApiUrl = settings.rateApiUrl,
            rateApiKey = settings.rateApiKey,
            rateApis = settings.rateApis,
            googleEmail = settings.googleEmail,
            googleName = settings.googleName,
            googleAvatar = settings.googleAvatar,
            autoUploadExport = drive.autoUpload,
            lastBackupAt = drive.lastBackupAt,
            driveReady = drive.ready,
            driveSyncing = drive.syncing,
            supporter = settings.supporter
        )
    }

    fun addTransaction(
        title: String,
        note: String,
        amountText: String,
        currency: String,
        type: TransactionType,
        category: String,
        occurredAt: Long,
        dualCurrency: Boolean = false,
        quoteCurrency: String = "",
        quoteAmount: String = "",
        manualCnyPerUnit: Double = 0.0,
        onDone: () -> Unit,
        onFail: (String) -> Unit = {}
    ) {
        val amount = amountText.replace(",", "").toDoubleOrNull() ?: return
        if (amount <= 0) return
        // 页面手动填写的汇率优先于接口汇率
        val cnyPerUnit = manualCnyPerUnit.takeIf { it > 0.0 }
            ?: currencyRepo.cnyPerUnit(currency, state.value.customCurrencies)
        if (cnyPerUnit <= 0.0) {
            onFail("没有 $currency 的汇率，请手动填写「1 $currency = ? CNY」或在「我的 → 汇率 API」配置接口")
            return
        }
        viewModelScope.launch {
            val id = transactions.add(
                title = title,
                note = note,
                amountMinor = Math.round(amount * 100),
                currency = currency,
                cnyPerUnit = cnyPerUnit,
                type = type,
                category = category,
                occurredAt = occurredAt,
                dualCurrency = dualCurrency,
                quoteCurrency = if (dualCurrency) quoteCurrency else "",
                quoteAmountMinor = if (dualCurrency) Math.round((quoteAmount.toDoubleOrNull() ?: 0.0) * 100) else 0
            )
            withContext(Dispatchers.Main) {
                if (id > 0) onDone() else onFail("保存失败：汇率无效或金额异常")
            }
        }
    }

    fun updateTransaction(
        id: Long,
        title: String,
        note: String,
        amountText: String,
        currency: String,
        type: TransactionType,
        category: String,
        occurredAt: Long,
        quoteAmountText: String? = null,
        onDone: () -> Unit
    ) {
        val amount = amountText.replace(",", "").toDoubleOrNull() ?: return
        if (amount <= 0) return
        val cnyPerUnit = currencyRepo.cnyPerUnit(currency, state.value.customCurrencies)
        val quoteMinor = quoteAmountText
            ?.replace(",", "")
            ?.toDoubleOrNull()
            ?.takeIf { it > 0.0 }
            ?.let { Math.round(it * 100) }
        viewModelScope.launch {
            transactions.update(
                id = id,
                title = title,
                note = note,
                amountMinor = Math.round(amount * 100),
                currency = currency,
                cnyPerUnit = cnyPerUnit,
                type = type,
                category = category,
                occurredAt = occurredAt,
                quoteAmountMinor = quoteMinor
            )
            withContext(Dispatchers.Main) { onDone() }
        }
    }

    fun deleteTransaction(id: Long) {
        viewModelScope.launch { transactions.delete(id) }
    }

    fun refreshRates(onResult: (Boolean, Int, String?) -> Unit = { _, _, _ -> }) {
        viewModelScope.launch {
            currencyRepo.refresh()
            val result = currencyRepo.state.value
            withContext(Dispatchers.Main) {
                onResult(result.error == null && result.rates.isNotEmpty(), result.rates.size, result.error)
            }
        }
    }

    fun saveRateApi(url: String, key: String) {
        viewModelScope.launch {
            settings.setRateApi(url, key)
            currencyRepo.refresh()
        }
    }

    /** 保存接口后立即刷新，并把刷新结果回调出去，便于界面提示「加载成功 / 失败」。 */
    fun saveRateApis(apis: List<RateApiEndpoint>, onResult: (Boolean, Int, String?) -> Unit = { _, _, _ -> }) {
        viewModelScope.launch {
            settings.setRateApis(apis)
            currencyRepo.refresh()
            val result = currencyRepo.state.value
            withContext(Dispatchers.Main) {
                onResult(result.error == null && result.rates.isNotEmpty(), result.rates.size, result.error)
            }
        }
    }

    fun testRateApi(endpoint: RateApiEndpoint, onDone: (Long?, String?) -> Unit) {
        viewModelScope.launch {
            val result = currencyRepo.testApi(endpoint)
            withContext(Dispatchers.Main) {
                onDone(result.getOrNull(), result.exceptionOrNull()?.message)
            }
        }
    }

    fun addCustomCurrency(code: String, symbol: String, name: String, cnyPerUnit: Double, onDone: () -> Unit = {}) {
        if (code.isBlank() || cnyPerUnit <= 0) return
        viewModelScope.launch {
            currencyRepo.addCustom(code, symbol, name, cnyPerUnit)
            withContext(Dispatchers.Main) { onDone() }
        }
    }

    fun removeCustomCurrency(code: String) {
        viewModelScope.launch { currencyRepo.removeCustom(code) }
    }

    fun clearAllTransactions(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            transactions.clearAll()
            withContext(Dispatchers.Main) { onDone() }
        }
    }

    /** 清除 App 的全部本地数据：账单、自定义货币、设置、头像和语言选择。 */
    fun clearAllData(onDone: () -> Unit = {}) {
        val app = getApplication<Application>()
        viewModelScope.launch {
            val cleared = runCatching {
                transactions.clearAll()
                currencyRepo.clearAll()
                settings.clearAll()
            }.isSuccess
            withContext(Dispatchers.Main) {
                if (cleared) {
                    I18n.reset(app)
                    onDone()
                }
            }
        }
    }


    fun setDarkCard(enabled: Boolean) {
        viewModelScope.launch { settings.setDarkCard(enabled) }
    }

    fun setConverterCurrency(code: String) {
        viewModelScope.launch { settings.setConverterCurrency(code) }
    }

    /** Google 登录（Credential Manager）：成功后写入本地设置，失败把原因回传给界面 */
    fun signInWithGoogle(context: Context, onDone: (Boolean, String?) -> Unit) {
        viewModelScope.launch {
            val result = runCatching { GoogleSignInClient(context).signIn() }
            result.onSuccess { account ->
                if (account.email.isBlank()) {
                    withContext(Dispatchers.Main) { onDone(false, "没有拿到账号邮箱，请重试") }
                    return@launch
                }
                settings.setGoogleAccount(account.email, account.displayName, account.avatarUrl)
                withContext(Dispatchers.Main) { onDone(true, null) }
                // 登录后静默确认 Drive 是否已授权，已授权则立即备份一次
                runCatching {
                    val token = acquireToken(null)
                    if (token != null) {
                        val list = transactions.transactions.first()
                        val payload = driveRepo.buildBackupPayload(list, state.value.customCurrencies)
                        val at = driveRepo.writeBackup(token, payload)
                        settings.setLastBackupAt(at)
                    }
                }.onFailure {
                    android.util.Log.w("LedgerDrive", "postSignIn backup: " + describeError(it, "登录后备份"))
                }
            }.onFailure { error ->
                withContext(Dispatchers.Main) { onDone(false, googleErrorMessage(error)) }
            }
        }
    }

    fun signOutGoogle(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            driveToken = null
            driveReadyFlow.value = false
            settings.clearGoogleAccount()
            withContext(Dispatchers.Main) { onDone() }
        }
    }

    // ---------- Drive：备份 / Pro 导出上传 ----------

    /** 记录当前 Activity，Drive 授权弹窗需要它 */
    fun attachActivity(activity: Activity) {
        hostActivity = activity
    }

    private val driveErrorFlow = MutableStateFlow<String?>(null)
    /** 备份/上传链路捕获到的异常详情，界面用弹窗展示，避免闪退 */
    val driveError: StateFlow<String?> = driveErrorFlow

    fun clearDriveError() {
        driveErrorFlow.value = null
    }

    /** 把异常整理成「阶段 + 完整类名 + message + 第一行堆栈」，同时带上 cause 链 */
    private fun describeError(t: Throwable, stage: String? = null): String {
        val lines = mutableListOf<String>()
        if (stage != null) lines += "阶段：$stage"
        var current: Throwable? = t
        var depth = 0
        while (current != null && depth < 4) {
            val frame = current.stackTrace.firstOrNull()
                ?.let { "${it.className}.${it.methodName}(${it.fileName}:${it.lineNumber})" }
                ?: "(无堆栈信息)"
            lines += "${current.javaClass.name}: ${current.message ?: "(no message)"}\n  at $frame"
            current = current.cause
            depth++
        }
        return lines.joinToString("\n")
    }

    private fun validToken(): String? =
        driveToken?.takeIf { System.currentTimeMillis() - driveTokenAt < TOKEN_TTL_MS }

    private fun rememberToken(token: String) {
        driveToken = token
        driveTokenAt = System.currentTimeMillis()
        driveReadyFlow.value = true
    }

    /**
     * 拿访问令牌：只使用 AuthorizationClient 返回的 accessToken（没有用旧的
     * GoogleSignIn.getLastSignedInAccount()，避免那里为 null 时 NPE）。
     * 需要用户首次同意时把 PendingIntent 交给界面并返回 null。
     */
    private suspend fun acquireToken(onConsent: ((IntentSender) -> Unit)?): String? {
        validToken()?.let { return it }
        val activity = hostActivity
            ?: throw IllegalStateException("Drive 授权需要 Activity，但当前没有绑定（App 可能刚被系统回收）")
        val result = DriveAuthClient(activity).authorize()
        return when (result) {
            is DriveAuthResult.Success -> {
                if (result.accessToken.isBlank()) {
                    throw IllegalStateException("Google 返回的 accessToken 为空字符串")
                }
                rememberToken(result.accessToken)
                result.accessToken
            }
            is DriveAuthResult.NeedsConsent -> {
                onConsent?.invoke(result.intentSender)
                null
            }
            is DriveAuthResult.Failure -> throw IllegalStateException("Drive 授权失败：${result.message}")
        }
    }

    /** 用户在系统弹窗点「允许」后回传结果 */
    fun onDriveConsentResult(intent: android.content.Intent?, onDone: (Boolean, String?) -> Unit = { _, _ -> }) {
        try {
            val activity = hostActivity ?: throw IllegalStateException("hostActivity 为空")
            if (intent == null) throw IllegalStateException("授权结果 Intent 为空（可能被取消）")
            val result = com.google.android.gms.auth.api.identity.Identity.getAuthorizationClient(activity)
                .getAuthorizationResultFromIntent(intent)
            val token = result.accessToken
            if (token.isNullOrBlank()) throw IllegalStateException("授权结果里没有 accessToken")
            rememberToken(token)
            viewModelScope.launch {
                try {
                    onDone(true, null)
                } finally {
                    val next = pendingAfterConsent
                    pendingAfterConsent = null
                    next?.invoke()
                }
            }
        } catch (t: Throwable) {
            pendingAfterConsent = null
            val detail = describeError(t, "处理授权结果")
            driveErrorFlow.value = detail
            onDone(false, detail)
        }
    }

    private var pendingAfterConsent: (() -> Unit)? = null

    /** 登录后静默尝试一次：已授权过则提前拿到 token，省得导出时再走授权 */
    fun prepareDrive(onConsent: (IntentSender) -> Unit = {}, onDone: (Boolean, String?) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            try {
                val token = acquireToken(onConsent) ?: return@launch onDone(false, null)
                onDone(token.isNotBlank(), null)
            } catch (t: Throwable) {
                // 启动阶段静默处理：未授权/离线是正常情况，不弹窗打扰
                android.util.Log.w("LedgerDrive", "prepareDrive: " + describeError(t, "启动时准备 Drive"))
                onDone(false, null)
            }
        }
    }

    // ---------- 买断权益 / 免费额度（本地测试开关，后续替换成 Google Play 买断） ----------

    /** 自动上传开关：现在免费开放，只保存偏好 */
    fun setAutoUploadExport(value: Boolean) {
        viewModelScope.launch { settings.setAutoUploadExport(value) }
    }

    /**
     * 记录刚导出的文件：拷一份到缓存目录，等自动上传或用户手动点「上传到网盘」。
     * @param label 时间维度描述，如「月度」「年度」「自定义」
     */
    fun rememberExportedFile(uri: Uri, format: Int, label: String = "", onReady: () -> Unit = {}) {
        viewModelScope.launch {
            val ext = when (format) { 1 -> "xlsx"; 2 -> "pdf"; else -> "csv" }
            val name = "账单_${SimpleDateFormat("yyyy-MM-dd_HHmmss", Locale.CHINA).format(Date())}.$ext"
            val cacheDir = getApplication<Application>().cacheDir
            val target = java.io.File(cacheDir, "last_export.$ext")
            try {
                val size = withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                        target.outputStream().use { output -> input.copyTo(output) }
                    }
                    target.length()
                } ?: 0L
                if (size <= 0L) throw IllegalStateException("导出文件为空")
                pendingExportFlow.value = PendingExport(name, size, System.currentTimeMillis(), label, ext)
                withContext(Dispatchers.Main) { onReady() }
            } catch (t: Throwable) {
                // 缓存失败不影响本地导出结果，只是暂时不能上传
                android.util.Log.w("LedgerDrive", "cache export failed: " + describeError(t, "缓存导出文件"))
            }
        }
    }

    /**
     * 把最近一次导出的账单上传到 Drive 可见目录「记账本导出/YYYY年/MM月/账单_维度_日期_时间.ext」。
     * - 自动（导出后）与手动（点按钮）共用同一个 1 次免费额度；
     * - 买断后不限次数；
     * - 成功才计数，取消/失败都不扣次。
     */
    private fun uploadPendingExport(
        auto: Boolean,
        onConsent: (IntentSender) -> Unit = {},
        onNeedPro: () -> Unit = {},
        onDone: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        if (driveSyncingFlow.value) {
            if (!auto) onDone(false, "正在上传，请稍候")
            return
        }
        driveSyncingFlow.value = true
        viewModelScope.launch {
            var stage = "准备上传"
            try {
                // 刚导出的文件是异步缓存到本地的，自动上传时最多等 3 秒
                var pending = pendingExportFlow.value
                var waited = 0
                while (pending == null && auto && waited < 30) {
                    delay(100)
                    waited++
                    pending = pendingExportFlow.value
                }
                if (pending == null) {
                    driveSyncingFlow.value = false
                    if (!auto) onDone(false, "还没有导出过账单，请先导出一次")
                    return@launch
                }


                stage = "获取 Drive 访问令牌"
                var consentRequested = false
                val token = acquireToken {
                    consentRequested = true
                    onConsent(it)
                }
                if (token == null) {
                    driveSyncingFlow.value = false
                    if (consentRequested && !auto) {
                        pendingAfterConsent = { uploadPendingExport(false, onConsent, onNeedPro, onDone) }
                    }
                    return@launch
                }

                stage = "读取缓存的导出文件（${pending.name}）"
                val bytes = withContext(Dispatchers.IO) {
                    val file = java.io.File(getApplication<Application>().cacheDir, "last_export.${pending.ext}")
                    if (file.exists()) file.readBytes() else null
                } ?: throw IllegalStateException("找不到刚导出的文件，请重新导出后再上传")

                val now = Calendar.getInstance()
                val label = pending.label.takeIf { it.isNotBlank() }?.let { "_$it" } ?: ""
                val fileName = "账单$label" +
                    "_${SimpleDateFormat("yyyy-MM-dd_HHmmss", Locale.CHINA).format(Date())}.${pending.ext}"

                stage = "创建 Drive 文件夹（${DriveRepository.ROOT_FOLDER}）"
                val folderId = driveRepo.ensureExportFolder(
                    token,
                    now.get(Calendar.YEAR),
                    now.get(Calendar.MONTH) + 1
                )

                stage = "上传到 Drive（$fileName）"
                driveRepo.uploadExportFile(token, folderId, fileName, bytes)

                driveSyncingFlow.value = false
                onDone(true, fileName)
            } catch (t: Throwable) {
                driveSyncingFlow.value = false
                val detail = describeError(t, stage)
                driveErrorFlow.value = detail
                onDone(false, detail)
            }
        }
    }

    /** 导出成功后自动上传（只有这一条上传通道） */
    fun autoUploadLastExport(
        onConsent: (IntentSender) -> Unit = {},
        onNeedPro: () -> Unit = {},
        onDone: (Boolean, String?) -> Unit = { _, _ -> }
    ) = uploadPendingExport(true, onConsent, onNeedPro, onDone)

    // ---------- 自愿打赏（Google Play 消耗型一次性商品） ----------

    private val tipStateFlow = MutableStateFlow(
        TipUi(
            products = TipProducts.ALL.map { id ->
                TipProduct(
                    id = id,
                    title = TipProducts.title[id].orEmpty(),
                    blurb = TipProducts.blurb[id].orEmpty(),
                    price = TipProducts.fallbackPrice[id].orEmpty(),
                    available = false
                )
            }
        )
    )

    /** 打赏页状态：商品价格、加载中、购买中、错误文案、刚打赏成功的感谢标记 */
    val tipState: StateFlow<TipUi> = tipStateFlow

    private val tipBilling: TipBilling by lazy {
        TipBilling(
            context = getApplication(),
            onProducts = { list ->
                tipStateFlow.update { it.copy(products = list, loading = false) }
            },
            onPurchaseSuccess = { productId ->
                tipStateFlow.update { it.copy(buying = false, error = null, justThanked = true) }
                viewModelScope.launch { settings.setSupporter(true) }
                android.util.Log.i("LedgerTip", "打赏成功并已消耗：$productId")
            },
            onCanceled = {
                tipStateFlow.update { it.copy(buying = false) }
            },
            onError = { message ->
                tipStateFlow.update { it.copy(buying = false, loading = false, error = message) }
            }
        )
    }

    /** 打开打赏页时调用：连接商店并刷新商品价格（已连接则直接复用） */
    fun loadTips() {
        tipStateFlow.update { it.copy(loading = true) }
        tipBilling.connect()
        tipBilling.queryProducts()
    }

    /** iOS/无 GMS 设备或商品未上架时也能预览流程：本地直接点亮支持者徽章 */
    fun simulateTip() {
        viewModelScope.launch {
            settings.setSupporter(true)
            tipStateFlow.update { it.copy(buying = false, error = null, justThanked = true) }
        }
    }

    fun buyTip(productId: String) {
        val activity = hostActivity ?: run {
            tipStateFlow.update { it.copy(error = "页面还没准备好，请稍后再试") }
            return
        }
        tipStateFlow.update { it.copy(buying = true, error = null) }
        tipBilling.purchase(activity, productId)
    }

    fun dismissTipError() {
        tipStateFlow.update { it.copy(error = null) }
    }

    fun dismissTipThanks() {
        tipStateFlow.update { it.copy(justThanked = false) }
    }

    // ---------- Pro：从 Google Drive 恢复 ----------

    /** 下载 appDataFolder 里最新的 ledger_backup.json 并解析成预览；未买断直接弹引导 */
    fun fetchBackupForRestore(
        onConsent: (IntentSender) -> Unit = {},
        onNeedPro: () -> Unit = {},
        onResult: (RestorePreview?, String?) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            var stage = "准备恢复"
            try {
                stage = "获取 Drive 访问令牌"
                var consentRequested = false
                val token = acquireToken {
                    consentRequested = true
                    onConsent(it)
                }
                if (token == null) {
                    if (consentRequested) {
                        pendingAfterConsent = { fetchBackupForRestore(onConsent, onNeedPro, onResult) }
                    }
                    return@launch
                }

                stage = "下载云端备份"
                val found = driveRepo.downloadLatestBackup(token)
                    ?: throw NoSuchElementException("云端还没有备份，请先在有数据的手机上执行一次「账本备份」")
                val payload = found.second
                val json = org.json.JSONObject(payload)
                val count = json.optInt("count", json.optJSONArray("transactions")?.length() ?: 0)
                val currencies = json.optJSONArray("customCurrencies")?.length() ?: 0
                onResult(RestorePreview(found.first, count, currencies, payload), null)
            } catch (t: Throwable) {
                val detail = describeError(t, stage)
                driveErrorFlow.value = detail
                onResult(null, detail)
            }
        }
    }

    /** 用户确认后把备份写入本地：覆盖当前账本并刷新统计、账户与备份状态 */
    fun applyRestore(preview: RestorePreview, onDone: (Boolean, Int, String?) -> Unit = { _, _, _ -> }) {
        viewModelScope.launch {
            var stage = "解析备份"
            try {
                val json = org.json.JSONObject(preview.payload)
                val array = json.optJSONArray("transactions")
                    ?: throw IllegalStateException("备份里没有 transactions 字段")
                val items = ArrayList<TransactionEntity>(array.length())
                for (i in 0 until array.length()) {
                    val item = array.getJSONObject(i)
                    val amountMinor = item.optLong("amountMinor", 0L)
                    var cnyCents = item.optLong("cnyCents", 0L)
                    val cnyPerUnit = item.optDouble("cnyPerUnit", 0.0).let { if (it > 0) it else 1.0 }
                    if (cnyCents <= 0 && amountMinor > 0) {
                        cnyCents = Math.round(amountMinor / 100.0 * cnyPerUnit * 100.0)
                    }
                    items += TransactionEntity(
                        title = item.optString("title"),
                        note = item.optString("note"),
                        amountMinor = amountMinor,
                        currency = item.optString("currency", "CNY"),
                        cnyPerUnit = cnyPerUnit,
                        cnyCents = cnyCents,
                        type = item.optString("type", "EXPENSE"),
                        category = item.optString("category", "其他"),
                        occurredAt = item.optLong("occurredAt", System.currentTimeMillis()),
                        dualCurrency = item.optBoolean("dualCurrency", false),
                        quoteCurrency = item.optString("quoteCurrency"),
                        quoteAmountMinor = item.optLong("quoteAmountMinor", 0L)
                    )
                }

                stage = "写入本地账本"
                withContext(Dispatchers.IO) { transactions.replaceAll(items) }

                stage = "恢复自定义货币"
                val currencies = json.optJSONArray("customCurrencies")
                if (currencies != null) {
                    for (i in 0 until currencies.length()) {
                        val c = currencies.getJSONObject(i)
                        val code = c.optString("code")
                        if (code.isBlank()) continue
                        currencyRepo.addCustom(
                            code = code,
                            symbol = c.optString("symbol"),
                            name = c.optString("name"),
                            cnyPerUnit = c.optDouble("cnyPerUnit", 0.0)
                        )
                    }
                }

                stage = "刷新备份状态"
                settings.setLastBackupAt(preview.backupAt)
                withContext(Dispatchers.Main) { onDone(true, items.size, null) }
            } catch (t: Throwable) {
                val detail = describeError(t, stage)
                driveErrorFlow.value = detail
                onDone(false, 0, detail)
            }
        }
    }

    // ---------- 账本备份（appDataFolder，旧文件沿用） ----------

    /** 手动立即备份（需要授权时由界面弹出）；任何异常都会被捕获并弹窗展示 */
    fun backupNow(
        onConsent: (IntentSender) -> Unit = {},
        onDone: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        if (driveSyncingFlow.value) {
            onDone(false, "正在备份，请稍候")
            return
        }
        driveSyncingFlow.value = true
        viewModelScope.launch {
            var stage = "准备开始"
            try {
                stage = "获取 Drive 访问令牌"
                var consentRequested = false
                val token = acquireToken {
                    consentRequested = true
                    onConsent(it)
                }
                if (token == null) {
                    driveSyncingFlow.value = false
                    if (consentRequested) {
                        pendingAfterConsent = { backupNow(onConsent, onDone) }
                    } else {
                        driveErrorFlow.value = "需要先登录 Google 账号并授权 Drive"
                        onDone(false, "需要先登录 Google 账号并授权 Drive")
                    }
                    return@launch
                }

                stage = "校验 accessToken"
                if (token.isBlank()) throw IllegalStateException("accessToken 为空")

                stage = "读取本地账本"
                val list = transactions.transactions.first()

                stage = "生成备份 JSON（${list.size} 条账目）"
                val payload = driveRepo.buildBackupPayload(list, state.value.customCurrencies)

                stage = "上传到 Drive appDataFolder"
                val at = driveRepo.writeBackup(token, payload)
                    ?: throw IllegalStateException("上传成功但没有返回文件信息")

                stage = "保存最近备份时间"
                settings.setLastBackupAt(at)

                driveSyncingFlow.value = false
                onDone(true, null)
            } catch (t: Throwable) {
                driveSyncingFlow.value = false
                val detail = describeError(t, stage)
                driveErrorFlow.value = detail
                onDone(false, detail)
            }
        }
    }

    /** 账本变动后自动备份：登录且已授权时生效，6 秒内的连续改动合并为一次 */
    private fun observeAutoBackup() {
        viewModelScope.launch {
            transactions.transactions
                .drop(1)
                .debounce(6_000)
                .collect {
                    try {
                        if (driveSyncingFlow.value) return@collect
                        if (settings.googleEmail.first().isBlank()) return@collect
                        val token = validToken() ?: return@collect
                        driveSyncingFlow.value = true
                        val list = transactions.transactions.first()
                        val payload = driveRepo.buildBackupPayload(list, state.value.customCurrencies)
                        val at = driveRepo.writeBackup(token, payload)
                        settings.setLastBackupAt(at)
                    } catch (t: Throwable) {
                        // 自动备份失败只记录日志，不弹窗打断记账
                        android.util.Log.w("LedgerDrive", "autoBackup: " + describeError(t, "自动备份"))
                    } finally {
                        driveSyncingFlow.value = false
                    }
                }
        }
    }

    private fun googleErrorMessage(error: Throwable): String = when (error) {
        is androidx.credentials.exceptions.GetCredentialCancellationException -> "已取消登录"
        is androidx.credentials.exceptions.NoCredentialException -> "设备上没有可用的 Google 账号，请先在系统设置里添加"
        is androidx.credentials.exceptions.GetCredentialProviderConfigurationException -> "设备缺少 Google Play 服务，无法使用 Google 登录"
        else -> "登录失败：${error.message ?: error::class.java.simpleName}"
    }

    fun convert(amountCny: Double, code: String, custom: List<CurrencyInfo>): Double {
        val perCny = if (code == "CNY") 1.0 else {
            val cnyPerUnit = currencyRepo.cnyPerUnit(code, custom)
            if (cnyPerUnit == 0.0) 0.0 else 1.0 / cnyPerUnit
        }
        return amountCny * perCny
    }

    fun cnyPerUnit(code: String, custom: List<CurrencyInfo>): Double =
        currencyRepo.cnyPerUnit(code, custom)

    fun symbolFor(code: String, custom: List<CurrencyInfo>): String =
        currencyRepo.symbolFor(code, custom)

    /**
     * 把某个时间范围的账单渲染成文件字节。
     * 本地导出与「导出到 Google 云盘」共用同一份内容，避免两条路径格式不一致。
     */
    private suspend fun buildExportBytes(format: Int, startMillis: Long, endMillis: Long): ByteArray =
        withContext(Dispatchers.IO) {
            val data = buildExportRowsSuspend(format, startMillis, endMillis)
            java.io.ByteArrayOutputStream().use { stream ->
                when (format) {
                    1 -> BillFileIO.writeXlsx(data, stream)
                    2 -> BillFileIO.writePdf(data, stream)
                    else -> BillFileIO.writeCsv(data, stream)
                }
                stream.toByteArray()
            }
        }

    private suspend fun buildExportRowsSuspend(format: Int, startMillis: Long, endMillis: Long): List<List<String>> {
        var rows = transactions.getInRange(startMillis, endMillis)
        // PDF 会把所有页面都留在内存里，行数过多会直接 OOM：超过 5000 行按时间截断并注明。
        var truncatedForPdf = false
        if (format == 2 && rows.size > 5000) {
            rows = rows.take(5000)
            truncatedForPdf = true
        }
        val data = mutableListOf<List<String>>()
        data.add(BillFileIO.HEADER)
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA)
        val amountFmt = java.text.DecimalFormat("0.00")
        rows.forEach { item ->
            data.add(
                listOf(
                    sdf.format(Date(item.occurredAt)),
                    if (item.type == TransactionType.INCOME.name) "收入" else "支出",
                    item.category,
                    item.title,
                    amountFmt.format(item.amountMinor / 100.0),
                    item.currency,
                    item.quoteCurrency,
                    if (item.quoteAmountMinor > 0) amountFmt.format(item.quoteAmountMinor / 100.0) else "",
                    amountFmt.format(item.cnyCents / 100.0),
                    item.note
                )
            )
        }
        if (truncatedForPdf) {
            data.add(listOf("提示", "", "", "数据超过 5000 行，PDF 已截断", "", "", "", "", "", "请缩短导出时间范围后重试"))
        }
        return data
    }

    fun exportBills(uri: Uri, format: Int, startMillis: Long, endMillis: Long, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = runCatching {
                val bytes = buildExportBytes(format, startMillis, endMillis)
                withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(bytes)
                        stream.flush()
                    } ?: throw IllegalStateException("无法写入所选文件")
                }
                true
            }.getOrElse { false }
            withContext(Dispatchers.Main) { onDone(ok) }
        }
    }

    /**
     * 直接导出到 Google 云盘：「记账本导出/YYYY年/MM月/账单_维度_yyyy-MM-dd_HHmmss.ext」。
     * 归档文件统一为可再次导入的格式（CSV / Excel），PDF 只允许保存在本地。
     */
    fun exportBillsToDrive(
        format: Int,
        startMillis: Long,
        endMillis: Long,
        label: String = "",
        onConsent: (IntentSender) -> Unit = {},
        onDone: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        if (format == 2) {
            onDone(false, "PDF 只能保存到本地，网盘归档请选 Excel 或 CSV")
            return
        }
        if (driveSyncingFlow.value) {
            onDone(false, "正在上传，请稍候")
            return
        }
        driveSyncingFlow.value = true
        viewModelScope.launch {
            var stage = "准备导出到云盘"
            try {
                stage = "获取 Drive 访问令牌"
                var consentRequested = false
                val token = acquireToken {
                    consentRequested = true
                    onConsent(it)
                }
                if (token == null) {
                    driveSyncingFlow.value = false
                    if (consentRequested) {
                        pendingAfterConsent = {
                            exportBillsToDrive(format, startMillis, endMillis, label, onConsent, onDone)
                        }
                    }
                    return@launch
                }

                stage = "生成账单文件"
                val bytes = buildExportBytes(format, startMillis, endMillis)
                if (bytes.isEmpty()) throw IllegalStateException("导出的文件是空的")

                val ext = if (format == 1) "xlsx" else "csv"
                val now = Calendar.getInstance()
                val dimension = label.takeIf { it.isNotBlank() }?.let { "_$it" } ?: ""
                // 文件名带维度与日期：账单_月度_2026-12-09_230700.xlsx
                val fileName = "账单$dimension" +
                    "_${SimpleDateFormat("yyyy-MM-dd_HHmmss", Locale.CHINA).format(Date())}.$ext"

                stage = "创建 Drive 文件夹（${DriveRepository.ROOT_FOLDER}）"
                val folderId = driveRepo.ensureExportFolder(
                    token,
                    now.get(Calendar.YEAR),
                    now.get(Calendar.MONTH) + 1
                )

                stage = "上传到 Drive（$fileName）"
                driveRepo.uploadExportFile(token, folderId, fileName, bytes)

                driveSyncingFlow.value = false
                onDone(true, fileName)
            } catch (t: Throwable) {
                driveSyncingFlow.value = false
                val detail = describeError(t, stage)
                driveErrorFlow.value = detail
                onDone(false, detail)
            }
        }
    }

    fun importBills(uri: Uri, onDone: (Int, String?) -> Unit) {
        viewModelScope.launch {
            val result = runCatching {
                val bytes = withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openInputStream(uri)
                        ?.use { it.readBytes() } ?: ByteArray(0)
                }
                importFromBytes(bytes)
            }.getOrElse { 0 to "读取失败：${it.message ?: "未知错误"}" }
            withContext(Dispatchers.Main) { onDone(result.first, result.second) }
        }
    }

    /** 从 Google 云盘「记账本导出/YYYY年/MM月」下载账单并导入 */
    fun importBillsFromDrive(
        file: DriveRepository.DriveExportFile,
        onConsent: (IntentSender) -> Unit = {},
        onDone: (Int, String?) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            var stage = "准备从云盘导入"
            try {
                if (!file.importable) throw IllegalStateException("这个文件不是可导入的账单格式（只支持 .xlsx / .csv）")
                stage = "获取 Drive 访问令牌"
                var consentRequested = false
                val token = acquireToken {
                    consentRequested = true
                    onConsent(it)
                }
                if (token == null) {
                    if (consentRequested) {
                        pendingAfterConsent = { importBillsFromDrive(file, onConsent, onDone) }
                    }
                    return@launch
                }
                stage = "下载云盘文件（${file.name}）"
                val bytes = driveRepo.downloadBytes(token, file.id)
                if (bytes.isEmpty()) throw IllegalStateException("下载到的文件是空的")
                stage = "解析并写入账单"
                val result = importFromBytes(bytes)
                withContext(Dispatchers.Main) { onDone(result.first, result.second) }
            } catch (t: Throwable) {
                val detail = describeError(t, stage)
                driveErrorFlow.value = detail
                withContext(Dispatchers.Main) { onDone(0, detail) }
            }
        }
    }

    /** 列出云盘里可导入的账单文件（.xlsx / .csv），按时间倒序 */
    fun listDriveExports(
        onConsent: (IntentSender) -> Unit = {},
        onResult: (List<DriveRepository.DriveExportFile>?, String?) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            var stage = "读取云盘目录"
            try {
                stage = "获取 Drive 访问令牌"
                var consentRequested = false
                val token = acquireToken {
                    consentRequested = true
                    onConsent(it)
                }
                if (token == null) {
                    if (consentRequested) {
                        pendingAfterConsent = { listDriveExports(onConsent, onResult) }
                    }
                    return@launch
                }
                stage = "列出 ${DriveRepository.ROOT_FOLDER} 目录"
                // 只列出可再次导入的账单（.xlsx / .csv），PDF 的归档文件不展示
                val files = driveRepo.listExportFiles(token).filter { it.importable }
                withContext(Dispatchers.Main) { onResult(files, null) }
            } catch (t: Throwable) {
                val detail = describeError(t, stage)
                driveErrorFlow.value = detail
                withContext(Dispatchers.Main) { onResult(null, detail) }
            }
        }
    }

    /** 解析并写入账单字节（本地文件与云盘文件共用同一条解析链路） */
    private suspend fun importFromBytes(bytes: ByteArray): Pair<Int, String?> =
        withContext(Dispatchers.Default) {
                    val rows = withContext(Dispatchers.IO) { BillFileIO.readRows(bytes) }
                    if (rows.isEmpty()) return@withContext 0 to "文件是空的，或者没有读取权限"
                    // 兼容微信 / 支付宝 / 本应用三种导出：表头不一定在第一行
                    val headerIndex = rows.indexOfFirst { row ->
                        val joined = row.joinToString("|") { it.trim() }
                        joined.contains("金额") &&
                            (joined.contains("交易时间") || joined.contains("日期")) &&
                            (joined.contains("收/支") || joined.contains("类型"))
                    }
                    if (headerIndex < 0) {
                        return@withContext 0 to "文件格式不对：没找到表头（需要包含交易时间/日期、收/支/类型、金额）"
                    }
                    val header = rows[headerIndex].map { it.trim().replace(" ", "") }
                    fun col(vararg names: String): Int = header.indexOfFirst { h ->
                        names.any { name -> h == name || h.startsWith(name) }
                    }
                    fun value(row: List<String>, index: Int): String =
                        if (index in row.indices) row[index].trim() else ""

                    val dateCol = col("交易时间", "日期", "时间")
                    val typeCol = col("收/支", "类型", "收支")
                    val amountCol = col("金额")
                    val titleCol = col("标题", "交易对方", "对方")
                    val categoryCol = col("分类", "交易分类")
                    val noteCol = col("备注")
                    val goodsCol = col("商品说明", "商品")
                    val currencyCol = col("币种")
                    val cnyCol = col("折合人民币")
                    val quoteCurrencyCol = col("第二币种")
                    val quoteAmountCol = col("第二金额")

                    val custom = state.value.customCurrencies
                    val sdfPatterns = listOf(
                        "yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd HH:mm", "yyyy/MM/dd HH:mm",
                        "yyyy-MM-dd", "yyyy/MM/dd"
                    )
                    val dateFormats = sdfPatterns.map { pattern ->
                        SimpleDateFormat(pattern, Locale.CHINA).apply { isLenient = false }
                    }
                    fun parseImportDate(text: String): Long? {
                        if (text.isBlank()) return null
                        text.replace(",", "").toDoubleOrNull()?.let { serial ->
                            if (serial in 20000.0..80000.0) return excelSerialToMillis(serial)
                        }
                        for (fmt in dateFormats) {
                            runCatching { return fmt.parse(text)?.time }
                        }
                        return null
                    }

                    val dataRows = rows.subList(headerIndex + 1, rows.size)
                    val entities = ArrayList<TransactionEntity>(dataRows.size)
                    for (row in dataRows) {
                        if (row.all { it.isBlank() }) continue
                        val typeText = value(row, typeCol)
                        if (typeText.contains("不计") || typeText.contains("中性")) continue
                        val rawAmount = value(row, amountCol)
                            .replace(",", "").replace("¥", "").replace("元", "").replace(" ", "")
                        val amount = rawAmount.toDoubleOrNull() ?: continue
                        if (amount <= 0) continue
                        val isIncome = typeText.contains("收入")
                        val currency = value(row, currencyCol).ifBlank { "CNY" }.uppercase()
                        val cny = value(row, cnyCol).replace(",", "").toDoubleOrNull()
                            ?: if (currency == "CNY") amount else amount * currencyRepo.cnyPerUnit(currency, custom)
                        // 无法解析日期或没有可用汇率时不再静默写成今天/0 元，直接跳过该行
                        if (!cny.isFinite() || cny <= 0.0) continue
                        // 日期必须真实存在：解析失败或落在 1970 这类无效时间上时直接跳过，不写入 0 日期
                        val occurredAt = parseImportDate(value(row, dateCol))
                            ?.takeIf { it in 946684800000L..(System.currentTimeMillis() + 400L * 24 * 3600 * 1000) }
                            ?: continue
                        val category = value(row, categoryCol).let { mapCategory(it) }
                            .ifBlank { inferCategory(value(row, titleCol) + value(row, goodsCol), isIncome) }
                        val title = value(row, titleCol).ifBlank {
                            value(row, goodsCol).take(20).ifBlank { category }
                        }
                        val noteParts = listOf(value(row, noteCol), value(row, goodsCol))
                            .map { it.trim() }
                            .filter { it.isNotBlank() && it != title && it != "/" }
                            .distinct()
                        val perUnit = cny / amount
                        if (perUnit <= 0.0) continue
                        val amountMinor = Math.round(amount * 100)
                        val typeName = if (isIncome) TransactionType.INCOME.name else TransactionType.EXPENSE.name
                        val noteText = noteParts.joinToString(" · ")
                        val quoteCurrency = value(row, quoteCurrencyCol).uppercase()
                        val quoteAmount = value(row, quoteAmountCol).replace(",", "").toDoubleOrNull()
                        entities.add(
                            TransactionEntity(
                                title = title,
                                note = noteText,
                                amountMinor = amountMinor,
                                currency = currency,
                                cnyPerUnit = perUnit,
                                cnyCents = Math.round(cny * 100),
                                type = typeName,
                                category = category,
                                occurredAt = occurredAt,
                                quoteCurrency = quoteCurrency,
                                quoteAmountMinor = if (quoteCurrency.isNotBlank() && quoteAmount != null) Math.round(quoteAmount * 100) else 0,
                                dualCurrency = quoteCurrency.isNotBlank()
                            )
                        )
                    }
                    // 去重只比对导入时间范围内的已有账目，不再把整个账本拷进内存；
                    // 键里带上折算金额和第二币种，避免同金额同标题的不同账单被误判为重复。
                    val inserted = if (entities.isEmpty()) 0 else {
                        val minAt = entities.minOf { it.occurredAt }
                        val maxAt = entities.maxOf { it.occurredAt }
                        val existingKeys = transactions.getInRange(minAt, maxAt).mapTo(mutableSetOf()) { it.dedupeKey() }
                        val fresh = entities.filter { existingKeys.add(it.dedupeKey()) }
                        if (fresh.isNotEmpty()) transactions.insertAll(fresh)
                        fresh.size
                    }
                    inserted to null
        }

    private fun TransactionEntity.dedupeKey(): String =
        "$occurredAt|$amountMinor|$cnyCents|$type|$title|$currency|$quoteCurrency|$quoteAmountMinor|$note"

    private fun parseDate(text: String, patterns: List<String>): Long? {
        if (text.isBlank()) return null
        text.replace(",", "").toDoubleOrNull()?.let { serial ->
            if (serial in 20000.0..80000.0) return excelSerialToMillis(serial)
        }
        patterns.forEach { pattern ->
            runCatching {
                val fmt = SimpleDateFormat(pattern, Locale.CHINA).apply { isLenient = false }
                return fmt.parse(text)?.time
            }
        }
        return null
    }

    /** Excel 日期序列号（微信账单的交易时间是这种格式）转本地时间戳 */
    private fun excelSerialToMillis(serial: Double): Long {
        val days = Math.floor(serial).toInt()
        val seconds = Math.round((serial - days) * 86400.0)
        val cal = java.util.GregorianCalendar(1899, 11, 30).apply {
            add(java.util.Calendar.DAY_OF_MONTH, days)
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis + seconds * 1000L
    }

    private fun mapCategory(raw: String): String {
        val text = raw.trim()
        val direct = allCategories.firstOrNull { c ->
            c.label == text || c.subcategories.any { it == text }
        }
        if (direct != null) {
            return if (direct.label == text) direct.key else "${direct.key} · $text"
        }
        return when {
            text.contains("餐") || text.contains("美食") || text.contains("饮") -> "餐饮"
            text.contains("交通") || text.contains("出行") -> "交通"
            text.contains("居家") || text.contains("住房") || text.contains("房") -> "居住"
            text.contains("休闲") || text.contains("娱乐") || text.contains("文化") -> "娱乐"
            text.contains("购物") || text.contains("日用") || text.contains("服饰") || text.contains("百货") -> "购物"
            text.contains("医疗") || text.contains("药") -> "医疗健康"
            text.contains("教育") || text.contains("学费") || text.contains("课程") -> "教育学习"
            text.contains("话费") || text.contains("流量") || text.contains("快递") -> "通讯"
            text.contains("保险") || text.contains("手续费") -> "金融保险"
            text.contains("收入") || text.contains("转账") || text.contains("红包") -> "其他收入"
            else -> ""
        }
    }

    private fun inferCategory(text: String, isIncome: Boolean): String {
        if (isIncome) return "其他收入"
        val mapped = mapCategory(text)
        if (mapped.isNotBlank()) return mapped
        val keywords = listOf(
            "餐" to "餐饮", "饭" to "餐饮", "茶" to "餐饮", "咖啡" to "餐饮", "外卖" to "餐饮",
            "美团" to "餐饮", "汉堡" to "餐饮", "披萨" to "餐饮", "小吃" to "餐饮",
            "地铁" to "交通", "公交" to "交通", "出行" to "交通", "打车" to "交通", "滴滴" to "交通",
            "高铁" to "交通", "火车" to "交通", "机票" to "交通", "加油" to "交通",
            "房租" to "居住", "物业" to "居住", "水费" to "居住", "电费" to "居住",
            "电影" to "娱乐", "游戏" to "娱乐", "视频" to "娱乐", "音乐" to "娱乐",
            "淘宝" to "购物", "拼多多" to "购物", "1688" to "购物", "超市" to "购物",
            "商城" to "购物", "购物" to "购物", "便利店" to "购物"
        )
        keywords.forEach { (keyword, category) -> if (text.contains(keyword, true)) return category }
        return "购物"
    }

    val categories: List<Category> = allCategories
}
