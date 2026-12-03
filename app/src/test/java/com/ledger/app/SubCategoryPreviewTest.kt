package com.ledger.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import com.ledger.app.ui.i18n.AppLanguage
import com.ledger.app.ui.i18n.I18n
import com.ledger.app.ui.screens.add.AddScreen
import com.ledger.app.ui.theme.AppBg
import com.ledger.app.ui.theme.LedgerTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], qualifiers = "w411dp-h891dp-xxhdpi")
class SubCategoryPreviewTest {
    @Before
    fun resetLanguage() {
        I18n.set(androidx.test.core.app.ApplicationProvider.getApplicationContext(), AppLanguage.ZH)
    }

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun openRestaurantSubs() {
        I18n.set(androidx.test.core.app.ApplicationProvider.getApplicationContext(), AppLanguage.ZH)
        compose.setContent {
            LedgerTheme {
                Box(Modifier.fillMaxSize().background(AppBg).statusBarsPadding()) {
                    AddScreen(emptyList(), null, {}, {}, { 1.0 }, { _, _, _, _, _, _, _, _, _, _, _ -> })
                }
            }
        }
        compose.onNodeWithText("餐饮").performClick()
        compose.waitForIdle()
        compose.onNode(isDialog()).captureRoboImage("app/build/outputs/screenshots/24-add-subcategory.png")
    }

    @Test
    fun incomeTab() {
        I18n.set(androidx.test.core.app.ApplicationProvider.getApplicationContext(), AppLanguage.ZH)
        compose.setContent {
            LedgerTheme {
                Box(Modifier.fillMaxSize().background(AppBg).statusBarsPadding()) {
                    AddScreen(emptyList(), null, {}, {}, { 1.0 }, { _, _, _, _, _, _, _, _, _, _, _ -> })
                }
            }
        }
        compose.onNodeWithText("收入").performClick()
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("app/build/outputs/screenshots/25-add-income-tab.png")
    }

    @Test
    fun incomeGrid() {
        I18n.set(androidx.test.core.app.ApplicationProvider.getApplicationContext(), AppLanguage.ZH)
        compose.setContent {
            LedgerTheme {
                Box(Modifier.fillMaxSize().background(AppBg).statusBarsPadding()) {
                    AddScreen(emptyList(), null, {}, {}, { 1.0 }, { _, _, _, _, _, _, _, _, _, _, _ -> })
                }
            }
        }
        compose.onNodeWithText("收入").performClick()
        compose.onNodeWithText("职业收入").performClick()
        compose.waitForIdle()
        compose.onAllNodes(isRoot()).onLast().captureRoboImage("app/build/outputs/screenshots/25-add-income.png")
    }
}
