package com.terjaga.alarm

import com.terjaga.alarm.data.model.WorldCity
import com.terjaga.alarm.data.network.WorldTimeSyncService
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class WorldTimeSyncServiceTest {

    @Test
    fun `computeCityTime calculates tokyo offset relative to jakarta accurately`() {
        val jakartaZone = ZoneId.of("Asia/Jakarta") // UTC+7
        val tokyo = WorldCity("tokyo", "Tokyo", "Jepang", "Asia/Tokyo") // UTC+9
        val fixedInstant = Instant.parse("2026-11-27T01:00:00Z") // 08:00 WIB, 10:00 JST

        val computed = WorldTimeSyncService.computeCityTime(
            city = tokyo,
            networkOffsetMs = 0L,
            travelHoursOffset = 0,
            baseInstant = fixedInstant,
            localZoneId = jakartaZone
        )

        assertEquals(10, computed.zonedDateTime.hour)
        assertEquals(2, computed.hourDiffFromLocal)
        assertEquals("Hari ini", computed.dayRelation)
    }

    @Test
    fun `computeCityTime applies time travel slider across midnight`() {
        val jakartaZone = ZoneId.of("Asia/Jakarta")
        val tokyo = WorldCity("tokyo", "Tokyo", "Jepang", "Asia/Tokyo")
        val fixedInstant = Instant.parse("2026-11-27T14:00:00Z") // 21:00 WIB, 23:00 JST

        val computed = WorldTimeSyncService.computeCityTime(
            city = tokyo,
            networkOffsetMs = 0L,
            travelHoursOffset = 2, // +2h -> 23:00 WIB (same day), 01:00 JST (next day)
            baseInstant = fixedInstant,
            localZoneId = jakartaZone
        )

        assertEquals(1, computed.zonedDateTime.hour)
        assertEquals("Besok", computed.dayRelation)
    }
}
