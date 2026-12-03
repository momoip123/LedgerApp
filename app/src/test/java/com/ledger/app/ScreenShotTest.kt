package com.ledger.app

import com.ledger.app.ui.screens.home.EditTransactionDialog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import androidx.compose.ui.text.font.FontWeight
import com.ledger.app.ui.theme.Navy
import com.ledger.app.ui.theme.SurfaceWhite
import com.github.takahirom.roborazzi.captureRoboImage
import com.ledger.app.data.local.TransactionEntity
import com.ledger.app.data.model.TransactionType
import com.ledger.app.data.repository.RateState
import com.ledger.app.ui.LedgerState
import com.ledger.app.ui.i18n.AppLanguage
import com.ledger.app.ui.i18n.I18n
import com.ledger.app.ui.MonthStats
import com.ledger.app.ui.components.BottomBar
import com.ledger.app.ui.components.BottomTab
import androidx.compose.foundation.layout.statusBarsPadding
import com.ledger.app.ui.components.LedgerHeader
import com.ledger.app.ui.components.TopContentInset
import com.ledger.app.ui.screens.add.AddScreen
import com.ledger.app.ui.screens.bills.BillsStatsScreen
import com.ledger.app.ui.screens.currency.CurrencyScreen
import com.ledger.app.ui.screens.home.HomeScreen
import com.ledger.app.data.model.RateApiEndpoint
import com.ledger.app.ui.screens.profile.ProfileScreen
import com.ledger.app.ui.screens.profile.RateApiDialog
import com.ledger.app.ui.screens.stats.StatsScreen
import com.ledger.app.ui.theme.AppBg
import com.ledger.app.ui.theme.ledgerBackdrop
import com.ledger.app.ui.theme.LedgerTheme
import com.ledger.app.ui.glass.GlassDesignPreview
import com.ledger.app.ui.glass.StickyGlassHeader
import com.ledger.app.ui.glass.StickyHeaderPreview
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w411dp-h891dp-xxhdpi")
class ScreenShotTest {
    @Before
    fun resetLanguage() {
        I18n.set(androidx.test.core.app.ApplicationProvider.getApplicationContext(), AppLanguage.ZH)
    }


    @get:Rule
    val compose = createComposeRule()

    private fun sampleState(): LedgerState {
        val now = Calendar.getInstance()
        fun at(dayOffset: Int, hour: Int, min: Int): Long = (now.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, dayOffset)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, min)
        }.timeInMillis
        val items = listOf(
            TransactionEntity(id = 1, title = "午餐 · 公司楼下", amountMinor = 3800, currency = "CNY", cnyPerUnit = 1.0, cnyCents = 3800, type = "EXPENSE", category = "餐饮", occurredAt = at(0, 12, 24)),
            TransactionEntity(id = 2, title = "地铁通勤", amountMinor = 600, currency = "CNY", cnyPerUnit = 1.0, cnyCents = 600, type = "EXPENSE", category = "交通", occurredAt = at(0, 8, 12)),
            TransactionEntity(id = 3, title = "月度工资", amountMinor = 1820000, currency = "CNY", cnyPerUnit = 1.0, cnyCents = 1820000, type = "INCOME", category = "收入", occurredAt = at(-10, 9, 0)),
            TransactionEntity(id = 4, title = "超市采购", amountMinor = 28600, currency = "CNY", cnyPerUnit = 1.0, cnyCents = 28600, type = "EXPENSE", category = "购物", occurredAt = at(-1, 19, 40)),
            TransactionEntity(id = 5, title = "电影票", amountMinor = 7800, currency = "CNY", cnyPerUnit = 1.0, cnyCents = 7800, type = "EXPENSE", category = "娱乐", occurredAt = at(-1, 18, 5)),
            TransactionEntity(id = 6, title = "房租", amountMinor = 420000, currency = "CNY", cnyPerUnit = 1.0, cnyCents = 420000, type = "EXPENSE", category = "住房", occurredAt = at(-6, 10, 0)),
            TransactionEntity(id = 7, title = "香港咖啡", amountMinor = 10000, currency = "HKD", cnyPerUnit = 0.93, cnyCents = 9300, type = "EXPENSE", category = "餐饮", occurredAt = at(-2, 15, 30), dualCurrency = true)
        )
        val expense = items.filter { it.type == "EXPENSE" }.sumOf { it.cnyCents }
        return LedgerState(
            transactions = items,
            month = MonthStats(expenseCents = expense, incomeCents = 1820000, lastMonthExpenseCents = 1180000),
            categoryTotals = mapOf("餐饮" to 3800L, "交通" to 600L, "购物" to 28600L, "住房" to 420000L, "娱乐" to 7800L),
            trend = listOf("6月" to 0L, "7月" to 320000L, "8月" to 460000L, "9月" to 210000L, "10月" to 1180000L, "11月" to expense)
                .map { com.ledger.app.ui.DailyTrendPoint(it.first, it.second) },
            rates = RateState(rates = mapOf("CNY" to 1.0, "USD" to 0.138, "EUR" to 0.127, "JPY" to 20.68, "GBP" to 0.108, "HKD" to 1.07), updatedAt = System.currentTimeMillis(), online = true)
        )
    }

    @Composable
    private fun Shell(tab: BottomTab, scrolled: Boolean = true, content: @Composable () -> Unit) {
        Box(Modifier.fillMaxSize().ledgerBackdrop()) {
            Box(Modifier.fillMaxSize()) { content() }
            Column(Modifier.align(androidx.compose.ui.Alignment.BottomCenter).fillMaxWidth()) {
                BottomBar(tab, {}, scrolled)
            }
            StickyGlassHeader(activated = scrolled, parentBlurred = true) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                    LedgerHeader("11月")
                }
            }
        }
    }

    @Test
    fun bottomBarPreview() {
        compose.setContent {
            LedgerTheme {
                Box(Modifier.fillMaxSize().ledgerBackdrop()) {
                    Box(Modifier.align(androidx.compose.ui.Alignment.BottomCenter).fillMaxWidth()) {
                        BottomBar(BottomTab.HOME, {}, false)
                    }
                }
            }
        }
        compose.onRoot().captureRoboImage("app/build/outputs/screenshots/31-bottom-bar.png")
    }

    @Test
    fun home() {
        compose.setContent { LedgerTheme { Shell(BottomTab.HOME) { HomeScreen(sampleState(), {}, {}, { _, _, _, _, _, _, _, _ -> }) } } }
        compose.onRoot().captureRoboImage("app/build/outputs/screenshots/01-home.png")
    }

    @Test
    fun homeTop() {
        compose.setContent { LedgerTheme { Shell(BottomTab.HOME, scrolled = false) { HomeScreen(sampleState(), {}, {}, { _, _, _, _, _, _, _, _ -> }) } } }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("app/build/outputs/screenshots/01-home-top.png")
    }





    @Test
    fun homeTw() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        I18n.set(ctx, AppLanguage.ZH_TW)
        compose.setContent { LedgerTheme { Shell(BottomTab.HOME) { HomeScreen(sampleState(), {}, {}, { _, _, _, _, _, _, _, _ -> }) } } }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("app/build/outputs/screenshots/13-home-tw.png")
        I18n.set(ctx, AppLanguage.ZH)
    }



    @Test
    fun addMultiCurrencyPreview() {
        compose.setContent {
            LedgerTheme {
                Box(Modifier.fillMaxSize().ledgerBackdrop().statusBarsPadding()) {
                    AddScreen(emptyList(), null, {}, {}, { code ->
                            when (code) {
                                "HKD" -> 0.93
                                "USD" -> 7.2
                                "EUR" -> 7.8
                                else -> 1.0
                            }
                        }, { _, _, _, _, _, _, _, _, _, _, _ -> })
                }
            }
        }
        compose.onNodeWithText("外币记账").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("add-primary-amount").performTextInput("100")
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("app/build/outputs/screenshots/15-add-multi.png")
        compose.onRoot().captureRoboImage("app/build/outputs/screenshots/61-add-auto-foreign.png")
        compose.onNodeWithTag("add-foreign-amount").performTextReplacement("12.50")
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("app/build/outputs/screenshots/60-add-foreign.png")
        compose.onNodeWithTag("add-primary-amount").performTextReplacement("")
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("app/build/outputs/screenshots/62-add-foreign-cleared.png")
    }


    @Test
    fun addManualRate() {
        // 没配汇率接口：所有外币汇率都拿不到，应出现手动填写汇率入口
        compose.setContent {
            LedgerTheme {
                Box(Modifier.fillMaxSize().ledgerBackdrop().statusBarsPadding()) {
                    AddScreen(emptyList(), null, {}, {}, { if (it == "CNY") 1.0 else 0.0 },
                        { _, _, _, _, _, _, _, _, _, _, _ -> }, initialCurrency = "USD")
                }
            }
        }
        compose.onNodeWithTag("add-primary-amount").performTextInput("100")
        compose.waitForIdle()
        compose.onNodeWithTag("add-manual-rate").performTextInput("7.20")
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("app/build/outputs/screenshots/71-add-manual-rate.png")
    }

    @Test
    fun currencyGrid() {
        compose.setContent {
            LedgerTheme {
                Column(Modifier.fillMaxSize().background(SurfaceWhite).padding(14.dp)) {
                    Text("选择货币", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Navy)
                    Spacer(Modifier.height(12.dp))
                    com.ledger.app.ui.components.CurrencyGridContent(emptyList(), "USD", {}, Modifier.height(700.dp))
                }
            }
        }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("app/build/outputs/screenshots/09-currency-grid.png")
    }







    @Test
    fun bills() {
        compose.setContent { LedgerTheme { Shell(BottomTab.STATS) { BillsStatsScreen(sampleState(), { _, _, _, _, _, _, _, _ -> }, {}) } } }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("app/build/outputs/screenshots/12-bills.png")
    }

    @Test
    fun billsOnly() {
        compose.setContent {
            LedgerTheme {
                Shell(BottomTab.HOME) {
                    BillsStatsScreen(sampleState(), { _, _, _, _, _, _, _, _ -> }, {}, initialTab = 0, showTabSwitch = false)
                }
            }
        }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("app/build/outputs/screenshots/12-bills-only.png")
    }

    @Test
    fun add() {
        compose.setContent {
            LedgerTheme {
                Box(Modifier.fillMaxSize().ledgerBackdrop().statusBarsPadding()) {
                    AddScreen(emptyList(), null, {}, {}, { 1.0 }, { _, _, _, _, _, _, _, _, _, _, _ -> })
                }
            }
        }
        compose.onRoot().captureRoboImage("app/build/outputs/screenshots/02-add.png")
    }



    @Test
    fun billSwipeSecondClosesFirst() {
        compose.setContent {
            LedgerTheme {
                Shell(BottomTab.STATS) {
                    BillsStatsScreen(sampleState(), { _, _, _, _, _, _, _, _ -> }, {})
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("bill-row-6").performTouchInput { swipeLeft() }
        compose.waitForIdle()
        compose.onNodeWithTag("bill-row-1").performTouchInput { swipeLeft() }
        compose.waitForIdle()
        compose.onAllNodes(isRoot()).onFirst().captureRoboImage("app/build/outputs/screenshots/39-bill-second-open.png")
    }

    @Test
    fun billSwipeDelete() {
        compose.setContent {
            LedgerTheme {
                Shell(BottomTab.STATS) {
                    BillsStatsScreen(sampleState(), { _, _, _, _, _, _, _, _ -> }, {})
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("bill-row-6").performTouchInput { swipeLeft() }
        compose.waitForIdle()
        compose.onAllNodes(isRoot()).onFirst().captureRoboImage("app/build/outputs/screenshots/36-bill-swipe.png")
        compose.onNodeWithText("删除").performClick()
        compose.waitForIdle()
        compose.onAllNodes(isRoot()).onFirst().captureRoboImage("app/build/outputs/screenshots/38-bill-delete-stay.png")
        compose.onAllNodes(isRoot()).onLast().captureRoboImage("app/build/outputs/screenshots/37-bill-delete-confirm.png")
    }

    @Test
    fun statsEnglish() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        I18n.set(ctx, AppLanguage.EN)
        compose.setContent {
            LedgerTheme {
                Box(Modifier.fillMaxSize().ledgerBackdrop()) {
                    StatsScreen(sampleState())
                    Column(Modifier.align(androidx.compose.ui.Alignment.BottomCenter).fillMaxWidth()) {
                        BottomBar(BottomTab.STATS, {}, true)
                    }
                }
            }
        }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("app/build/outputs/screenshots/50-stats-english.png")
        I18n.set(ctx, AppLanguage.ZH)
    }

    @Test
    fun stats() {
        compose.setContent {
            LedgerTheme {
                Box(Modifier.fillMaxSize().ledgerBackdrop()) {
                    StatsScreen(sampleState())
                    Column(Modifier.align(androidx.compose.ui.Alignment.BottomCenter).fillMaxWidth()) {
                        BottomBar(BottomTab.STATS, {}, true)
                    }
                }
            }
        }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("app/build/outputs/screenshots/03-stats.png")
    }

    @Test
    fun customRangeDialog() {
        compose.setContent {
            LedgerTheme {
                Box(Modifier.fillMaxSize().ledgerBackdrop()) {
                    StatsScreen(sampleState())
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("自定义").performClick()
        compose.waitForIdle()
        compose.onAllNodes(isRoot()).onLast().captureRoboImage("app/build/outputs/screenshots/52-custom-range.png")
    }

    @Test
    fun dateRangeFields() {
        compose.setContent {
            LedgerTheme {
                Box(Modifier.fillMaxSize().ledgerBackdrop()) {
                    StatsScreen(sampleState())
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("自定义").performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("选择日期范围").performClick()
        compose.waitForIdle()
        compose.onAllNodes(isRoot()).onLast().captureRoboImage("app/build/outputs/screenshots/53-date-fields.png")
    }

    @Test
    fun statsCompareByPeriod() {
        compose.setContent {
            LedgerTheme {
                Box(Modifier.fillMaxSize().ledgerBackdrop()) {
                    StatsScreen(sampleState())
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("周报").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("stats-list").performScrollToNode(hasText("周对比", substring = true))
        compose.waitForIdle()
        compose.onAllNodes(isRoot()).onLast().captureRoboImage("app/build/outputs/screenshots/63-compare-week.png")
        compose.onNodeWithText("年报").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("stats-list").performScrollToNode(hasText("年对比", substring = true))
        compose.waitForIdle()
        compose.onAllNodes(isRoot()).onLast().captureRoboImage("app/build/outputs/screenshots/64-compare-year.png")
        compose.onNodeWithText("自定义").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("stats-list").performScrollToNode(hasText("对比", substring = true))
        compose.waitForIdle()
        compose.onAllNodes(isRoot()).onLast().captureRoboImage("app/build/outputs/screenshots/65-compare-custom.png")
    }

    @Test
    fun statsWeekPrev() {
        compose.setContent {
            LedgerTheme {
                Box(Modifier.fillMaxSize().ledgerBackdrop()) {
                    StatsScreen(sampleState())
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("周报").performClick()
        compose.waitForIdle()
        compose.onAllNodes(isRoot()).onLast().captureRoboImage("app/build/outputs/screenshots/54-week-pill.png")
        compose.onNodeWithTag("stats-date-pill").performClick()
        compose.waitForIdle()
        compose.onAllNodes(isRoot()).onLast().captureRoboImage("app/build/outputs/screenshots/54-week-picker.png")
    }

    @Test
    fun statsMonthPrev() {
        compose.setContent {
            LedgerTheme {
                Box(Modifier.fillMaxSize().ledgerBackdrop()) {
                    StatsScreen(sampleState())
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("月报").performClick()
        compose.waitForIdle()
        compose.onAllNodes(isRoot()).onLast().captureRoboImage("app/build/outputs/screenshots/55-month-pill.png")
        compose.onNodeWithTag("stats-date-pill").performClick()
        compose.waitForIdle()
        compose.onAllNodes(isRoot()).onLast().captureRoboImage("app/build/outputs/screenshots/55-month-picker.png")
    }

    @Test
    fun exportPeriodDialog() {
        compose.setContent {
            LedgerTheme { Shell(BottomTab.PROFILE) { ProfileScreen(sampleState(), {}, { _, _, _ -> }, {}) } }
        }
        compose.waitForIdle()
        compose.onNodeWithText("导出账单").performClick()
        compose.waitForIdle()
        compose.onAllNodes(isRoot()).onLast().captureRoboImage("app/build/outputs/screenshots/56-export-period.png")
    }

    @Test
    fun exportDatePicker() {
        compose.setContent {
            LedgerTheme { Shell(BottomTab.PROFILE) { ProfileScreen(sampleState(), {}, { _, _, _ -> }, {}) } }
        }
        compose.waitForIdle()
        compose.onNodeWithText("导出账单").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("export-date-pill").performClick()
        compose.waitForIdle()
        compose.onAllNodes(isRoot()).onLast().captureRoboImage("app/build/outputs/screenshots/58-export-picker.png")
    }

    @Test
    fun exportCustomDialog() {
        compose.setContent {
            LedgerTheme { Shell(BottomTab.PROFILE) { ProfileScreen(sampleState(), {}, { _, _, _ -> }, {}) } }
        }
        compose.waitForIdle()
        compose.onNodeWithText("导出账单").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("自定义").performClick()
        compose.waitForIdle()
        compose.onAllNodes(isRoot()).onLast().captureRoboImage("app/build/outputs/screenshots/57-export-custom.png")
    }

    @Test
    fun reportLower() {
        compose.setContent {
            LedgerTheme {
                Box(Modifier.fillMaxSize().ledgerBackdrop()) {
                    StatsScreen(sampleState())
                }
            }
        }
        compose.waitForIdle()
        compose.onNode(hasScrollAction()).performScrollToIndex(3)
        compose.onRoot().captureRoboImage("app/build/outputs/screenshots/03-stats-lower.png")
    }

    @Test
    fun categorySelection() {
        compose.setContent {
            LedgerTheme {
                Box(Modifier.fillMaxSize().ledgerBackdrop()) { StatsScreen(sampleState()) }
            }
        }
        compose.waitForIdle()
        compose.onNode(hasScrollAction()).performScrollToIndex(1)
        compose.waitForIdle()
        compose.onAllNodesWithText("餐饮").onFirst().performClick()
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("app/build/outputs/screenshots/34-category-selected.png")
    }

    @Test
    fun barSelection() {
        compose.setContent {
            LedgerTheme {
                Box(Modifier.fillMaxSize().ledgerBackdrop()) { StatsScreen(sampleState()) }
            }
        }
        compose.waitForIdle()
        compose.onNode(hasScrollAction()).performScrollToIndex(3)
        compose.waitForIdle()
        compose.onAllNodesWithText("9月").onFirst().performClick()
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("app/build/outputs/screenshots/35-bar-selected.png")
    }

    @Test
    fun transactionDetailDialog() {
        compose.setContent {
            LedgerTheme {
                Box(Modifier.fillMaxSize().ledgerBackdrop()) {
                    StatsScreen(sampleState())
                }
            }
        }
        compose.waitForIdle()
        compose.onAllNodesWithText("查看明细 ›").onFirst().performClick()
        compose.waitForIdle()
        compose.onAllNodes(isRoot()).onLast().captureRoboImage("app/build/outputs/screenshots/33-detail-dialog.png")
    }

    @Test
    fun currency() {
        compose.setContent { LedgerTheme { Shell(BottomTab.CURRENCY) { CurrencyScreen(sampleState(), {}, {}, {}) } } }
        compose.onRoot().captureRoboImage("app/build/outputs/screenshots/04-currency.png")
    }


    @Test
    fun currencyAmount() {
        compose.setContent {
            LedgerTheme {
                Box(Modifier.fillMaxSize().ledgerBackdrop()) {
                    CurrencyScreen(sampleState(), {}, {}, {})
                }
            }
        }
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).performTextReplacement("100")
        compose.waitForIdle()
        compose.onAllNodes(isRoot()).onFirst().captureRoboImage("app/build/outputs/screenshots/41-currency-amount.png")
    }

    @Test
    fun profile() {
        compose.setContent { LedgerTheme { Shell(BottomTab.PROFILE) { ProfileScreen(sampleState(), {}, { _, _, _ -> }, {}) } } }
        compose.onRoot().captureRoboImage("app/build/outputs/screenshots/05-profile.png")
    }

    @Test
    fun importPdfDialog() {
        compose.setContent { LedgerTheme { Shell(BottomTab.PROFILE) { ProfileScreen(sampleState(), {}, { _, _, _ -> }, {}) } } }
        compose.waitForIdle()
        compose.onNodeWithText("导入账单").performClick()
        compose.waitForIdle()
        compose.onAllNodes(isRoot()).onLast().captureRoboImage("app/build/outputs/screenshots/59-import-pdf.png")
    }


    @Test
    fun profileCustomCurrencyDialog() {
        val state = sampleState().copy(
            customCurrencies = listOf(
                com.ledger.app.data.model.CurrencyInfo("XAU", "Au", "黄金", 5200.0, true)
            )
        )
        compose.setContent { LedgerTheme { Shell(BottomTab.PROFILE) { ProfileScreen(state, {}, { _, _, _ -> }, {}) } } }
        compose.waitForIdle()
        compose.onNodeWithText("自定义货币管理").performClick()
        compose.waitForIdle()
        compose.onAllNodes(isRoot()).onLast().captureRoboImage("app/build/outputs/screenshots/70-custom-currency.png")
    }

    @Test
    fun glassDesignPreview() {
        compose.setContent { LedgerTheme { GlassDesignPreview() } }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("app/build/outputs/screenshots/27-glass-design.png")
    }

    @Test
    fun stickyHeaderTop() {
        compose.setContent { LedgerTheme { StickyHeaderPreview(scrolled = false) } }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("app/build/outputs/screenshots/28-sticky-header-top.png")
    }

    @Test
    fun stickyHeaderScrolled() {
        compose.setContent { LedgerTheme { StickyHeaderPreview(scrolled = true) } }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("app/build/outputs/screenshots/28-sticky-header-scrolled.png")
    }

    @Test
    fun currencyHkd() {
        compose.setContent {
            LedgerTheme {
                Box(Modifier.fillMaxSize().ledgerBackdrop()) {
                    val state = sampleState().copy(converterCurrency = "CNY")
                    // 汇率页现在只展示拿得到汇率的币种，补一条长名称币种用于长卡片截图
                    CurrencyScreen(
                        state.copy(rates = state.rates.copy(rates = state.rates.rates + ("CDF" to 0.00032))),
                        {}, {}, {}
                    )
                }
            }
        }
        compose.waitForIdle()
        compose.onAllNodes(isRoot()).onFirst().captureRoboImage("app/build/outputs/screenshots/43-currency-hkd.png")
    }

    @Test
    fun portugueseProfile() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        I18n.set(ctx, AppLanguage.PT_BR)
        compose.setContent { LedgerTheme { Shell(BottomTab.PROFILE) { ProfileScreen(sampleState(), {}, { _, _, _ -> }, {}) } } }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("app/build/outputs/screenshots/49-portuguese-profile.png")
        I18n.set(ctx, AppLanguage.ZH)
    }

    @Test
    fun editLongValueLayout() {
        val longText = "全款交易：日本新款sanx角落生物系列限定毛绒玩偶套装"
        compose.setContent {
            LedgerTheme {
                EditTransactionDialog(
                    item = com.ledger.app.data.local.TransactionEntity(
                        id = 998,
                        title = "1688平台商家",
                        note = longText,
                        amountMinor = 330,
                        currency = "CNY",
                        cnyPerUnit = 1.0,
                        cnyCents = 330,
                        type = "EXPENSE",
                        category = "购物",
                        occurredAt = 1760889600000L
                    ),
                    symbol = "¥",
                    currencyName = "人民币",
                    onDismiss = {},
                    onSave = { _, _, _, _, _, _, _ -> }
                )
            }
        }
        compose.waitForIdle()
        compose.onAllNodes(isRoot()).onLast().captureRoboImage("app/build/outputs/screenshots/69-edit-long-value.png")
    }

    @Test
    fun clearAllDialogEnglish() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        I18n.set(ctx, AppLanguage.EN)
        compose.setContent { LedgerTheme { Shell(BottomTab.PROFILE) { ProfileScreen(sampleState(), {}, { _, _, _ -> }, {}) } } }
        compose.waitForIdle()
        compose.onNodeWithTag("profile-scroll").performScrollToNode(hasText("Clear all data"))
        compose.onNodeWithText("Clear all data").performClick()
        compose.waitForIdle()
        compose.onAllNodes(isRoot()).onLast().captureRoboImage("app/build/outputs/screenshots/66-clear-all-english.png")
        I18n.set(ctx, AppLanguage.ZH)
    }

    @Test
    fun clearAllDialogArabic() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        I18n.set(ctx, AppLanguage.AR)
        compose.setContent { LedgerTheme { Shell(BottomTab.PROFILE) { ProfileScreen(sampleState(), {}, { _, _, _ -> }, {}) } } }
        compose.waitForIdle()
        compose.onNodeWithTag("profile-scroll").performScrollToNode(hasText("حذف جميع البيانات"))
        compose.onNodeWithText("حذف جميع البيانات").performClick()
        compose.waitForIdle()
        compose.onAllNodes(isRoot()).onLast().captureRoboImage("app/build/outputs/screenshots/67-clear-all-arabic.png")
        I18n.set(ctx, AppLanguage.ZH)
    }

    @Test
    fun arabicHome() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        I18n.set(ctx, AppLanguage.AR)
        compose.setContent { LedgerTheme { Shell(BottomTab.HOME) { HomeScreen(sampleState(), {}, {}, { _, _, _, _, _, _, _, _ -> }) } } }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("app/build/outputs/screenshots/48-arabic-home.png")
        I18n.set(ctx, AppLanguage.ZH)
    }

    @Test
    fun languageDialog() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        compose.setContent {
            LedgerTheme {
                com.ledger.app.ui.components.LanguageDialog(context = ctx, onDismiss = {})
            }
        }
        compose.waitForIdle()
        compose.onAllNodes(isRoot()).onLast().captureRoboImage("app/build/outputs/screenshots/47-language-dialog.png")
    }

    @Test
    fun rateApiDialog() {
        compose.setContent {
            LedgerTheme {
                RateApiDialog(
                    initialApis = listOf(
                        RateApiEndpoint("a", "主接口", "https://open.er-api.com/v6/latest/CNY"),
                        RateApiEndpoint("b", "备用接口", "https://api.exchangerate-api.com/v4/latest/CNY", "demo")
                    ),
                    onSave = {},
                    onTest = { _, _ -> },
                    onDismiss = {}
                )
            }
        }
        compose.waitForIdle()
        compose.onAllNodes(isRoot()).onLast().captureRoboImage("app/build/outputs/screenshots/42-rate-api.png")
    }


    @Test
    fun currencyLongCard() {
        compose.setContent {
            LedgerTheme {
                Box(Modifier.fillMaxSize().ledgerBackdrop()) {
                    val state = sampleState().copy(converterCurrency = "CNY")
                    // 汇率页现在只展示拿得到汇率的币种，补一条长名称币种用于长卡片截图
                    CurrencyScreen(
                        state.copy(rates = state.rates.copy(rates = state.rates.rates + ("CDF" to 0.00032))),
                        {}, {}, {}
                    )
                }
            }
        }
        compose.waitForIdle()
        compose.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("刚果法郎", substring = true))
        compose.waitForIdle()
        compose.onAllNodes(isRoot()).onFirst().captureRoboImage("app/build/outputs/screenshots/44-currency-long.png")
    }


    @Test
    fun koreanCurrency() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        I18n.set(ctx, AppLanguage.KO)
        compose.setContent {
            LedgerTheme { Shell(BottomTab.CURRENCY) { CurrencyScreen(sampleState(), {}, {}, {}) } }
        }
        compose.waitForIdle()
        compose.onAllNodes(isRoot()).onFirst().captureRoboImage("app/build/outputs/screenshots/46-korean-currency.png")
        I18n.set(ctx, AppLanguage.ZH)
    }

    @Test
    fun germanCurrency() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        I18n.set(ctx, AppLanguage.DE)
        compose.setContent {
            LedgerTheme { Shell(BottomTab.CURRENCY) { CurrencyScreen(sampleState(), {}, {}, {}) } }
        }
        compose.waitForIdle()
        compose.onAllNodes(isRoot()).onFirst().captureRoboImage("app/build/outputs/screenshots/51-german-currency.png")
        I18n.set(ctx, AppLanguage.ZH)
    }

    @Test
    fun englishCurrency() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        I18n.set(ctx, AppLanguage.EN)
        compose.setContent {
            LedgerTheme { Shell(BottomTab.CURRENCY) { CurrencyScreen(sampleState(), {}, {}, {}) } }
        }
        compose.waitForIdle()
        compose.onAllNodes(isRoot()).onFirst().captureRoboImage("app/build/outputs/screenshots/45-english-currency.png")
        I18n.set(ctx, AppLanguage.ZH)
    }
}
