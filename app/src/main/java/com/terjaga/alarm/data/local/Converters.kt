package com.terjaga.alarm.data.local

import androidx.room.TypeConverter
import com.terjaga.alarm.data.model.GroupIconType
import com.terjaga.alarm.data.model.PreReminderMode

class Converters {
    @TypeConverter
    fun fromGroupIcon(value: GroupIconType): String = value.name

    @TypeConverter
    fun toGroupIcon(value: String): GroupIconType =
        runCatching { GroupIconType.valueOf(value) }.getOrDefault(GroupIconType.CLOCK)

    @TypeConverter
    fun fromPreReminderMode(value: PreReminderMode): String = value.name

    @TypeConverter
    fun toPreReminderMode(value: String): PreReminderMode =
        runCatching { PreReminderMode.valueOf(value) }.getOrDefault(PreReminderMode.SILENT_BANNER)
}
