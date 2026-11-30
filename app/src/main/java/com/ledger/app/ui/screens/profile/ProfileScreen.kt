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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.ledger.app.data.repository.RateState
import com.ledger.app.ui.i18n.I18n
import com.ledger.app.ui.theme.LedgerGlass
import com.ledger.app.ui.theme.Blue
import com.ledger.app.ui.theme.LineGray
import com.ledger.app.ui.theme.Mint
import com.ledger.app.ui.theme.Navy
import com.ledger.app.ui.theme.Purple
import com.ledger.app.ui.theme.Slate
import com.ledger.app.ui.theme.SurfaceWhite

@Composable
fun ProfileScreen(
    state: LedgerState,
    onOpenCurrency: () -> Unit,
    onExport: (Boolean) -> Unit,
    onImport: (Boolean) -> Unit,
    onReminderToggle: (Boolean) -> Unit,
    onSaveRateApi: (String, String) -> Unit = { _, _ -> },
    onSaveProfile: (String, Int) -> Unit = { _, _ -> },
    onScrolledChange: (Boolean) -> Unit = {}
) {
    var exportDialog by remember { mutableStateOf(false) }
    var profileDialog by remember { mutableStateOf(false) }
    var importDialog by remember { mutableStateOf(false) }
    var languageDialog by remember { mutableStateOf(false) }
    var rateApiDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val scrollState = rememberScrollState()
    val thresholdPx = with(LocalDensity.current) { 24.dp.roundToPx() }
    val scrolled by remember(thresholdPx) { derivedStateOf { scrollState.value > thresholdPx } }
    LaunchedEffect(scrolled) { onScrolledChange(scrolled) }

    Column(
        modifier = Modifier
            .fillMaxSize()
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
                val avatarColor = profileAvatarColors[state.profileAvatar.coerceIn(0, 3)]
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(avatarColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        state.profileName.take(1).ifBlank { "记" },
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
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
            SettingRow(icon = Icons.Filled.CurrencyExchange, tint = Mint, title = "自定义货币管理", trailing = "${state.customCurrencies.size} 种已保存", onClick = onOpenCurrency)
            Spacer(Modifier.height(8.dp))
            SettingRow(
                icon = Icons.Filled.Cloud,
                tint = Blue,
                title = "汇率 API",
                trailing = if (state.rateApiUrl.isBlank()) "未配置" else "已配置",
                onClick = { rateApiDialog = true }
            )
            Spacer(Modifier.height(8.dp))
            SettingRow(icon = Icons.Filled.Download, tint = Blue, title = "导出账单", trailing = "CSV / Excel", onClick = { exportDialog = true })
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
                onPick = { excel ->
                    exportDialog = false
                    onExport(excel)
                },
                onDismiss = { exportDialog = false }
            )
        }

        if (profileDialog) {
            ProfileSettingsDialog(
                initialName = state.profileName,
                initialAvatar = state.profileAvatar,
                onSave = { name, avatar ->
                    profileDialog = false
                    onSaveProfile(name, avatar)
                },
                onDismiss = { profileDialog = false }
            )
        }

        if (rateApiDialog) {
            RateApiDialog(
                initialUrl = state.rateApiUrl,
                initialKey = state.rateApiKey,
                rates = state.rates,
                onSave = { url, key ->
                    rateApiDialog = false
                    onSaveRateApi(url, key)
                },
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
                onPick = { excel ->
                    importDialog = false
                    onImport(excel)
                },
                onDismiss = { importDialog = false }
            )
        }
    }
}

private val profileAvatarColors = listOf(Navy, Mint, Blue, Purple)

@Composable
private fun ProfileSettingsDialog(
    initialName: String,
    initialAvatar: Int,
    onSave: (String, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var avatar by remember { mutableIntStateOf(initialAvatar.coerceIn(0, 3)) }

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
                Spacer(Modifier.height(16.dp))
                Text("头像颜色", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Slate)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    profileAvatarColors.forEachIndexed { index, color ->
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .border(
                                    width = if (avatar == index) 2.dp else 0.dp,
                                    color = if (avatar == index) Navy else Color.Transparent,
                                    shape = CircleShape
                                )
                                .padding(if (avatar == index) 3.dp else 0.dp)
                                .clip(CircleShape)
                                .background(color)
                                .clickable { avatar = index },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(name.take(1).ifBlank { "记" }, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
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
                onConfirm = { onSave(name.ifBlank { "记账人" }.trim(), avatar) }
            )
        },
        dismissButton = {}
    )
}

@Composable
internal fun RateApiDialog(
    initialUrl: String,
    initialKey: String,
    rates: RateState,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var url by remember { mutableStateOf(initialUrl) }
    var key by remember { mutableStateOf(initialKey) }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LedgerGlass.dialogSurface,
        shape = RoundedCornerShape(28.dp),
        title = {
            Column {
                Text("汇率 API 设置", color = Navy, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                Spacer(Modifier.height(3.dp))
                Text("双币种记账只使用这个接口的实时汇率，不再使用内置汇率", fontSize = 11.sp, color = Slate)
            }
        },
        text = {
            Column {
                ApiFieldLabel("接口地址")
                ApiInputField(
                    value = url,
                    placeholder = "https://open.er-api.com/v6/latest/CNY"
                ) { url = it.trim() }
                Spacer(Modifier.height(10.dp))
                ApiFieldLabel("API Key（可选）")
                ApiInputField(
                    value = key,
                    placeholder = "部分接口需要，不需要可留空"
                ) { key = it.trim() }
                Spacer(Modifier.height(10.dp))
                Text(
                    com.ledger.app.ui.i18n.I18n.tr("支持 base / base_code 与 rates / conversion_rates 结构；地址可用 {base}、{key} 占位。"),
                    fontSize = 11.sp,
                    color = Slate,
                    lineHeight = 16.sp
                )
                val status = localError ?: rates.error
                if (!status.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(status, fontSize = 11.sp, color = if (localError != null) com.ledger.app.ui.theme.Coral else Slate)
                }
            }
        },
        confirmButton = {
            DialogActionPills(
                cancelText = "取消",
                confirmText = "保存并刷新",
                onCancel = onDismiss,
                onConfirm = {
                    val trimmed = url.trim()
                    if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
                        localError = "请输入 http:// 或 https:// 开头的接口地址"
                    } else {
                        onSave(trimmed, key.trim())
                    }
                }
            )
        }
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
    onPick: (Boolean) -> Unit,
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
                FormatOption("CSV 表格", "纯文本 .csv · 体积小，兼容各种表格软件") { onPick(false) }
                Spacer(Modifier.height(8.dp))
                FormatOption("Excel 工作簿", "标准 .xlsx · 双击即可用 Excel / WPS 打开") { onPick(true) }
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
