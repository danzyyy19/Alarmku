package com.terjaga.alarm

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.terjaga.alarm.data.model.AlarmItem
import com.terjaga.alarm.data.model.MissionType
import com.terjaga.alarm.engine.AlarmRingingService
import com.terjaga.alarm.engine.AlarmScheduler
import com.terjaga.alarm.ui.MainViewModel
import com.terjaga.alarm.ui.components.AlarmEditSheet
import com.terjaga.alarm.ui.components.CreateGroupDialog
import com.terjaga.alarm.ui.icons.AppIcons
import com.terjaga.alarm.ui.ringing.AlarmRingActivity
import com.terjaga.alarm.ui.screens.AlarmHomeScreen
import com.terjaga.alarm.ui.screens.MissionConfigScreen
import com.terjaga.alarm.ui.screens.ThemeSettingsScreen
import com.terjaga.alarm.ui.screens.WorldClockScreen
import com.terjaga.alarm.ui.theme.TerjagaTheme

private enum class MainTab(val label: String) {
    ALARM("Alarm"),
    WORLD("Jam Dunia"),
    MISSIONS("Misi"),
    THEMES("Tema")
}

class MainActivity : ComponentActivity() {

    private var focusAlarmIdExtra by mutableLongStateOf(0L)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        focusAlarmIdExtra = intent?.getLongExtra(AlarmScheduler.EXTRA_FOCUS_ALARM_ID, 0L) ?: 0L

        val app = application as TerjagaApp

        setContent {
            val vm: MainViewModel = viewModel(factory = MainViewModel.Factory(app.container))
            val uiState by vm.uiState.collectAsState()
            val activeRingingAlarm by AlarmRingingService.activeAlarm.collectAsState()

            // Whenever an alarm starts ringing while MainActivity is active/open, jump straight to the ringing alarm screen
            LaunchedEffect(activeRingingAlarm) {
                if (activeRingingAlarm != null) {
                    redirectIfRinging()
                }
            }

            TerjagaTheme(
                themeId = uiState.preferences.themeId,
                brightnessMode = uiState.preferences.brightnessMode
            ) {
                TerjagaMainShell(
                    vm = vm,
                    focusAlarmId = focusAlarmIdExtra,
                    onConsumedFocusAlarm = { focusAlarmIdExtra = 0L }
                )
            }
        }
        redirectIfRinging()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        focusAlarmIdExtra = intent.getLongExtra(AlarmScheduler.EXTRA_FOCUS_ALARM_ID, 0L)
        redirectIfRinging()
    }

    override fun onResume() {
        super.onResume()
        redirectIfRinging()
    }

    private fun redirectIfRinging(): Boolean {
        val active = AlarmRingingService.activeAlarm.value
        if (AlarmRingingService.isRinging.value && active != null) {
            val ringIntent = AlarmRingingService.buildRingActivityIntent(this, active)
            startActivity(ringIntent)
            return true
        }
        return false
    }
}

@Composable
private fun TerjagaMainShell(
    vm: MainViewModel,
    focusAlarmId: Long,
    onConsumedFocusAlarm: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by vm.uiState.collectAsState()
    var activeTab by remember { mutableStateOf(MainTab.ALARM) }
    var editingAlarm by remember { mutableStateOf<AlarmItem?>(null) }
    var showCreateGroup by remember { mutableStateOf(false) }
    var isSelectionMode by remember { mutableStateOf(false) }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    var missingExactAlarm by remember { mutableStateOf(false) }
    var missingFullScreenIntent by remember { mutableStateOf(false) }
    var missingOverlay by remember { mutableStateOf(false) }

    fun refreshPermissions() {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        missingExactAlarm = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        missingFullScreenIntent = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && !nm.canUseFullScreenIntent()

        missingOverlay = !Settings.canDrawOverlays(context)
    }

    LaunchedEffect(Unit) {
        refreshPermissions()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    // If launched from a pre-alarm notification for a specific alarm, open that alarm
    LaunchedEffect(focusAlarmId, uiState.groupsWithAlarms) {
        if (focusAlarmId > 0L && uiState.groupsWithAlarms.isNotEmpty()) {
            val found = uiState.groupsWithAlarms.flatMap { it.alarms }.find { it.id == focusAlarmId }
            if (found != null) {
                activeTab = MainTab.ALARM
                editingAlarm = found
            }
            onConsumedFocusAlarm()
        }
    }

    fun launchRingSimulation(
        label: String,
        hour: Int,
        minute: Int,
        missions: List<MissionType>,
        recheck: Boolean,
        ringtoneUri: String = uiState.preferences.defaultRingtoneUri,
        ringtoneTitle: String = uiState.preferences.defaultRingtoneTitle,
        volumePercent: Int = uiState.preferences.defaultVolumePercent
    ) {
        val intent = Intent(context, AlarmRingActivity::class.java).apply {
            putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, label)
            putExtra(AlarmScheduler.EXTRA_ALARM_HOUR, hour)
            putExtra(AlarmScheduler.EXTRA_ALARM_MINUTE, minute)
            putExtra(AlarmScheduler.EXTRA_MISSIONS_CSV, missions.joinToString(",") { it.name })
            putExtra(AlarmScheduler.EXTRA_RECHECK_ENABLED, recheck)
            putExtra(AlarmScheduler.EXTRA_RINGTONE_URI, ringtoneUri)
            putExtra(AlarmScheduler.EXTRA_RINGTONE_TITLE, ringtoneTitle)
            putExtra(AlarmScheduler.EXTRA_VOLUME_PERCENT, volumePercent)
            putExtra(AlarmRingActivity.EXTRA_IS_TEST_MODE, true)
        }
        context.startActivity(intent)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                floatingActionButton = {
                    if (activeTab == MainTab.ALARM && !isSelectionMode && editingAlarm == null) {
                        FloatingActionButton(
                            onClick = {
                                val defaultGroupId = uiState.groupsWithAlarms.firstOrNull()?.group?.id ?: 0L
                                if (defaultGroupId == 0L) {
                                    showCreateGroup = true
                                } else {
                                    editingAlarm = AlarmItem(
                                        groupId = defaultGroupId,
                                        hour = 6,
                                        minute = 0,
                                        label = "Alarm Baru",
                                        repeatDays = emptySet(),
                                        missions = uiState.preferences.defaultMissions,
                                        recheckEnabled = uiState.preferences.defaultRecheckEnabled,
                                        ringtoneUri = uiState.preferences.defaultRingtoneUri,
                                        ringtoneTitle = uiState.preferences.defaultRingtoneTitle,
                                        volumePercent = uiState.preferences.defaultVolumePercent
                                    )
                                }
                            },
                            shape = RoundedCornerShape(18.dp),
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ) {
                            Icon(
                                imageVector = AppIcons.Plus,
                                contentDescription = "Tambah Alarm",
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                },
                bottomBar = {
                    if (!useRail && !isSelectionMode && editingAlarm == null) {
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                            MainTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { activeTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = tabIcon(tab, selected),
                                            contentDescription = tab.label,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    },
                                    label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail && editingAlarm == null) {
                        NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                            MainTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { activeTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = tabIcon(tab, selected),
                                            contentDescription = tab.label,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    },
                                    label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }

                    when (activeTab) {
                        MainTab.ALARM -> AlarmHomeScreen(
                            groupsWithAlarms = uiState.groupsWithAlarms,
                            preferences = uiState.preferences,
                            missingExactAlarmPermission = missingExactAlarm,
                            missingFullScreenIntentPermission = missingFullScreenIntent,
                            missingOverlayPermission = missingOverlay,
                            onRequestExactAlarmPermission = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    context.startActivity(
                                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                            data = Uri.parse("package:${context.packageName}")
                                        }
                                    )
                                }
                            },
                            onRequestFullScreenIntentPermission = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                                    context.startActivity(
                                        Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                                            data = Uri.parse("package:${context.packageName}")
                                        }
                                    )
                                }
                            },
                            onRequestOverlayPermission = {
                                context.startActivity(
                                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                    }
                                )
                            },
                            onToggleClockMode = vm::setClockDisplayMode,
                            onToggleGroupExpanded = vm::toggleGroupExpanded,
                            onToggleGroupEnabled = vm::toggleGroupEnabled,
                            onToggleAlarmEnabled = vm::toggleAlarmEnabled,
                            onEditAlarm = { editingAlarm = it },
                            onTestAlarm = { alarm ->
                                launchRingSimulation(
                                    label = alarm.label,
                                    hour = alarm.hour,
                                    minute = alarm.minute,
                                    missions = alarm.missions,
                                    recheck = alarm.recheckEnabled,
                                    ringtoneUri = alarm.ringtoneUri,
                                    ringtoneTitle = alarm.ringtoneTitle,
                                    volumePercent = alarm.volumePercent
                                )
                            },
                            onOpenNewGroupDialog = { showCreateGroup = true },
                            onUpdateGroup = vm::updateGroup,
                            onDeleteGroup = vm::deleteGroup,
                            onBulkSetEnabled = vm::setAlarmsEnabled,
                            onBulkDelete = vm::deleteAlarms,
                            onBulkMoveGroup = vm::moveAlarmsToGroup,
                            onBulkUpdateRepeatDays = vm::updateAlarmsRepeatDays,
                            onSelectionModeChanged = { isSelectionMode = it },
                            modifier = Modifier.weight(1f)
                        )

                        MainTab.WORLD -> WorldClockScreen(
                            preferences = uiState.preferences,
                            syncStatus = uiState.worldSyncStatus,
                            searchQuery = uiState.worldSearchQuery,
                            travelHours = uiState.worldTravelHours,
                            onSearchChange = vm::setWorldSearchQuery,
                            onAddCity = vm::addWorldCity,
                            onRemoveCity = vm::removeWorldCity,
                            onTravelHoursChange = vm::setWorldTravelHours,
                            onToggleDisplayMode = vm::setWorldClockDisplayMode,
                            onSyncNow = vm::syncWorldTime,
                            modifier = Modifier.weight(1f)
                        )

                        MainTab.MISSIONS -> MissionConfigScreen(
                            preferences = uiState.preferences,
                            onSelectPreset = vm::applyMissionPreset,
                            onToggleMission = vm::toggleDefaultMission,
                            onMoveMission = vm::moveDefaultMission,
                            onToggleRecheck = vm::setDefaultRecheck,
                            onSaveQrValue = vm::setRegisteredQr,
                            onSaveDefaultRingtone = vm::setDefaultRingtone,
                            onSaveDefaultVolume = vm::setDefaultVolumePercent,
                            onTestMissions = { missions, recheck ->
                                launchRingSimulation(
                                    label = "Simulasi Misi",
                                    hour = 6,
                                    minute = 0,
                                    missions = missions,
                                    recheck = recheck
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )

                        MainTab.THEMES -> ThemeSettingsScreen(
                            preferences = uiState.preferences,
                            onSelectBrightness = vm::setBrightnessMode,
                            onSelectTheme = vm::setThemeId,
                            onSelectAnalogStyle = vm::setAnalogDialStyle,
                            onToggleShowSeconds = vm::setShowSeconds,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Full-Screen Swipe-Proof Alarm Editor Overlay
        AnimatedVisibility(
            visible = editingAlarm != null,
            enter = slideInVertically(initialOffsetY = { it / 5 }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it / 5 }) + fadeOut()
        ) {
            editingAlarm?.let { alarmToEdit ->
                AlarmEditSheet(
                    initialAlarm = alarmToEdit,
                    groups = uiState.groupsWithAlarms.map { it.group },
                    onDismiss = { editingAlarm = null },
                    onSave = { updated ->
                        vm.saveAlarm(updated)
                        editingAlarm = null
                    },
                    onDelete = if (alarmToEdit.id != 0L) {
                        { id ->
                            vm.deleteAlarm(id)
                            editingAlarm = null
                        }
                    } else null
                )
            }
        }
    }

    if (showCreateGroup) {
        CreateGroupDialog(
            onDismiss = { showCreateGroup = false },
            onCreate = { name, iconType ->
                vm.createGroup(name, iconType)
                showCreateGroup = false
            }
        )
    }
}

private fun tabIcon(tab: MainTab, selected: Boolean) = when (tab) {
    MainTab.ALARM -> if (selected) AppIcons.AlarmFilled else AppIcons.AlarmOutline
    MainTab.WORLD -> if (selected) AppIcons.GlobeFilled else AppIcons.GlobeOutline
    MainTab.MISSIONS -> if (selected) AppIcons.ShieldCheckFilled else AppIcons.ShieldCheckOutline
    MainTab.THEMES -> if (selected) AppIcons.PaletteFilled else AppIcons.PaletteOutline
}
