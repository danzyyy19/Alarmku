package com.terjaga.alarm.data.repository

import com.terjaga.alarm.data.local.AlarmDao
import com.terjaga.alarm.data.local.PreferencesRepository
import com.terjaga.alarm.data.local.toDomain
import com.terjaga.alarm.data.local.toEntity
import com.terjaga.alarm.data.model.AlarmGroup
import com.terjaga.alarm.data.model.AlarmGroupWithAlarms
import com.terjaga.alarm.data.model.AlarmItem
import com.terjaga.alarm.data.model.GroupIconType
import com.terjaga.alarm.data.model.MissionType
import com.terjaga.alarm.data.model.PreReminderMode
import com.terjaga.alarm.engine.AlarmScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

class AlarmRepository(
    private val dao: AlarmDao,
    private val scheduler: AlarmScheduler,
    val preferences: PreferencesRepository
) {
    val groupsWithAlarms: Flow<List<AlarmGroupWithAlarms>> =
        dao.observeGroupsWithAlarms().map { list -> list.map { it.toDomain() } }

    suspend fun ensureSeeded() {
        val groupCount = dao.countGroups()
        if (groupCount > 0) {
            preferences.markDefaultGroupsSeeded()
            return
        }
        if (preferences.hasSeededDefaultGroups()) return

        val workId = dao.insertGroup(
            AlarmGroup(
                name = "Pagi Kerja",
                iconType = GroupIconType.WORK,
                isEnabled = true,
                isExpanded = true,
                sortOrder = 0
            ).toEntity()
        )
        val weekendId = dao.insertGroup(
            AlarmGroup(
                name = "Akhir Pekan",
                iconType = GroupIconType.WEEKEND,
                isEnabled = true,
                isExpanded = true,
                sortOrder = 1
            ).toEntity()
        )
        val healthId = dao.insertGroup(
            AlarmGroup(
                name = "Obat & Rutinitas",
                iconType = GroupIconType.HEALTH,
                isEnabled = false,
                isExpanded = false,
                sortOrder = 2
            ).toEntity()
        )

        val workDays = setOf(
            DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY, DayOfWeek.FRIDAY
        )
        val weekendDays = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
        val everyDay = DayOfWeek.entries.toSet()

        dao.insertAlarm(
            AlarmItem(
                groupId = workId,
                hour = 5,
                minute = 30,
                label = "Bangun Utama",
                repeatDays = workDays,
                isEnabled = true,
                preReminderMinutes = 15,
                preReminderMode = PreReminderMode.SILENT_BANNER,
                missions = listOf(MissionType.FACE_EYES, MissionType.BODY_MOTION, MissionType.MEMORY_GRID),
                recheckEnabled = true
            ).toEntity()
        )

        dao.insertAlarm(
            AlarmItem(
                groupId = workId,
                hour = 5,
                minute = 45,
                label = "Cadangan Darurat",
                repeatDays = workDays,
                isEnabled = true,
                preReminderMinutes = 5,
                preReminderMode = PreReminderMode.SOFT_CHIME,
                missions = listOf(MissionType.FACE_EYES, MissionType.QR_SCAN, MissionType.BODY_MOTION, MissionType.MEMORY_GRID),
                recheckEnabled = true
            ).toEntity()
        )

        dao.insertAlarm(
            AlarmItem(
                groupId = weekendId,
                hour = 7,
                minute = 0,
                label = "Olahraga Pagi",
                repeatDays = weekendDays,
                isEnabled = true,
                preReminderMinutes = 10,
                preReminderMode = PreReminderMode.SILENT_BANNER,
                missions = listOf(MissionType.FACE_EYES, MissionType.MEMORY_GRID),
                recheckEnabled = false
            ).toEntity()
        )

        dao.insertAlarm(
            AlarmItem(
                groupId = healthId,
                hour = 21,
                minute = 0,
                label = "Vitamin Malam",
                repeatDays = everyDay,
                isEnabled = true,
                preReminderMinutes = 5,
                preReminderMode = PreReminderMode.SOFT_CHIME,
                missions = listOf(MissionType.MEMORY_GRID),
                recheckEnabled = false
            ).toEntity()
        )

        preferences.markDefaultGroupsSeeded()
        rescheduleAll()
    }

    suspend fun createGroup(name: String, iconType: GroupIconType): Long {
        val currentCount = dao.countGroups()
        val id = dao.insertGroup(
            AlarmGroup(
                name = name.trim().ifEmpty { "Grup Baru" },
                iconType = iconType,
                isEnabled = true,
                isExpanded = true,
                sortOrder = currentCount
            ).toEntity()
        )
        preferences.markDefaultGroupsSeeded()
        rescheduleAll()
        return id
    }

    suspend fun updateGroup(group: AlarmGroup) {
        dao.updateGroup(group.copy(name = group.name.trim().ifEmpty { "Grup" }).toEntity())
    }

    suspend fun toggleGroupEnabled(groupId: Long, enabled: Boolean) {
        dao.setGroupEnabled(groupId, enabled)
        rescheduleAll()
    }

    suspend fun toggleGroupExpanded(groupId: Long, expanded: Boolean) {
        dao.setGroupExpanded(groupId, expanded)
    }

    suspend fun deleteGroup(groupId: Long) {
        val allGroups = dao.getGroupsWithAlarmsOnce()
        allGroups.find { it.group.id == groupId }?.alarms?.forEach {
            scheduler.cancelAlarmAndReminder(it.id)
        }
        dao.deleteGroupById(groupId)
        rescheduleAll()
    }

    suspend fun toggleAlarmEnabled(alarmId: Long, enabled: Boolean, clearExpiredSpecificDate: Boolean = true) {
        val current = dao.getAlarmById(alarmId)?.toDomain()
        dao.setAlarmEnabled(alarmId, enabled)
        if (enabled && clearExpiredSpecificDate) {
            dao.setSkipNextEpochDay(alarmId, null)
            if (current != null && current.repeatDays.isEmpty() && current.specificDateEpochDay != null) {
                val now = ZonedDateTime.now()
                val targetZdt = ZonedDateTime.of(
                    LocalDate.ofEpochDay(current.specificDateEpochDay),
                    LocalTime.of(current.hour, current.minute),
                    now.zone
                )
                if (!targetZdt.isAfter(now)) {
                    dao.setSpecificDateEpochDay(alarmId, null)
                }
            }
        }
        rescheduleAll()
    }

    suspend fun handleAlarmFired(alarmId: Long) {
        val item = dao.getAlarmById(alarmId)?.toDomain()
        if (item != null && item.repeatDays.isEmpty()) {
            dao.setAlarmEnabled(alarmId, false)
            dao.setSpecificDateEpochDay(alarmId, null)
            rescheduleAll()
        } else {
            rescheduleAll(justFiredAlarmId = alarmId)
        }
    }

    suspend fun setAlarmsEnabled(alarmIds: List<Long>, enabled: Boolean) {
        if (alarmIds.isEmpty()) return
        if (enabled) {
            val now = ZonedDateTime.now()
            val items = dao.getAlarmsByIds(alarmIds).map { it.toDomain() }
            for (item in items) {
                dao.setSkipNextEpochDay(item.id, null)
                if (item.repeatDays.isEmpty() && item.specificDateEpochDay != null) {
                    val targetZdt = ZonedDateTime.of(
                        LocalDate.ofEpochDay(item.specificDateEpochDay),
                        LocalTime.of(item.hour, item.minute),
                        now.zone
                    )
                    if (!targetZdt.isAfter(now)) {
                        dao.setSpecificDateEpochDay(item.id, null)
                    }
                }
            }
        }
        dao.setAlarmsEnabled(alarmIds, enabled)
        rescheduleAll()
    }

    suspend fun deleteAlarms(alarmIds: List<Long>) {
        if (alarmIds.isEmpty()) return
        alarmIds.forEach { scheduler.cancelAlarmAndReminder(it) }
        dao.deleteAlarmsByIds(alarmIds)
        rescheduleAll()
    }

    suspend fun moveAlarmsToGroup(alarmIds: List<Long>, targetGroupId: Long) {
        if (alarmIds.isEmpty()) return
        dao.moveAlarmsToGroup(alarmIds, targetGroupId)
        rescheduleAll()
    }

    suspend fun updateAlarmsRepeatDays(alarmIds: List<Long>, days: Set<DayOfWeek>) {
        if (alarmIds.isEmpty()) return
        val csv = days.sortedBy { it.value }.joinToString(",") { it.value.toString() }
        dao.updateAlarmsRepeatDays(alarmIds, csv)
        rescheduleAll()
    }

    suspend fun saveAlarm(item: AlarmItem): Long {
        val id = if (item.id == 0L) {
            dao.insertAlarm(item.toEntity())
        } else {
            dao.updateAlarm(item.toEntity())
            item.id
        }
        rescheduleAll()
        return id
    }

    suspend fun deleteAlarm(alarmId: Long) {
        scheduler.cancelAlarmAndReminder(alarmId)
        dao.deleteAlarmById(alarmId)
        rescheduleAll()
    }

    suspend fun skipNextOccurrence(alarmId: Long, epochDay: Long) {
        val item = dao.getAlarmById(alarmId)?.toDomain()
        if (item != null && item.repeatDays.isEmpty()) {
            dao.setAlarmEnabled(alarmId, false)
            dao.setSpecificDateEpochDay(alarmId, null)
        } else {
            dao.setSkipNextEpochDay(alarmId, epochDay)
        }
        rescheduleAll()
    }

    suspend fun getAlarm(alarmId: Long): AlarmItem? = dao.getAlarmById(alarmId)?.toDomain()

    suspend fun rescheduleAll(justFiredAlarmId: Long? = null) {
        val all = dao.getGroupsWithAlarmsOnce().map { it.toDomain() }
        scheduler.syncAll(all, justFiredAlarmId)
    }
}
