package com.terjaga.alarm.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.terjaga.alarm.data.model.AlarmGroup
import com.terjaga.alarm.data.model.AlarmItem
import com.terjaga.alarm.data.model.GroupIconType
import com.terjaga.alarm.data.model.MissionType
import com.terjaga.alarm.data.model.PreReminderMode
import com.terjaga.alarm.engine.AlarmTriggerCalculator
import com.terjaga.alarm.engine.RingtonePreviewPlayer
import com.terjaga.alarm.ui.icons.AppIcons
import com.terjaga.alarm.ui.theme.LocalTerjagaColors
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private val DAY_LABELS = listOf(
    DayOfWeek.MONDAY to "Sn",
    DayOfWeek.TUESDAY to "Sl",
    DayOfWeek.WEDNESDAY to "Rb",
    DayOfWeek.THURSDAY to "Km",
    DayOfWeek.FRIDAY to "Jm",
    DayOfWeek.SATURDAY to "Sb",
    DayOfWeek.SUNDAY to "Mg"
)

private val WEEKDAYS = setOf(
    DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
    DayOfWeek.THURSDAY, DayOfWeek.FRIDAY
)
private val WEEKEND = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
private val EVERY_DAY = DayOfWeek.entries.toSet()
private val SINGLE_DATE_FMT = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale("id", "ID"))

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AlarmEditSheet(
    initialAlarm: AlarmItem,
    groups: List<AlarmGroup>,
    onDismiss: () -> Unit,
    onSave: (AlarmItem) -> Unit,
    onDelete: ((Long) -> Unit)? = null
) {
    val context = LocalContext.current
    val ext = LocalTerjagaColors.current
    val previewPlayer = remember { RingtonePreviewPlayer(context) }

    val timeState = rememberTimePickerState(
        initialHour = initialAlarm.hour,
        initialMinute = initialAlarm.minute,
        is24Hour = true
    )

    var label by remember(initialAlarm) { mutableStateOf(initialAlarm.label) }
    var selectedGroupId by remember(initialAlarm) { mutableStateOf(initialAlarm.groupId) }
    var isRecurring by remember(initialAlarm) { mutableStateOf(initialAlarm.repeatDays.isNotEmpty()) }
    var repeatDays by remember(initialAlarm) {
        mutableStateOf(
            if (initialAlarm.repeatDays.isNotEmpty()) initialAlarm.repeatDays else EVERY_DAY
        )
    }
    var specificDateEpochDay by remember(initialAlarm) { mutableStateOf(initialAlarm.specificDateEpochDay) }
    var ringtoneUri by remember(initialAlarm) { mutableStateOf(initialAlarm.ringtoneUri) }
    var ringtoneTitle by remember(initialAlarm) { mutableStateOf(initialAlarm.ringtoneTitle.ifBlank { "Default Sistem" }) }
    var volumePercent by remember(initialAlarm) { mutableIntStateOf(initialAlarm.volumePercent.coerceIn(10, 100)) }
    var crescendoEnabled by remember(initialAlarm) { mutableStateOf(initialAlarm.crescendoEnabled) }
    var vibrateEnabled by remember(initialAlarm) { mutableStateOf(initialAlarm.vibrateEnabled) }
    var preMinutes by remember(initialAlarm) { mutableIntStateOf(initialAlarm.preReminderMinutes) }
    var preMode by remember(initialAlarm) { mutableStateOf(initialAlarm.preReminderMode) }
    val selectedMissions = remember(initialAlarm) {
        mutableStateListOf<MissionType>().apply {
            addAll(initialAlarm.missions.ifEmpty { listOf(MissionType.FACE_EYES) })
        }
    }
    var recheckEnabled by remember(initialAlarm) { mutableStateOf(initialAlarm.recheckEnabled) }

    var showRingtonePicker by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var isTestingSound by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose { previewPlayer.stop() }
    }

    fun buildEditedAlarm(): AlarmItem = initialAlarm.copy(
        groupId = selectedGroupId,
        hour = timeState.hour,
        minute = timeState.minute,
        label = label.trim().ifEmpty { "Alarm" },
        repeatDays = if (isRecurring) repeatDays.ifEmpty { EVERY_DAY } else emptySet(),
        isEnabled = true,
        preReminderMinutes = preMinutes,
        preReminderMode = preMode,
        missions = selectedMissions.toList().ifEmpty { listOf(MissionType.FACE_EYES) },
        recheckEnabled = recheckEnabled,
        skipNextDateEpochDay = null,
        ringtoneUri = ringtoneUri,
        ringtoneTitle = ringtoneTitle.ifBlank { "Default Sistem" },
        volumePercent = volumePercent.coerceIn(10, 100),
        crescendoEnabled = crescendoEnabled,
        vibrateEnabled = vibrateEnabled,
        specificDateEpochDay = if (!isRecurring) specificDateEpochDay else null
    )

    val effectiveRepeat = if (isRecurring) repeatDays.ifEmpty { EVERY_DAY } else emptySet()
    val effectiveDate = if (!isRecurring) specificDateEpochDay else null
    val hasChanges = remember(
        initialAlarm,
        timeState.hour,
        timeState.minute,
        label,
        selectedGroupId,
        isRecurring,
        repeatDays,
        specificDateEpochDay,
        ringtoneUri,
        volumePercent,
        crescendoEnabled,
        vibrateEnabled,
        preMinutes,
        preMode,
        selectedMissions.toList(),
        recheckEnabled
    ) {
        timeState.hour != initialAlarm.hour ||
            timeState.minute != initialAlarm.minute ||
            label != initialAlarm.label ||
            selectedGroupId != initialAlarm.groupId ||
            effectiveRepeat != initialAlarm.repeatDays ||
            effectiveDate != initialAlarm.specificDateEpochDay ||
            ringtoneUri != initialAlarm.ringtoneUri ||
            volumePercent != initialAlarm.volumePercent ||
            crescendoEnabled != initialAlarm.crescendoEnabled ||
            vibrateEnabled != initialAlarm.vibrateEnabled ||
            preMinutes != initialAlarm.preReminderMinutes ||
            preMode != initialAlarm.preReminderMode ||
            selectedMissions.toList() != initialAlarm.missions ||
            recheckEnabled != initialAlarm.recheckEnabled
    }

    fun attemptClose() {
        previewPlayer.stop()
        isTestingSound = false
        if (hasChanges) {
            showDiscardDialog = true
        } else {
            onDismiss()
        }
    }

    // Intercept system back button so accidental back never silently drops unsaved alarm changes
    BackHandler {
        attemptClose()
    }

    val previewCandidate = buildEditedAlarm()
    val now = rememberCurrentZonedTime(tickMillis = 15_000L)
    val nextTrigger = remember(previewCandidate, now.minute) {
        AlarmTriggerCalculator.nextAlarmTrigger(previewCandidate, groupEnabled = true, now = now)
    }

    // Full-screen non-swipeable surface prevents accidental swipe-down dismissal while scrolling
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
        ) {
            // Sticky Top Bar (always visible regardless of scroll position)
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.border)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { attemptClose() }) {
                        Text("Batal")
                    }
                    Text(
                        text = if (initialAlarm.id == 0L) "Alarm Baru" else "Ubah Alarm",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Button(
                        onClick = {
                            previewPlayer.stop()
                            isTestingSound = false
                            onSave(buildEditedAlarm())
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text("Simpan")
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Time Input + Live Upcoming Trigger Badge
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.border)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp, horizontal = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TimeInput(state = timeState)

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        ) {
                            Text(
                                text = if (nextTrigger != null) {
                                    val rem = AlarmTriggerCalculator.formatRemainingDuration(now, nextTrigger)
                                    val dateHint = if (nextTrigger.toLocalDate() == now.toLocalDate()) "Hari ini" else nextTrigger.toLocalDate().format(SINGLE_DATE_FMT)
                                    "Berbunyi dalam $rem · $dateHint"
                                } else {
                                    "Tanggal yang dipilih sudah lewat"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Label Alarm") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                // Grup Alarm
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Grup",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        groups.forEach { group ->
                            val selected = group.id == selectedGroupId
                            FilterChip(
                                selected = selected,
                                onClick = { selectedGroupId = group.id },
                                label = { Text(group.name) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = AppIcons.forGroup(group.iconType),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    }
                }

                // Jadwal: Sekali vs Berulang
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ext.subtleSurface,
                    border = BorderStroke(1.dp, ext.border)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Pengulangan", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = if (isRecurring) "Berulang" else "Sekali",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        // Segmented Toggle: Sekali vs Berulang
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, ext.border)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(false to "Sekali", true to "Berulang").forEach { (recurringOpt, title) ->
                                    val active = isRecurring == recurringOpt
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(40.dp)
                                            .clip(RoundedCornerShape(9.dp))
                                            .clickable {
                                                isRecurring = recurringOpt
                                                if (recurringOpt && repeatDays.isEmpty()) {
                                                    repeatDays = EVERY_DAY
                                                }
                                            },
                                        shape = RoundedCornerShape(9.dp),
                                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = title,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (!isRecurring) {
                            // One-time schedule options: Auto Next vs Specific Date
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = specificDateEpochDay == null,
                                    onClick = { specificDateEpochDay = null },
                                    label = { Text("Otomatis Berikutnya") },
                                    modifier = Modifier.weight(1f)
                                )
                                FilterChip(
                                    selected = specificDateEpochDay != null,
                                    onClick = { showDatePicker = true },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = AppIcons.Calendar,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = specificDateEpochDay?.let {
                                                LocalDate.ofEpochDay(it).format(SINGLE_DATE_FMT)
                                            } ?: "Pilih Tanggal",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        } else {
                            // Recurring presets
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    "Setiap Hari" to EVERY_DAY,
                                    "Sen–Jum" to WEEKDAYS,
                                    "Sab–Min" to WEEKEND
                                ).forEach { (presetLabel, presetDays) ->
                                    val active = repeatDays == presetDays
                                    FilterChip(
                                        selected = active,
                                        onClick = { repeatDays = presetDays },
                                        label = { Text(presetLabel, maxLines = 1) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            // 7 Day Toggles
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                DAY_LABELS.forEach { (day, shortLabel) ->
                                    val active = day in repeatDays
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                if (active && repeatDays.size > 1) {
                                                    repeatDays = repeatDays - day
                                                } else if (!active) {
                                                    repeatDays = repeatDays + day
                                                }
                                            },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else ext.border)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = shortLabel,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Suara, Nada Dering & Volume
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ext.subtleSurface,
                    border = BorderStroke(1.dp, ext.border)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = AppIcons.MusicNote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text("Nada Dering & Volume", style = MaterialTheme.typography.titleMedium)
                            }
                        }

                        // Ringtone Selector Row
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    previewPlayer.stop()
                                    isTestingSound = false
                                    showRingtonePicker = true
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, ext.border)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Nada Alarm",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = ringtoneTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "Pilih",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        // Volume Slider + Live Sound Test
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = AppIcons.VolumeWave,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text("Volume Alarm", style = MaterialTheme.typography.bodyMedium)
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "${volumePercent}%",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                if (isTestingSound) {
                                                    previewPlayer.stop()
                                                    isTestingSound = false
                                                } else {
                                                    previewPlayer.play(ringtoneUri, volumePercent)
                                                    isTestingSound = true
                                                }
                                            },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isTestingSound) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, if (isTestingSound) MaterialTheme.colorScheme.primary else ext.border)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isTestingSound) AppIcons.StopSquare else AppIcons.Play,
                                                contentDescription = null,
                                                tint = if (isTestingSound) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = if (isTestingSound) "Stop" else "Tes",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isTestingSound) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                }
                            }

                            Slider(
                                value = volumePercent.toFloat(),
                                onValueChange = {
                                    volumePercent = it.roundToInt().coerceIn(10, 100)
                                    if (isTestingSound) previewPlayer.updateVolume(volumePercent)
                                },
                                valueRange = 10f..100f,
                                steps = 17
                            )
                        }

                        HorizontalDivider(color = ext.border)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Naik Bertahap (Fade-In)", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = crescendoEnabled,
                                onCheckedChange = { crescendoEnabled = it }
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Getar Saat Berbunyi", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = vibrateEnabled,
                                onCheckedChange = { vibrateEnabled = it }
                            )
                        }
                    }
                }

                // Pre-Alarm Reminder
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ext.subtleSurface,
                    border = BorderStroke(1.dp, ext.border)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = AppIcons.PreBell,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text("Pengingat Pra-Alarm", style = MaterialTheme.typography.titleMedium)
                            }
                            Text(
                                text = if (preMinutes == 0) "Mati" else "${preMinutes}m",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(0, 5, 10, 15, 30).forEach { mins ->
                                val active = preMinutes == mins
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { preMinutes = mins },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else ext.border)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = if (mins == 0) "Mati" else "${mins}m",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        if (preMinutes > 0) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PreReminderMode.entries.forEach { mode ->
                                    val selected = preMode == mode
                                    FilterChip(
                                        selected = selected,
                                        onClick = { preMode = mode },
                                        modifier = Modifier.weight(1f),
                                        label = { Text(mode.label) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Verification Steps
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ext.subtleSurface,
                    border = BorderStroke(1.dp, ext.border)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.ShieldCheckOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text("Langkah Verifikasi", style = MaterialTheme.typography.titleMedium)
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MissionType.entries.forEach { mission ->
                                val selected = mission in selectedMissions
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        if (selected && selectedMissions.size > 1) {
                                            selectedMissions.remove(mission)
                                        } else if (!selected) {
                                            selectedMissions.add(mission)
                                        }
                                    },
                                    label = { Text(mission.label) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = AppIcons.forMission(mission),
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                )
                            }
                        }

                        HorizontalDivider(color = ext.border)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = AppIcons.ReCheck,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text("Re-Check 5 Menit", style = MaterialTheme.typography.bodyMedium)
                            }
                            Switch(
                                checked = recheckEnabled,
                                onCheckedChange = { recheckEnabled = it }
                            )
                        }
                    }
                }

                if (initialAlarm.id != 0L && onDelete != null) {
                    OutlinedButton(
                        onClick = {
                            previewPlayer.stop()
                            onDelete(initialAlarm.id)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.Trash,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Hapus Alarm", color = MaterialTheme.colorScheme.error)
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showRingtonePicker) {
        RingtonePickerDialog(
            selectedUri = ringtoneUri,
            selectedTitle = ringtoneTitle,
            previewVolumePercent = volumePercent,
            onDismiss = { showRingtonePicker = false },
            onSelect = { newUri, newTitle ->
                ringtoneUri = newUri
                ringtoneTitle = newTitle
                showRingtonePicker = false
            }
        )
    }

    if (showDatePicker) {
        val todayEpoch = remember { LocalDate.now().toEpochDay() }
        val initialMillis = remember(specificDateEpochDay) {
            val d = specificDateEpochDay?.let { LocalDate.ofEpochDay(it) } ?: LocalDate.now()
            d.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    val date = Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate()
                    return date.toEpochDay() >= todayEpoch
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                Button(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val pickedDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                            specificDateEpochDay = pickedDate.toEpochDay()
                        }
                        showDatePicker = false
                    }
                ) { Text("Pilih") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Simpan alarm ini?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    text = if (initialAlarm.id == 0L) {
                        "Alarm baru belum disimpan. Apakah Anda ingin menyimpannya sebelum keluar?"
                    } else {
                        "Ada perubahan yang belum disimpan. Simpan perubahan sebelum keluar?"
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(onClick = {
                    showDiscardDialog = false
                    onSave(buildEditedAlarm())
                }) { Text("Simpan") }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = {
                        showDiscardDialog = false
                        onDismiss()
                    }) { Text("Buang", color = MaterialTheme.colorScheme.error) }
                    TextButton(onClick = { showDiscardDialog = false }) { Text("Lanjut Edit") }
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CreateGroupDialog(
    onDismiss: () -> Unit,
    onCreate: (String, GroupIconType) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedIcon by remember { mutableStateOf(GroupIconType.WORK) }
    val ext = LocalTerjagaColors.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Grup Baru", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Grup") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GroupIconType.entries.forEach { iconType ->
                        val active = iconType == selectedIcon
                        Surface(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedIcon = iconType },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else ext.subtleSurface,
                            border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else ext.border)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = AppIcons.forGroup(iconType),
                                    contentDescription = iconType.label,
                                    tint = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onCreate(name, selectedIcon) }) {
                Text("Buat")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditGroupDialog(
    group: AlarmGroup,
    alarmCount: Int,
    onDismiss: () -> Unit,
    onSave: (AlarmGroup) -> Unit,
    onDelete: (Long) -> Unit
) {
    var name by remember(group.id) { mutableStateOf(group.name) }
    var selectedIcon by remember(group.id) { mutableStateOf(group.iconType) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val ext = LocalTerjagaColors.current

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Hapus Grup \"${group.name}\"?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    text = if (alarmCount > 0) {
                        "Grup ini memiliki $alarmCount alarm. Semua alarm di dalam grup ini akan ikut dihapus permanen."
                    } else {
                        "Grup ini akan dihapus permanen."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(group.id)
                    },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) { Text("Hapus Grup") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Batal") }
            }
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Kelola Grup", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nama Grup") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GroupIconType.entries.forEach { iconType ->
                        val active = iconType == selectedIcon
                        Surface(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedIcon = iconType },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else ext.subtleSurface,
                            border = BorderStroke(1.dp, if (active) MaterialTheme.colorScheme.primary else ext.border)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = AppIcons.forGroup(iconType),
                                    contentDescription = iconType.label,
                                    tint = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Trash,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Hapus Grup", color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        group.copy(
                            name = name.trim().ifEmpty { group.name },
                            iconType = selectedIcon
                        )
                    )
                }
            ) {
                Text("Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}
