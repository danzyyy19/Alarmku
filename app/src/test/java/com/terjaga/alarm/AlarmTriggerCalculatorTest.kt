package com.terjaga.alarm

import com.terjaga.alarm.data.local.toDomain
import com.terjaga.alarm.data.local.toEntity
import com.terjaga.alarm.data.model.AlarmGroup
import com.terjaga.alarm.data.model.AlarmGroupWithAlarms
import com.terjaga.alarm.data.model.AlarmItem
import com.terjaga.alarm.data.model.GroupIconType
import com.terjaga.alarm.engine.AlarmTriggerCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class AlarmTriggerCalculatorTest {

    private val zone = ZoneId.of("Asia/Jakarta")

    @Test
    fun `disabled group returns null even when alarm is enabled`() {
        val alarm = AlarmItem(id = 1, groupId = 1, hour = 6, minute = 30, label = "Pagi", repeatDays = emptySet(), isEnabled = true)
        val now = ZonedDateTime.of(2026, 11, 27, 5, 0, 0, 0, zone)
        assertNull(AlarmTriggerCalculator.nextAlarmTrigger(alarm, groupEnabled = false, now = now))
    }

    @Test
    fun `one-shot alarm rolls over to tomorrow if time already passed`() {
        val alarm = AlarmItem(id = 1, groupId = 1, hour = 5, minute = 30, label = "Pagi", repeatDays = emptySet(), isEnabled = true)
        val now = ZonedDateTime.of(2026, 11, 27, 6, 0, 0, 0, zone)
        val trigger = AlarmTriggerCalculator.nextAlarmTrigger(alarm, groupEnabled = true, now = now)
        assertNotNull(trigger)
        assertEquals(28, trigger!!.dayOfMonth)
        assertEquals(5, trigger.hour)
        assertEquals(30, trigger.minute)
    }

    @Test
    fun `one-shot alarm with specific future date triggers on that exact date`() {
        val futureDate = LocalDate.of(2026, 12, 5).toEpochDay()
        val alarm = AlarmItem(
            id = 10,
            groupId = 1,
            hour = 7,
            minute = 15,
            label = "Acara",
            repeatDays = emptySet(),
            isEnabled = true,
            specificDateEpochDay = futureDate
        )
        val now = ZonedDateTime.of(2026, 11, 27, 8, 0, 0, 0, zone)
        val trigger = AlarmTriggerCalculator.nextAlarmTrigger(alarm, groupEnabled = true, now = now)
        assertNotNull(trigger)
        assertEquals(2026, trigger!!.year)
        assertEquals(12, trigger.monthValue)
        assertEquals(5, trigger.dayOfMonth)
        assertEquals(7, trigger.hour)
        assertEquals(15, trigger.minute)
    }

    @Test
    fun `one-shot alarm with past specific date returns null`() {
        val pastDate = LocalDate.of(2026, 11, 26).toEpochDay()
        val alarm = AlarmItem(
            id = 11,
            groupId = 1,
            hour = 7,
            minute = 15,
            label = "Lewat",
            repeatDays = emptySet(),
            isEnabled = true,
            specificDateEpochDay = pastDate
        )
        val now = ZonedDateTime.of(2026, 11, 27, 8, 0, 0, 0, zone)
        assertNull(AlarmTriggerCalculator.nextAlarmTrigger(alarm, groupEnabled = true, now = now))
    }

    @Test
    fun `repeating weekday alarm skips weekend`() {
        val weekdays = setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)
        val alarm = AlarmItem(id = 2, groupId = 1, hour = 6, minute = 0, label = "Kerja", repeatDays = weekdays, isEnabled = true)
        val fridayAfter = ZonedDateTime.of(2026, 11, 27, 7, 0, 0, 0, zone)
        val trigger = AlarmTriggerCalculator.nextAlarmTrigger(alarm, groupEnabled = true, now = fridayAfter)
        assertNotNull(trigger)
        assertEquals(DayOfWeek.MONDAY, trigger!!.dayOfWeek)
        assertEquals(30, trigger.dayOfMonth)
    }

    @Test
    fun `pre-alarm reminder subtracts exact minutes`() {
        val alarm = AlarmItem(id = 3, groupId = 1, hour = 6, minute = 0, label = "Kerja", repeatDays = emptySet(), preReminderMinutes = 15)
        val now = ZonedDateTime.of(2026, 11, 27, 5, 0, 0, 0, zone)
        val main = AlarmTriggerCalculator.nextAlarmTrigger(alarm, groupEnabled = true, now = now)!!
        val pre = AlarmTriggerCalculator.preReminderTrigger(alarm, main, now)
        assertNotNull(pre)
        assertEquals(5, pre!!.hour)
        assertEquals(45, pre.minute)
    }

    @Test
    fun `findEarliestUpcoming chooses nearest active alarm across enabled groups`() {
        val g1 = AlarmGroupWithAlarms(
            group = AlarmGroup(id = 1, name = "Work", isEnabled = true),
            alarms = listOf(AlarmItem(id = 1, groupId = 1, hour = 7, minute = 0, label = "Late", repeatDays = emptySet(), isEnabled = true))
        )
        val g2 = AlarmGroupWithAlarms(
            group = AlarmGroup(id = 2, name = "Early", isEnabled = true),
            alarms = listOf(AlarmItem(id = 2, groupId = 2, hour = 5, minute = 45, label = "Early", repeatDays = emptySet(), isEnabled = true))
        )
        val now = ZonedDateTime.of(2026, 11, 27, 5, 0, 0, 0, zone)
        val earliest = AlarmTriggerCalculator.findEarliestUpcoming(listOf(g1, g2), now)
        assertNotNull(earliest)
        assertEquals(2L, earliest!!.first.id)
    }

    @Test
    fun `entity roundtrip preserves ringtone volume crescendo vibrate and specific date`() {
        val dateDay = LocalDate.of(2026, 12, 10).toEpochDay()
        val original = AlarmItem(
            id = 5,
            groupId = 2,
            hour = 6,
            minute = 15,
            label = "Pagi",
            repeatDays = emptySet(),
            ringtoneUri = "content://media/external/audio/media/42",
            ringtoneTitle = "Morning Dew",
            volumePercent = 65,
            crescendoEnabled = false,
            vibrateEnabled = false,
            specificDateEpochDay = dateDay
        )
        val restored = original.toEntity().toDomain()
        assertEquals(original.ringtoneUri, restored.ringtoneUri)
        assertEquals(original.ringtoneTitle, restored.ringtoneTitle)
        assertEquals(65, restored.volumePercent)
        assertFalse(restored.crescendoEnabled)
        assertFalse(restored.vibrateEnabled)
        assertEquals(dateDay, restored.specificDateEpochDay)
        assertTrue(restored.repeatDays.isEmpty())
    }

    @Test
    fun `early-wake reference offset skips today so repeating alarm does not fire twice`() {
        val everyDay = DayOfWeek.entries.toSet()
        val alarm = AlarmItem(id = 9, groupId = 1, hour = 6, minute = 0, label = "Pagi", repeatDays = everyDay, isEnabled = true)
        // Simulate OEM firing 2 seconds early at 05:59:58
        val firedEarlyNow = ZonedDateTime.of(2026, 11, 27, 5, 59, 58, 0, zone)
        val next = AlarmTriggerCalculator.nextAlarmTrigger(alarm, groupEnabled = true, now = firedEarlyNow.plusSeconds(65))
        assertNotNull(next)
        assertEquals(28, next!!.dayOfMonth)
    }

    @Test
    fun `group entity roundtrip preserves renamed title and icon`() {
        val group = AlarmGroup(id = 4, name = "Jadwal Kuliah", iconType = GroupIconType.STUDY, isEnabled = true, isExpanded = false, sortOrder = 2)
        val restored = group.toEntity().toDomain()
        assertEquals(group.id, restored.id)
        assertEquals("Jadwal Kuliah", restored.name)
        assertEquals(GroupIconType.STUDY, restored.iconType)
        assertFalse(restored.isExpanded)
    }
}
