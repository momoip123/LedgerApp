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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ledger.app.ui.LedgerState
import com.ledger.app.data.local.TransactionEntity
import com.ledger.app.ui.components.LedgerCard
import com.ledger.app.ui.components.LedgerDatePickerDialog
import com.ledger.app.ui.components.LedgerMonthPickerDialog
import com.ledger.app.ui.components.LedgerWeekPickerDialog
import com.ledger.app.ui.components.LedgerYearPickerDialog
import com.ledger.app.ui.components.weekEndSunday
import com.ledger.app.ui.components.weekStartMonday
import com.ledger.app.ui.glass.GlassCard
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
    onExport: (Int, Long, Long) -> Unit,
    onImport: (Boolean) -> Unit,
    onClearAll: () -> Unit = {},
    onSaveRateApis: (List<RateApiEndpoint>) -> Unit = {},
    onTestRateApi: (RateApiEndpoint, (Long?, String?) -> Unit) -> Unit = { _, _ -> },
    onAddCustomCurrency: (String, String, String, Double) -> Unit = { _, _, _, _ -> },
    onRemoveCustomCurrency: (String) -> Unit = {},
    onToggleReminder: (Boolean) -> Unit = {},
    onSaveProfile: (String, Int, String, Float) -> Unit = { _, _, _, _ -> },
    onScrolledChange: (Boolean) -> Unit = {}
) {
    var exportDialog by remember { mutableStateOf(false) }
    var profileDialog by remember { mutableStateOf(false) }
    var importDialog by remember { mutableStateOf(false) }
    var languageDialog by remember { mutableStateOf(false) }
    var rateApiDialog by remember { mutableStateOf(false) }
    var customCurrencyDialog by remember { mutableStateOf(false) }
    var clearDialog by remember { mutableStateOf(false) }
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
        LedgerCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { profileDialog = true }
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProfileAvatar(
                    name = state.profileName,
                    avatarIndex = state.profileAvatar,
                    imagePath = state.profileAvatarImage,
                    size = 52.dp
                )
                Spacer(Modifier.size(14.dp))
                Text(
                    state.profileName.ifBlank { com.ledger.app.ui.i18n.I18n.tr("记账人") },
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1A1A1A),
                    modifier = Modifier.weight(1f),
                    maxLines = 1
                )
                Icon(Icons.Filled.ChevronRight, contentDescription = "编辑资料", tint = Color(0xFFC0C0C0), modifier = Modifier.size(16.dp))
            }
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            SettingRow(
                icon = Icons.Filled.Cloud,
                tint = Blue,
                title = "汇率 API",
                trailing = if (state.rateApis.isEmpty()) "未配置" else "${state.rateApis.size} 个接口",
                onClick = { rateApiDialog = true }
            )
            Spacer(Modifier.height(8.dp))
            SettingRow(
                icon = Icons.Filled.CurrencyExchange,
                tint = Color(0xFF6E5BD6),
                title = I18n.tr("自定义货币管理"),
                trailing = if (state.customCurrencies.isEmpty()) I18n.tr("未添加") else "${state.customCurrencies.size}",
                onClick = { customCurrencyDialog = true }
            )
            Spacer(Modifier.height(8.dp))
            SettingRow(icon = Icons.Filled.Download, tint = Blue, title = "导出账单", trailing = "CSV / Excel / PDF", onClick = { exportDialog = true })
            Spacer(Modifier.height(8.dp))
            SettingRow(icon = Icons.Filled.UploadFile, tint = Mint, title = "导入账单", trailing = "CSV / Excel / PDF", onClick = { importDialog = true })
            Spacer(Modifier.height(8.dp))
            SettingRow(icon = Icons.Filled.Language, tint = Purple, title = "界面语言", trailing = I18n.language.native, onClick = { languageDialog = true })
            Spacer(Modifier.height(8.dp))
            ReminderSettingRow(enabled = state.reminderEnabled, onToggle = onToggleReminder)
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
                onPick = { format, startMillis, endMillis ->
                    exportDialog = false
                    onExport(format, startMillis, endMillis)
                },
                onDismiss = { exportDialog = false }
            )
        }

        if (customCurrencyDialog) {
            CustomCurrencyDialog(
                currencies = state.customCurrencies,
                onAdd = onAddCustomCurrency,
                onRemove = onRemoveCustomCurrency,
                onDismiss = { customCurrencyDialog = false }
            )
        }

        if (clearDialog) {
            AlertDialog(
                onDismissRequest = { clearDialog = false },
                containerColor = LedgerGlass.dialogSurface,
                shape = RoundedCornerShape(24.dp),
                title = { Text(I18n.tr("清空全部数据"), color = Navy, fontWeight = FontWeight.Bold) },
                text = { Text(I18n.tr("将删除全部账单、自定义货币、汇率接口、个人资料和语言设置，删除后无法恢复。确定要清空吗？"), fontSize = 13.sp, color = Slate, lineHeight = 20.sp) },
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

        if (profileDialog) {
            ProfileSettingsDialog(
                initialName = state.profileName,
                initialAvatar = state.profileAvatar,
                initialImagePath = state.profileAvatarImage,
                initialScale = state.profileAvatarScale,
                onSave = { name, avatar, image, scale ->
                    profileDialog = false
                    onSaveProfile(name, avatar, image, scale)
                },
                onDismiss = { profileDialog = false }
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
                hint = "支持 CSV / Excel，也可直接导入银行 PDF 月结单或交易明细",
                showPdf = true,
                onPick = { format ->
                    importDialog = false
                    onImport(format == 1)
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
private fun ProfileAvatar(
    name: String,
    avatarIndex: Int,
    imagePath: String,
    size: androidx.compose.ui.unit.Dp
) {
    val color = profileAvatarColors[avatarIndex.coerceIn(0, 3)]
    val bitmap = remember(imagePath) {
        if (imagePath.isBlank()) null else runCatching { decodeSampledAvatar(imagePath) }.getOrNull()
    }
    Box(
        modifier = Modifier.size(size).clip(CircleShape).background(color),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            androidx.compose.foundation.Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            androidx.compose.material3.Text(
                name.take(1).ifBlank { "记" },
                fontSize = (size.value * 0.42f).sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}

private val profileAvatarColors = listOf(Navy, Mint, Blue, Purple)

@Composable
private fun ProfileSettingsDialog(
    initialName: String,
    initialAvatar: Int,
    initialImagePath: String = "",
    initialScale: Float = 1.0f,
    onSave: (String, Int, String, Float) -> Unit,
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var name by remember { mutableStateOf(initialName) }
    var avatar by remember { mutableIntStateOf(initialAvatar.coerceIn(0, 3)) }
    var imagePath by remember { mutableStateOf(initialImagePath) }
    val pickImage = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val target = File(context.filesDir, "profile_avatar_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
                imagePath = target.absolutePath
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LedgerGlass.dialogSurface,
        shape = RoundedCornerShape(24.dp),
        title = { Text("个人资料设置", color = Navy, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp) },
        text = {
            Column {
                Text("昵称", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Slate)
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(com.ledger.app.ui.theme.AppBg)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    BasicTextField(
                        value = name,
                        onValueChange = { if (it.length <= 12) name = it },
                        singleLine = true,
                        textStyle = TextStyle(fontSize = 14.sp, color = Navy),
                        cursorBrush = SolidColor(Navy),
                        modifier = Modifier.fillMaxWidth(),
                        decorationBox = { inner ->
                            if (name.isEmpty()) Text("输入昵称", fontSize = 12.sp, color = Slate.copy(alpha = 0.7f))
                            inner()
                        }
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ProfileAvatar(
                        name = name,
                        avatarIndex = avatar,
                        imagePath = imagePath,
                        size = 64.dp
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("自定义头像", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Slate)
                        Spacer(Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFFEAF3FF))
                                .clickable { pickImage.launch("image/*") }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Text(if (imagePath.isBlank()) "选择图片" else "更换图片", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1A6BFF))
                        }
                        if (imagePath.isNotBlank()) {
                            Text(
                                "点击可重新选择",
                                fontSize = 10.sp,
                                color = Slate,
                                modifier = Modifier.padding(top = 4.dp).clickable { imagePath = "" }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(if (imagePath.isBlank()) "头像颜色" else "默认头像颜色", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Slate)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    profileAvatarColors.forEachIndexed { index, color ->
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .border(
                                    width = if (avatar == index && imagePath.isBlank()) 2.dp else 0.dp,
                                    color = if (avatar == index && imagePath.isBlank()) Navy else Color.Transparent,
                                    shape = CircleShape
                                )
                                .padding(if (avatar == index && imagePath.isBlank()) 3.dp else 0.dp)
                                .clip(CircleShape)
                                .background(color)
                                .clickable {
                                    avatar = index
                                    imagePath = ""
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            androidx.compose.material3.Text(name.take(1).ifBlank { "记" }, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            }
        },
        confirmButton = {
            DialogActionPills(
                cancelText = "取消",
                confirmText = "保存",
                onCancel = onDismiss,
                onConfirm = { onSave(name.ifBlank { "记账人" }.trim(), avatar, imagePath, 1f) }
            )
        },
        dismissButton = {}
    )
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
    onPick: (Int, Long, Long) -> Unit,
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
                Spacer(Modifier.height(14.dp))
                Text("文件格式", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Slate)
                Spacer(Modifier.height(8.dp))
                FormatOption("CSV 表格", "纯文本 .csv · 体积小，兼容各种表格软件") { onPick(0, range.first, range.second) }
                Spacer(Modifier.height(8.dp))
                FormatOption("Excel 工作簿", "标准 .xlsx · 已按内容自动加宽列宽") { onPick(1, range.first, range.second) }
                Spacer(Modifier.height(8.dp))
                FormatOption("PDF 文档", "适合打印和分享的 .pdf · 标题和内容自动换行") { onPick(2, range.first, range.second) }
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

@Composable
private fun BillFormatDialog(
    title: String,
    hint: String,
    showPdf: Boolean = true,
    onPick: (Int) -> Unit,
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
                FormatOption("CSV 表格", "纯文本 .csv · 体积小，兼容各种表格软件") { onPick(0) }
                Spacer(Modifier.height(8.dp))
                FormatOption("Excel 工作簿", "标准 .xlsx · 双击即可用 Excel / WPS 打开") { onPick(1) }
                if (showPdf) {
                    Spacer(Modifier.height(8.dp))
                    FormatOption("PDF 文档", ".pdf · 可直接导入银行月结单 / 交易明细") { onPick(2) }
                }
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

@Composable
private fun CustomCurrencyDialog(
    currencies: List<com.ledger.app.data.model.CurrencyInfo>,
    onAdd: (String, String, String, Double) -> Unit,
    onRemove: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var adding by remember { mutableStateOf(false) }
    var code by remember { mutableStateOf("") }
    var symbol by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var rate by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LedgerGlass.dialogSurface,
        shape = RoundedCornerShape(24.dp),
        title = { Text(I18n.tr("自定义货币管理"), color = Navy, fontWeight = FontWeight.Bold, fontSize = 18.sp) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    I18n.tr("自定义货币可与人民币、内置货币一起用于记账，汇率按「1 单位 = 多少人民币」保存。"),
                    fontSize = 11.sp, color = Slate, lineHeight = 17.sp
                )
                currencies.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.76f))
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(item.symbol, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Navy)
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text("${item.code} · ${item.name}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Navy)
                            Text("1 ${item.code} = ${java.math.BigDecimal.valueOf(item.cnyPerUnit).stripTrailingZeros().toPlainString()} CNY", fontSize = 10.sp, color = Slate)
                        }
                        Icon(
                            Icons.Filled.Delete,
                            contentDescription = I18n.tr("删除"),
                            tint = Color(0xFFE86A6A),
                            modifier = Modifier
                                .size(22.dp)
                                .clickable { onRemove(item.code) }
                        )
                    }
                }
                if (currencies.isEmpty()) {
                    Text(I18n.tr("未添加"), fontSize = 12.sp, color = Slate)
                }
                if (!adding) {
                    TextButton(onClick = { adding = true; error = null }) {
                        Text("+ " + I18n.tr("添加自定义货币"), color = Blue, fontWeight = FontWeight.Bold)
                    }
                } else {
                    CustomCurrencyField(I18n.tr("货币代码"), code, "USD") { code = it.uppercase().filter { c -> c.isLetter() }.take(6) }
                    CustomCurrencyField(I18n.tr("货币符号"), symbol, "$") { symbol = it.take(4) }
                    CustomCurrencyField(I18n.tr("货币名称"), name, "美元") { name = it.take(20) }
                    CustomCurrencyField(I18n.tr("1 单位 = 多少 CNY"), rate, "7.2500") { rate = it.filter { c -> c.isDigit() || c == '.' }.take(12) }
                    error?.let { Text(it, fontSize = 11.sp, color = Color(0xFFE86A6A)) }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { adding = false; error = null }) { Text(I18n.tr("取消"), color = Slate) }
                        TextButton(onClick = {
                            val normalized = code.trim().uppercase()
                            val value = rate.toDoubleOrNull()
                            when {
                                !normalized.matches(Regex("[A-Z]{2,6}")) -> error = I18n.tr("货币代码需为 2–6 位英文字母")
                                normalized == "CNY" || normalized in com.ledger.app.data.model.currencyNames -> error = I18n.tr("该代码已属于内置货币")
                                currencies.any { it.code == normalized } -> error = I18n.tr("该货币已存在")
                                symbol.isBlank() -> error = I18n.tr("请填写货币符号")
                                name.isBlank() -> error = I18n.tr("请填写货币名称")
                                value == null || value <= 0.0 -> error = I18n.tr("汇率需大于 0")
                                else -> {
                                    onAdd(normalized, symbol.trim(), name.trim(), value)
                                    adding = false
                                    code = ""; symbol = ""; name = ""; rate = ""; error = null
                                }
                            }
                        }) { Text(I18n.tr("确定"), color = Blue, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        },
        confirmButton = { DialogSinglePill(text = I18n.tr("关闭"), onClick = onDismiss) }
    )
}

@Composable
private fun CustomCurrencyField(label: String, value: String, placeholder: String, onValueChange: (String) -> Unit) {
    Column {
        Text(label, fontSize = 10.sp, color = Slate)
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White)
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(fontSize = 13.sp, color = Navy),
                cursorBrush = SolidColor(Navy),
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner ->
                    if (value.isBlank()) Text(placeholder, fontSize = 12.sp, color = Slate.copy(alpha = 0.6f))
                    inner()
                }
            )
        }
    }
}

@Composable
private fun ReminderSettingRow(enabled: Boolean, onToggle: (Boolean) -> Unit) {
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        blurRadius = 24.dp
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = Color(0xFFF2A33A), modifier = Modifier.size(22.dp))
            Spacer(Modifier.size(10.dp))
            Column(Modifier.weight(1f)) {
                Text(I18n.tr("每日提醒"), fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Color(0xFF1A1A1A))
                Text(I18n.tr("每天 20:00 提醒记账"), fontSize = 11.sp, color = Color(0xFF8C8C8C))
            }
            Switch(
                checked = enabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = Blue,
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = Color(0xFFD9DEE6)
                )
            )
        }
    }
}

/** 头像只按显示需要采样解码，避免大图直接占用几十 MB 内存。 */
private fun decodeSampledAvatar(path: String): android.graphics.Bitmap? {
    val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
    android.graphics.BitmapFactory.decodeFile(path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / sample > 512 || bounds.outHeight / sample > 512) sample *= 2
    return android.graphics.BitmapFactory.decodeFile(
        path,
        android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
    )
}
