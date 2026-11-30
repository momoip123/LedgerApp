package com.ledger.app

import androidx.test.core.app.ApplicationProvider
import com.ledger.app.data.local.CurrencyDao
import com.ledger.app.data.repository.CurrencyRepository
import com.ledger.app.data.settings.SettingsRepository
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.lang.reflect.Proxy

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class RateApiParseTest {
    private fun repository(): CurrencyRepository {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val dao = Proxy.newProxyInstance(
            CurrencyDao::class.java.classLoader,
            arrayOf(CurrencyDao::class.java)
        ) { _, _, _ -> null } as CurrencyDao
        return CurrencyRepository(dao, SettingsRepository(context))
    }

    @Test
    fun parsesFrankfurterV2Array() {
        val body = """
            [
              {"date":"2026-11-30","base":"CNY","quote":"AED","rate":0.55208},
              {"date":"2026-11-30","base":"CNY","quote":"USD","rate":0.14}
            ]
        """.trimIndent()
        val rates = repository().parseRatesForTest(body)
        assertEquals(1.0, rates["CNY"]!!, 0.000001)
        assertEquals(0.55208, rates["AED"]!!, 0.000001)
        assertEquals(0.14, rates["USD"]!!, 0.000001)
    }

    @Test
    fun parsesFrankfurterV2WithCrossBase() {
        val body = """
            [
              {"date":"2026-11-30","base":"EUR","quote":"CNY","rate":8.2},
              {"date":"2026-11-30","base":"EUR","quote":"USD","rate":1.1}
            ]
        """.trimIndent()
        val rates = repository().parseRatesForTest(body)
        assertEquals(1.0, rates["CNY"]!!, 0.000001)
        assertEquals(1.1 / 8.2, rates["USD"]!!, 0.000001)
    }
}
