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
    fun systemLocaleSelectsMatchingAppLanguage() {
        val zhCN = java.util.Locale("zh", "CN")
        val zhTW = java.util.Locale("zh", "TW")
        val zhHK = java.util.Locale("zh", "HK")
        assertEquals(AppLanguage.ZH, I18n.systemLanguage(listOf(zhCN)))
        assertEquals(AppLanguage.ZH_TW, I18n.systemLanguage(listOf(zhTW)))
        assertEquals(AppLanguage.ZH_TW, I18n.systemLanguage(listOf(zhHK)))
        assertEquals(AppLanguage.PT_BR, I18n.systemLanguage(listOf(java.util.Locale("pt", "BR"))))
        assertEquals(AppLanguage.PT_PT, I18n.systemLanguage(listOf(java.util.Locale("pt", "PT"))))
        assertEquals(AppLanguage.FR_CA, I18n.systemLanguage(listOf(java.util.Locale("fr", "CA"))))
        assertEquals(AppLanguage.EN_GB, I18n.systemLanguage(listOf(java.util.Locale("en", "GB"))))
        assertEquals(AppLanguage.SR_LATN, I18n.systemLanguage(listOf(java.util.Locale.forLanguageTag("sr-Latn-RS"))))
        assertEquals(AppLanguage.SR_CYRL, I18n.systemLanguage(listOf(java.util.Locale.forLanguageTag("sr-Cyrl-RS"))))
        assertEquals(AppLanguage.JA, I18n.systemLanguage(listOf(java.util.Locale("ja", "JP"))))
        assertEquals(AppLanguage.AR, I18n.systemLanguage(listOf(java.util.Locale("ar", "EG"))))
    }

    @Test
    fun unsupportedSystemLocaleFallsBackToEnglish() {
        assertEquals(AppLanguage.EN, I18n.systemLanguage(listOf(java.util.Locale("yo", "NG"))))
        assertEquals(AppLanguage.EN, I18n.systemLanguage(emptyList()))
        assertEquals(AppLanguage.AR, I18n.systemLanguage(listOf(java.util.Locale("yo", "NG"), java.util.Locale("ar", "EG"))))
    }

    @Test
    fun allSupportedLanguagesAreAvailableAndUnique() {
        assertEquals(50, AppLanguage.entries.size)
        assertEquals(50, AppLanguage.entries.map { it.code }.toSet().size)
        assertEquals(14, AppLanguage.supported.size)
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
    fun supportedLanguagesStayTranslatedForNewFeatures() {
        val keys = listOf("自定义头像", "选择图片", "更换图片", "头像大小", "默认头像颜色", "PDF 文档", "自定义时间", "快捷选择", "近30天",
            "医疗健康", "教育学习", "人情往来", "通讯", "金融保险", "其他支出", "职业收入", "理财收入", "副业收入", "其他收入")
        AppLanguage.supported.forEach { lang ->
            I18n.set(ApplicationProvider.getApplicationContext(), lang)
            keys.forEach { key ->
                if (lang != AppLanguage.ZH && lang != AppLanguage.ZH_TW) {
                    org.junit.Assert.assertNotEquals("untranslated: $lang / $key", key, I18n.tr(key))
                }
            }
        }
    }

    @Test
    fun localeVariantsUseMatchingExistingTranslation() {
        pick(AppLanguage.EN_GB, "保存", "Save")
        pick(AppLanguage.FR_CA, "保存", "Enregistrer")
        pick(AppLanguage.ZH_TW, "保存", "保存")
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
