package com.terjaga.alarm.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AlarmDao {
    @Transaction
    @Query("SELECT * FROM alarm_groups ORDER BY sortOrder ASC, id ASC")
    fun observeGroupsWithAlarms(): Flow<List<AlarmGroupWithAlarmsEntity>>

    @Transaction
    @Query("SELECT * FROM alarm_groups ORDER BY sortOrder ASC, id ASC")
    suspend fun getGroupsWithAlarmsOnce(): List<AlarmGroupWithAlarmsEntity>

    @Query("SELECT COUNT(*) FROM alarm_groups")
    suspend fun countGroups(): Int

    @Query("SELECT * FROM alarms WHERE id = :alarmId LIMIT 1")
    suspend fun getAlarmById(alarmId: Long): AlarmEntity?

    @Query("SELECT * FROM alarms WHERE id IN (:alarmIds)")
    suspend fun getAlarmsByIds(alarmIds: List<Long>): List<AlarmEntity>

    @Query("SELECT * FROM alarm_groups WHERE id = :groupId LIMIT 1")
    suspend fun getGroupById(groupId: Long): AlarmGroupEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGroup(group: AlarmGroupEntity): Long

    @Update
    suspend fun updateGroup(group: AlarmGroupEntity)

    @Query("DELETE FROM alarm_groups WHERE id = :groupId")
    suspend fun deleteGroupById(groupId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlarm(alarm: AlarmEntity): Long

    @Update
    suspend fun updateAlarm(alarm: AlarmEntity)

    @Query("DELETE FROM alarms WHERE id = :alarmId")
    suspend fun deleteAlarmById(alarmId: Long)

    @Query("DELETE FROM alarms WHERE id IN (:alarmIds)")
    suspend fun deleteAlarmsByIds(alarmIds: List<Long>)

    @Query("UPDATE alarm_groups SET isEnabled = :enabled WHERE id = :groupId")
    suspend fun setGroupEnabled(groupId: Long, enabled: Boolean)

    @Query("UPDATE alarm_groups SET isExpanded = :expanded WHERE id = :groupId")
    suspend fun setGroupExpanded(groupId: Long, expanded: Boolean)

    @Query("UPDATE alarms SET isEnabled = :enabled WHERE id = :alarmId")
    suspend fun setAlarmEnabled(alarmId: Long, enabled: Boolean)

    @Query("UPDATE alarms SET isEnabled = :enabled WHERE id IN (:alarmIds)")
    suspend fun setAlarmsEnabled(alarmIds: List<Long>, enabled: Boolean)

    @Query("UPDATE alarms SET groupId = :targetGroupId WHERE id IN (:alarmIds)")
    suspend fun moveAlarmsToGroup(alarmIds: List<Long>, targetGroupId: Long)

    @Query("UPDATE alarms SET repeatDaysCsv = :repeatDaysCsv, specificDateEpochDay = NULL WHERE id IN (:alarmIds)")
    suspend fun updateAlarmsRepeatDays(alarmIds: List<Long>, repeatDaysCsv: String)

    @Query("UPDATE alarms SET skipNextDateEpochDay = :epochDay WHERE id = :alarmId")
    suspend fun setSkipNextEpochDay(alarmId: Long, epochDay: Long?)

    @Query("UPDATE alarms SET specificDateEpochDay = :epochDay WHERE id = :alarmId")
    suspend fun setSpecificDateEpochDay(alarmId: Long, epochDay: Long?)
}
