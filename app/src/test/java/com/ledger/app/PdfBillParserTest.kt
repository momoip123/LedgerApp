package com.ledger.app

import com.ledger.app.data.PdfBillParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PdfBillParserTest {

    private fun rows(text: String) = PdfBillParser.parseText(text).drop(1)

    @Test
    fun postalSignedAmountAndCounterparty() {
        val text = """
            中国邮政储蓄银行借记账户历史明细（电子版）
            交易时间 子账号 储种 币种 钞汇 交易金额 交易余额 对方户名 对方账号 摘要 交易渠道 外部系统流水
            2026-11-23   0001  结算活期 人民币元 钞   -11.00   17.59   上海拉扎斯信息科技有限公司 215500690 快捷支付 系统自动 2026112316158710
            11:13:02
            2026-11-11   0001  结算活期 人民币元 钞   100.00   372.95   00000000 退货 系统自动 2026111114652622
            16:57:58
        """.trimIndent()
        val result = rows(text)
        assertEquals(2, result.size)
        val expense = result.first { it[3] == "上海拉扎斯信息科技有限公司" }
        assertEquals("支出", expense[1])
        assertEquals("11.00", expense[4])
        val refund = result.first { it[1] == "收入" }
        assertEquals("100.00", refund[4])
    }

    @Test
    fun zaOpeningBalanceInfersWithdrawal() {
        val text = """
            CONSOLIDATED MONTHLY STATEMENT 综合月结单
            01 Oct 2026 - 31 Oct 2026
            Deposit Summary 存款摘要
            Closing Balance 本期结余 7.43 HKD Equivalent
            HKD Savings 港元活期储蓄 (34.59%) 2.57
            Transaction History 交易历史
            HKD Savings 港元活期储蓄
            Date Transaction Details Deposit Withdrawal Balance
            30 Sep 2026 Opening balance 上期结余 4.84
            10 Oct 2026 WEIXIN*Xiaohou Yunyin 2.27 2.57
            CNY 1.90
            CNY 1.00=HKD 1.19473700
            Important Notice 重要提示
        """.trimIndent()
        val result = rows(text)
        assertEquals(1, result.size)
        assertEquals("支出", result[0][1])
        assertEquals("2.27", result[0][4])
        assertEquals("HKD", result[0][5])
        assertEquals("WEIXIN*Xiaohou Yunyin", result[0][3])
    }

    @Test
    fun eleBankDepositThenWithdrawal() {
        val text = """
            交易日期 Trans.Date 項目 Description 支出 Withdrawal 存入 Deposit 結餘 Balance
             Account Balance as of   0.00
            Apr-27-2026 FPS Cross Boundary  114.56 114.56
            Apr-27-2026 FPS/ 64.56  50.00
        """.trimIndent()
        val result = rows(text)
        assertEquals(2, result.size)
        assertEquals("收入", result[0][1])
        assertEquals("114.56", result[0][4])
        assertEquals("支出", result[1][1])
        assertEquals("64.56", result[1][4])
    }

    @Test
    fun hsbcMultiLineBlockSplitsRefund() {
        val text = """
            Statement Date 4 Jul 2026
            TRANSACTION HISTORY
            Date Transaction Details Deposit Withdrawal Balance
            5 Jun B/F BALANCE 33.19
            15 Jun MDC P WEIXIN*XIAOHOU
            CNY3.01        1.16279RT 3.50
            CASH REBATE 1268
            CREDIT AS ADVISED 0.01 29.70
            4 Jul C/F BALANCE 29.70
        """.trimIndent()
        val result = rows(text)
        assertEquals(2, result.size)
        assertEquals("支出", result[0][1])
        assertEquals("3.50", result[0][4])
        assertEquals("收入", result[1][1])
        assertEquals("0.01", result[1][4])
    }

    @Test
    fun dateOnItsOwnLineKeepsThatDate() {
        val text = """
            Account Balance as of   100.00
            2026-11-23
            WEIXIN*PAY 20.00 80.00
            2026-11-24
            MEITUAN 30.00 50.00
        """.trimIndent()
        val result = rows(text)
        assertEquals(2, result.size)
        // 日期单独成行时不能被吞掉，也不能退回到上一笔日期
        assertTrue(result[0][0].startsWith("2026-11-23"))
        assertTrue(result[1][0].startsWith("2026-11-24"))
    }

    @Test
    fun slashAndDotDatesAreParsed() {
        val text = """
            Account Balance as of   100.00
            2026/11/23 WEIXIN*PAY 20.00 80.00
            2026.11.24 MEITUAN 30.00 50.00
            2026年11月25日 美团外卖 10.00 40.00
        """.trimIndent()
        val result = rows(text)
        assertEquals(3, result.size)
        assertTrue(result[0][0].startsWith("2026-11-23"))
        assertTrue(result[1][0].startsWith("2026-11-24"))
        assertTrue(result[2][0].startsWith("2026-11-25"))
    }

    @Test
    fun timeInStatementIsKept() {
        val text = """
            Account Balance as of   100.00
            2026-11-23 11:13:02 WEIXIN*PAY 20.00 80.00
            2026-11-24
            22:05:41 MEITUAN 30.00 50.00
        """.trimIndent()
        val result = rows(text)
        assertEquals(2, result.size)
        assertTrue(result[0][0].endsWith("11:13:02"))
        // 时间单独一行时也要补到这笔上，而不是留成 0 点
        assertTrue(result[1][0].endsWith("22:05:41"))
    }

    @Test
    fun impossibleDateIsDroppedInsteadOfZero() {
        val text = """
            Account Balance as of   100.00
            2026-02-30 WEIXIN*PAY 20.00 80.00
        """.trimIndent()
        // 2 月 30 日不存在：宁可不导入，也不能写成 0 / 1970 的日期
        assertTrue(rows(text).isEmpty())
    }

    @Test
    fun unrecognizedPdfReturnsEmpty() {
        assertTrue(PdfBillParser.parseText("随便一段没有交易记录的说明文字").isEmpty())
    }
}
