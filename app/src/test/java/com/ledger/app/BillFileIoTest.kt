package com.ledger.app

import com.ledger.app.data.BillFileIO
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayOutputStream

@RunWith(RobolectricTestRunner::class)
class BillFileIoTest {
    @Test
    fun xlsxRoundTrip() {
        val rows = listOf(BillFileIO.HEADER, listOf("2024-01-01", "支出", "餐饮", "午餐", "38", "CNY", "", "", "38", "备注"))
        val out = ByteArrayOutputStream()
        BillFileIO.writeXlsx(rows, out)
        val parsed = BillFileIO.readRows(out.toByteArray())
        assertTrue(parsed.size == 2)
        assertTrue(parsed[1][3] == "午餐")
        assertTrue(BillFileIO.HEADER.size == 10)
    }

    @Test
    fun xlsxContainsColumnWidths() {
        val rows = listOf(BillFileIO.HEADER, listOf("2026-12-01", "支出", "餐饮", "很长的标题很长的标题很长的标题", "38", "CNY", "USD", "5.20", "38", "备注"))
        val out = ByteArrayOutputStream()
        BillFileIO.writeXlsx(rows, out)
        val bytes = out.toByteArray()
        assertTrue(bytes.isNotEmpty())
        val zip = java.util.zip.ZipInputStream(java.io.ByteArrayInputStream(bytes))
        var found = false
        var entry = zip.nextEntry
        while (entry != null) {
            if (entry.name == "xl/worksheets/sheet1.xml") {
                val xml = zip.readBytes().toString(Charsets.UTF_8)
                found = xml.contains("<cols>") && xml.contains("customWidth=\"1\"")
            }
            entry = zip.nextEntry
        }
        assertTrue(found)
    }
}
