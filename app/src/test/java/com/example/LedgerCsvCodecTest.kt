package com.example

import com.example.data.model.DayRecord
import com.example.data.model.LedgerCalculator
import com.example.data.model.YearMonths
import com.example.util.LedgerCsvCodec
import com.example.util.buildLedgerCsv
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LedgerCsvCodecTest {

    @Test
    fun parseUserDecemberCsv_extractsAllRowsAndInitialCash() {
        val sampleCsv = """
            ${"\uFEFF"}بەروار,فرۆشی کاش,فرۆشی کارت,کۆی فرۆش (کاش و کارت),لێبڕینی ١,ناوی کەس ١,لێبڕینی ٢,ناوی کەس ٢,لێبڕینی ٣,ناوی کەس ٣,کۆی لێبڕینی ڕۆژ,زیادکردن,کۆی پارەی ماوە (کاش),تێبینی
            "01-Dec",2220,1415,3635,0,"",0,"",0,"",0,0,7980,""
            "02-Dec",1400,1222,2622,9300,"هێژا",0,"",0,"",9300,0,80,"هێژا بردیەوە بۆ مال"
            "07-Dec",1820,1588,3408,1370,"فەرە هیچی لامان نەماوە",9000,"بۆ کاجەمال",840,"پارەی ڕۆژانەی ئەو کورە",11210,0,220,"بۆ فەرە هیچی لامان نەماوە"
            "15-Dec",1820,1495,3315,6600,"بۆ فەرە ٢٠ ڕۆزمەنی بۆ هێناین دوڕۆ پێشتر",0,"",0,"",6600,0,6330,""
            "16-Dec",0,0,0,0,"",0,"",0,"",0,0,6330,""
        """.trimIndent()

        val result = LedgerCsvCodec.parseLedgerCsv(sampleCsv, YearMonths.byLedgerId("month_01"))
        assertTrue(result.isSuccess)
        val parsed = result.getOrThrow()

        assertEquals(12, parsed.month.monthNumber)
        assertEquals(5, parsed.days.size)
        assertEquals(4, parsed.recordedDayCount)
        assertNotNull(parsed.inferredInitialCash)
        assertEquals(5760.0, parsed.inferredInitialCash!!, 0.001)

        val dec15 = parsed.days.first { it.day == "15-Dec" }
        assertEquals(1820.0, dec15.cash, 0.001)
        assertEquals(1495.0, dec15.card, 0.001)
        assertEquals(6600.0, dec15.ded1, 0.001)
        assertEquals("بۆ فەرە ٢٠ ڕۆزمەنی بۆ هێناین دوڕۆ پێشتر", dec15.rec1)
    }

    @Test
    fun roundTrip_buildAndParseCsv_preservesQuotesCommasAndMonth() {
        val nov = YearMonths.ALL.first { it.monthNumber == 11 }
        val inputDays = listOf(
            DayRecord(
                id = "${nov.ledgerId}_day_01",
                ledgerId = nov.ledgerId,
                day = "01-Nov",
                dayOrder = 1,
                cash = 1250.5,
                card = 840.0,
                ded1 = 200.0,
                rec1 = "کەسی \"یەکەم\", ناو",
                addition = 50.0,
                notes = "تێبینی سادە\nدێڕی دووەم",
            ),
            DayRecord(
                id = "${nov.ledgerId}_day_02",
                ledgerId = nov.ledgerId,
                day = "02-Nov",
                dayOrder = 2,
                cash = 900.0,
                card = 400.0,
            ),
        )
        val series = LedgerCalculator.computeDailySeries(initialCash = 3000.0, days = inputDays)
        val exported = buildLedgerCsv(series)
        val parsed = LedgerCsvCodec.parseLedgerCsv(exported, YearMonths.byLedgerId("month_12")).getOrThrow()

        assertEquals(11, parsed.month.monthNumber)
        assertEquals(2, parsed.days.size)
        assertEquals(3000.0, parsed.inferredInitialCash!!, 0.001)
        assertEquals(1250.5, parsed.days[0].cash, 0.001)
        assertEquals("کەسی \"یەکەم\", ناو", parsed.days[0].rec1)
        assertEquals("تێبینی سادە دێڕی دووەم", parsed.days[0].notes)
    }

    @Test
    fun parseCsv_handlesKurdishDigitsAndIgnoresSummaryRow() {
        val csv = """
            بەروار,فرۆشی کاش,فرۆشی کارت,کۆی فرۆش,لێبڕینی ١,ناوی کەس ١,لێبڕینی ٢,ناوی کەس ٢,لێبڕینی ٣,ناوی کەس ٣,کۆی لێبڕین,زیادکردن,ماوە,تێبینی
            "01-Jan","١,٥٠٠","٥٠٠",2000,100,"تاقیکردنەوە",0,"",0,"",100,0,2400,""
            "کۆی گشتی",1500,500,2000,100,"",0,"",0,"",100,0,2400,""
        """.trimIndent()

        val parsed = LedgerCsvCodec.parseLedgerCsv(csv, YearMonths.ALL.first()).getOrThrow()
        assertEquals(1, parsed.month.monthNumber)
        assertEquals(1, parsed.days.size)
        assertEquals(1500.0, parsed.days[0].cash, 0.001)
        assertEquals(500.0, parsed.days[0].card, 0.001)
        assertEquals(1000.0, parsed.inferredInitialCash!!, 0.001)
    }
}
