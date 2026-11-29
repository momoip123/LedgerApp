package com.ledger.app

import com.ledger.app.data.BillFileIO
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class BillFileIOTest {

    private val rows = listOf(
        BillFileIO.HEADER,
        listOf("2026-11-28 12:24", "支出", "餐饮", "午餐, 楼下", "38.00", "CNY", "38.00", "带\"引号\"的备注"),
        listOf("2026-11-01 09:00", "收入", "收入", "工资", "18200.00", "CNY", "18200.00", ""),
        listOf("2026-11-20 20:00", "支出", "购物", "美元订单", "10.00", "USD", "72.50", "第二行\n换行测试")
    )

    @Test
    fun csvRoundTrip() {
        val out = ByteArrayOutputStream()
        BillFileIO.writeCsv(rows, out)
        val parsed = BillFileIO.readCsv(ByteArrayInputStream(out.toByteArray()))
        assertEquals(rows, parsed)
    }

    @Test
    fun xlsxRoundTrip() {
        val out = ByteArrayOutputStream()
        BillFileIO.writeXlsx(rows, out)
        val parsed = BillFileIO.readXlsx(ByteArrayInputStream(out.toByteArray()))
        assertEquals(rows, parsed)
    }
}
