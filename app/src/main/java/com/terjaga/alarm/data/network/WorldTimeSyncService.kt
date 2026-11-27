package com.terjaga.alarm.data.network

import com.terjaga.alarm.data.model.WorldCity
import com.terjaga.alarm.data.model.WorldSyncStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

@Serializable
private data class TimeApiResponse(
    val dateTime: String? = null
)

@Serializable
private data class WorldTimeApiResponse(
    val unixtime: Long? = null
)

object WorldCityDirectory {
    val catalog: List<WorldCity> = listOf(
        WorldCity("jakarta", "Jakarta (WIB)", "Indonesia", "Asia/Jakarta"),
        WorldCity("makassar", "Makassar (WITA)", "Indonesia", "Asia/Makassar"),
        WorldCity("jayapura", "Jayapura (WIT)", "Indonesia", "Asia/Jayapura"),
        WorldCity("singapore", "Singapura", "Singapura", "Asia/Singapore"),
        WorldCity("kualalumpur", "Kuala Lumpur", "Malaysia", "Asia/Kuala_Lumpur"),
        WorldCity("tokyo", "Tokyo", "Jepang", "Asia/Tokyo"),
        WorldCity("seoul", "Seoul", "Korea Selatan", "Asia/Seoul"),
        WorldCity("taipei", "Taipei", "Taiwan", "Asia/Taipei"),
        WorldCity("makkah", "Makkah", "Arab Saudi", "Asia/Riyadh"),
        WorldCity("dubai", "Dubai", "UEA", "Asia/Dubai"),
        WorldCity("istanbul", "Istanbul", "Turki", "Europe/Istanbul"),
        WorldCity("london", "London", "Inggris", "Europe/London"),
        WorldCity("berlin", "Berlin", "Jerman", "Europe/Berlin"),
        WorldCity("paris", "Paris", "Prancis", "Europe/Paris"),
        WorldCity("newyork", "New York", "Amerika Serikat", "America/New_York"),
        WorldCity("sanfrancisco", "San Francisco", "Amerika Serikat", "America/Los_Angeles"),
        WorldCity("sydney", "Sydney", "Australia", "Australia/Sydney"),
        WorldCity("auckland", "Auckland", "Selandia Baru", "Pacific/Auckland")
    )

    fun findById(id: String): WorldCity? = catalog.find { it.id == id }
}

data class ComputedWorldTime(
    val city: WorldCity,
    val zonedDateTime: ZonedDateTime,
    val hourDiffFromLocal: Int,
    val dayRelation: String,
    val isDaytime: Boolean
)

class WorldTimeSyncService {

    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Connects to public time endpoints with strict timeouts to calibrate UTC offset against internet time.
     * Falls back seamlessly to local IANA tzdb if offline.
     */
    suspend fun syncUtcOffset(): WorldSyncStatus = withContext(Dispatchers.IO) {
        val start = System.currentTimeMillis()
        val serverUtcMs = fetchFromWorldTimeApi() ?: fetchFromTimeApi() ?: fetchFromHttpDateHeader()
        val end = System.currentTimeMillis()
        if (serverUtcMs != null) {
            val rttHalf = (end - start) / 2L
            val offset = (serverUtcMs + rttHalf) - end
            WorldSyncStatus(
                isOnlineSynced = true,
                networkOffsetMs = offset,
                lastSyncedEpochMs = end,
                isSyncing = false
            )
        } else {
            WorldSyncStatus(
                isOnlineSynced = false,
                networkOffsetMs = 0L,
                lastSyncedEpochMs = end,
                isSyncing = false
            )
        }
    }

    private fun fetchFromWorldTimeApi(): Long? = runCatching {
        val conn = (URL("https://worldtimeapi.org/api/timezone/Etc/UTC").openConnection() as HttpURLConnection).apply {
            connectTimeout = 3500
            readTimeout = 3500
            requestMethod = "GET"
        }
        try {
            if (conn.responseCode in 200..299) {
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val parsed = json.decodeFromString<WorldTimeApiResponse>(body)
                parsed.unixtime?.let { it * 1000L }
            } else null
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    private fun fetchFromTimeApi(): Long? = runCatching {
        val conn = (URL("https://timeapi.io/api/Time/current/zone?timeZone=UTC").openConnection() as HttpURLConnection).apply {
            connectTimeout = 3500
            readTimeout = 3500
            requestMethod = "GET"
        }
        try {
            if (conn.responseCode in 200..299) {
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val parsed = json.decodeFromString<TimeApiResponse>(body)
                parsed.dateTime?.let { Instant.parse("${it.take(19)}Z").toEpochMilli() }
            } else null
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    private fun fetchFromHttpDateHeader(): Long? = runCatching {
        val conn = (URL("https://clients3.google.com/generate_204").openConnection() as HttpURLConnection).apply {
            connectTimeout = 3000
            readTimeout = 3000
            requestMethod = "HEAD"
        }
        try {
            val headerDate = conn.date
            if (headerDate > 0L) headerDate else null
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    companion object {
        fun computeCityTime(
            city: WorldCity,
            networkOffsetMs: Long,
            travelHoursOffset: Int,
            baseInstant: Instant = Instant.now(),
            localZoneId: ZoneId = ZoneId.systemDefault()
        ): ComputedWorldTime {
            val calibratedInstant = baseInstant
                .plusMillis(networkOffsetMs)
                .plus(travelHoursOffset.toLong(), ChronoUnit.HOURS)
            val targetZone = runCatching { ZoneId.of(city.zoneId) }.getOrElse { localZoneId }
            val targetZdt = ZonedDateTime.ofInstant(calibratedInstant, targetZone)
            val localZdt = ZonedDateTime.ofInstant(calibratedInstant, localZoneId)

            val offsetDiffHours = (targetZdt.offset.totalSeconds - localZdt.offset.totalSeconds) / 3600
            val dayDiff = ChronoUnit.DAYS.between(localZdt.toLocalDate(), targetZdt.toLocalDate()).toInt()
            val dayRelation = when {
                dayDiff > 0 -> "Besok"
                dayDiff < 0 -> "Kemarin"
                else -> "Hari ini"
            }
            val isDaytime = targetZdt.hour in 6..17

            return ComputedWorldTime(
                city = city,
                zonedDateTime = targetZdt,
                hourDiffFromLocal = offsetDiffHours,
                dayRelation = dayRelation,
                isDaytime = isDaytime
            )
        }
    }
}
