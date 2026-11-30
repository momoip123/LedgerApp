package com.ledger.app

import androidx.test.core.app.ApplicationProvider
import com.ledger.app.ui.i18n.AppLanguage
import com.ledger.app.ui.i18n.I18n
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LanguageIndexTest {
    private fun pick(lang: AppLanguage, source: String, expected: String) {
        I18n.set(ApplicationProvider.getApplicationContext(), lang)
        assertEquals(expected, I18n.tr(source))
    }

    @Test
    fun allFiftyLanguagesAreAvailableAndUnique() {
        assertEquals(50, AppLanguage.entries.size)
        assertEquals(50, AppLanguage.entries.map { it.code }.toSet().size)
    }

    @Test
    fun addedLanguagesTranslateAndFallbackWithoutChinese() {
        val added = listOf(
            AppLanguage.AR, AppLanguage.HI, AppLanguage.ID, AppLanguage.TR,
            AppLanguage.VI, AppLanguage.TH, AppLanguage.IT, AppLanguage.PL,
            AppLanguage.NL, AppLanguage.SV, AppLanguage.FI, AppLanguage.EL,
            AppLanguage.HE, AppLanguage.UK, AppLanguage.SR_CYRL, AppLanguage.TA,
            AppLanguage.SW
        )
        added.forEach { lang ->
            I18n.set(ApplicationProvider.getApplicationContext(), lang)
            val saved = I18n.tr("保存")
            org.junit.Assert.assertNotEquals("保存", saved)
            org.junit.Assert.assertTrue("untranslated: $lang", saved.isNotBlank())
            val rates = I18n.tr("全球货币汇率")
            org.junit.Assert.assertFalse("Chinese leftover: $lang -> $rates", rates.contains("货币"))
        }
    }

    @Test
    fun localeVariantsUseMatchingExistingTranslation() {
        pick(AppLanguage.EN_GB, "保存", "Save")
        pick(AppLanguage.FR_CA, "保存", "Enregistrer")
        pick(AppLanguage.ZH_HK, "保存", "保存")
    }

    @Test
    fun newFeatureTextsFollowLanguage() {
        pick(AppLanguage.EN, "汇率 API 设置", "Exchange rate API settings")
        pick(AppLanguage.EN, "未获取到汇率，请先在「我的」配置汇率 API", "No rate yet. Set up the exchange rate API under Profile first")
        pick(AppLanguage.JA, "保存并刷新", "保存して更新")
        pick(AppLanguage.KO, "已使用手动汇率", "수동 환율 사용 중")
        pick(AppLanguage.DE, "汇率 API", "Wechselkurs-API")
    }

    @Test
    fun selectedLanguageMatchesTranslationColumn() {
        pick(AppLanguage.EN, "保存", "Save")
        pick(AppLanguage.JA, "保存", "保存する")
        pick(AppLanguage.KO, "保存", "저장")
        pick(AppLanguage.ES, "保存", "Guardar")
        pick(AppLanguage.FR, "保存", "Enregistrer")
        pick(AppLanguage.DE, "保存", "Speichern")
        pick(AppLanguage.RU, "保存", "Сохранить")
        pick(AppLanguage.ZH_TW, "保存", "保存")
    }
}
