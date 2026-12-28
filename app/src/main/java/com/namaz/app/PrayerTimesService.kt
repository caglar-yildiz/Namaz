package com.namaz.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Prototype source: AlAdhan method=13 (Diyanet calculation METHOD, not official
 * Diyanet-issued times). Compare with official district times before release.
 * Network calls must run off the main thread.
 */
object PrayerTimesService {
    private val formatter = DateTimeFormatter.ofPattern("dd-MM-yyyy")
    private val zone = ZoneId.of("Europe/Istanbul")
    private val names = linkedMapOf(
        "İmsak" to "Fajr", "Öğle" to "Dhuhr", "İkindi" to "Asr",
        "Akşam" to "Maghrib", "Yatsı" to "Isha"
    )

    fun fetch(date: LocalDate, city: String): Map<String, LocalDateTime> {
        require(city.isNotBlank())
        val encodedCity = java.net.URLEncoder.encode(city, "UTF-8")
        val endpoint = "https://api.aladhan.com/v1/timingsByCity/${date.format(formatter)}?city=$encodedCity&country=TR&method=13&school=1&timezonestring=Europe%2FIstanbul"
        val connection = URL(endpoint).openConnection() as HttpURLConnection
        connection.connectTimeout = 10000
        connection.readTimeout = 10000
        try {
            require(connection.responseCode == 200) { "Prayer API HTTP ${connection.responseCode}" }
            val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            require(json.getInt("code") == 200)
            val timings = json.getJSONObject("data").getJSONObject("timings")
            return names.mapValues { (_, key) ->
                val value = timings.getString(key).substringBefore(" ").trim()
                val time = java.time.LocalTime.parse(value)
                LocalDateTime.of(date, time)
            }
        } finally {
            connection.disconnect()
        }
    }

    fun forDisplay(context: Context, date: LocalDate, city: String): Map<String, LocalDateTime> =
        PrayerTimeCache.read(context, city, date) ?: fetch(date, city).also {
            PrayerTimeCache.save(context, city, date, it)
        }

    private fun requestId(date: LocalDate, index: Int): Int = 1000 + ((date.toEpochDay() % 100000).toInt() * 10) + index

    fun cancelAll(context: Context) {
        val manager = context.getSystemService(AlarmManager::class.java)
        val today = LocalDate.now(zone)
        for (dayOffset in -1..2) for (index in 0 until names.size) {
            val intent = Intent(context, ReminderReceiver::class.java)
            val pending = PendingIntent.getBroadcast(
                context, requestId(today.plusDays(dayOffset.toLong()), index), intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pending != null) {
                manager.cancel(pending)
                pending.cancel()
            }
        }
    }

    /**
     * Plans today's and tomorrow's reminders. Each day falls back to its cached times, so one
     * unavailable day never blocks the other. Throws after planning if a day is still missing,
     * so the worker retries it.
     */
    fun scheduleNextDay(context: Context, city: String): Int {
        val plan = resolveDays(planDates(), { PrayerTimeCache.read(context, city, it) }) { date ->
            fetch(date, city).also { PrayerTimeCache.save(context, city, date, it) }
        }
        // Nothing usable: preserve whatever is already scheduled.
        if (plan.times.isEmpty()) throw checkNotNull(plan.failure)
        val scheduled = schedule(context, plan.times)
        plan.failure?.let { throw it }
        return scheduled
    }

    /** Restores reminders without a network, e.g. after a reboot cleared every alarm. */
    fun scheduleFromCache(context: Context, city: String): Int {
        val times = resolveDays(planDates(), { PrayerTimeCache.read(context, city, it) }, null).times
        return if (times.isEmpty()) 0 else schedule(context, times)
    }

    private fun planDates(): List<LocalDate> = LocalDate.now(zone).let { listOf(it, it.plusDays(1)) }

    @Synchronized
    private fun schedule(context: Context, days: Map<LocalDate, Map<String, LocalDateTime>>): Int {
        val prefs = context.getSharedPreferences("prayer_reminder_preferences", Context.MODE_PRIVATE)
        val manager = context.getSystemService(AlarmManager::class.java)
        val category = ReminderPreferences.enabled(context, "Namaz vakitleri")
        var scheduled = 0
        // Date-stable IDs prevent midnight collisions.
        cancelAll(context)
        for ((date, times) in days) {
            names.keys.forEachIndexed { index, name ->
                val requestId = requestId(date, index)
                val intent = Intent(context, ReminderReceiver::class.java)
                    .putExtra("prayer", name)
                    .putExtra("date", date.toString())
                val pending = PendingIntent.getBroadcast(
                    context, requestId, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                manager.cancel(pending)
                if (category && prefs.getBoolean(name, false)) {
                    val lead = prefs.getInt("lead_minutes", 0)
                    val prayerTime = times.getValue(name)
                    val at = prayerTime.minusMinutes(lead.toLong()).atZone(zone).toInstant().toEpochMilli()
                    if (at > System.currentTimeMillis()) {
                        val timed = PendingIntent.getBroadcast(
                            context, requestId,
                            intent.putExtra("time", prayerTime.toLocalTime().toString()).putExtra("lead", lead),
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        // Exact when "Alarms & reminders" access is granted, otherwise allow-while-idle.
                        ExactAlarms.schedule(context, at, timed)
                        AlarmHealth.recordScheduled(context, date, name, at)
                        scheduled++
                    }
                }
            }
        }
        return scheduled
    }
}

internal class DayPlan(val times: Map<LocalDate, Map<String, LocalDateTime>>, val failure: Exception?)

/** Prefers fresh times, then cached ones. A null [fetch] means cache only. */
internal fun resolveDays(
    dates: List<LocalDate>,
    cached: (LocalDate) -> Map<String, LocalDateTime>?,
    fetch: ((LocalDate) -> Map<String, LocalDateTime>)?
): DayPlan {
    var failure: Exception? = null
    val times = linkedMapOf<LocalDate, Map<String, LocalDateTime>>()
    for (date in dates) {
        val day = if (fetch == null) cached(date) else try {
            fetch(date)
        } catch (error: Exception) {
            cached(date).also { if (it == null) failure = error }
        }
        if (day != null) times[date] = day
    }
    return DayPlan(times, failure)
}
