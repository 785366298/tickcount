package io.github.zzpby.tickcount.data

import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MonthlyCycleTest {
    private fun event(date: LocalDate, anchor: Int) = CountdownEvent(
        id = "a", date = date, title = "t",
        time = LocalTime.of(9, 30), cycleMonthlyDay = anchor,
    )

    @Test fun october18ToNovember18() {
        val next = event(LocalDate.of(2026, 10, 18), 18).extendMonthlyFixed()
        assertEquals(LocalDate.of(2026, 11, 18), next.date)
        assertEquals(LocalTime.of(9, 30), next.time)
        assertEquals(18, next.cycleMonthlyDay)
    }

    @Test fun december18ToJanuary18() {
        val next = event(LocalDate.of(2026, 12, 18), 18).extendMonthlyFixed()
        assertEquals(LocalDate.of(2027, 1, 18), next.date)
    }

    @Test fun january31ClampsThenReturnsTo31() {
        val feb = event(LocalDate.of(2027, 1, 31), 31).extendMonthlyFixed()
        assertEquals(LocalDate.of(2027, 2, 28), feb.date)
        assertEquals(31, feb.cycleMonthlyDay)
        val mar = feb.extendMonthlyFixed()
        assertEquals(LocalDate.of(2027, 3, 31), mar.date)
        assertEquals(LocalTime.of(9, 30), mar.time)
    }

    @Test fun leapYearFebruary29() {
        val feb = event(LocalDate.of(2028, 1, 31), 31).extendMonthlyFixed()
        assertEquals(LocalDate.of(2028, 2, 29), feb.date)
        assertEquals(LocalDate.of(2028, 3, 31), feb.extendMonthlyFixed().date)
    }

    @Test fun codecRoundTripAndOldData() {
        val e = event(LocalDate.of(2027, 2, 28), 31)
        val decoded = EventCodec.decode(EventCodec.encode(listOf(e))).single()
        assertEquals(31, decoded.cycleMonthlyDay)
        assertEquals(e.date, decoded.date)
        val epoch = LocalDate.of(2026, 10, 18).toEpochDay()
        val oldJson = "[{\"i\":\"x\",\"d\":" + epoch + ",\"t\":\"t\",\"cy\":30}]"
        val old = EventCodec.decode(oldJson).single()
        assertEquals(30, old.cycleDays)
        assertNull(old.cycleMonthlyDay)
    }
}
