package com.terjaga.alarm.engine

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.terjaga.alarm.MainActivity
import com.terjaga.alarm.data.model.AlarmGroupWithAlarms
import com.terjaga.alarm.data.model.AlarmItem
import java.time.ZonedDateTime

class AlarmScheduler(private val context: Context) {

    private val alarmManager: AlarmManager =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExact(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun syncAll(groups: List<AlarmGroupWithAlarms>, justFiredAlarmId: Long? = null) {
        val now = ZonedDateTime.now()
        for (groupWithAlarms in groups) {
            val groupEnabled = groupWithAlarms.group.isEnabled
            for (alarm in groupWithAlarms.alarms) {
                cancelAlarmAndReminder(alarm.id)
                val referenceNow = if (alarm.id == justFiredAlarmId) now.plusSeconds(65) else now
                val nextMain = AlarmTriggerCalculator.nextAlarmTrigger(alarm, groupEnabled, referenceNow)
                if (nextMain != null) {
                    scheduleMainAlarm(alarm, nextMain)
                    val preTrigger = AlarmTriggerCalculator.preReminderTrigger(alarm, nextMain, now)
                    if (preTrigger != null) {
                        schedulePreReminder(alarm, preTrigger, nextMain)
                    }
                }
            }
        }
    }

    private fun scheduleMainAlarm(alarm: AlarmItem, triggerAt: ZonedDateTime) {
        val intent = Intent(context, AlarmBroadcastReceiver::class.java).apply {
            action = AlarmBroadcastReceiver.ACTION_MAIN_ALARM
            putExtra(EXTRA_ALARM_ID, alarm.id)
            putExtra(EXTRA_ALARM_LABEL, alarm.label)
            putExtra(EXTRA_ALARM_HOUR, alarm.hour)
            putExtra(EXTRA_ALARM_MINUTE, alarm.minute)
            putExtra(EXTRA_MISSIONS_CSV, alarm.missions.joinToString(",") { it.name })
            putExtra(EXTRA_RECHECK_ENABLED, alarm.recheckEnabled)
            putExtra(EXTRA_RINGTONE_URI, alarm.ringtoneUri)
            putExtra(EXTRA_RINGTONE_TITLE, alarm.ringtoneTitle)
            putExtra(EXTRA_VOLUME_PERCENT, alarm.volumePercent)
            putExtra(EXTRA_CRESCENDO_ENABLED, alarm.crescendoEnabled)
            putExtra(EXTRA_VIBRATE_ENABLED, alarm.vibrateEnabled)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            mainRequestCode(alarm.id),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showIntent = PendingIntent.getActivity(
            context,
            mainRequestCode(alarm.id) + 50000,
            Intent(context, MainActivity::class.java).apply {
                putExtra(EXTRA_FOCUS_ALARM_ID, alarm.id)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val triggerMs = triggerAt.toInstant().toEpochMilli()
        if (canScheduleExact()) {
            alarmManager.setAlarmClock(
                AlarmManager.AlarmClockInfo(triggerMs, showIntent),
                pi
            )
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pi)
        }
    }

    private fun schedulePreReminder(
        alarm: AlarmItem,
        triggerAt: ZonedDateTime,
        mainTrigger: ZonedDateTime
    ) {
        val intent = Intent(context, AlarmBroadcastReceiver::class.java).apply {
            action = AlarmBroadcastReceiver.ACTION_PRE_ALARM
            putExtra(EXTRA_ALARM_ID, alarm.id)
            putExtra(EXTRA_ALARM_LABEL, alarm.label)
            putExtra(EXTRA_ALARM_HOUR, alarm.hour)
            putExtra(EXTRA_ALARM_MINUTE, alarm.minute)
            putExtra(EXTRA_PRE_MINUTES, alarm.preReminderMinutes)
            putExtra(EXTRA_PRE_MODE, alarm.preReminderMode.name)
            putExtra(EXTRA_MAIN_EPOCH_DAY, mainTrigger.toLocalDate().toEpochDay())
        }
        val pi = PendingIntent.getBroadcast(
            context,
            preRequestCode(alarm.id),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val triggerMs = triggerAt.toInstant().toEpochMilli()
        if (canScheduleExact()) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pi)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pi)
        }
    }

    fun scheduleWakeUpRecheck(
        alarmId: Long,
        label: String,
        hour: Int,
        minute: Int,
        missionsCsv: String,
        ringtoneUri: String = "",
        ringtoneTitle: String = "Default Sistem",
        volumePercent: Int = 85,
        crescendoEnabled: Boolean = true,
        vibrateEnabled: Boolean = true,
        delayMinutes: Long = 5L
    ) {
        val intent = Intent(context, AlarmBroadcastReceiver::class.java).apply {
            action = AlarmBroadcastReceiver.ACTION_RECHECK_ALARM
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_ALARM_LABEL, label)
            putExtra(EXTRA_ALARM_HOUR, hour)
            putExtra(EXTRA_ALARM_MINUTE, minute)
            putExtra(EXTRA_MISSIONS_CSV, missionsCsv)
            putExtra(EXTRA_RINGTONE_URI, ringtoneUri)
            putExtra(EXTRA_RINGTONE_TITLE, ringtoneTitle)
            putExtra(EXTRA_VOLUME_PERCENT, volumePercent)
            putExtra(EXTRA_CRESCENDO_ENABLED, crescendoEnabled)
            putExtra(EXTRA_VIBRATE_ENABLED, vibrateEnabled)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            recheckRequestCode(alarmId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val triggerMs = System.currentTimeMillis() + delayMinutes * 60_000L
        if (canScheduleExact()) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pi)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pi)
        }
    }

    fun scheduleRecheckRelapse(
        alarmId: Long,
        label: String,
        hour: Int,
        minute: Int,
        missionsCsv: String,
        ringtoneUri: String = "",
        ringtoneTitle: String = "Default Sistem",
        volumePercent: Int = 85,
        crescendoEnabled: Boolean = true,
        vibrateEnabled: Boolean = true
    ) {
        val intent = Intent(context, AlarmBroadcastReceiver::class.java).apply {
            action = AlarmBroadcastReceiver.ACTION_RECHECK_RELAPSE
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_ALARM_LABEL, label)
            putExtra(EXTRA_ALARM_HOUR, hour)
            putExtra(EXTRA_ALARM_MINUTE, minute)
            putExtra(EXTRA_MISSIONS_CSV, missionsCsv)
            putExtra(EXTRA_RINGTONE_URI, ringtoneUri)
            putExtra(EXTRA_RINGTONE_TITLE, ringtoneTitle)
            putExtra(EXTRA_VOLUME_PERCENT, volumePercent)
            putExtra(EXTRA_CRESCENDO_ENABLED, crescendoEnabled)
            putExtra(EXTRA_VIBRATE_ENABLED, vibrateEnabled)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            relapseRequestCode(alarmId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val triggerMs = System.currentTimeMillis() + 30_000L
        if (canScheduleExact()) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pi)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pi)
        }
    }

    fun cancelRecheckRelapse(alarmId: Long) {
        val intent = Intent(context, AlarmBroadcastReceiver::class.java).apply {
            action = AlarmBroadcastReceiver.ACTION_RECHECK_RELAPSE
        }
        val pi = PendingIntent.getBroadcast(
            context,
            relapseRequestCode(alarmId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) alarmManager.cancel(pi)
    }

    fun cancelAlarmAndReminder(alarmId: Long) {
        cancelByCode(mainRequestCode(alarmId), AlarmBroadcastReceiver.ACTION_MAIN_ALARM)
        cancelByCode(preRequestCode(alarmId), AlarmBroadcastReceiver.ACTION_PRE_ALARM)
    }

    private fun cancelByCode(code: Int, actionName: String) {
        val intent = Intent(context, AlarmBroadcastReceiver::class.java).apply { action = actionName }
        val pi = PendingIntent.getBroadcast(
            context,
            code,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    companion object {
        const val EXTRA_ALARM_ID = "extra_alarm_id"
        const val EXTRA_ALARM_LABEL = "extra_alarm_label"
        const val EXTRA_ALARM_HOUR = "extra_alarm_hour"
        const val EXTRA_ALARM_MINUTE = "extra_alarm_minute"
        const val EXTRA_MISSIONS_CSV = "extra_missions_csv"
        const val EXTRA_RECHECK_ENABLED = "extra_recheck_enabled"
        const val EXTRA_PRE_MINUTES = "extra_pre_minutes"
        const val EXTRA_PRE_MODE = "extra_pre_mode"
        const val EXTRA_MAIN_EPOCH_DAY = "extra_main_epoch_day"
        const val EXTRA_IS_RELAPSE = "extra_is_relapse"
        const val EXTRA_RINGTONE_URI = "extra_ringtone_uri"
        const val EXTRA_RINGTONE_TITLE = "extra_ringtone_title"
        const val EXTRA_VOLUME_PERCENT = "extra_volume_percent"
        const val EXTRA_CRESCENDO_ENABLED = "extra_crescendo_enabled"
        const val EXTRA_VIBRATE_ENABLED = "extra_vibrate_enabled"
        const val EXTRA_FOCUS_ALARM_ID = "extra_focus_alarm_id"

        private fun mainRequestCode(alarmId: Long) = ((alarmId * 10L) + 1L).toInt()
        private fun preRequestCode(alarmId: Long) = ((alarmId * 10L) + 2L).toInt()
        private fun recheckRequestCode(alarmId: Long) = ((alarmId * 10L) + 3L).toInt()
        private fun relapseRequestCode(alarmId: Long) = ((alarmId * 10L) + 4L).toInt()
    }
}
