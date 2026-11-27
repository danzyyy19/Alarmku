package com.terjaga.alarm.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.terjaga.alarm.data.model.AlarmGroup
import com.terjaga.alarm.data.model.AlarmGroupWithAlarms
import com.terjaga.alarm.data.model.AlarmItem
import com.terjaga.alarm.data.model.GroupIconType
import com.terjaga.alarm.data.model.MissionType
import com.terjaga.alarm.data.model.PreReminderMode
import java.time.DayOfWeek

@Entity(tableName = "alarm_groups")
data class AlarmGroupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val iconType: GroupIconType,
    val isEnabled: Boolean,
    val isExpanded: Boolean,
    val sortOrder: Int
)

@Entity(
    tableName = "alarms",
    foreignKeys = [
        ForeignKey(
            entity = AlarmGroupEntity::class,
            parentColumns = ["id"],
            childColumns = ["groupId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("groupId")]
)
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val groupId: Long,
    val hour: Int,
    val minute: Int,
    val label: String,
    val repeatDaysCsv: String,
    val isEnabled: Boolean,
    val preReminderMinutes: Int,
    val preReminderMode: PreReminderMode,
    val missionsCsv: String,
    val recheckEnabled: Boolean,
    val skipNextDateEpochDay: Long?,
    val ringtoneUri: String = "",
    val ringtoneTitle: String = "Default Sistem",
    val volumePercent: Int = 85,
    val crescendoEnabled: Boolean = true,
    val vibrateEnabled: Boolean = true,
    val specificDateEpochDay: Long? = null
)

data class AlarmGroupWithAlarmsEntity(
    @Embedded val group: AlarmGroupEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "groupId"
    )
    val alarms: List<AlarmEntity>
)

fun AlarmGroupEntity.toDomain() = AlarmGroup(
    id = id,
    name = name,
    iconType = iconType,
    isEnabled = isEnabled,
    isExpanded = isExpanded,
    sortOrder = sortOrder
)

fun AlarmGroup.toEntity() = AlarmGroupEntity(
    id = id,
    name = name,
    iconType = iconType,
    isEnabled = isEnabled,
    isExpanded = isExpanded,
    sortOrder = sortOrder
)

fun AlarmEntity.toDomain(): AlarmItem {
    val days = repeatDaysCsv
        .split(",")
        .mapNotNull { it.trim().toIntOrNull()?.let { v -> DayOfWeek.of(v) } }
        .toSet()
    val missions = missionsCsv
        .split(",")
        .mapNotNull { token -> runCatching { MissionType.valueOf(token.trim()) }.getOrNull() }
        .ifEmpty { listOf(MissionType.FACE_EYES) }
    return AlarmItem(
        id = id,
        groupId = groupId,
        hour = hour,
        minute = minute,
        label = label,
        repeatDays = days,
        isEnabled = isEnabled,
        preReminderMinutes = preReminderMinutes,
        preReminderMode = preReminderMode,
        missions = missions,
        recheckEnabled = recheckEnabled,
        skipNextDateEpochDay = skipNextDateEpochDay,
        ringtoneUri = ringtoneUri,
        ringtoneTitle = ringtoneTitle.ifBlank { "Default Sistem" },
        volumePercent = volumePercent.coerceIn(10, 100),
        crescendoEnabled = crescendoEnabled,
        vibrateEnabled = vibrateEnabled,
        specificDateEpochDay = specificDateEpochDay
    )
}

fun AlarmItem.toEntity() = AlarmEntity(
    id = id,
    groupId = groupId,
    hour = hour,
    minute = minute,
    label = label,
    repeatDaysCsv = repeatDays.sortedBy { it.value }.joinToString(",") { it.value.toString() },
    isEnabled = isEnabled,
    preReminderMinutes = preReminderMinutes,
    preReminderMode = preReminderMode,
    missionsCsv = missions.ifEmpty { listOf(MissionType.FACE_EYES) }.joinToString(",") { it.name },
    recheckEnabled = recheckEnabled,
    skipNextDateEpochDay = skipNextDateEpochDay,
    ringtoneUri = ringtoneUri,
    ringtoneTitle = ringtoneTitle.ifBlank { "Default Sistem" },
    volumePercent = volumePercent.coerceIn(10, 100),
    crescendoEnabled = crescendoEnabled,
    vibrateEnabled = vibrateEnabled,
    specificDateEpochDay = if (repeatDays.isEmpty()) specificDateEpochDay else null
)

fun AlarmGroupWithAlarmsEntity.toDomain() = AlarmGroupWithAlarms(
    group = group.toDomain(),
    alarms = alarms.map { it.toDomain() }.sortedWith(compareBy({ it.hour }, { it.minute }))
)
