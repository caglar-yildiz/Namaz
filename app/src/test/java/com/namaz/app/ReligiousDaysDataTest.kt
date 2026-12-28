package com.namaz.app

import org.junit.Assert.*
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class ReligiousDaysDataTest {
    private val days = ReligiousDaysData.days
    private fun date(year: Int, name: String): LocalDate = days.single { it.date.year == year && it.name == name }.date

    @Test fun listIsSortedWithoutDuplicates() {
        assertEquals(days.sortedBy { it.date }, days)
        assertEquals(days.size, days.distinctBy { it.date to it.name }.size)
    }

    @Test fun holidaysAreConsecutive() {
        for (year in listOf(2026, 2027)) for ((name, length) in listOf("Ramazan Bayramı" to 3, "Kurban Bayramı" to 4)) {
            val eve = date(year, "$name Arefesi")
            for (day in 1..length) assertEquals(eve.plusDays(day.toLong()), date(year, "$name $day. Gün"))
        }
    }

    @Test fun ramadanLastsOneLunarMonth() {
        for (year in listOf(2026, 2027)) {
            val start = date(year, "Ramazan Başlangıcı")
            assertTrue(date(year, "Ramazan Bayramı 1. Gün").toEpochDay() - start.toEpochDay() in 29..30)
            // The night before the 27th day.
            assertEquals(start.plusDays(25), date(year, "Kadir Gecesi"))
        }
    }

    @Test fun regaibIsOnThursday() {
        days.filter { it.name == "Regaib Kandili" }.forEach { assertEquals(DayOfWeek.THURSDAY, it.date.dayOfWeek) }
    }

    @Test fun ashuraIsTenthOfMuharram() {
        for (year in listOf(2026, 2027)) assertEquals(date(year, "Hicri Yılbaşı").plusDays(9), date(year, "Aşure Günü"))
    }
}
