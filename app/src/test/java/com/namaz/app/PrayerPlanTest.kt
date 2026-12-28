package com.namaz.app

import org.junit.Assert.*
import org.junit.Test
import java.io.IOException
import java.time.LocalDate

class PrayerPlanTest {
    private val today = LocalDate.of(2026, 12, 28)
    private val tomorrow = today.plusDays(1)
    private val dates = listOf(today, tomorrow)
    private fun times(date: LocalDate, hour: Int) = mapOf("Öğle" to date.atTime(hour, 0))

    @Test fun freshTimesWinOverCache() {
        val plan = resolveDays(dates, { times(it, 12) }) { times(it, 13) }
        assertEquals(13, plan.times.getValue(today).getValue("Öğle").hour)
        assertNull(plan.failure)
    }

    @Test fun cacheIsUsedWhenOffline() {
        val plan = resolveDays(dates, { times(it, 12) }) { throw IOException() }
        assertEquals(dates, plan.times.keys.toList())
        assertNull(plan.failure)
    }

    @Test fun missingTomorrowKeepsTodayAndReportsFailure() {
        val plan = resolveDays(dates, { if (it == today) times(it, 12) else null }) { throw IOException() }
        assertEquals(listOf(today), plan.times.keys.toList())
        assertNotNull(plan.failure)
    }

    @Test fun cacheOnlyModeNeverFails() {
        val plan = resolveDays(dates, { null }, null)
        assertTrue(plan.times.isEmpty())
        assertNull(plan.failure)
    }
}
