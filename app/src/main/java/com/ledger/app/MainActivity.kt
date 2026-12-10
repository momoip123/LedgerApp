package com.ledger.app

import android.content.IntentSender
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ledger.app.data.model.TransactionType
import com.ledger.app.ui.LedgerViewModel
import com.ledger.app.ui.RestorePreview
import com.ledger.app.ui.i18n.I18n
import com.ledger.app.ui.components.BottomBar
import com.ledger.app.ui.components.BottomTab
import com.ledger.app.ui.components.LedgerHeader
import com.ledger.app.ui.components.TopContentInset
import com.ledger.app.ui.components.GlassHeaderScrim
import com.ledger.app.ui.glass.hazeBottomBar
import com.ledger.app.ui.glass.hazeTopBar
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.HazeState
import com.ledger.app.ui.glass.GlassPerformance
import com.ledger.app.ui.components.LiquidGlassLayer
import com.ledger.app.ui.screens.add.AddScreen
import com.ledger.app.ui.screens.currency.CurrencyScreen
import com.ledger.app.ui.screens.home.HomeScreen
import com.ledger.app.ui.screens.profile.ProfileScreen
import com.ledger.app.ui.screens.bills.BillsStatsScreen
import com.ledger.app.ui.screens.tips.TipsScreen
import com.ledger.app.ui.theme.AppBg
import com.ledger.app.ui.theme.ledgerBackdrop
import com.ledger.app.ui.theme.LedgerTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        I18n.init(applicationContext)
        enableEdgeToEdge()
        setContent {
            LedgerTheme {
                val viewModel: LedgerViewModel = viewModel()
                val state by viewModel.state.collectAsStateWithLifecycle()
                val context = LocalContext.current
                var tab by rememberSaveable { mutableStateOf(BottomTab.HOME) }
                // Google 登录弹层打开时隐藏底部导航，避免弹层与底栏叠在一起遮住按钮
                var signingIn by remember { mutableStateOf(false) }
                var pendingExportFormat by rememberSaveable { mutableStateOf(0) }
                var pendingExportLabel by rememberSaveable { mutableStateOf("") }
                // 云端恢复预览：下载完成后先弹确认，确认才写库
                var restorePreview by remember { mutableStateOf<RestorePreview?>(null) }
                var pendingExportStart by rememberSaveable { mutableStateOf(0L) }
                var pendingExportEnd by rememberSaveable { mutableStateOf(0L) }
                // 汇率接口保存后的刷新状态：先弹「正在刷新」，成功后提示已更新
                var rateRefreshing by remember { mutableStateOf(false) }
                // 非 Pro 触发付费功能时弹出的升级引导
                // 导出后上传结果提示
                var uploadToast by remember { mutableStateOf<String?>(null) }
                // 打赏页（覆盖「我的」页），以及导出/恢复成功后的温和引导条
                var tipsOpen by remember { mutableStateOf(false) }
                var showTipHint by remember { mutableStateOf(false) }
                val tipState by viewModel.tipState.collectAsStateWithLifecycle()
                LaunchedEffect(showTipHint) {
                    if (showTipHint) {
                        kotlinx.coroutines.delay(6000)
                        showTipHint = false
                    }
                }
                // 「从 Google 云盘导入」文件列表
                var driveImportLoading by remember { mutableStateOf(false) }
                var driveImportFiles by remember { mutableStateOf<List<com.ledger.app.data.drive.DriveRepository.DriveExportFile>?>(null) }
                // Drive 链路里被捕获的异常：以弹窗展示，不再闪退
                val driveError by viewModel.driveError.collectAsStateWithLifecycle()
                val clipboard = LocalClipboardManager.current

                // Google Drive 首次授权弹窗（系统账号页）
                val driveConsentLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.StartIntentSenderForResult()
                ) { result ->
                    viewModel.onDriveConsentResult(result.data)
                }
                val requestDrive: (IntentSender) -> Unit = { sender ->
                    runCatching {
                        driveConsentLauncher.launch(IntentSenderRequest.Builder(sender).build())
                    }
                }
                LaunchedEffect(Unit) {
                    viewModel.attachActivity(this@MainActivity)
                    viewModel.prepareDrive()
                }
                val pendingCategory: String? = null

                val exportLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.CreateDocument("*/*")
                ) { uri: Uri? ->
                    if (uri != null) {
                        val exportFormat = pendingExportFormat
                        val exportLabel = pendingExportLabel
                        viewModel.exportBills(uri, exportFormat, pendingExportStart, pendingExportEnd) { ok ->
                            val label = when (exportFormat) { 1 -> "Excel"; 2 -> "PDF"; else -> "CSV" }
                            Toast.makeText(context, I18n.tr(if (ok) "账单已导出为 $label" else "导出失败"), Toast.LENGTH_SHORT).show()
                            if (ok) showTipHint = true
                            if (ok) {
                                // 本地导出成功才扣 1 次；记下文件供自动/手动上传
                                viewModel.rememberExportedFile(uri, exportFormat, exportLabel)
                                if (viewModel.state.value.autoUploadExport) {
                                    viewModel.autoUploadLastExport(
                                        onConsent = requestDrive,
                                    ) { uploaded, name ->
                                        if (uploaded && name != null) {
                                            Toast.makeText(
                                                context,
                                                I18n.tr("已自动上传到网盘：%s").format(name),
                                                Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                val importLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.OpenDocument()
                ) { uri: Uri? ->
                    if (uri != null) {
                        Toast.makeText(context, I18n.tr("正在导入账单，请稍候…"), Toast.LENGTH_SHORT).show()
                        viewModel.importBills(uri) { count, error ->
                            if (error != null) {
                                Toast.makeText(context, I18n.tr(error), Toast.LENGTH_LONG).show()
                            } else {
                                Toast.makeText(context, I18n.tr("已导入 $count 笔账单"), Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }

                if (driveImportLoading) {
                    AlertDialog(
                        onDismissRequest = { },
                        containerColor = com.ledger.app.ui.theme.LedgerGlass.dialogSurface,
                        shape = RoundedCornerShape(24.dp),
                        title = { Text(I18n.tr("正在读取云盘目录"), color = com.ledger.app.ui.theme.Navy, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) },
                        text = { Text(I18n.tr("正在列出「记账本导出」里的账单文件…"), fontSize = 13.sp, color = com.ledger.app.ui.theme.Slate) },
                        confirmButton = { }
                    )
                }

                driveImportFiles?.let { files ->
                    AlertDialog(
                        onDismissRequest = { driveImportFiles = null },
                        containerColor = com.ledger.app.ui.theme.LedgerGlass.dialogSurface,
                        shape = RoundedCornerShape(24.dp),
                        title = { Text(I18n.tr("从 Google 云盘导入"), color = com.ledger.app.ui.theme.Navy, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) },
                        text = {
                            Column(
                                modifier = Modifier
                                    .heightIn(max = 420.dp)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                Text(
                                    I18n.tr("选择要导入的账单文件（按时间从新到旧）"),
                                    fontSize = 12.sp,
                                    color = com.ledger.app.ui.theme.Slate,
                                    lineHeight = 18.sp
                                )
                                Spacer(Modifier.height(10.dp))
                                files.forEach { file ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(com.ledger.app.ui.theme.AppBg)
                                            .clickable {
                                                driveImportFiles = null
                                                Toast.makeText(context, I18n.tr("正在从云盘导入，请稍候…"), Toast.LENGTH_SHORT).show()
                                                viewModel.importBillsFromDrive(file, onConsent = requestDrive) { count, error ->
                                                    if (error != null) {
                                                        Toast.makeText(context, I18n.tr(error), Toast.LENGTH_LONG).show()
                                                    } else {
                                                        Toast.makeText(context, I18n.tr("已导入 $count 笔账单"), Toast.LENGTH_SHORT).show()
                                                    }
                                                }
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                file.name,
                                                fontSize = 12.sp,
                                                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                                                color = com.ledger.app.ui.theme.Navy,
                                                maxLines = 2
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            val whenText = if (file.modifiedTime > 0L) SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA).format(Date(file.modifiedTime)) else ""
                                            val sizeText = if (file.size > 0L) " · ${String.format(Locale.CHINA, "%.1f KB", file.size / 1024.0)}" else ""
                                            Text(
                                                whenText + sizeText,
                                                fontSize = 10.sp,
                                                color = com.ledger.app.ui.theme.Slate
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { driveImportFiles = null }) {
                                Text(I18n.tr("取消"), color = com.ledger.app.ui.theme.Blue, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                            }
                        }
                    )
                }

                if (rateRefreshing) {
                    AlertDialog(
                        onDismissRequest = { },
                        containerColor = com.ledger.app.ui.theme.LedgerGlass.dialogSurface,
                        shape = RoundedCornerShape(24.dp),
                        title = { Text(I18n.tr("正在刷新汇率"), color = com.ledger.app.ui.theme.Navy, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) },
                        text = { Text(I18n.tr("已保存接口，正在拉取最新汇率…"), fontSize = 13.sp, color = com.ledger.app.ui.theme.Slate, lineHeight = 20.sp) },
                        confirmButton = { }
                    )
                }

                if (driveError != null) {
                    AlertDialog(
                        onDismissRequest = { viewModel.clearDriveError() },
                        containerColor = com.ledger.app.ui.theme.LedgerGlass.dialogSurface,
                        shape = RoundedCornerShape(24.dp),
                        title = {
                            Text(
                                I18n.tr("备份出错了（已拦截，未闪退）"),
                                color = com.ledger.app.ui.theme.Navy,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp
                            )
                        },
                        text = {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    I18n.tr("异常信息（可复制后发给开发者）："),
                                    fontSize = 11.sp,
                                    color = com.ledger.app.ui.theme.Slate
                                )
                                Spacer(Modifier.height(8.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 300.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFFF4F6FA))
                                        .padding(12.dp)
                                        .verticalScroll(rememberScrollState())
                                ) {
                                    Text(
                                        driveError.orEmpty(),
                                        fontSize = 11.sp,
                                        lineHeight = 16.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = com.ledger.app.ui.theme.Navy
                                    )
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                clipboard.setText(AnnotatedString(driveError.orEmpty()))
                                Toast.makeText(context, I18n.tr("已复制"), Toast.LENGTH_SHORT).show()
                            }) {
                                Text(I18n.tr("复制"), color = com.ledger.app.ui.theme.Blue)
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { viewModel.clearDriveError() }) {
                                Text(I18n.tr("关闭"), color = com.ledger.app.ui.theme.Slate)
                            }
                        }
                    )
                }

                restorePreview?.let { preview ->
                    AlertDialog(
                        onDismissRequest = { restorePreview = null },
                        containerColor = com.ledger.app.ui.theme.LedgerGlass.dialogSurface,
                        shape = RoundedCornerShape(24.dp),
                        title = {
                            Text(
                                I18n.tr("确认从云端恢复"),
                                color = com.ledger.app.ui.theme.Navy,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp
                            )
                        },
                        text = {
                            Column {
                                Text(
                                    I18n.tr("备份时间：%s").format(
                                        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA)
                                            .format(Date(preview.backupAt))
                                    ),
                                    fontSize = 13.sp,
                                    color = com.ledger.app.ui.theme.Navy
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    I18n.tr("包含 %1\$d 笔账单、%2\$d 个自定义货币").format(
                                        preview.transactionCount,
                                        preview.currencyCount
                                    ),
                                    fontSize = 13.sp,
                                    color = com.ledger.app.ui.theme.Slate
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    I18n.tr("恢复将覆盖当前本地账本数据，且无法撤销。确定继续吗？"),
                                    fontSize = 12.sp,
                                    color = Color(0xFFE86A6A),
                                    lineHeight = 18.sp
                                )
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                val target = preview
                                restorePreview = null
                                viewModel.applyRestore(target) { ok, count, message ->
                                    if (ok) {
                                        showTipHint = true
                                        Toast.makeText(
                                            context,
                                            I18n.tr("已恢复 %d 笔账单").format(count),
                                            Toast.LENGTH_LONG
                                        ).show()
                                    } else {
                                        Toast.makeText(
                                            context,
                                            I18n.tr("恢复失败，详情见弹窗"),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            }) {
                                Text(I18n.tr("确认恢复"), color = Color(0xFFE86A6A))
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { restorePreview = null }) {
                                Text(I18n.tr("取消"), color = com.ledger.app.ui.theme.Slate)
                            }
                        }
                    )
                }

                BackHandler(enabled = tab == BottomTab.ADD) {
                    tab = BottomTab.HOME
                }

                val monthLabel = SimpleDateFormat(
                    if (I18n.isChinese) "M月" else "MMM",
                    I18n.language.locale
                ).format(Date())
                val density = LocalDensity.current
                val navBarDp = with(density) { WindowInsets.navigationBars.getBottom(density).toDp() }
                val headerTitle = when (tab) {
                    BottomTab.HOME -> "${I18n.tr("记账本")} · $monthLabel"
                    BottomTab.STATS -> I18n.tr("统计")
                    BottomTab.CURRENCY -> I18n.tr("汇率")
                    BottomTab.PROFILE -> I18n.tr("我的")
                    BottomTab.ADD -> I18n.tr("记账")
                }
                var contentScrolled by remember { mutableStateOf(false) }
                LaunchedEffect(tab) { contentScrolled = false }
                val contentLayer = rememberGraphicsLayer()

                // 记账页从底部滑入/收回：0 = 完全展开，1 = 收在屏幕下方
                val addProgress by animateFloatAsState(
                    targetValue = if (tab == BottomTab.ADD) 0f else 1f,
                    animationSpec = tween(340, easing = FastOutSlowInEasing),
                    label = "addSheet"
                )

                val hazeState = remember { HazeState() }
                Box(modifier = Modifier.fillMaxSize().ledgerBackdrop()) {
                    // 整个页面是模糊源，列表与滚动内容会从顶部标题、底部导航后面穿过
                    Box(modifier = Modifier.fillMaxSize().hazeSource(hazeState)) {
                            // 页面直接铺在全局渐变上，不再套整页大圆角底板
                            if (tab != BottomTab.ADD) when (tab) {
                                BottomTab.HOME -> BillsStatsScreen(
                                    state = state,
                                    initialTab = 0,
                                    showTabSwitch = false,
                                    onSaveEdit = { original, title, amountText, note, category, type, occurredAt, quoteAmount ->
                                        viewModel.updateTransaction(
                                            id = original.id,
                                            title = title,
                                            note = note,
                                            amountText = amountText,
                                            currency = original.currency,
                                            type = type,
                                            category = category,
                                            occurredAt = occurredAt,
                                            quoteAmountText = quoteAmount
                                        ) {
                                            Toast.makeText(context, I18n.tr("已更新"), Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    onDelete = viewModel::deleteTransaction,
                                    onScrolledChange = { contentScrolled = it }
                                )
                                BottomTab.STATS -> BillsStatsScreen(
                                    state = state,
                                    initialTab = 1,
                                    showTabSwitch = false,
                                    onSaveEdit = { original, title, amountText, note, category, type, occurredAt, quoteAmount ->
                                        viewModel.updateTransaction(
                                            id = original.id, title = title, note = note,
                                            amountText = amountText, currency = original.currency,
                                            type = type, category = category, occurredAt = occurredAt,
                                            quoteAmountText = quoteAmount
                                        ) { Toast.makeText(context, I18n.tr("已更新"), Toast.LENGTH_SHORT).show() }
                                    },
                                    onDelete = viewModel::deleteTransaction,
                                    onScrolledChange = { contentScrolled = it },
                                    onBack = { tab = BottomTab.HOME }
                                )
                                BottomTab.CURRENCY -> CurrencyScreen(
                                    state = state,
                                    onRefresh = {
                                        viewModel.refreshRates { success, count, error ->
                                            if (success) {
                                                Toast.makeText(
                                                    context,
                                                    I18n.tr("汇率已更新，共 %d 种货币").format(count),
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            } else {
                                                Toast.makeText(
                                                    context,
                                                    I18n.tr("汇率刷新失败：%s").format(error ?: I18n.tr("未知错误")),
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            }
                                        }
                                    },
                                    onScrolledChange = { contentScrolled = it },
                                    onSelectCurrency = viewModel::setConverterCurrency,
                                )
                                BottomTab.PROFILE -> if (tipsOpen) TipsScreen(
                                    state = state,
                                    tip = tipState,
                                    onBack = { tipsOpen = false },
                                    onBuy = { productId -> viewModel.buyTip(productId) },
                                    onSimulate = { viewModel.simulateTip() },
                                    onDismissThanks = { viewModel.dismissTipThanks() },
                                    onDismissError = { viewModel.dismissTipError() }
                                ) else ProfileScreen(
                                    state = state,
                                    onOpenCurrency = { tab = BottomTab.CURRENCY },
                                    onScrolledChange = { contentScrolled = it },
                                    onExport = { format, startMillis, endMillis, label, toDrive ->
                                        if (toDrive) {
                                            // 直接生成并上传到「记账本导出/年/月」，不经过系统文件选择器
                                            Toast.makeText(context, I18n.tr("正在导出到 Google 云盘…"), Toast.LENGTH_SHORT).show()
                                            viewModel.exportBillsToDrive(
                                                format = format,
                                                startMillis = startMillis,
                                                endMillis = endMillis,
                                                label = label,
                                                onConsent = requestDrive
                                            ) { ok, name ->
                                                if (ok && name != null) {
                                                    Toast.makeText(
                                                        context,
                                                        I18n.tr("已保存到 Google 云盘：%s").format(name),
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                } else if (!ok && name != null && !name.contains("Drive 请求")) {
                                                    Toast.makeText(context, name, Toast.LENGTH_LONG).show()
                                                }
                                            }
                                        } else {
                                            pendingExportFormat = format
                                            pendingExportLabel = label
                                            pendingExportStart = startMillis
                                            pendingExportEnd = endMillis
                                            val ext = when (format) { 1 -> "xlsx"; 2 -> "pdf"; else -> "csv" }
                                            exportLauncher.launch("账单_${label}-${SimpleDateFormat("yyyyMMdd-HHmm", Locale.CHINA).format(Date())}.$ext")
                                        }
                                    },
                                    onSetAutoUpload = { enabled -> viewModel.setAutoUploadExport(enabled) },
                                    onRestoreFromDrive = {
                                        viewModel.fetchBackupForRestore(
                                            onConsent = requestDrive
                                        ) { preview, error ->
                                            if (preview != null) restorePreview = preview
                                            else if (error != null) {
                                                Toast.makeText(context, I18n.tr("读取云端备份失败，详情见弹窗"), Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    },
                                    onGoogleSignIn = {
                                        signingIn = true
                                        viewModel.signInWithGoogle(context) { ok, message ->
                                            signingIn = false
                                            val text = if (ok) "Google 账号登录成功" else (message ?: "登录失败")
                                            Toast.makeText(context, text, Toast.LENGTH_LONG).show()
                                        }
                                    },
                                    onOpenTips = {
                                        tipsOpen = true
                                        viewModel.loadTips()
                                    },
                                    onBackupNow = {
                                        viewModel.backupNow(onConsent = requestDrive) { ok, message ->
                                            if (ok) {
                                                Toast.makeText(context, I18n.tr("已备份到 Google Drive"), Toast.LENGTH_LONG).show()
                                            } else if (message != null && message.contains("正在备份")) {
                                                // 重复点击的轻提示；真实错误由 driveError 弹窗展示
                                                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    },
                                    onGoogleSignOut = {
                                        viewModel.signOutGoogle {
                                            Toast.makeText(context, "已退出 Google 账号", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    onImportFromDrive = {
                                        driveImportLoading = true
                                        viewModel.listDriveExports(onConsent = requestDrive) { files, error ->
                                            driveImportLoading = false
                                            if (files != null) {
                                                driveImportFiles = files
                                                if (files.isEmpty()) {
                                                    Toast.makeText(
                                                        context,
                                                        I18n.tr("云盘里还没有导出的账单，先导出一次并选择保存到云盘"),
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                }
                                            } else if (error != null) {
                                                Toast.makeText(context, I18n.tr("读取云盘目录失败，详情见弹窗"), Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    },
                                    onImport = {
                                        importLauncher.launch(
                                            arrayOf(
                                                "text/csv",
                                                "text/comma-separated-values",
                                                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                                                "application/octet-stream",
                                                "*/*"
                                            )
                                        )
                                    },
                                    onSaveRateApis = { apis ->
                                        rateRefreshing = true
                                        viewModel.saveRateApis(apis) { success, count, error ->
                                            rateRefreshing = false
                                            if (success) {
                                                Toast.makeText(
                                                    context,
                                                    I18n.tr("汇率已更新，共 %d 种货币").format(count),
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            } else {
                                                Toast.makeText(
                                                    context,
                                                    I18n.tr("汇率刷新失败：%s").format(error ?: I18n.tr("未知错误")),
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            }
                                        }
                                    },
                                    onTestRateApi = { api, callback -> viewModel.testRateApi(api, callback) },
                                    onClearAll = {
                                        viewModel.clearAllData {
                                            Toast.makeText(context, I18n.tr("已清空全部数据"), Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                )
                                BottomTab.ADD -> Unit
                            }
                    }

                    // 顶部渐进模糊：铺满整条屏幕宽度，从屏幕顶端 22dp 逐渐过渡到 0
                    // 统计页自带固定顶栏与周期筛选，不再叠加全局标题层
                    // 打赏页自带返回栏，隐藏全局大标题，避免压住返回按钮
                    if (tab != BottomTab.STATS && !tipsOpen) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .height(88.dp)
                                .hazeTopBar(hazeState)
                        ) {
                            // 贴近页面青蓝渐变的顶部渐隐层：内容滑到标题后面时被柔化遮住，标题保持清晰
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            0f to Color(0xFFEDF5FF).copy(alpha = 0.94f),
                                            0.72f to Color(0xFFEDF5FF).copy(alpha = 0.86f),
                                            1f to Color(0xFFEDF5FF).copy(alpha = 0f)
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .statusBarsPadding()
                                    .padding(start = 18.dp, end = 18.dp, top = 10.dp)
                            ) {
                                LedgerHeader(title = headerTitle)
                            }
                        }
                    }

                    // 底部渐进模糊：覆盖底部导航与手势条（登录弹层打开时隐藏）
                    if (!signingIn) {
                        // 底部渐进模糊：覆盖底部导航与手势条，越靠屏幕下沿越强
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(88.dp)
                                .hazeBottomBar(hazeState)
                        ) {
                            // 底部白色渐隐层：导航栏下方不再透出列表文字，边缘柔和过渡
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            0f to Color(0xFFF8FBFD).copy(alpha = 0f),
                                            0.5f to Color(0xFFF8FBFD).copy(alpha = 0.45f),
                                            1f to Color(0xFFF8FBFD).copy(alpha = 0.95f)
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = androidx.compose.foundation.layout.Arrangement.Bottom
                            ) {
                                BottomBar(
                                    selected = tab,
                                    onSelect = { tab = it },
                                    scrolled = contentScrolled,
                                    onAdd = { tab = BottomTab.ADD }
                                )
                                Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                            }
                        }
                    }

                    // 导出 / 恢复成功后的一条温和引导，6 秒自动消失，点击进入打赏页
                    if (showTipHint && !tipsOpen && !signingIn && tab != BottomTab.ADD) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(start = 28.dp, end = 28.dp, bottom = 104.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xE60F2A44))
                                .clickable {
                                    showTipHint = false
                                    tab = BottomTab.PROFILE
                                    tipsOpen = true
                                    viewModel.loadTips()
                                }
                                .padding(horizontal = 16.dp, vertical = 9.dp)
                        ) {
                            Text(
                                "觉得好用？欢迎请开发者喝杯咖啡 ☕",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                                        // 记账页覆盖整个界面，从下往上滑入；保存或返回时反向收回
                    if (tab == BottomTab.ADD || addProgress < 0.999f) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    translationY = addProgress * size.height
                                    alpha = 1f - addProgress * 0.08f
                                }
                                .ledgerBackdrop()
                                .statusBarsPadding()
                                .navigationBarsPadding()
                        ) {
                            AddScreen(
                                customCurrencies = state.customCurrencies,
                                initialCategory = pendingCategory,
                                onEditConsumed = { },
                                onBack = { tab = BottomTab.HOME },
                                cnyPerUnit = { code -> viewModel.cnyPerUnit(code, state.customCurrencies) },
                                onSave = { type: TransactionType, category: String, amount: String, currency: String, title: String, note: String, occurredAt: Long, dual: Boolean, quoteCurrency: String, quoteAmount: String, manualCnyPerUnit: Double ->
                                    viewModel.addTransaction(
                                        title = title,
                                        note = note,
                                        amountText = amount,
                                        currency = currency,
                                        type = type,
                                        category = category,
                                        occurredAt = occurredAt,
                                        dualCurrency = dual,
                                        quoteCurrency = quoteCurrency,
                                        quoteAmount = quoteAmount,
                                        manualCnyPerUnit = manualCnyPerUnit,
                                        onDone = {
                                            tab = BottomTab.HOME
                                            Toast.makeText(context, I18n.tr("已保存"), Toast.LENGTH_SHORT).show()
                                        },
                                        onFail = { message ->
                                            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                                        }
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
