package com.terjaga.alarm.engine

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import androidx.core.app.NotificationCompat
import com.terjaga.alarm.MainActivity
import com.terjaga.alarm.R
import com.terjaga.alarm.TerjagaApp
import com.terjaga.alarm.data.model.PreReminderMode
import com.terjaga.alarm.ui.ringing.AlarmRingActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmBroadcastReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val app = context.applicationContext as TerjagaApp

        when (intent.action) {
            ACTION_MAIN_ALARM -> {
                val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, 0L)
                val label = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL) ?: "Alarm"
                val hour = intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_HOUR, 6)
                val minute = intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_MINUTE, 0)
                val missionsCsv = intent.getStringExtra(AlarmScheduler.EXTRA_MISSIONS_CSV) ?: "FACE_EYES"
                val recheck = intent.getBooleanExtra(AlarmScheduler.EXTRA_RECHECK_ENABLED, false)
                val ringtoneUri = intent.getStringExtra(AlarmScheduler.EXTRA_RINGTONE_URI) ?: ""
                val ringtoneTitle = intent.getStringExtra(AlarmScheduler.EXTRA_RINGTONE_TITLE) ?: "Default Sistem"
                val volumePercent = intent.getIntExtra(AlarmScheduler.EXTRA_VOLUME_PERCENT, 85)
                val crescendoEnabled = intent.getBooleanExtra(AlarmScheduler.EXTRA_CRESCENDO_ENABLED, true)
                val vibrateEnabled = intent.getBooleanExtra(AlarmScheduler.EXTRA_VIBRATE_ENABLED, true)

                cancelNotification(context, PRE_ALARM_NOTIF_BASE + alarmId.toInt())

                val serviceIntent = Intent(context, AlarmRingingService::class.java).apply {
                    putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
                    putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, label)
                    putExtra(AlarmScheduler.EXTRA_ALARM_HOUR, hour)
                    putExtra(AlarmScheduler.EXTRA_ALARM_MINUTE, minute)
                    putExtra(AlarmScheduler.EXTRA_MISSIONS_CSV, missionsCsv)
                    putExtra(AlarmScheduler.EXTRA_RECHECK_ENABLED, recheck)
                    putExtra(AlarmScheduler.EXTRA_IS_RELAPSE, false)
                    putExtra(AlarmScheduler.EXTRA_RINGTONE_URI, ringtoneUri)
                    putExtra(AlarmScheduler.EXTRA_RINGTONE_TITLE, ringtoneTitle)
                    putExtra(AlarmScheduler.EXTRA_VOLUME_PERCENT, volumePercent)
                    putExtra(AlarmScheduler.EXTRA_CRESCENDO_ENABLED, crescendoEnabled)
                    putExtra(AlarmScheduler.EXTRA_VIBRATE_ENABLED, vibrateEnabled)
                }
                context.startForegroundService(serviceIntent)

                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val item = app.container.repository.getAlarm(alarmId)
                        if (item != null && item.repeatDays.isEmpty()) {
                            app.container.repository.toggleAlarmEnabled(alarmId, false)
                        } else {
                            app.container.repository.rescheduleAll()
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            ACTION_PRE_ALARM -> {
                val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, 0L)
                val label = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL) ?: "Alarm"
                val hour = intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_HOUR, 6)
                val minute = intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_MINUTE, 0)
                val preMinutes = intent.getIntExtra(AlarmScheduler.EXTRA_PRE_MINUTES, 15)
                val preModeStr = intent.getStringExtra(AlarmScheduler.EXTRA_PRE_MODE) ?: PreReminderMode.SILENT_BANNER.name
                val mainEpochDay = intent.getLongExtra(AlarmScheduler.EXTRA_MAIN_EPOCH_DAY, 0L)
                val mode = runCatching { PreReminderMode.valueOf(preModeStr) }.getOrDefault(PreReminderMode.SILENT_BANNER)

                showPreAlarmNotification(context, alarmId, label, hour, minute, preMinutes, mode, mainEpochDay)
                pendingResult.finish()
            }

            ACTION_PRE_ALARM_ACK -> {
                val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, 0L)
                val epochDay = intent.getLongExtra(AlarmScheduler.EXTRA_MAIN_EPOCH_DAY, 0L)
                cancelNotification(context, PRE_ALARM_NOTIF_BASE + alarmId.toInt())
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        app.container.repository.skipNextOccurrence(alarmId, epochDay)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            ACTION_RECHECK_ALARM -> {
                val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, 0L)
                val label = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL) ?: "Alarm"
                val hour = intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_HOUR, 6)
                val minute = intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_MINUTE, 0)
                val missionsCsv = intent.getStringExtra(AlarmScheduler.EXTRA_MISSIONS_CSV) ?: "FACE_EYES"
                val ringtoneUri = intent.getStringExtra(AlarmScheduler.EXTRA_RINGTONE_URI) ?: ""
                val ringtoneTitle = intent.getStringExtra(AlarmScheduler.EXTRA_RINGTONE_TITLE) ?: "Default Sistem"
                val volumePercent = intent.getIntExtra(AlarmScheduler.EXTRA_VOLUME_PERCENT, 85)
                val crescendoEnabled = intent.getBooleanExtra(AlarmScheduler.EXTRA_CRESCENDO_ENABLED, true)
                val vibrateEnabled = intent.getBooleanExtra(AlarmScheduler.EXTRA_VIBRATE_ENABLED, true)

                showRecheckNotification(context, alarmId, label, hour, minute, missionsCsv)
                app.container.scheduler.scheduleRecheckRelapse(
                    alarmId = alarmId,
                    label = label,
                    hour = hour,
                    minute = minute,
                    missionsCsv = missionsCsv,
                    ringtoneUri = ringtoneUri,
                    ringtoneTitle = ringtoneTitle,
                    volumePercent = volumePercent,
                    crescendoEnabled = crescendoEnabled,
                    vibrateEnabled = vibrateEnabled
                )
                pendingResult.finish()
            }

            ACTION_RECHECK_CONFIRM -> {
                val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, 0L)
                app.container.scheduler.cancelRecheckRelapse(alarmId)
                cancelNotification(context, RECHECK_NOTIF_BASE + alarmId.toInt())
                pendingResult.finish()
            }

            ACTION_RECHECK_RELAPSE -> {
                val alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, 0L)
                val label = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL) ?: "Alarm"
                val hour = intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_HOUR, 6)
                val minute = intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_MINUTE, 0)
                val missionsCsv = intent.getStringExtra(AlarmScheduler.EXTRA_MISSIONS_CSV) ?: "FACE_EYES"
                val ringtoneUri = intent.getStringExtra(AlarmScheduler.EXTRA_RINGTONE_URI) ?: ""
                val ringtoneTitle = intent.getStringExtra(AlarmScheduler.EXTRA_RINGTONE_TITLE) ?: "Default Sistem"
                val volumePercent = intent.getIntExtra(AlarmScheduler.EXTRA_VOLUME_PERCENT, 85)
                val crescendoEnabled = intent.getBooleanExtra(AlarmScheduler.EXTRA_CRESCENDO_ENABLED, true)
                val vibrateEnabled = intent.getBooleanExtra(AlarmScheduler.EXTRA_VIBRATE_ENABLED, true)

                cancelNotification(context, RECHECK_NOTIF_BASE + alarmId.toInt())

                val serviceIntent = Intent(context, AlarmRingingService::class.java).apply {
                    putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
                    putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, "$label (Re-Check)")
                    putExtra(AlarmScheduler.EXTRA_ALARM_HOUR, hour)
                    putExtra(AlarmScheduler.EXTRA_ALARM_MINUTE, minute)
                    putExtra(AlarmScheduler.EXTRA_MISSIONS_CSV, missionsCsv)
                    putExtra(AlarmScheduler.EXTRA_RECHECK_ENABLED, false)
                    putExtra(AlarmScheduler.EXTRA_IS_RELAPSE, true)
                    putExtra(AlarmScheduler.EXTRA_RINGTONE_URI, ringtoneUri)
                    putExtra(AlarmScheduler.EXTRA_RINGTONE_TITLE, ringtoneTitle)
                    putExtra(AlarmScheduler.EXTRA_VOLUME_PERCENT, volumePercent)
                    putExtra(AlarmScheduler.EXTRA_CRESCENDO_ENABLED, crescendoEnabled)
                    putExtra(AlarmScheduler.EXTRA_VIBRATE_ENABLED, vibrateEnabled)
                }
                context.startForegroundService(serviceIntent)
                pendingResult.finish()
            }

            else -> pendingResult.finish()
        }
    }

    private fun showPreAlarmNotification(
        context: Context,
        alarmId: Long,
        label: String,
        hour: Int,
        minute: Int,
        preMinutes: Int,
        mode: PreReminderMode,
        mainEpochDay: Long
    ) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = if (mode == PreReminderMode.SOFT_CHIME) CHANNEL_PRE_CHIME else CHANNEL_PRE_SILENT

        val channel = NotificationChannel(
            channelId,
            if (mode == PreReminderMode.SOFT_CHIME) "Pengingat Pra-Alarm (Chime)" else "Pengingat Pra-Alarm (Tenang)",
            if (mode == PreReminderMode.SOFT_CHIME) NotificationManager.IMPORTANCE_DEFAULT else NotificationManager.IMPORTANCE_LOW
        ).apply {
            if (mode == PreReminderMode.SOFT_CHIME) {
                setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION), null)
            } else {
                setSound(null, null)
            }
        }
        nm.createNotificationChannel(channel)

        val ackIntent = Intent(context, AlarmBroadcastReceiver::class.java).apply {
            action = ACTION_PRE_ALARM_ACK
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmScheduler.EXTRA_MAIN_EPOCH_DAY, mainEpochDay)
        }
        val ackPending = PendingIntent.getBroadcast(
            context,
            70000 + alarmId.toInt(),
            ackIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val openIntent = Intent(context, MainActivity::class.java).apply {
            putExtra(AlarmScheduler.EXTRA_FOCUS_ALARM_ID, alarmId)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val openPending = PendingIntent.getActivity(
            context,
            75000 + alarmId.toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val timeText = String.format("%02d:%02d", hour, minute)
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notif_terjaga)
            .setColor(0xFFE8833A.toInt())
            .setContentTitle("$timeText dalam $preMinutes menit")
            .setContentText(label)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(openPending)
            .addAction(0, "Sudah Bangun", ackPending)
            .setAutoCancel(true)

        NotificationLogoHelper.getNotificationLogoBitmap(context)?.let { logo ->
            builder.setLargeIcon(logo)
        }

        nm.notify(PRE_ALARM_NOTIF_BASE + alarmId.toInt(), builder.build())
    }

    private fun showRecheckNotification(
        context: Context,
        alarmId: Long,
        label: String,
        hour: Int,
        minute: Int,
        missionsCsv: String
    ) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_RECHECK,
            "Konfirmasi Bangun (Re-Check)",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION), null)
            enableVibration(true)
        }
        nm.createNotificationChannel(channel)

        val confirmIntent = Intent(context, AlarmBroadcastReceiver::class.java).apply {
            action = ACTION_RECHECK_CONFIRM
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
        }
        val confirmPi = PendingIntent.getBroadcast(
            context,
            80000 + alarmId.toInt(),
            confirmIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val openIntent = Intent(context, AlarmRingActivity::class.java).apply {
            putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, label)
            putExtra(AlarmScheduler.EXTRA_ALARM_HOUR, hour)
            putExtra(AlarmScheduler.EXTRA_ALARM_MINUTE, minute)
            putExtra(AlarmScheduler.EXTRA_MISSIONS_CSV, missionsCsv)
        }
        val openPi = PendingIntent.getActivity(
            context,
            85000 + alarmId.toInt(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_RECHECK)
            .setSmallIcon(R.drawable.ic_notif_terjaga)
            .setColor(0xFFE8833A.toInt())
            .setContentTitle("Masih bangun?")
            .setContentText("Ketuk konfirmasi dalam 30 dtk ($label)")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openPi)
            .addAction(0, "Saya Sudah Bangun", confirmPi)
            .setOngoing(true)

        NotificationLogoHelper.getNotificationLogoBitmap(context)?.let { logo ->
            builder.setLargeIcon(logo)
        }

        nm.notify(RECHECK_NOTIF_BASE + alarmId.toInt(), builder.build())
    }

    private fun cancelNotification(context: Context, id: Int) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(id)
    }

    companion object {
        const val ACTION_MAIN_ALARM = "com.terjaga.alarm.ACTION_MAIN_ALARM"
        const val ACTION_PRE_ALARM = "com.terjaga.alarm.ACTION_PRE_ALARM"
        const val ACTION_PRE_ALARM_ACK = "com.terjaga.alarm.ACTION_PRE_ALARM_ACK"
        const val ACTION_RECHECK_ALARM = "com.terjaga.alarm.ACTION_RECHECK_ALARM"
        const val ACTION_RECHECK_CONFIRM = "com.terjaga.alarm.ACTION_RECHECK_CONFIRM"
        const val ACTION_RECHECK_RELAPSE = "com.terjaga.alarm.ACTION_RECHECK_RELAPSE"

        private const val CHANNEL_PRE_SILENT = "terjaga_pre_silent"
        private const val CHANNEL_PRE_CHIME = "terjaga_pre_chime"
        private const val CHANNEL_RECHECK = "terjaga_recheck"

        private const val PRE_ALARM_NOTIF_BASE = 51000
        private const val RECHECK_NOTIF_BASE = 61000
    }
}
