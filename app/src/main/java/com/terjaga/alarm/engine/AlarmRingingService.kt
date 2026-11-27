package com.terjaga.alarm.engine

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.terjaga.alarm.R
import com.terjaga.alarm.ui.ringing.AlarmRingActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class RingingAlarmPayload(
    val alarmId: Long,
    val label: String,
    val hour: Int,
    val minute: Int,
    val missionsCsv: String,
    val recheckEnabled: Boolean,
    val isRelapse: Boolean,
    val ringtoneUri: String,
    val ringtoneTitle: String,
    val volumePercent: Int,
    val crescendoEnabled: Boolean,
    val vibrateEnabled: Boolean,
    val triggeredAtMs: Long = System.currentTimeMillis()
)

class AlarmRingingService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var graceJob: Job? = null
    private var fadeJob: Job? = null
    private var savedSystemAlarmVolume: Int? = null
    private var activeMaxScalar: Float = 1.0f

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null || intent.action == ACTION_STOP) {
            stopEverything()
            return START_NOT_STICKY
        }

        val payload = RingingAlarmPayload(
            alarmId = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, 0L),
            label = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL) ?: "Alarm",
            hour = intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_HOUR, 6),
            minute = intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_MINUTE, 0),
            missionsCsv = intent.getStringExtra(AlarmScheduler.EXTRA_MISSIONS_CSV) ?: "FACE_EYES",
            recheckEnabled = intent.getBooleanExtra(AlarmScheduler.EXTRA_RECHECK_ENABLED, false),
            isRelapse = intent.getBooleanExtra(AlarmScheduler.EXTRA_IS_RELAPSE, false),
            ringtoneUri = intent.getStringExtra(AlarmScheduler.EXTRA_RINGTONE_URI) ?: "",
            ringtoneTitle = intent.getStringExtra(AlarmScheduler.EXTRA_RINGTONE_TITLE) ?: "Default Sistem",
            volumePercent = intent.getIntExtra(AlarmScheduler.EXTRA_VOLUME_PERCENT, 85).coerceIn(10, 100),
            crescendoEnabled = intent.getBooleanExtra(AlarmScheduler.EXTRA_CRESCENDO_ENABLED, true),
            vibrateEnabled = intent.getBooleanExtra(AlarmScheduler.EXTRA_VIBRATE_ENABLED, true)
        )

        acquireWakeLock()
        createChannel()

        val ringIntent = buildRingActivityIntent(this, payload)
        val fullScreenPendingIntent = PendingIntent.getActivity(
            this,
            9000 + (payload.alarmId.toInt() and 0x7FFF),
            ringIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val timeText = String.format("%02d:%02d", payload.hour, payload.minute)
        val notification = buildNotification(timeText, payload.label, payload.ringtoneTitle, fullScreenPendingIntent)
        startForeground(NOTIFICATION_ID, notification)

        _activeAlarm.value = payload
        _isRinging.value = true
        _graceSecondsLeft.value = 0

        startAlarmSoundAndVibration(payload)

        // Attempt direct activity launch immediately when alarm fires (works when unlocked with BAL exemption or overlay perm)
        runCatching { startActivity(ringIntent) }

        return START_NOT_STICKY
    }

    private fun acquireWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) return
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            @Suppress("DEPRECATION")
            wakeLock = pm.newWakeLock(
                PowerManager.PARTIAL_WAKE_LOCK or PowerManager.ACQUIRE_CAUSES_WAKEUP,
                "terjaga:AlarmRingWakeLock"
            ).apply {
                setReferenceCounted(false)
                acquire(10 * 60 * 1000L)
            }
        }
    }

    private fun releaseWakeLock() {
        runCatching {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        }
        wakeLock = null
    }

    private fun startAlarmSoundAndVibration(payload: RingingAlarmPayload) {
        stopAudioAndVibrationOnly()

        val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        var streamAdjusted = false
        runCatching {
            if (savedSystemAlarmVolume == null) {
                savedSystemAlarmVolume = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)
            }
            val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM).coerceAtLeast(1)
            val targetIdx = ((payload.volumePercent / 100f) * maxVol).roundToInt().coerceIn(1, maxVol)
            audioManager.setStreamVolume(AudioManager.STREAM_ALARM, targetIdx, 0)
            streamAdjusted = true
        }
        activeMaxScalar = if (streamAdjusted) 1.0f else (payload.volumePercent / 100f).coerceIn(0.1f, 1.0f)

        val preferredUri = payload.ringtoneUri
            .takeIf { it.isNotBlank() }
            ?.let { runCatching { Uri.parse(it) }.getOrNull() }
        val fallbackUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val started = prepareAndStartPlayer(preferredUri ?: fallbackUri, payload.crescendoEnabled)
        if (!started && preferredUri != null && fallbackUri != null) {
            prepareAndStartPlayer(fallbackUri, payload.crescendoEnabled)
        }

        if (payload.vibrateEnabled) {
            vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            val pattern = longArrayOf(0, 500, 350, 700, 350)
            vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
        }
    }

    private fun prepareAndStartPlayer(uri: Uri?, crescendoEnabled: Boolean): Boolean {
        if (uri == null) return false
        return runCatching {
            val startVol = if (crescendoEnabled) (0.22f * activeMaxScalar) else activeMaxScalar
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(applicationContext, uri)
                isLooping = true
                setVolume(startVol, startVol)
                prepare()
                start()
            }
            mediaPlayer = player
            if (crescendoEnabled) {
                fadeJob = scope.launch {
                    val steps = listOf(0.35f, 0.52f, 0.72f, 0.88f, 1.0f)
                    for (factor in steps) {
                        delay(1200)
                        if (_graceSecondsLeft.value <= 0) {
                            val v = (factor * activeMaxScalar).coerceIn(0.05f, 1.0f)
                            runCatching { mediaPlayer?.setVolume(v, v) }
                        }
                    }
                }
            }
            true
        }.getOrDefault(false)
    }

    private fun activateGraceWindowInternal() {
        graceJob?.cancel()
        val dimVol = (0.15f * activeMaxScalar).coerceIn(0.05f, 1.0f)
        runCatching { mediaPlayer?.setVolume(dimVol, dimVol) }
        graceJob = scope.launch {
            for (sec in 15 downTo 1) {
                _graceSecondsLeft.value = sec
                delay(1000L)
            }
            _graceSecondsLeft.value = 0
            runCatching { mediaPlayer?.setVolume(activeMaxScalar, activeMaxScalar) }
        }
    }

    private fun stopAudioAndVibrationOnly() {
        fadeJob?.cancel()
        graceJob?.cancel()
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        runCatching { vibrator?.cancel() }
        savedSystemAlarmVolume?.let { prev ->
            runCatching {
                val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
                audioManager.setStreamVolume(AudioManager.STREAM_ALARM, prev, 0)
            }
        }
        savedSystemAlarmVolume = null
    }

    private fun stopEverything() {
        _isRinging.value = false
        _graceSecondsLeft.value = 0
        _activeAlarm.value = null
        stopAudioAndVibrationOnly()
        releaseWakeLock()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        activeInstance = null
        _isRinging.value = false
        _activeAlarm.value = null
        stopAudioAndVibrationOnly()
        releaseWakeLock()
        scope.cancel()
        super.onDestroy()
    }

    override fun onCreate() {
        super.onCreate()
        activeInstance = this
    }

    private fun createChannel() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Alarm Berbunyi",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifikasi layar penuh saat alarm berbunyi"
            setSound(null, null)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setBypassDnd(true)
        }
        nm.createNotificationChannel(channel)
    }

    private fun buildNotification(
        timeText: String,
        label: String,
        ringtoneTitle: String,
        fullScreenPendingIntent: PendingIntent
    ): Notification {
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_terjaga)
            .setColor(0xFFE8833A.toInt())
            .setContentTitle("$timeText · $label")
            .setContentText("Alarm berbunyi · $ringtoneTitle")
            .setSubText("Terjaga Alarm")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setContentIntent(fullScreenPendingIntent)

        NotificationLogoHelper.getNotificationLogoBitmap(this)?.let { logo ->
            builder.setLargeIcon(logo)
        }

        return builder.build()
    }

    companion object {
        const val CHANNEL_ID = "terjaga_alarm_ringing"
        const val NOTIFICATION_ID = 41001
        const val ACTION_STOP = "com.terjaga.alarm.ACTION_STOP_RINGING"

        private var activeInstance: AlarmRingingService? = null

        private val _activeAlarm = MutableStateFlow<RingingAlarmPayload?>(null)
        val activeAlarm: StateFlow<RingingAlarmPayload?> = _activeAlarm.asStateFlow()

        private val _isRinging = MutableStateFlow(false)
        val isRinging: StateFlow<Boolean> = _isRinging.asStateFlow()

        private val _graceSecondsLeft = MutableStateFlow(0)
        val graceSecondsLeft: StateFlow<Int> = _graceSecondsLeft.asStateFlow()

        fun buildRingActivityIntent(context: Context, payload: RingingAlarmPayload): Intent {
            return Intent(context, AlarmRingActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
                putExtra(AlarmScheduler.EXTRA_ALARM_ID, payload.alarmId)
                putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, payload.label)
                putExtra(AlarmScheduler.EXTRA_ALARM_HOUR, payload.hour)
                putExtra(AlarmScheduler.EXTRA_ALARM_MINUTE, payload.minute)
                putExtra(AlarmScheduler.EXTRA_MISSIONS_CSV, payload.missionsCsv)
                putExtra(AlarmScheduler.EXTRA_RECHECK_ENABLED, payload.recheckEnabled)
                putExtra(AlarmScheduler.EXTRA_IS_RELAPSE, payload.isRelapse)
                putExtra(AlarmScheduler.EXTRA_RINGTONE_URI, payload.ringtoneUri)
                putExtra(AlarmScheduler.EXTRA_RINGTONE_TITLE, payload.ringtoneTitle)
                putExtra(AlarmScheduler.EXTRA_VOLUME_PERCENT, payload.volumePercent)
                putExtra(AlarmScheduler.EXTRA_CRESCENDO_ENABLED, payload.crescendoEnabled)
                putExtra(AlarmScheduler.EXTRA_VIBRATE_ENABLED, payload.vibrateEnabled)
            }
        }

        fun triggerGraceWindow() {
            activeInstance?.activateGraceWindowInternal()
        }

        fun stop(context: Context) {
            _isRinging.value = false
            _graceSecondsLeft.value = 0
            _activeAlarm.value = null
            runCatching {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.cancel(NOTIFICATION_ID)
            }
            activeInstance?.stopEverything()
                ?: runCatching {
                    context.startService(Intent(context, AlarmRingingService::class.java).apply {
                        action = ACTION_STOP
                    })
                }
        }
    }
}
