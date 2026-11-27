package com.terjaga.alarm.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.terjaga.alarm.data.model.AlarmGroup
import com.terjaga.alarm.data.model.AlarmGroupWithAlarms
import com.terjaga.alarm.data.model.AlarmItem
import com.terjaga.alarm.data.model.ClockDisplayMode
import com.terjaga.alarm.data.model.UserPreferences
import com.terjaga.alarm.engine.AlarmTriggerCalculator
import com.terjaga.alarm.ui.components.AnalogClockDial
import com.terjaga.alarm.ui.components.DigitalClockHero
import com.terjaga.alarm.ui.components.EditGroupDialog
import com.terjaga.alarm.ui.components.rememberCurrentZonedTime
import com.terjaga.alarm.ui.icons.AppIcons
import com.terjaga.alarm.ui.theme.LocalTerjagaColors
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val SINGLE_DATE_SHORT_FMT = DateTimeFormatter.ofPattern("d MMM", Locale("id", "ID"))

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AlarmHomeScreen(
    groupsWithAlarms: List<AlarmGroupWithAlarms>,
    preferences: UserPreferences,
    missingExactAlarmPermission: Boolean,
    missingFullScreenIntentPermission: Boolean,
    missingOverlayPermission: Boolean,
    onRequestExactAlarmPermission: () -> Unit,
    onRequestFullScreenIntentPermission: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onToggleClockMode: (ClockDisplayMode) -> Unit,
    onToggleGroupExpanded: (Long, Boolean) -> Unit,
    onToggleGroupEnabled: (Long, Boolean) -> Unit,
    onToggleAlarmEnabled: (Long, Boolean) -> Unit,
    onEditAlarm: (AlarmItem) -> Unit,
    onTestAlarm: (AlarmItem) -> Unit,
    onOpenNewGroupDialog: () -> Unit,
    onUpdateGroup: (AlarmGroup) -> Unit,
    onDeleteGroup: (Long) -> Unit,
    onBulkSetEnabled: (List<Long>, Boolean) -> Unit,
    onBulkDelete: (List<Long>) -> Unit,
    onBulkMoveGroup: (List<Long>, Long) -> Unit,
    onBulkUpdateRepeatDays: (List<Long>, Set<DayOfWeek>) -> Unit,
    onSelectionModeChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val now = rememberCurrentZonedTime()
    val ext = LocalTerjagaColors.current
    val haptic = LocalHapticFeedback.current

    val nextAlarmPair = remember(groupsWithAlarms, now.minute) {
        AlarmTriggerCalculator.findEarliestUpcoming(groupsWithAlarms, now)
    }

    val allAlarmIds = remember(groupsWithAlarms) {
        groupsWithAlarms.flatMap { g -> g.alarms.map { it.id } }
    }

    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showBulkDeleteConfirm by remember { mutableStateOf(false) }
    var showMoveGroupDialog by remember { mutableStateOf(false) }
    var showBulkScheduleDialog by remember { mutableStateOf(false) }
    var managingGroup by remember { mutableStateOf<AlarmGroupWithAlarms?>(null) }
    var dismissOverlayBanner by remember { mutableStateOf(false) }

    fun setSelectionActive(active: Boolean, initialSet: Set<Long> = emptySet()) {
        selectionMode = active
        selectedIds = if (active) initialSet else emptySet()
        onSelectionModeChanged(active)
    }

    fun toggleSelect(alarmId: Long) {
        val next = if (alarmId in selectedIds) selectedIds - alarmId else selectedIds + alarmId
        selectedIds = next
    }

    BackHandler(enabled = selectionMode) {
        setSelectionActive(false)
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = if (selectionMode) 156.dp else 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Minimal Header or Contextual Selection Header
            item(key = "header") {
                if (selectionMode) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .clickable { setSelectionActive(false) },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surface
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = AppIcons.Close,
                                            contentDescription = "Batal Pilih",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${selectedIds.size} dipilih",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }

                            val allSelected = allAlarmIds.isNotEmpty() && selectedIds.size == allAlarmIds.size
                            TextButton(
                                onClick = {
                                    selectedIds = if (allSelected) emptySet() else allAlarmIds.toSet()
                                }
                            ) {
                                Text(if (allSelected) "Hapus Pilihan" else "Pilih Semua")
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Terjaga",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = AppIcons.AlarmOutline,
                                    contentDescription = null,
                                    tint = if (nextAlarmPair != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (nextAlarmPair != null) {
                                        val (alarm, trigger) = nextAlarmPair
                                        val rem = AlarmTriggerCalculator.formatRemainingDuration(now, trigger)
                                        String.format("%02d:%02d · %s", alarm.hour, alarm.minute, rem)
                                    } else {
                                        "Semua alarm nonaktif"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Digital / Analog Icon Toggle
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ext.subtleSurface,
                            border = BorderStroke(1.dp, ext.border)
                        ) {
                            Row(modifier = Modifier.padding(3.dp)) {
                                val isDigital = preferences.clockDisplayMode == ClockDisplayMode.DIGITAL
                                ClockModeIconButton(
                                    selected = isDigital,
                                    icon = AppIcons.DigitalDigits,
                                    contentDescription = "Jam Digital",
                                    onClick = { onToggleClockMode(ClockDisplayMode.DIGITAL) }
                                )
                                ClockModeIconButton(
                                    selected = !isDigital,
                                    icon = AppIcons.ClockDial,
                                    contentDescription = "Jam Analog",
                                    onClick = { onToggleClockMode(ClockDisplayMode.ANALOG) }
                                )
                            }
                        }
                    }
                }
            }

            // Permission strips if needed for exact alarm & auto-open screen
            val showOverlayStrip = missingOverlayPermission && !dismissOverlayBanner
            if (!selectionMode && (missingExactAlarmPermission || missingFullScreenIntentPermission || showOverlayStrip)) {
                item(key = "perm_warning") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (missingExactAlarmPermission) {
                            PermissionStrip(
                                title = "Izinkan Alarm Tepat Waktu",
                                actionLabel = "Aktifkan",
                                onClick = onRequestExactAlarmPermission
                            )
                        }
                        if (missingFullScreenIntentPermission) {
                            PermissionStrip(
                                title = "Izinkan Layar Penuh Saat Terkunci",
                                actionLabel = "Izinkan",
                                onClick = onRequestFullScreenIntentPermission
                            )
                        }
                        if (showOverlayStrip) {
                            PermissionStrip(
                                title = "Izinkan Muncul di Atas Aplikasi (Auto-Buka)",
                                actionLabel = "Atur",
                                onClick = onRequestOverlayPermission,
                                onDismiss = { dismissOverlayBanner = true }
                            )
                        }
                    }
                }
            }

            // Clock Hero Card
            if (!selectionMode) {
                item(key = "clock_hero") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ext.border)
                    ) {
                        if (preferences.clockDisplayMode == ClockDisplayMode.DIGITAL) {
                            DigitalClockHero(
                                now = now,
                                showSeconds = preferences.showSeconds
                            )
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AnalogClockDial(
                                    hours = now.hour,
                                    minutes = now.minute,
                                    seconds = now.second,
                                    dialStyle = preferences.analogDialStyle,
                                    showSeconds = preferences.showSeconds,
                                    size = 172.dp
                                )
                                Text(
                                    text = String.format("%02d:%02d", now.hour, now.minute),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Section Header: Grup Alarm + Select Button + New Group
            item(key = "groups_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Grup Alarm",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (allAlarmIds.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    if (selectionMode) {
                                        setSelectionActive(false)
                                    } else {
                                        setSelectionActive(true, emptySet())
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = AppIcons.Checklist,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(if (selectionMode) "Selesai" else "Pilih", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        if (!selectionMode) {
                            TextButton(
                                onClick = onOpenNewGroupDialog,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = AppIcons.Plus,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Grup", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            if (groupsWithAlarms.isEmpty()) {
                item(key = "empty_groups") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = ext.subtleSurface,
                        border = BorderStroke(1.dp, ext.border)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Belum ada grup alarm",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Buat grup untuk mulai menambahkan jadwal alarm Anda.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = onOpenNewGroupDialog,
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(AppIcons.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Buat Grup Baru")
                            }
                        }
                    }
                }
            }

            // Groups & Alarms
            items(groupsWithAlarms, key = { it.group.id }) { groupWithAlarms ->
                val group = groupWithAlarms.group
                val alarms = groupWithAlarms.alarms
                val activeCount = alarms.count { it.isEnabled }
                val groupAlarmIds = alarms.map { it.id }.toSet()
                val allGroupSelected = groupAlarmIds.isNotEmpty() && groupAlarmIds.all { it in selectedIds }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = ext.subtleSurface,
                    border = BorderStroke(1.dp, ext.border)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Group Header Row (tap expands, long-press or pencil button edits/deletes)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .combinedClickable(
                                    onClick = { onToggleGroupExpanded(group.id, !group.isExpanded) },
                                    onLongClick = {
                                        if (!selectionMode) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            managingGroup = groupWithAlarms
                                        }
                                    }
                                )
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, ext.border),
                                    modifier = Modifier.size(38.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = AppIcons.forGroup(group.iconType),
                                            contentDescription = null,
                                            tint = if (group.isEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = group.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Icon(
                                            imageVector = if (group.isExpanded) AppIcons.ChevronUp else AppIcons.ChevronDown,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(
                                        text = if (group.isEnabled) "$activeCount/${alarms.size} aktif" else "Nonaktif",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            if (selectionMode) {
                                if (groupAlarmIds.isNotEmpty()) {
                                    TextButton(
                                        onClick = {
                                            selectedIds = if (allGroupSelected) {
                                                selectedIds - groupAlarmIds
                                            } else {
                                                selectedIds + groupAlarmIds
                                            }
                                        }
                                    ) {
                                        Text(if (allGroupSelected) "Batal" else "Pilih Grup")
                                    }
                                }
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    IconButton(
                                        onClick = { managingGroup = groupWithAlarms },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.Edit,
                                            contentDescription = "Kelola Grup",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                    Switch(
                                        checked = group.isEnabled,
                                        onCheckedChange = { onToggleGroupEnabled(group.id, it) }
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = (group.isExpanded || selectionMode) && alarms.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                alarms.forEach { alarm ->
                                    val isSelected = alarm.id in selectedIds
                                    AlarmItemCard(
                                        alarm = alarm,
                                        groupEnabled = group.isEnabled,
                                        selectionMode = selectionMode,
                                        isSelected = isSelected,
                                        onToggle = { onToggleAlarmEnabled(alarm.id, it) },
                                        onClick = {
                                            if (selectionMode) {
                                                toggleSelect(alarm.id)
                                            } else {
                                                onEditAlarm(alarm)
                                            }
                                        },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            if (!selectionMode) {
                                                setSelectionActive(true, setOf(alarm.id))
                                            } else {
                                                toggleSelect(alarm.id)
                                            }
                                        },
                                        onTest = { onTestAlarm(alarm) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Floating Bulk Action Bar when in Multi-Select mode
        AnimatedVisibility(
            visible = selectionMode,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            val hasSelection = selectedIds.isNotEmpty()
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, ext.border)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BulkActionChip(
                        icon = AppIcons.Check,
                        label = "Aktif",
                        enabled = hasSelection,
                        onClick = {
                            onBulkSetEnabled(selectedIds.toList(), true)
                            setSelectionActive(false)
                        }
                    )
                    BulkActionChip(
                        icon = AppIcons.Close,
                        label = "Mati",
                        enabled = hasSelection,
                        onClick = {
                            onBulkSetEnabled(selectedIds.toList(), false)
                            setSelectionActive(false)
                        }
                    )
                    BulkActionChip(
                        icon = AppIcons.Calendar,
                        label = "Jadwal",
                        enabled = hasSelection,
                        onClick = { showBulkScheduleDialog = true }
                    )
                    BulkActionChip(
                        icon = AppIcons.FolderMove,
                        label = "Pindah",
                        enabled = hasSelection && groupsWithAlarms.size > 1,
                        onClick = { showMoveGroupDialog = true }
                    )
                    BulkActionChip(
                        icon = AppIcons.Trash,
                        label = "Hapus",
                        enabled = hasSelection,
                        isDestructive = true,
                        onClick = { showBulkDeleteConfirm = true }
                    )
                }
            }
        }
    }

    managingGroup?.let { target ->
        EditGroupDialog(
            group = target.group,
            alarmCount = target.alarms.size,
            onDismiss = { managingGroup = null },
            onSave = { updated ->
                onUpdateGroup(updated)
                managingGroup = null
            },
            onDelete = { groupId ->
                onDeleteGroup(groupId)
                managingGroup = null
            }
        )
    }

    if (showBulkDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showBulkDeleteConfirm = false },
            title = { Text("Hapus ${selectedIds.size} alarm?") },
            text = { Text("Alarm yang dipilih akan dihapus permanen dan jadwalnya dibatalkan.") },
            confirmButton = {
                Button(
                    onClick = {
                        onBulkDelete(selectedIds.toList())
                        showBulkDeleteConfirm = false
                        setSelectionActive(false)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) { Text("Hapus") }
            },
            dismissButton = {
                TextButton(onClick = { showBulkDeleteConfirm = false }) { Text("Batal") }
            }
        )
    }

    if (showMoveGroupDialog) {
        val groups: List<AlarmGroup> = groupsWithAlarms.map { it.group }
        AlertDialog(
            onDismissRequest = { showMoveGroupDialog = false },
            title = { Text("Pindah ke Grup") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    groups.forEach { group ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onBulkMoveGroup(selectedIds.toList(), group.id)
                                    showMoveGroupDialog = false
                                    setSelectionActive(false)
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = ext.subtleSurface,
                            border = BorderStroke(1.dp, ext.border)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = AppIcons.forGroup(group.iconType),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(group.name, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showMoveGroupDialog = false }) { Text("Batal") }
            }
        )
    }

    if (showBulkScheduleDialog) {
        val weekdays = setOf(
            DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY, DayOfWeek.FRIDAY
        )
        val weekend = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
        val everyDay = DayOfWeek.entries.toSet()

        AlertDialog(
            onDismissRequest = { showBulkScheduleDialog = false },
            title = { Text("Atur Pengulangan (${selectedIds.size})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "Sekali (Satu Kali)" to emptySet(),
                        "Setiap Hari (Berulang)" to everyDay,
                        "Hari Kerja (Sen–Jum)" to weekdays,
                        "Akhir Pekan (Sab–Min)" to weekend
                    ).forEach { (title, days) ->
                        OutlinedButton(
                            onClick = {
                                onBulkUpdateRepeatDays(selectedIds.toList(), days)
                                showBulkScheduleDialog = false
                                setSelectionActive(false)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(title)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showBulkScheduleDialog = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun PermissionStrip(
    title: String,
    actionLabel: String,
    onClick: () -> Unit,
    onDismiss: (() -> Unit)? = null
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = AppIcons.PreBell,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                if (onDismiss != null) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.Close,
                            contentDescription = "Tutup",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BulkActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    val tint = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
        isDestructive -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
    }
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (!enabled) tint else if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun ClockModeIconButton(
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .size(width = 44.dp, height = 36.dp)
            .clip(RoundedCornerShape(11.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(11.dp),
        color = if (selected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0f)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AlarmItemCard(
    alarm: AlarmItem,
    groupEnabled: Boolean,
    selectionMode: Boolean,
    isSelected: Boolean,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onTest: () -> Unit
) {
    val ext = LocalTerjagaColors.current
    val alphaValue = when {
        selectionMode -> 1f
        !groupEnabled -> 0.48f
        !alarm.isEnabled -> 0.65f
        else -> 1f
    }

    val cardBg = if (selectionMode && isSelected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f)
    } else {
        MaterialTheme.colorScheme.surface
    }
    val cardBorder = if (selectionMode && isSelected) {
        BorderStroke(1.8.dp, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(1.dp, ext.border)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(alphaValue)
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        shape = RoundedCornerShape(16.dp),
        color = cardBg,
        border = cardBorder
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = String.format("%02d:%02d", alarm.hour, alarm.minute),
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = alarm.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(bottom = 5.dp)
                        )
                    }
                    Text(
                        text = formatRepeatSummary(alarm.repeatDays, alarm.specificDateEpochDay),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (selectionMode) {
                    Surface(
                        shape = CircleShape,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else ext.subtleSurface,
                        border = BorderStroke(1.5.dp, if (isSelected) MaterialTheme.colorScheme.primary else ext.border),
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isSelected) {
                                Icon(
                                    imageVector = AppIcons.Check,
                                    contentDescription = "Dipilih",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                } else {
                    Switch(
                        checked = alarm.isEnabled,
                        onCheckedChange = onToggle
                    )
                }
            }

            // Compact Status Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (alarm.preReminderMinutes > 0) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.PreBell,
                                contentDescription = "Pengingat",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "${alarm.preReminderMinutes}m",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                // Volume Pill
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ext.subtleSurface
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.VolumeWave,
                            contentDescription = "Volume",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "${alarm.volumePercent}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ext.subtleSurface
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        alarm.missions.forEach { mission ->
                            Icon(
                                imageVector = AppIcons.forMission(mission),
                                contentDescription = mission.label,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        if (alarm.recheckEnabled) {
                            Icon(
                                imageVector = AppIcons.ReCheck,
                                contentDescription = "Re-Check",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                if (!selectionMode && groupEnabled && alarm.isEnabled) {
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onTest),
                        shape = RoundedCornerShape(8.dp),
                        color = ext.subtleSurface
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = AppIcons.Play,
                                contentDescription = "Uji Alarm",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatRepeatSummary(days: Set<DayOfWeek>, specificDateEpochDay: Long?): String {
    if (days.isEmpty()) {
        return if (specificDateEpochDay != null) {
            val formatted = LocalDate.ofEpochDay(specificDateEpochDay).format(SINGLE_DATE_SHORT_FMT)
            "Sekali · $formatted"
        } else {
            "Sekali"
        }
    }
    if (days.size == 7) return "Berulang · Setiap Hari"
    val weekdays = setOf(
        DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY, DayOfWeek.FRIDAY
    )
    val weekend = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
    if (days == weekdays) return "Berulang · Sen – Jum"
    if (days == weekend) return "Berulang · Sab – Min"
    val map = mapOf(
        DayOfWeek.MONDAY to "Sen",
        DayOfWeek.TUESDAY to "Sel",
        DayOfWeek.WEDNESDAY to "Rab",
        DayOfWeek.THURSDAY to "Kam",
        DayOfWeek.FRIDAY to "Jum",
        DayOfWeek.SATURDAY to "Sab",
        DayOfWeek.SUNDAY to "Min"
    )
    return "Berulang · " + days.sortedBy { it.value }.mapNotNull { map[it] }.joinToString(" · ")
}
