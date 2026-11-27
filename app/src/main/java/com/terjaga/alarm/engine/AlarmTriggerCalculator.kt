package com.terjaga.alarm.engine

import com.terjaga.alarm.data.model.AlarmGroupWithAlarms
import com.terjaga.alarm.data.model.AlarmItem
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

object AlarmTriggerCalculator {

    fun nextAlarmTrigger(
        alarm: AlarmItem,
        groupEnabled: Boolean,
        now: ZonedDateTime = ZonedDateTime.now()
    ): ZonedDateTime? {
        if (!groupEnabled || !alarm.isEnabled) return null

        val baseToday = now
            .withHour(alarm.hour)
            .withMinute(alarm.minute)
            .withSecond(0)
            .withNano(0)

        if (alarm.repeatDays.isEmpty()) {
            val candidate = if (alarm.specificDateEpochDay != null) {
                val targetDate = LocalDate.ofEpochDay(alarm.specificDateEpochDay)
                ZonedDateTime.of(targetDate, LocalTime.of(alarm.hour, alarm.minute), now.zone)
            } else {
                if (baseToday.isAfter(now)) baseToday else baseToday.plusDays(1)
            }
            if (!candidate.isAfter(now)) return null
            val skipEpoch = alarm.skipNextDateEpochDay
            return if (skipEpoch != null && candidate.toLocalDate().toEpochDay() == skipEpoch) {
                null
            } else {
                candidate
            }
        }

        for (offset in 0L..14L) {
            val candidate = baseToday.plusDays(offset)
            if (!candidate.isAfter(now)) continue
            if (candidate.dayOfWeek !in alarm.repeatDays) continue
            val skipEpoch = alarm.skipNextDateEpochDay
            if (skipEpoch != null && candidate.toLocalDate().toEpochDay() == skipEpoch) continue
            return candidate
        }
        return null
    }

    fun preReminderTrigger(
        alarm: AlarmItem,
        mainTrigger: ZonedDateTime,
        now: ZonedDateTime = ZonedDateTime.now()
    ): ZonedDateTime? {
        if (alarm.preReminderMinutes <= 0) return null
        val trigger = mainTrigger.minusMinutes(alarm.preReminderMinutes.toLong())
        return if (trigger.isAfter(now)) trigger else null
    }

    fun findEarliestUpcoming(
        groups: List<AlarmGroupWithAlarms>,
        now: ZonedDateTime = ZonedDateTime.now()
    ): Pair<AlarmItem, ZonedDateTime>? {
        var best: Pair<AlarmItem, ZonedDateTime>? = null
        for (g in groups) {
            if (!g.group.isEnabled) continue
            for (a in g.alarms) {
                val next = nextAlarmTrigger(a, true, now) ?: continue
                if (best == null || next.isBefore(best.second)) {
                    best = a to next
                }
            }
        }
        return best
    }

    fun formatRemainingDuration(from: ZonedDateTime, to: ZonedDateTime): String {
        val mins = Duration.between(from, to).toMinutes().coerceAtLeast(1L)
        val days = mins / (24 * 60)
        val hours = (mins % (24 * 60)) / 60
        val remMins = mins % 60
        return when {
            days > 0 -> "${days}h ${hours}j"
            hours > 0 -> "${hours}j ${remMins}m"
            else -> "${remMins}m"
        }
    }
}
