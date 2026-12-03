package com.ledger.app

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import com.github.takahirom.roborazzi.captureRoboImage
import com.ledger.app.data.local.TransactionEntity
import com.ledger.app.ui.screens.home.EditTransactionDialog
import com.ledger.app.ui.components.LanguageDialog
import com.ledger.app.ui.components.LedgerDatePickerDialog
import com.ledger.app.ui.components.LedgerDateRangePickerDialog
import androidx.test.core.app.ApplicationProvider
import com.ledger.app.ui.theme.LedgerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w411dp-h891dp-xxhdpi")
class DialogPreviewTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun editDialog() {
        val item = TransactionEntity(
            id = 1L,
            title = "餐饮",
            amountMinor = 5800,
            currency = "CNY",
            cnyPerUnit = 1.0,
            cnyCents = 5800,
            type = "EXPENSE",
            category = "餐饮",
            note = "",
            occurredAt = System.currentTimeMillis(),
            dualCurrency = false
        )
        compose.setContent {
            LedgerTheme {
                EditTransactionDialog(item, "¥", "人民币", onDismiss = {}, onSave = { _, _, _, _, _, _, _ -> })
            }
        }
        compose.waitForIdle()
        compose.onNode(isDialog()).captureRoboImage("app/app/build/outputs/screenshots/20-edit-dialog.png")
    }


    @Test
    fun editIncomeDialog() {
        val item = TransactionEntity(
            id = 2L,
            title = "工资",
            amountMinor = 120000,
            currency = "CNY",
            cnyPerUnit = 1.0,
            cnyCents = 120000,
            type = "INCOME",
            category = "职业收入",
            note = "",
            occurredAt = System.currentTimeMillis(),
            dualCurrency = false
        )
        compose.setContent {
            LedgerTheme {
                EditTransactionDialog(item, "¥", "人民币", onDismiss = {}, onSave = { _, _, _, _, _, _, _ -> })
            }
        }
        compose.waitForIdle()
        compose.onNode(isDialog()).captureRoboImage("app/app/build/outputs/screenshots/21-edit-income-dialog.png")
    }


    @Test
    fun editSubCategoryDialog() {
        val item = TransactionEntity(
            id = 3L,
            title = "午餐",
            amountMinor = 3800,
            currency = "CNY",
            cnyPerUnit = 1.0,
            cnyCents = 3800,
            type = "EXPENSE",
            category = "餐饮 · 午餐",
            note = "",
            occurredAt = System.currentTimeMillis(),
            dualCurrency = false
        )
        compose.setContent {
            LedgerTheme {
                EditTransactionDialog(item, "¥", "人民币", onDismiss = {}, onSave = { _, _, _, _, _, _, _ -> })
            }
        }
        compose.onNodeWithText("餐饮").performClick()
        compose.waitForIdle()
        compose.onAllNodes(isDialog()).onLast().captureRoboImage("app/app/build/outputs/screenshots/22-edit-subcategory.png")
    }


    @Test
    fun ledgerDatePicker() {
        val millis = java.util.Calendar.getInstance().apply {
            clear()
            set(2026, java.util.Calendar.DECEMBER, 1)
        }.timeInMillis
        compose.setContent {
            LedgerTheme {
                LedgerDatePickerDialog(millis, onDismiss = {}, onConfirm = {})
            }
        }
        compose.waitForIdle()
        compose.onNode(isDialog()).captureRoboImage("app/app/build/outputs/screenshots/23-date-picker.png")
    }

    @Test
    fun ledgerRangePicker() {
        val start = java.util.Calendar.getInstance().apply {
            clear()
            set(2026, java.util.Calendar.NOVEMBER, 2)
        }.timeInMillis
        val end = java.util.Calendar.getInstance().apply {
            clear()
            set(2026, java.util.Calendar.DECEMBER, 1)
        }.timeInMillis
        compose.setContent {
            LedgerTheme {
                LedgerDateRangePickerDialog(start, end, onDismiss = {}, onConfirm = { _, _ -> })
            }
        }
        compose.waitForIdle()
        compose.onAllNodesWithText("2").onFirst().performClick()
        compose.waitForIdle()
        compose.onNode(isDialog()).captureRoboImage("app/app/build/outputs/screenshots/24-date-range-start.png")
        compose.onAllNodesWithText("1").onLast().performClick()
        compose.waitForIdle()
        compose.onNode(isDialog()).captureRoboImage("app/app/build/outputs/screenshots/24-date-range.png")
    }


    @Test
    fun ledgerDatePickerMonthNav() {
        val millis = java.util.Calendar.getInstance().apply {
            clear()
            set(2027, java.util.Calendar.MARCH, 12)
        }.timeInMillis
        compose.setContent {
            LedgerTheme {
                LedgerDatePickerDialog(millis, onDismiss = {}, onConfirm = {})
            }
        }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("下一月").performClick()
        compose.waitForIdle()
        compose.onNode(isDialog()).captureRoboImage("app/app/build/outputs/screenshots/25-date-next-month.png")
    }

    @Test
    fun languageDialog() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        compose.setContent { LedgerTheme { LanguageDialog(context = context, onDismiss = {}) } }
        compose.waitForIdle()
        compose.onNode(isDialog()).captureRoboImage("app/app/build/outputs/screenshots/21-language-dialog.png")
    }
}
