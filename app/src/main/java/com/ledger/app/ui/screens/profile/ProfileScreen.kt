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
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SwitchDefaults
import com.ledger.app.ui.i18n.Text
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ledger.app.ui.LedgerState
import com.ledger.app.ui.components.LedgerCard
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
    onExport: (Int) -> Unit,
    onImport: (Boolean) -> Unit,
    onReminderToggle: (Boolean) -> Unit,
    onSaveRateApis: (List<RateApiEndpoint>) -> Unit = {},
    onTestRateApi: (RateApiEndpoint, (Long?, String?) -> Unit) -> Unit = { _, _ -> },
    onSaveProfile: (String, Int, String, Float) -> Unit = { _, _, _, _ -> },
    onScrolledChange: (Boolean) -> Unit = {}
) {
    var exportDialog by remember { mutableStateOf(false) }
    var profileDialog by remember { mutableStateOf(false) }
    var importDialog by remember { mutableStateOf(false) }
    var languageDialog by remember { mutableStateOf(false) }
    var rateApiDialog by remember { mutableStateOf(false) }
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
            .verticalScroll(scrollState)
            .padding(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 156.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Spacer(Modifier.height(88.dp))
        LedgerCard {
            Row(
                modifier = Modifier.fillMaxWidth().clickable { profileDialog = true },
                verticalAlignment = Alignment.CenterVertically
            ) {
                ProfileAvatar(
                    name = state.profileName,
                    avatarIndex = state.profileAvatar,
                    imagePath = state.profileAvatarImage,
                    scale = state.profileAvatarScale,
                    size = 44.dp
                )
                Spacer(Modifier.size(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("个人资料设置", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1A1A1A))
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "${state.profileName} · ${com.ledger.app.ui.i18n.I18n.tr("数据保存在本地")}",
                        fontSize = 12.sp,
                        color = Color(0xFF8C8C8C)
                    )
                }
                Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = Color(0xFFC0C0C0), modifier = Modifier.size(16.dp))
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
            SettingRow(icon = Icons.Filled.Download, tint = Blue, title = "导出账单", trailing = "CSV / Excel / PDF", onClick = { exportDialog = true })
            Spacer(Modifier.height(8.dp))
            SettingRow(icon = Icons.Filled.UploadFile, tint = Mint, title = "导入账单", trailing = "CSV / Excel", onClick = { importDialog = true })
            Spacer(Modifier.height(8.dp))
            SettingRow(icon = Icons.Filled.Language, tint = Purple, title = "界面语言", trailing = I18n.language.native, onClick = { languageDialog = true })
        }

        LedgerCard {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = Navy, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text("记账提醒", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = Color(0xFF1A1A1A), modifier = Modifier.weight(1f))
                    LedgerSwitch(checked = state.reminderEnabled, onCheckedChange = onReminderToggle)
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    if (state.reminderEnabled) "每天 20:00 提醒你记一笔 · 需通知权限" else "关闭后不再发送每日提醒",
                    style = androidx.compose.ui.text.TextStyle(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal,
                        fontFeatureSettings = "tnum"
                    ),
                    color = Color(0xFFA0A0A0),
                    modifier = Modifier.padding(start = 26.dp)
                )
            }
        }

        if (exportDialog) {
            BillFormatDialog(
                title = "导出账单",
                hint = "选择文件格式，随后在系统文件选择器里选保存位置",
                onPick = { format ->
                    exportDialog = false
                    onExport(format)
                },
                onDismiss = { exportDialog = false }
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
                hint = "支持本应用导出的模板，也兼容含「日期 / 金额」表头的表格",
                showPdf = false,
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
    scale: Float,
    size: androidx.compose.ui.unit.Dp
) {
    val color = profileAvatarColors[avatarIndex.coerceIn(0, 3)]
    val bitmap = remember(imagePath) {
        if (imagePath.isBlank()) null
        else runCatching { android.graphics.BitmapFactory.decodeFile(imagePath) }.getOrNull()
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
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(scaleX = scale, scaleY = scale)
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
    var imageScale by remember { mutableFloatStateOf(initialScale.coerceIn(1.0f, 2.5f)) }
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
                        scale = imageScale,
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
                if (imagePath.isNotBlank()) {
                    Spacer(Modifier.height(14.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("头像大小", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Slate)
                        Spacer(Modifier.weight(1f))
                        Text("${(imageScale * 100).toInt()}%", fontSize = 11.sp, color = Navy)
                    }
                    androidx.compose.material3.Slider(
                        value = imageScale,
                        onValueChange = { imageScale = it.coerceIn(1.0f, 2.5f) },
                        valueRange = 1.0f..2.5f,
                        steps = 14
                    )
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
                onConfirm = { onSave(name.ifBlank { "记账人" }.trim(), avatar, imagePath, imageScale) }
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
                    confirmColor = com.ledger.app.ui.theme.Coral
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
                Text(api.url, fontSize = 10.sp, color = Slate, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    listOf("测速" to onTest, "编辑" to onEdit, "删除" to onDelete).forEachIndexed { index, (label, action) ->
                        Text(
                            label,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (label == "删除") com.ledger.app.ui.theme.Coral else Blue,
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
                    if (!url.startsWith("http://") && !url.startsWith("https://")) {
                        error = "请输入 http:// 或 https:// 开头的地址"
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
                    FormatOption("PDF 文档", "适合打印和分享的 .pdf · 自动分页排版") { onPick(2) }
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
