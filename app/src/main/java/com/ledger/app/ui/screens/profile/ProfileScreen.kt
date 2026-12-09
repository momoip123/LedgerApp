package com.ledger.app.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.SwitchDefaults
import com.ledger.app.ui.i18n.Text
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ledger.app.ui.LedgerState
import com.ledger.app.ui.DRIVE_UPLOAD_LIMIT
import com.ledger.app.ui.LOCAL_EXPORT_LIMIT
import com.ledger.app.data.local.TransactionEntity
import com.ledger.app.ui.components.LedgerCard
import com.ledger.app.ui.components.LedgerDatePickerDialog
import com.ledger.app.ui.components.LedgerMonthPickerDialog
import com.ledger.app.ui.components.LedgerWeekPickerDialog
import com.ledger.app.ui.components.LedgerYearPickerDialog
import com.ledger.app.ui.components.weekEndSunday
import com.ledger.app.ui.components.weekStartMonday
import com.ledger.app.ui.glass.GlassCard
import com.ledger.app.ui.glass.GlassPillButton
import com.ledger.app.ui.components.TopContentInset
import com.ledger.app.ui.components.LanguageDialog
import com.ledger.app.ui.components.DialogSinglePill
import com.ledger.app.ui.components.DialogActionPills
import com.ledger.app.data.model.RateApiEndpoint
import com.ledger.app.ui.i18n.I18n
import com.ledger.app.ui.theme.LedgerGlass
import com.ledger.app.ui.theme.AppBg
import com.ledger.app.ui.theme.Blue
import com.ledger.app.ui.theme.LineGray
import com.ledger.app.ui.theme.Mint
import com.ledger.app.ui.theme.Navy
import com.ledger.app.ui.theme.Purple
import com.ledger.app.ui.theme.Slate
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import com.ledger.app.ui.theme.SurfaceWhite
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import com.ledger.app.ui.glass.hazeTopBar
import com.ledger.app.ui.glass.hazeBottomBar
import com.ledger.app.ui.glass.GlassPerformance

@Composable
fun ProfileScreen(
    state: LedgerState,
    onOpenCurrency: () -> Unit,
    onExport: (Int, Long, Long, String) -> Unit,
    onImport: () -> Unit,
    onGoogleSignIn: () -> Unit = {},
    onGoogleSignOut: () -> Unit = {},
    onBackupNow: () -> Unit = {},
    onSetProUnlocked: (Boolean) -> Unit = {},
    onSetAutoUpload: (Boolean) -> Unit = {},
    onUploadLastExport: () -> Unit = {},
    onRestoreFromDrive: () -> Unit = {},
    onShowProUpsell: () -> Unit = {},
    onClearAll: () -> Unit = {},
    onSaveRateApis: (List<RateApiEndpoint>) -> Unit = {},
    onTestRateApi: (RateApiEndpoint, (Long?, String?) -> Unit) -> Unit = { _, _ -> },
    onScrolledChange: (Boolean) -> Unit = {}
) {
    var exportDialog by remember { mutableStateOf(false) }
    var importDialog by remember { mutableStateOf(false) }
    var languageDialog by remember { mutableStateOf(false) }
    var rateApiDialog by remember { mutableStateOf(false) }
    var clearDialog by remember { mutableStateOf(false) }
    var signOutDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val screenHaze = remember { HazeState() }
    val scrollState = rememberScrollState()
    val thresholdPx = with(LocalDensity.current) { 24.dp.roundToPx() }
    val scrolled by remember(thresholdPx) { derivedStateOf { scrollState.value > thresholdPx } }
    LaunchedEffect(scrolled) { onScrolledChange(scrolled) }

    Box(modifier = Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .hazeSource(screenHaze)
            .testTag("profile-scroll")
            .verticalScroll(scrollState)
            .padding(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 156.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Spacer(Modifier.height(88.dp))

        GoogleAccountCard(
            email = state.googleEmail,
            name = state.googleName,
            avatarUrl = state.googleAvatar,
            onSignIn = onGoogleSignIn,
            onSignOut = { signOutDialog = true }
        )

        ProCloudCard(
            proUnlocked = state.proUnlocked,
            localExportUsed = state.localExportUsed,
            driveUploadUsed = state.driveUploadUsed,
            autoUpload = state.autoUploadExport,
            signedIn = state.googleEmail.isNotBlank(),
            exportName = state.lastExportName,
            exportSize = state.lastExportSize,
            exportAt = state.lastExportAt,
            exportLabel = state.lastExportLabel,
            uploading = state.driveSyncing,
            onUploadLastExport = onUploadLastExport,
            onSetAutoUpload = onSetAutoUpload,
            onSetProUnlocked = onSetProUnlocked,
            onShowProUpsell = onShowProUpsell,
            onRestoreFromDrive = onRestoreFromDrive
        )

        Column(modifier = Modifier.fillMaxWidth()) {
            SettingRow(
                icon = Icons.Filled.Cloud,
                tint = Blue,
                title = "汇率 API",
                trailing = if (state.rateApis.isEmpty()) "未配置" else "${state.rateApis.size} 个接口",
                onClick = { rateApiDialog = true }
            )
            Spacer(Modifier.height(8.dp))
            SettingRow(icon = Icons.Filled.Download, tint = Blue, title = "导出账单", trailing = "CSV / Excel / PDF", onClick = { exportDialog = true })
            Spacer(Modifier.height(8.dp))
            SettingRow(icon = Icons.Filled.UploadFile, tint = Mint, title = "导入账单", trailing = "CSV / Excel", onClick = { importDialog = true })
            Spacer(Modifier.height(8.dp))
            SettingRow(icon = Icons.Filled.Language, tint = Purple, title = "界面语言", trailing = I18n.language.native, onClick = { languageDialog = true })
            Spacer(Modifier.height(8.dp))
            SettingRow(
                icon = Icons.Filled.Cloud,
                tint = Blue,
                title = "账本备份",
                trailing = if (state.driveSyncing) "备份中…"
                else if (state.lastBackupAt <= 0L) "未备份"
                else formatBackupTime(state.lastBackupAt),
                onClick = onBackupNow
            )
        }

        SettingRow(
            icon = Icons.Filled.Delete,
            tint = Color(0xFFE86A6A),
            title = I18n.tr("清空全部数据"),
            trailing = I18n.tr("全部数据"),
            onClick = { clearDialog = true }
        )

        if (exportDialog) {
            ExportBillDialog(
                transactions = state.transactions,
                quotaNote = when {
                    state.proUnlocked -> "已买断 · 本地导出不限次数"
                    else -> "本地导出免费剩余 ${(LOCAL_EXPORT_LIMIT - state.localExportUsed).coerceAtLeast(0)} / $LOCAL_EXPORT_LIMIT 次"
                },
                onPick = { format, startMillis, endMillis, label ->
                    exportDialog = false
                    onExport(format, startMillis, endMillis, label)
                },
                onDismiss = { exportDialog = false }
            )
        }

        if (clearDialog) {
            AlertDialog(
                onDismissRequest = { clearDialog = false },
                containerColor = LedgerGlass.dialogSurface,
                shape = RoundedCornerShape(24.dp),
                title = { Text(I18n.tr("清空全部数据"), color = Navy, fontWeight = FontWeight.Bold) },
                text = { Text(I18n.tr("将删除全部账单、自定义货币、汇率接口、本地设置和语言偏好，删除后无法恢复。确定要清空吗？"), fontSize = 13.sp, color = Slate, lineHeight = 20.sp) },
                confirmButton = {
                    DialogActionPills(
                        cancelText = I18n.tr("取消"),
                        confirmText = I18n.tr("清空"),
                        onCancel = { clearDialog = false },
                        onConfirm = {
                            clearDialog = false
                            onClearAll()
                        },
                        confirmColor = Color(0xFFE86A6A)
                    )
                },
                dismissButton = {}
            )
        }

        if (signOutDialog) {
            AlertDialog(
                onDismissRequest = { signOutDialog = false },
                containerColor = LedgerGlass.dialogSurface,
                shape = RoundedCornerShape(24.dp),
                title = { Text("退出 Google 账号", color = Navy, fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        "退出后将无法使用账单上传网盘与云端备份，已上传的文件仍保留在 Google Drive 里。确定退出登录吗？",
                        fontSize = 13.sp, color = Slate, lineHeight = 20.sp
                    )
                },
                confirmButton = {
                    DialogActionPills(
                        cancelText = "取消",
                        confirmText = "确认退出",
                        onCancel = { signOutDialog = false },
                        onConfirm = {
                            signOutDialog = false
                            onGoogleSignOut()
                        },
                        confirmColor = Color(0xFFE86A6A)
                    )
                },
                dismissButton = {}
            )
        }

        if (rateApiDialog) {
            RateApiDialog(
                initialApis = state.rateApis,
                onSave = { apis ->
                    rateApiDialog = false
                    onSaveRateApis(apis)
                },
                onTest = onTestRateApi,
                onDismiss = { rateApiDialog = false }
            )
        }

        if (languageDialog) {
            LanguageDialog(context = context, onDismiss = { languageDialog = false })
        }

        if (importDialog) {
            BillFormatDialog(
                title = "导入账单",
                hint = "支持 CSV / Excel，微信、支付宝与本应用导出的账单均可直接导入",
                onPick = {
                    importDialog = false
                    onImport()
                },
                onDismiss = { importDialog = false }
            )
        }
    }
        if (GlassPerformance.blurEnabled) {
            Box(
                Modifier.align(Alignment.TopCenter).fillMaxWidth().height(32.dp).hazeTopBar(screenHaze)
            )
            Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(120.dp).hazeBottomBar(screenHaze)
            )
        }
    }
}

@Composable
internal fun RateApiDialog(
    initialApis: List<RateApiEndpoint>,
    onSave: (List<RateApiEndpoint>) -> Unit,
    onTest: (RateApiEndpoint, (Long?, String?) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    var apis by remember { mutableStateOf(normalizeActive(initialApis)) }
    var editing by remember { mutableStateOf<RateApiEndpoint?>(null) }
    var adding by remember { mutableStateOf(false) }
    var speedResults by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var pendingDelete by remember { mutableStateOf<RateApiEndpoint?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LedgerGlass.dialogSurface,
        shape = RoundedCornerShape(28.dp),
        title = {
            Column {
                Text("汇率 API 设置", color = Navy, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                Spacer(Modifier.height(3.dp))
                Text("可配置多个接口，点击勾选启用其中一个", fontSize = 11.sp, color = Slate)
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                if (apis.isEmpty()) {
                    Text("还没有接口，点击下方按钮添加。", fontSize = 12.sp, color = Slate, modifier = Modifier.padding(vertical = 10.dp))
                }
                apis.forEach { api ->
                    ApiEndpointCard(
                        api = api,
                        enabled = api.enabled,
                        speed = speedResults[api.id],
                        onActivate = {
                            apis = apis.map { it.copy(enabled = it.id == api.id) }
                        },
                        onTest = {
                            speedResults = speedResults + (api.id to "测速中…")
                            onTest(api) { ms, error ->
                                speedResults = speedResults + (api.id to (if (ms != null) "${ms} ms" else "失败"))
                            }
                        },
                        onEdit = { editing = api },
                        onDelete = { pendingDelete = api }
                    )
                    Spacer(Modifier.height(8.dp))
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(AppBg)
                        .clickable { adding = true }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("＋ 添加接口", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Navy)
                }
            }
        },
        confirmButton = {
            DialogActionPills(
                cancelText = "取消",
                confirmText = "保存并刷新",
                onCancel = onDismiss,
                onConfirm = { onSave(normalizeActive(apis)) },
                enabled = apis.isEmpty() || apis.any { it.enabled }
            )
        },
        dismissButton = {}
    )

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = LedgerGlass.dialogSurface,
            shape = RoundedCornerShape(26.dp),
            title = { Text("删除接口？", color = Navy, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp) },
            text = {
                Column {
                    Text(target.displayName, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Navy)
                    Spacer(Modifier.height(5.dp))
                    Text("删除后，汇率刷新将不再使用这个接口。", fontSize = 12.sp, color = Slate, lineHeight = 19.sp)
                }
            },
            confirmButton = {
                DialogActionPills(
                    cancelText = "取消",
                    confirmText = "删除",
                    onCancel = { pendingDelete = null },
                    onConfirm = {
                        apis = normalizeActive(apis.filterNot { it.id == target.id })
                        pendingDelete = null
                    },
                    confirmColor = androidx.compose.ui.graphics.Color(0xFFF2543D)
                )
            },
            dismissButton = {}
        )
    }

    if (adding) {
        RateApiEditorDialog(
            initial = null,
            onDismiss = { adding = false },
            onSave = { api ->
                apis = normalizeActive(apis + api.copy(enabled = apis.isEmpty()))
                adding = false
            }
        )
    }
    editing?.let { current ->
        RateApiEditorDialog(
            initial = current,
            onDismiss = { editing = null },
            onSave = { updated ->
                apis = apis.map { if (it.id == updated.id) updated else it }
                editing = null
            }
        )
    }
}

@Composable
private fun ApiEndpointCard(
    api: RateApiEndpoint,
    enabled: Boolean,
    speed: String?,
    onActivate: () -> Unit,
    onTest: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (enabled) Blue.copy(alpha = 0.07f) else AppBg)
            .then(
                if (enabled) Modifier.border(1.dp, Blue.copy(alpha = 0.32f), RoundedCornerShape(16.dp)) else Modifier
            )
            .clickable(onClick = onActivate)
            .padding(horizontal = 12.dp, vertical = 11.dp)
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(20.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (enabled) Blue else Color.Transparent)
                    .then(
                        if (enabled) Modifier
                        else Modifier.border(1.5.dp, Color(0xFFCBD2DA), RoundedCornerShape(50))
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (enabled) Text("✓", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
            }
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(api.displayName, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Navy, modifier = Modifier.weight(1f), maxLines = 1)
                    if (enabled) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Blue.copy(alpha = 0.13f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("已启用", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Blue)
                        }
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(api.url, fontSize = 10.sp, color = Slate, maxLines = 2, lineHeight = 14.sp, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    listOf("测速" to onTest, "编辑" to onEdit, "删除" to onDelete).forEachIndexed { index, (label, action) ->
                        Text(
                            label,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (label == "删除") androidx.compose.ui.graphics.Color(0xFFF2543D) else Blue,
                            modifier = Modifier.clickable(onClick = action).padding(vertical = 2.dp)
                        )
                        if (index < 2) Spacer(Modifier.width(14.dp))
                    }
                    Spacer(Modifier.weight(1f))
                    if (speed != null) {
                        Text(speed, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = if (speed == "失败") com.ledger.app.ui.theme.Coral else Mint)
                    }
                }
            }
        }
    }
}

private fun normalizeActive(list: List<RateApiEndpoint>): List<RateApiEndpoint> {
    if (list.isEmpty()) return list
    val active = list.indexOfFirst { it.enabled }.let { if (it >= 0) it else 0 }
    return list.mapIndexed { index, api -> api.copy(enabled = index == active) }
}

@Composable
private fun RateApiEditorDialog(
    initial: RateApiEndpoint?,
    onDismiss: () -> Unit,
    onSave: (RateApiEndpoint) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var url by remember { mutableStateOf(initial?.url.orEmpty()) }
    var key by remember { mutableStateOf(initial?.key.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LedgerGlass.dialogSurface,
        shape = RoundedCornerShape(26.dp),
        title = { Text(if (initial == null) "添加接口" else "编辑接口", color = Navy, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                ApiFieldLabel("名称（可选）")
                ApiInputField(name, "例如 主接口 / 备用接口") { name = it.take(20) }
                Spacer(Modifier.height(10.dp))
                ApiFieldLabel("接口地址")
                ApiInputField(url, "https://open.er-api.com/v6/latest/CNY") { url = it.trim() }
                Spacer(Modifier.height(10.dp))
                ApiFieldLabel("API Key（可选）")
                ApiInputField(key, "不需要可留空") { key = it.trim() }
                if (error != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(error!!, fontSize = 11.sp, color = com.ledger.app.ui.theme.Coral)
                }
            }
        },
        confirmButton = {
            DialogActionPills(
                cancelText = "取消",
                confirmText = "保存",
                onCancel = onDismiss,
                onConfirm = {
                    if (!url.startsWith("https://")) {
                        error = "为保护 API Key，仅支持 https:// 开头的地址"
                    } else {
                        onSave(
                            RateApiEndpoint(
                                id = initial?.id ?: java.util.UUID.randomUUID().toString(),
                                name = name.trim(),
                                url = url,
                                key = key
                            )
                        )
                    }
                }
            )
        },
        dismissButton = {}
    )
}

@Composable
private fun ApiFieldLabel(text: String) {
    Text(text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Slate)
    Spacer(Modifier.height(5.dp))
}

@Composable
private fun ApiInputField(
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(com.ledger.app.ui.theme.AppBg)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(fontSize = 13.sp, color = Navy),
            cursorBrush = SolidColor(Navy),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                if (value.isEmpty()) {
                    Text(placeholder, fontSize = 11.sp, color = Slate.copy(alpha = 0.65f))
                }
                inner()
            }
        )
    }
}

private enum class ExportPeriod(val label: String) { WEEK("周报"), MONTH("月报"), YEAR("年报"), CUSTOM("自定义") }

@Composable
private fun ExportBillDialog(
    transactions: List<TransactionEntity>,
    quotaNote: String,
    onPick: (Int, Long, Long, String) -> Unit,
    onDismiss: () -> Unit
) {
    val calendar = remember { Calendar.getInstance() }
    val latestCal = remember(transactions) {
        transactions.maxOfOrNull { it.occurredAt }?.let { Calendar.getInstance().apply { timeInMillis = it } }
    }
    val earliestCal = remember(transactions) {
        transactions.minOfOrNull { it.occurredAt }?.let { Calendar.getInstance().apply { timeInMillis = it } }
    }
    var period by remember { mutableStateOf(ExportPeriod.MONTH) }
    var weekAnchor by remember { mutableLongStateOf(latestCal?.timeInMillis ?: System.currentTimeMillis()) }
    var year by remember(latestCal) { mutableIntStateOf(latestCal?.get(Calendar.YEAR) ?: calendar.get(Calendar.YEAR)) }
    var month by remember(latestCal) { mutableIntStateOf(latestCal?.get(Calendar.MONTH) ?: calendar.get(Calendar.MONTH)) }
    var customStart by remember { mutableLongStateOf(0L) }
    var customEnd by remember { mutableLongStateOf(0L) }
    var editingField by remember { mutableStateOf<Int?>(null) }
    var showPeriodPicker by remember { mutableStateOf(false) }

    val earliestMonthIndex = (earliestCal ?: latestCal ?: calendar).let { it.get(Calendar.YEAR) * 12 + it.get(Calendar.MONTH) }
    val latestMonthIndex = (latestCal ?: calendar).let { it.get(Calendar.YEAR) * 12 + it.get(Calendar.MONTH) }
    val earliestYear = (earliestCal ?: calendar).get(Calendar.YEAR)
    val latestYear = (latestCal ?: calendar).get(Calendar.YEAR)
    val todayEnd = remember { Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59); set(Calendar.MILLISECOND, 999)
    }.timeInMillis }

    val range: Pair<Long, Long> = remember(period, year, month, weekAnchor, customStart, customEnd) {
        when (period) {
            ExportPeriod.WEEK -> {
                val start = weekStartMonday(weekAnchor)
                start to weekEndSunday(start)
            }
            ExportPeriod.MONTH -> {
                val start = Calendar.getInstance().apply {
                    clear(); set(Calendar.YEAR, year); set(Calendar.MONTH, month); set(Calendar.DAY_OF_MONTH, 1)
                }
                val end = (start.clone() as Calendar).apply {
                    set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
                    set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59); set(Calendar.MILLISECOND, 999)
                }
                start.timeInMillis to end.timeInMillis
            }
            ExportPeriod.YEAR -> {
                val start = Calendar.getInstance().apply {
                    clear(); set(Calendar.YEAR, year); set(Calendar.MONTH, Calendar.JANUARY); set(Calendar.DAY_OF_MONTH, 1)
                }
                val end = (start.clone() as Calendar).apply {
                    add(Calendar.YEAR, 1); add(Calendar.MILLISECOND, -1)
                }
                start.timeInMillis to end.timeInMillis
            }
            ExportPeriod.CUSTOM -> if (customStart > 0L && customEnd >= customStart) {
                customStart to customEnd
            } else {
                val end = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59); set(Calendar.MILLISECOND, 999)
                }
                val start = (end.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -29) }
                start.timeInMillis to end.timeInMillis
            }
        }
    }

    val rangeLabel = when (period) {
        ExportPeriod.WEEK, ExportPeriod.CUSTOM -> {
            val fmt = SimpleDateFormat("M/d", com.ledger.app.ui.i18n.I18n.language.locale)
            "${fmt.format(Date(range.first))} - ${fmt.format(Date(range.second))}"
        }
        ExportPeriod.MONTH -> exportMonthLabel(year, month)
        ExportPeriod.YEAR -> exportYearLabel(year)
    }

    val periodLabel = when (period) {
        ExportPeriod.WEEK -> "周"
        ExportPeriod.MONTH -> "月度"
        ExportPeriod.YEAR -> "年度"
        ExportPeriod.CUSTOM -> "自定义"
    }

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LedgerGlass.dialogSurface,
        shape = RoundedCornerShape(24.dp),
        title = { Text("导出账单", color = Navy, fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.heightIn(max = 560.dp).verticalScroll(rememberScrollState())) {
                Text("选择统计周期和文件格式，仅导出该日期范围内的账单", fontSize = 12.sp, color = Slate, lineHeight = 18.sp)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExportPeriod.entries.forEach { p ->
                        val active = p == period
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50))
                                .background(if (active) Blue else AppBg)
                                .clickable {
                                    period = p
                                    if (p == ExportPeriod.WEEK) {
                                        weekAnchor = latestCal?.timeInMillis ?: System.currentTimeMillis()
                                    }
                                    if (p == ExportPeriod.CUSTOM && (customStart <= 0L || customEnd <= 0L)) {
                                        customStart = range.first
                                        customEnd = range.second
                                    }
                                }
                                .padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(p.label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (active) Color.White else Slate)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                if (period == ExportPeriod.CUSTOM) {
                    ExportDateField("起始日期", customStart.takeIf { it > 0 } ?: range.first) { editingField = 0 }
                    Spacer(Modifier.height(8.dp))
                    ExportDateField("终止日期", customEnd.takeIf { it > 0 } ?: range.second) { editingField = 1 }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(AppBg)
                            .clickable { showPeriodPicker = true }
                            .testTag("export-date-pill")
                            .padding(vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Spacer(Modifier.width(12.dp))
                        Icon(
                            Icons.Filled.CalendarMonth,
                            contentDescription = "选择日期",
                            tint = Blue,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            rangeLabel,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Navy,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            Icons.Filled.KeyboardArrowDown,
                            contentDescription = null,
                            tint = Blue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                    }
                }
                val rangeCount = remember(range, transactions) {
                    transactions.count { it.occurredAt in range.first..range.second }
                }
                Spacer(Modifier.height(8.dp))
                Text("范围内共 $rangeCount 笔账单", fontSize = 11.sp, color = Slate)
                Spacer(Modifier.height(6.dp))
                Text(quotaNote, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Blue)
                Spacer(Modifier.height(14.dp))
                Text("文件格式", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Slate)
                Spacer(Modifier.height(8.dp))
                FormatOption("CSV 表格", "纯文本 .csv · 体积小，兼容各种表格软件") { onPick(0, range.first, range.second, periodLabel) }
                Spacer(Modifier.height(8.dp))
                FormatOption("Excel 工作簿", "标准 .xlsx · 已按内容自动加宽列宽") { onPick(1, range.first, range.second, periodLabel) }
                Spacer(Modifier.height(8.dp))
                FormatOption("PDF 文档", "适合打印和分享的 .pdf · 标题和内容自动换行") { onPick(2, range.first, range.second, periodLabel) }
            }
        },
        confirmButton = { DialogSinglePill(text = "取消", onClick = onDismiss) }
    )

    when (editingField) {
        0 -> LedgerDatePickerDialog(
            initialMillis = customStart.takeIf { it > 0 } ?: range.first,
            onDismiss = { editingField = null },
            onConfirm = { millis ->
                customStart = millis
                if (customEnd <= 0L || customEnd < customStart) customEnd = todayEnd
                editingField = null
            }
        )
        1 -> LedgerDatePickerDialog(
            initialMillis = customEnd.takeIf { it > 0 } ?: range.second,
            onDismiss = { editingField = null },
            onConfirm = { millis ->
                customEnd = Calendar.getInstance().apply {
                    timeInMillis = millis
                    set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59); set(Calendar.MILLISECOND, 999)
                }.timeInMillis
                if (customStart <= 0L || customStart > customEnd) customStart = millis
                editingField = null
            }
        )
    }
    if (showPeriodPicker) {
        when (period) {
            ExportPeriod.WEEK -> {
                val now = System.currentTimeMillis()
                LedgerWeekPickerDialog(
                    initialWeekStart = weekStartMonday(weekAnchor),
                    earliestWeekStart = weekStartMonday(earliestCal?.timeInMillis ?: now),
                    latestWeekStart = weekStartMonday(latestCal?.timeInMillis ?: now),
                    onDismiss = { showPeriodPicker = false },
                    onConfirm = { start ->
                        weekAnchor = start
                        showPeriodPicker = false
                    }
                )
            }
            ExportPeriod.MONTH -> LedgerMonthPickerDialog(
                initialYear = year,
                initialMonth = month,
                earliestYear = earliestYear,
                latestYear = latestYear,
                onDismiss = { showPeriodPicker = false },
                onConfirm = { y, m ->
                    year = y
                    month = m
                    showPeriodPicker = false
                }
            )
            ExportPeriod.YEAR -> LedgerYearPickerDialog(
                initialYear = year,
                earliestYear = earliestYear,
                latestYear = latestYear,
                onDismiss = { showPeriodPicker = false },
                onConfirm = { y ->
                    year = y
                    showPeriodPicker = false
                }
            )
            else -> Unit
        }
    }
}

@Composable
private fun ExportDateField(label: String, millis: Long, onClick: () -> Unit) {
    val text = exportDateLabel(millis)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(AppBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, fontSize = 10.sp, color = Slate)
            Spacer(Modifier.height(3.dp))
            Text(text, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Navy)
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = label, tint = Slate, modifier = Modifier.size(16.dp))
    }
}

/** 设置页的 Google 账号卡片：未登录显示登录按钮，已登录显示头像、昵称与邮箱 */
@Composable
private fun GoogleAccountCard(
    email: String,
    name: String,
    avatarUrl: String,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit
) {
    val signedIn = email.isNotBlank()
    LedgerCard {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (!signedIn) {
                // 未登录：只留一个登录按钮，不显示标题与说明文字
                GlassPillButton(
                    text = "使用 Google 账号登录",
                    onClick = onSignIn,
                    modifier = Modifier.fillMaxWidth(),
                    primary = true,
                    brandColor = Blue
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(Color.White)
                            .border(1.dp, Color(0xFFE3E8EF), RoundedCornerShape(11.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "G",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF4285F4)
                        )
                    }
                    Spacer(Modifier.size(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Google 账号", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Navy)
                        Spacer(Modifier.height(2.dp))
                        Text("已登录", fontSize = 11.sp, color = Slate)
                    }
                }

                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GoogleAvatar(avatarUrl = avatarUrl, fallback = name.ifBlank { email })
                    Spacer(Modifier.size(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            name.ifBlank { email.substringBefore("@") },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Navy,
                            maxLines = 1
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(email, fontSize = 11.sp, color = Slate, maxLines = 1)
                    }
                    TextButton(onClick = onSignOut) {
                        Text("退出登录", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFE86A6A))
                    }
                }
            }
        }
    }
}

/** Pro 卡片：额度、自动/手动上传、云端恢复、模拟买断开关 */
@Composable
private fun ProCloudCard(
    proUnlocked: Boolean,
    localExportUsed: Int,
    driveUploadUsed: Int,
    autoUpload: Boolean,
    signedIn: Boolean,
    exportName: String?,
    exportSize: Long,
    exportAt: Long,
    exportLabel: String,
    uploading: Boolean,
    onUploadLastExport: () -> Unit,
    onSetAutoUpload: (Boolean) -> Unit,
    onSetProUnlocked: (Boolean) -> Unit,
    onShowProUpsell: () -> Unit,
    onRestoreFromDrive: () -> Unit
) {
    val localLeft = (LOCAL_EXPORT_LIMIT - localExportUsed).coerceAtLeast(0)
    val uploadLeft = (DRIVE_UPLOAD_LIMIT - driveUploadUsed).coerceAtLeast(0)
    LedgerCard {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(Color(0xFFFFF4E5))
                        .border(1.dp, Color(0xFFFFE0B2), RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("P", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE8890C))
                }
                Spacer(Modifier.size(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("记账本 Pro · 终身版", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Navy)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        when {
                            proUnlocked -> "已买断 · 导出 / 上传 / 恢复均不限次数"
                            else -> "免费额度：本地导出 $LOCAL_EXPORT_LIMIT 次 · 网盘上传 $DRIVE_UPLOAD_LIMIT 次"
                        },
                        fontSize = 11.sp,
                        color = Slate
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Divider(color = Color(0xFFEDF0F5), thickness = 1.dp)

            if (!proUnlocked) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "本地导出剩余 $localLeft / $LOCAL_EXPORT_LIMIT 次 · 网盘上传剩余 $uploadLeft / $DRIVE_UPLOAD_LIMIT 次（自动与手动共用）",
                    fontSize = 11.sp,
                    color = if (localLeft == 0 || uploadLeft == 0) Color(0xFFE86A6A) else Slate
                )
                Spacer(Modifier.height(4.dp))
                TextButton(onClick = onShowProUpsell, contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                    Text(
                        "一次性买断解锁 · 全部不限次数",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Blue
                    )
                }
                Spacer(Modifier.height(2.dp))
                Divider(color = Color(0xFFEDF0F5), thickness = 1.dp)
            }

            // 自动上传开关
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("导出后自动上传到 Google Drive", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Navy)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "按「记账本导出/YYYY年/MM月/账单_维度_日期_时间」归档",
                        fontSize = 11.sp,
                        color = Slate
                    )
                }
                Switch(
                    checked = autoUpload,
                    onCheckedChange = { enabled -> onSetAutoUpload(enabled) },
                    colors = SwitchDefaults.colors(checkedTrackColor = Blue)
                )
            }

            Spacer(Modifier.height(8.dp))
            Divider(color = Color(0xFFEDF0F5), thickness = 1.dp)

            // 手动补传
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("手动上传最近一次导出", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Navy)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        when {
                            exportName == null -> "还没有导出账单，先在「导出账单」里导一次"
                            else -> "最近导出：${exportLabel.ifBlank { "账单" }} · ${formatFileSize(exportSize)} · ${formatClock(exportAt)}"
                        },
                        fontSize = 11.sp,
                        color = Slate
                    )
                }
                Spacer(Modifier.size(8.dp))
                GlassPillButton(
                    text = if (uploading) "上传中…" else "上传",
                    onClick = onUploadLastExport,
                    enabled = !uploading && exportName != null
                )
            }

            Spacer(Modifier.height(8.dp))
            Divider(color = Color(0xFFEDF0F5), thickness = 1.dp)

            // 从网盘恢复
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("从 Google Drive 恢复数据", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Navy)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        if (!signedIn) "需先登录 Google 账号"
                        else "换机 / 重装时下载云端最新备份，下载后需确认才写入",
                        fontSize = 11.sp,
                        color = Slate
                    )
                }
                Spacer(Modifier.size(8.dp))
                GlassPillButton(text = "恢复", onClick = onRestoreFromDrive)
            }

            Spacer(Modifier.height(8.dp))
            Divider(color = Color(0xFFEDF0F5), thickness = 1.dp)

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("模拟已买断（终身版）", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Navy)
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "仅本地生效，正式版接入 Google Play 一次性买断",
                        fontSize = 11.sp,
                        color = Slate
                    )
                }
                Switch(
                    checked = proUnlocked,
                    onCheckedChange = { onSetProUnlocked(it) },
                    colors = SwitchDefaults.colors(checkedTrackColor = Mint)
                )
            }
        }
    }
}

private fun formatFileSize(bytes: Long): String = when {
    bytes <= 0L -> "大小未知"
    bytes < 1024L -> "$bytes B"
    bytes < 1024L * 1024L -> String.format(Locale.CHINA, "%.1f KB", bytes / 1024.0)
    else -> String.format(Locale.CHINA, "%.1f MB", bytes / (1024.0 * 1024.0))
}

private fun formatClock(at: Long): String =
    if (at <= 0L) "" else SimpleDateFormat("HH:mm", Locale.CHINA).format(Date(at))

@Composable
private fun GoogleAvatar(avatarUrl: String, fallback: String) {
    val shape = CircleShape
    if (avatarUrl.isBlank()) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(shape)
                .background(Blue.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                fallback.take(1).uppercase(),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Blue
            )
        }
    } else {
        AsyncImage(
            model = avatarUrl,
            contentDescription = "Google 头像",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(40.dp)
                .clip(shape)
                .background(AppBg)
        )
    }
}

@Composable
private fun BillFormatDialog(
    title: String,
    hint: String,
    onPick: () -> Unit,
    onDismiss: () -> Unit
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LedgerGlass.dialogSurface,
        title = { Text(title, color = Navy, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(hint, fontSize = 12.sp, color = Slate, lineHeight = 18.sp)
                Spacer(Modifier.height(12.dp))
                FormatOption("CSV 表格", "纯文本 .csv · 体积小，兼容各种表格软件") { onPick() }
                Spacer(Modifier.height(8.dp))
                FormatOption("Excel 工作簿", "标准 .xlsx · 双击即可用 Excel / WPS 打开") { onPick() }
            }
        },
        confirmButton = {
            DialogSinglePill(text = "取消", onClick = onDismiss)
        }
    )
}

@Composable
private fun FormatOption(name: String, desc: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(com.ledger.app.ui.theme.AppBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Navy)
            Spacer(Modifier.height(2.dp))
            Text(desc, fontSize = 11.sp, color = Slate)
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Slate, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun SettingRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    title: String,
    trailing: String,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        blurRadius = 24.dp
    ) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(Modifier.size(10.dp))
        Text(title, fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Color(0xFF1A1A1A), modifier = Modifier.weight(1f))
        Text(trailing, fontSize = 14.sp, fontWeight = FontWeight.Normal, color = Color(0xFF8C8C8C))
        Spacer(Modifier.size(4.dp))
        Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Color(0xFFC0C0C0), modifier = Modifier.size(16.dp))
    }
    }
}

@Composable
private fun LedgerSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    com.ledger.app.ui.components.CheckToggle(checked = checked, onCheckedChange = onCheckedChange)
}

private fun exportYearLabel(year: Int): String =
    if (com.ledger.app.ui.i18n.I18n.isChinese) "${year}年" else year.toString()

private fun exportMonthLabel(year: Int, month: Int): String {
    val locale = com.ledger.app.ui.i18n.I18n.language.locale
    val date = Calendar.getInstance().apply {
        set(year, month, 1, 0, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }.time
    val pattern = if (com.ledger.app.ui.i18n.I18n.isChinese) "yyyy年M月" else "MMM yyyy"
    return SimpleDateFormat(pattern, locale).format(date)
}

private fun exportDateLabel(millis: Long): String {
    val locale = com.ledger.app.ui.i18n.I18n.language.locale
    val pattern = if (com.ledger.app.ui.i18n.I18n.isChinese) "yyyy年M月d日" else "MMM d, yyyy"
    return SimpleDateFormat(pattern, locale).format(Date(millis))
}

/** 备份时间显示成「今天 18:02 / 12-08 18:02」这种轻量格式 */
private fun formatBackupTime(millis: Long): String {
    val now = Calendar.getInstance()
    val then = Calendar.getInstance().apply { timeInMillis = millis }
    val sameDay = now.get(Calendar.YEAR) == then.get(Calendar.YEAR) &&
        now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)
    val clock = java.text.SimpleDateFormat("HH:mm", java.util.Locale.CHINA).format(Date(millis))
    if (sameDay) return "今天 $clock"
    val date = java.text.SimpleDateFormat("MM-dd", java.util.Locale.CHINA).format(Date(millis))
    return "$date $clock"
}
