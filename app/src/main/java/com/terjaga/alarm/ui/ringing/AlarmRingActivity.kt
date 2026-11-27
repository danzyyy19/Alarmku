package com.terjaga.alarm.ui.ringing

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.terjaga.alarm.TerjagaApp
import com.terjaga.alarm.data.model.MissionType
import com.terjaga.alarm.data.model.UserPreferences
import com.terjaga.alarm.engine.AlarmRingingService
import com.terjaga.alarm.engine.AlarmScheduler
import com.terjaga.alarm.ui.icons.AppIcons
import com.terjaga.alarm.ui.theme.LocalTerjagaColors
import com.terjaga.alarm.ui.theme.TerjagaTheme
import com.terjaga.alarm.verification.FaceVerificationAnalyzer
import com.terjaga.alarm.verification.FaceVerificationStatus
import com.terjaga.alarm.verification.LightSensorTracker
import com.terjaga.alarm.verification.NormalizedPoint
import com.terjaga.alarm.verification.PoseChallengeEngine
import com.terjaga.alarm.verification.PoseMotionAnalyzer
import com.terjaga.alarm.verification.PoseMotionStatus
import com.terjaga.alarm.verification.QrBarcodeAnalyzer
import kotlinx.coroutines.delay
import java.util.concurrent.Executors
import kotlin.random.Random

class AlarmRingActivity : ComponentActivity() {

    private var allowClose = false
    private var intentState by mutableStateOf<Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureLockScreenWindow()
        intentState = intent

        val app = application as TerjagaApp

        setContent {
            val prefs by app.container.preferences.preferencesFlow.collectAsState(initial = UserPreferences())
            val graceSeconds by AlarmRingingService.graceSecondsLeft.collectAsState()
            val liveActiveAlarm by AlarmRingingService.activeAlarm.collectAsState()
            val currentIntent = intentState ?: intent

            val isTestMode = currentIntent.getBooleanExtra(EXTRA_IS_TEST_MODE, false)
            val activePayload = if (!isTestMode) liveActiveAlarm else null

            val alarmId = activePayload?.alarmId ?: currentIntent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, 0L)
            val label = activePayload?.label ?: currentIntent.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL) ?: "Alarm"
            val hour = activePayload?.hour ?: currentIntent.getIntExtra(AlarmScheduler.EXTRA_ALARM_HOUR, 6)
            val minute = activePayload?.minute ?: currentIntent.getIntExtra(AlarmScheduler.EXTRA_ALARM_MINUTE, 0)
            val missionsCsv = activePayload?.missionsCsv ?: currentIntent.getStringExtra(AlarmScheduler.EXTRA_MISSIONS_CSV) ?: MissionType.FACE_EYES.name
            val recheckEnabled = activePayload?.recheckEnabled ?: currentIntent.getBooleanExtra(AlarmScheduler.EXTRA_RECHECK_ENABLED, false)
            val isRelapse = activePayload?.isRelapse ?: currentIntent.getBooleanExtra(AlarmScheduler.EXTRA_IS_RELAPSE, false)
            val ringtoneUri = activePayload?.ringtoneUri ?: currentIntent.getStringExtra(AlarmScheduler.EXTRA_RINGTONE_URI) ?: ""
            val ringtoneTitle = activePayload?.ringtoneTitle ?: currentIntent.getStringExtra(AlarmScheduler.EXTRA_RINGTONE_TITLE) ?: "Default Sistem"
            val volumePercent = activePayload?.volumePercent ?: currentIntent.getIntExtra(AlarmScheduler.EXTRA_VOLUME_PERCENT, 85)
            val crescendoEnabled = activePayload?.crescendoEnabled ?: currentIntent.getBooleanExtra(AlarmScheduler.EXTRA_CRESCENDO_ENABLED, true)
            val vibrateEnabled = activePayload?.vibrateEnabled ?: currentIntent.getBooleanExtra(AlarmScheduler.EXTRA_VIBRATE_ENABLED, true)
            val sessionKey = "${alarmId}_${activePayload?.triggeredAtMs ?: 0L}_${isTestMode}"

            val steps = remember(missionsCsv) {
                missionsCsv
                    .split(",")
                    .mapNotNull { runCatching { MissionType.valueOf(it.trim()) }.getOrNull() }
                    .ifEmpty { listOf(MissionType.FACE_EYES) }
            }

            TerjagaTheme(
                themeId = prefs.themeId,
                brightnessMode = prefs.brightnessMode
            ) {
                key(sessionKey) {
                    VerificationFlowScreen(
                        timeText = String.format("%02d:%02d", hour, minute),
                        alarmLabel = label,
                        ringtoneTitle = ringtoneTitle,
                        volumePercent = volumePercent,
                        steps = steps,
                        recheckEnabled = recheckEnabled,
                        isRelapse = isRelapse,
                        isTestMode = isTestMode,
                        graceSeconds = graceSeconds,
                        registeredQr = prefs.registeredQrValue,
                        onEngageActivity = {
                            if (!isTestMode) AlarmRingingService.triggerGraceWindow()
                        },
                        onAllCompleted = {
                            allowClose = true
                            if (!isTestMode) {
                                AlarmRingingService.stop(this)
                                if (recheckEnabled) {
                                    app.container.scheduler.scheduleWakeUpRecheck(
                                        alarmId = alarmId,
                                        label = label,
                                        hour = hour,
                                        minute = minute,
                                        missionsCsv = missionsCsv,
                                        ringtoneUri = ringtoneUri,
                                        ringtoneTitle = ringtoneTitle,
                                        volumePercent = volumePercent,
                                        crescendoEnabled = crescendoEnabled,
                                        vibrateEnabled = vibrateEnabled,
                                        delayMinutes = 5L
                                    )
                                }
                            }
                            finish()
                        },
                        onEmergencyDismiss = {
                            allowClose = true
                            if (!isTestMode) {
                                AlarmRingingService.stop(this)
                            }
                            finish()
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intentState = intent
        allowClose = false
    }

    private fun configureLockScreenWindow() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (!allowClose && (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN || keyCode == KeyEvent.KEYCODE_VOLUME_UP)) {
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    companion object {
        const val EXTRA_IS_TEST_MODE = "extra_is_test_mode"
    }
}

@Composable
private fun VerificationFlowScreen(
    timeText: String,
    alarmLabel: String,
    ringtoneTitle: String,
    volumePercent: Int,
    steps: List<MissionType>,
    recheckEnabled: Boolean,
    isRelapse: Boolean,
    isTestMode: Boolean,
    graceSeconds: Int,
    registeredQr: String,
    onEngageActivity: () -> Unit,
    onAllCompleted: () -> Unit,
    onEmergencyDismiss: () -> Unit
) {
    val ext = LocalTerjagaColors.current
    val appContext = LocalContext.current.applicationContext
    var stepIndex by remember { mutableIntStateOf(0) }
    var completed by remember { mutableStateOf(false) }
    var showEmergency by remember { mutableStateOf(false) }
    val emergencyCode = remember {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        (1..12).map { chars[Random.nextInt(chars.length)] }.joinToString("")
    }
    var emergencyInput by remember { mutableStateOf("") }

    BackHandler(enabled = !completed) {
        if (isTestMode) onEmergencyDismiss()
    }
    BackHandler(enabled = completed) {
        onAllCompleted()
    }

    LaunchedEffect(completed) {
        if (completed && !isTestMode) {
            AlarmRingingService.stop(appContext)
        }
    }

    fun advanceStep() {
        onEngageActivity()
        if (stepIndex < steps.lastIndex) {
            stepIndex += 1
        } else {
            completed = true
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Progress & Audio Status
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.VolumeWave,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = when {
                                    isTestMode -> "Mode Uji · $volumePercent%"
                                    isRelapse -> "Re-Check Gagal · $volumePercent%"
                                    graceSeconds > 0 -> "Redam ${graceSeconds}d"
                                    else -> "Alarm Berbunyi · $volumePercent%"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    Text(
                        text = ringtoneTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .padding(horizontal = 8.dp)
                    )

                    if (isTestMode) {
                        TextButton(onClick = onEmergencyDismiss) {
                            Text("Tutup")
                        }
                    }
                }

                // Segmented Progress Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    steps.forEachIndexed { idx, _ ->
                        val color = when {
                            completed || idx < stepIndex -> ext.success
                            idx == stepIndex -> MaterialTheme.colorScheme.primary
                            else -> ext.subtleSurface
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(5.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(color)
                        )
                    }
                }
            }

            // Center Content
            when {
                showEmergency -> {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.border)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("Keluar Darurat", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.error)
                            Text(
                                text = emergencyCode,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            OutlinedTextField(
                                value = emergencyInput,
                                onValueChange = { emergencyInput = it.uppercase() },
                                placeholder = { Text("Ketik kode") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showEmergency = false },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Kembali") }
                                Button(
                                    onClick = onEmergencyDismiss,
                                    enabled = emergencyInput.trim() == emergencyCode,
                                    modifier = Modifier.weight(1f)
                                ) { Text("Matikan") }
                            }
                        }
                    }
                }

                completed -> {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(72.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = AppIcons.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                        Text("Terjaga", style = MaterialTheme.typography.headlineLarge)
                        if (recheckEnabled) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = ext.subtleSurface,
                                border = BorderStroke(1.dp, ext.border)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = AppIcons.ReCheck,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text("Re-Check aktif dalam 5 menit", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                        Button(
                            onClick = onAllCompleted,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text("Selesai")
                        }
                    }
                }

                else -> {
                    val currentMission = steps[stepIndex]
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = timeText,
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.forMission(currentMission),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "$alarmLabel · ${currentMission.label} (${stepIndex + 1}/${steps.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        key(stepIndex) {
                            when (currentMission) {
                                MissionType.FACE_EYES -> FaceMissionCard(
                                    onEngage = onEngageActivity,
                                    onPassed = { advanceStep() }
                                )
                                MissionType.BODY_MOTION -> CameraPoseMotionCard(
                                    onEngage = onEngageActivity,
                                    onPassed = { advanceStep() }
                                )
                                MissionType.QR_SCAN -> QrMissionCard(
                                    expectedCode = registeredQr,
                                    onEngage = onEngageActivity,
                                    onPassed = { advanceStep() }
                                )
                                MissionType.LIGHT_CHECK -> LightMissionCard(
                                    onEngage = onEngageActivity,
                                    onPassed = { advanceStep() }
                                )
                                MissionType.MEMORY_GRID -> MemoryGridMissionCard(
                                    stepSeed = stepIndex,
                                    onEngage = onEngageActivity,
                                    onPassed = { advanceStep() }
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Footer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isTestMode) "Simulasi aktif" else "Terkunci sampai selesai",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!completed && !showEmergency) {
                    TextButton(onClick = { showEmergency = true }) {
                        Text("Darurat", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun FaceMissionCard(
    onEngage: () -> Unit,
    onPassed: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val ext = LocalTerjagaColors.current
    val currentOnEngage by rememberUpdatedState(onEngage)
    val currentOnPassed by rememberUpdatedState(onPassed)

    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPerm = granted
    }

    var status by remember { mutableStateOf(FaceVerificationStatus()) }
    var eyesAchieved by remember { mutableStateOf(false) }
    var headTurnAchieved by remember { mutableStateOf(false) }

    LaunchedEffect(status) {
        if (status.faceDetected) {
            currentOnEngage()
            if (status.eyesOpen) eyesAchieved = true
            if (status.turnedHead) headTurnAchieved = true
        }
    }

    val readyToAdvance = eyesAchieved && headTurnAchieved
    LaunchedEffect(readyToAdvance) {
        if (readyToAdvance) {
            delay(280)
            currentOnPassed()
        }
    }

    val ringColor = when {
        readyToAdvance -> ext.success
        status.faceDetected -> MaterialTheme.colorScheme.primary
        else -> ext.border
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.border)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (hasCameraPerm) {
                val previewView = remember {
                    PreviewView(context).apply {
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    }
                }
                val executor = remember { Executors.newSingleThreadExecutor() }

                DisposableEffect(lifecycleOwner) {
                    var disposed = false
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                    val analyzer = FaceVerificationAnalyzer { newStatus ->
                        if (!disposed) status = newStatus
                    }
                    cameraProviderFuture.addListener({
                        if (disposed) return@addListener
                        runCatching {
                            val provider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.surfaceProvider = previewView.surfaceProvider
                            }
                            val analysis = ImageAnalysis.Builder()
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()
                                .also { it.setAnalyzer(executor, analyzer) }
                            provider.unbindAll()
                            provider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_FRONT_CAMERA,
                                preview,
                                analysis
                            )
                        }
                    }, ContextCompat.getMainExecutor(context))

                    onDispose {
                        disposed = true
                        if (cameraProviderFuture.isDone) {
                            runCatching { cameraProviderFuture.get().unbindAll() }
                        }
                        analyzer.close()
                        executor.shutdown()
                    }
                }

                Box(
                    modifier = Modifier
                        .size(210.dp)
                        .clip(CircleShape)
                        .border(3.dp, ringColor, CircleShape)
                ) {
                    AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(160.dp)
                        .clip(CircleShape)
                        .background(ext.subtleSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AppIcons.FaceScan,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(56.dp)
                    )
                }
                Button(onClick = { permLauncher.launch(Manifest.permission.CAMERA) }) {
                    Text("Izinkan Kamera")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusChip("Wajah", status.faceDetected || readyToAdvance, Modifier.weight(1f))
                StatusChip("Mata Buka", eyesAchieved, Modifier.weight(1f))
                StatusChip("Tengok", headTurnAchieved, Modifier.weight(1f))
            }

            if (!hasCameraPerm) {
                OutlinedButton(onClick = onPassed, modifier = Modifier.fillMaxWidth()) {
                    Text("Lewati (Kamera Mati)")
                }
            }
        }
    }
}

@Composable
private fun QrMissionCard(
    expectedCode: String,
    onEngage: () -> Unit,
    onPassed: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val ext = LocalTerjagaColors.current
    val currentOnEngage by rememberUpdatedState(onEngage)
    val currentOnPassed by rememberUpdatedState(onPassed)
    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPerm = granted
    }
    var matched by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.border)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (hasCameraPerm) {
                val previewView = remember {
                    PreviewView(context).apply {
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    }
                }
                val executor = remember { Executors.newSingleThreadExecutor() }

                DisposableEffect(lifecycleOwner) {
                    var disposed = false
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                    val analyzer = QrBarcodeAnalyzer(expectedCode) {
                        if (!disposed && !matched) {
                            matched = true
                            currentOnEngage()
                            currentOnPassed()
                        }
                    }
                    cameraProviderFuture.addListener({
                        if (disposed) return@addListener
                        runCatching {
                            val provider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.surfaceProvider = previewView.surfaceProvider
                            }
                            val analysis = ImageAnalysis.Builder()
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()
                                .also { it.setAnalyzer(executor, analyzer) }
                            provider.unbindAll()
                            provider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                analysis
                            )
                        }
                    }, ContextCompat.getMainExecutor(context))

                    onDispose {
                        disposed = true
                        if (cameraProviderFuture.isDone) {
                            runCatching { cameraProviderFuture.get().unbindAll() }
                        }
                        analyzer.close()
                        executor.shutdown()
                    }
                }

                Box(
                    modifier = Modifier
                        .size(210.dp)
                        .clip(RoundedCornerShape(20.dp))
                ) {
                    AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
                }
            } else {
                Icon(
                    imageVector = AppIcons.QrScan,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(64.dp)
                )
                Button(onClick = { permLauncher.launch(Manifest.permission.CAMERA) }) {
                    Text("Izinkan Kamera")
                }
                OutlinedButton(onClick = onPassed, modifier = Modifier.fillMaxWidth()) {
                    Text("Lewati (Kamera Mati)")
                }
            }
        }
    }
}

@Composable
private fun CameraPoseMotionCard(
    onEngage: () -> Unit,
    onPassed: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val ext = LocalTerjagaColors.current
    val currentOnEngage by rememberUpdatedState(onEngage)
    val currentOnPassed by rememberUpdatedState(onPassed)
    val challengeSequence = remember { PoseChallengeEngine.generateSequence(count = 5) }

    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPerm = granted
    }

    var useFrontCamera by remember { mutableStateOf(true) }
    var poseState by remember {
        mutableStateOf(
            PoseMotionStatus(
                totalSteps = challengeSequence.size,
                activeChallenge = challengeSequence.first()
            )
        )
    }

    LaunchedEffect(poseState.currentStepIndex, poseState.poseMatched) {
        if (poseState.currentStepIndex > 0 || poseState.poseMatched) {
            currentOnEngage()
        }
    }

    LaunchedEffect(poseState.completed) {
        if (poseState.completed) {
            delay(260)
            currentOnPassed()
        }
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val successColor = ext.success

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.border)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${poseState.currentStepIndex} / ${poseState.totalSteps}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (poseState.poseMatched) MaterialTheme.colorScheme.primaryContainer else ext.subtleSurface
                ) {
                    Text(
                        text = if (poseState.completed) "Selesai" else poseState.activeChallenge.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (poseState.poseMatched) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            // Segmented step bar + hold fill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (i in 0 until poseState.totalSteps) {
                    val fillFraction = when {
                        i < poseState.currentStepIndex -> 1f
                        i == poseState.currentStepIndex -> poseState.holdProgress
                        else -> 0f
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(ext.subtleSurface)
                    ) {
                        if (fillFraction > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fillFraction)
                                    .height(6.dp)
                                    .background(if (i < poseState.currentStepIndex) successColor else primaryColor)
                            )
                        }
                    }
                }
            }

            if (hasCameraPerm) {
                val previewView = remember {
                    PreviewView(context).apply {
                        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                        scaleType = PreviewView.ScaleType.FIT_CENTER
                    }
                }
                val executor = remember { Executors.newSingleThreadExecutor() }

                DisposableEffect(lifecycleOwner, useFrontCamera) {
                    var disposed = false
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                    val analyzer = PoseMotionAnalyzer(
                        challenges = challengeSequence,
                        mirrorHorizontal = useFrontCamera
                    ) { next ->
                        if (!disposed) poseState = next
                    }
                    cameraProviderFuture.addListener({
                        if (disposed) return@addListener
                        runCatching {
                            val provider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.surfaceProvider = previewView.surfaceProvider
                            }
                            val analysis = ImageAnalysis.Builder()
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()
                                .also { it.setAnalyzer(executor, analyzer) }
                            val selector = if (useFrontCamera) {
                                CameraSelector.DEFAULT_FRONT_CAMERA
                            } else {
                                CameraSelector.DEFAULT_BACK_CAMERA
                            }
                            provider.unbindAll()
                            provider.bindToLifecycle(lifecycleOwner, selector, preview, analysis)
                        }
                    }, ContextCompat.getMainExecutor(context))

                    onDispose {
                        disposed = true
                        if (cameraProviderFuture.isDone) {
                            runCatching { cameraProviderFuture.get().unbindAll() }
                        }
                        analyzer.close()
                        executor.shutdown()
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.76f)
                        .aspectRatio(3f / 4f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(ext.subtleSurface)
                ) {
                    AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())

                    // Full-body live skeletal pose overlay (arms + torso + legs)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val sk = poseState.skeleton
                        val lineColor = if (poseState.poseMatched) successColor else primaryColor

                        fun toPx(p: NormalizedPoint): Offset = Offset(p.x * size.width, p.y * size.height)
                        fun link(a: NormalizedPoint?, b: NormalizedPoint?) {
                            if (a != null && b != null) {
                                drawLine(
                                    color = lineColor,
                                    start = toPx(a),
                                    end = toPx(b),
                                    strokeWidth = 3.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                        fun joint(p: NormalizedPoint?) {
                            if (p != null) {
                                drawCircle(
                                    color = lineColor,
                                    radius = 4.5.dp.toPx(),
                                    center = toPx(p)
                                )
                            }
                        }

                        // Arms & torso
                        link(sk.leftShoulder, sk.rightShoulder)
                        link(sk.leftShoulder, sk.leftElbow)
                        link(sk.leftElbow, sk.leftWrist)
                        link(sk.rightShoulder, sk.rightElbow)
                        link(sk.rightElbow, sk.rightWrist)
                        link(sk.leftShoulder, sk.leftHip)
                        link(sk.rightShoulder, sk.rightHip)
                        link(sk.leftHip, sk.rightHip)

                        // Legs
                        link(sk.leftHip, sk.leftKnee)
                        link(sk.leftKnee, sk.leftAnkle)
                        link(sk.rightHip, sk.rightKnee)
                        link(sk.rightKnee, sk.rightAnkle)

                        listOf(
                            sk.nose,
                            sk.leftShoulder, sk.rightShoulder,
                            sk.leftElbow, sk.rightElbow,
                            sk.leftWrist, sk.rightWrist,
                            sk.leftHip, sk.rightHip,
                            sk.leftKnee, sk.rightKnee,
                            sk.leftAnkle, sk.rightAnkle
                        ).forEach(::joint)
                    }

                    // Camera flip pill
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { useFrontCamera = !useFrontCamera },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                    ) {
                        Text(
                            text = if (useFrontCamera) "Depan" else "Belakang",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }

                    // Concise visibility cue only when needed
                    val hintText = when {
                        !poseState.isStable -> "Tahan HP Stabil"
                        !poseState.bodyVisible && poseState.activeChallenge.needsLegs -> "Mundur · Perlihatkan Kaki"
                        !poseState.bodyVisible -> "Posisikan Tubuh"
                        else -> null
                    }
                    if (hintText != null) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 10.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
                        ) {
                            Text(
                                text = hintText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            } else {
                Icon(
                    imageVector = AppIcons.BodyMotion,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(56.dp)
                )
                Button(onClick = { permLauncher.launch(Manifest.permission.CAMERA) }) {
                    Text("Izinkan Kamera")
                }
                OutlinedButton(onClick = onPassed, modifier = Modifier.fillMaxWidth()) {
                    Text("Lewati (Kamera Mati)")
                }
            }
        }
    }
}

@Composable
private fun LightMissionCard(
    onEngage: () -> Unit,
    onPassed: () -> Unit
) {
    val context = LocalContext.current
    val ext = LocalTerjagaColors.current
    val tracker = remember { LightSensorTracker(context) }
    val targetLux = 120f
    var lux by remember { mutableFloatStateOf(0f) }
    var passedOnce by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        tracker.observeLight(targetLux).collect { reading ->
            lux = reading.lux
            if (lux >= targetLux && !passedOnce) {
                onEngage()
                passedOnce = true
                delay(400)
                onPassed()
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.border)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(
                imageVector = AppIcons.LightBulb,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp)
            )
            Text(
                text = "${lux.toInt()} / ${targetLux.toInt()} lux",
                style = MaterialTheme.typography.headlineLarge
            )
            LinearProgressIndicator(
                progress = { (lux / targetLux).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
            )
            Text(
                text = "Nyalakan lampu kamar",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!tracker.hasLightSensor) {
                OutlinedButton(onClick = onPassed, modifier = Modifier.fillMaxWidth()) {
                    Text("Lanjut (Tanpa Sensor Cahaya)")
                }
            }
        }
    }
}

@Composable
private fun MemoryGridMissionCard(
    stepSeed: Int,
    onEngage: () -> Unit,
    onPassed: () -> Unit
) {
    val ext = LocalTerjagaColors.current
    val pattern = remember(stepSeed) { (0..8).shuffled().take(4).toSet() }
    var isPreview by remember(stepSeed) { mutableStateOf(true) }
    val picked = remember(stepSeed) { mutableStateListOf<Int>() }

    LaunchedEffect(isPreview, stepSeed) {
        if (isPreview) {
            delay(1600)
            isPreview = false
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, ext.border)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (isPreview) "Hafalkan Pola" else "Ketuk 4 Kotak (${picked.size}/4)",
                style = MaterialTheme.typography.titleMedium
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (r in 0..2) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (c in 0..2) {
                            val idx = r * 3 + c
                            val lit = (isPreview && idx in pattern) || idx in picked
                            Surface(
                                modifier = Modifier
                                    .size(66.dp)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(enabled = !isPreview) {
                                        onEngage()
                                        if (idx in pattern) {
                                            if (idx !in picked) picked.add(idx)
                                            if (picked.size == pattern.size) {
                                                onPassed()
                                            }
                                        } else {
                                            picked.clear()
                                            isPreview = true
                                        }
                                    },
                                shape = RoundedCornerShape(14.dp),
                                color = if (lit) MaterialTheme.colorScheme.primary else ext.subtleSurface,
                                border = BorderStroke(1.dp, if (lit) MaterialTheme.colorScheme.primary else ext.border)
                            ) {}
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusChip(
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    val ext = LocalTerjagaColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = if (active) MaterialTheme.colorScheme.primaryContainer else ext.subtleSurface
    ) {
        Row(
            modifier = Modifier.padding(vertical = 7.dp, horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
        ) {
            if (active) {
                Icon(
                    imageVector = AppIcons.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
