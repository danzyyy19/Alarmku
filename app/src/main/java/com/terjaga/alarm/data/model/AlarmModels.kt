package com.terjaga.alarm.data.model

import java.time.DayOfWeek

enum class MissionType(val label: String) {
    FACE_EYES("Wajah"),
    BODY_MOTION("Gerak"),
    QR_SCAN("Scan QR"),
    LIGHT_CHECK("Cahaya"),
    MEMORY_GRID("Memori")
}

enum class PreReminderMode(val label: String) {
    SILENT_BANNER("Tenang"),
    SOFT_CHIME("Chime")
}

enum class GroupIconType(val label: String) {
    WORK("Kerja"),
    WEEKEND("Akhir Pekan"),
    HEALTH("Kesehatan"),
    STUDY("Fokus"),
    FITNESS("Olahraga"),
    CLOCK("Jadwal")
}

enum class ClockDisplayMode {
    DIGITAL,
    ANALOG
}

enum class AnalogDialStyle(val label: String) {
    MINIMAL("Minimalis"),
    DETAILED("Detail 60")
}

enum class AppThemeId(val title: String) {
    SLATE_ATELIER("Slate Atelier"),
    NORDIC_DAWN("Nordic Dawn"),
    SAGE_CALM("Sage Calm"),
    PURE_MIDNIGHT("Pure Midnight"),
    DYNAMIC_YOU("Material You")
}

enum class ThemeBrightnessMode(val label: String) {
    SYSTEM("Sistem"),
    LIGHT("Terang"),
    DARK("Gelap")
}

enum class MissionPreset(val label: String, val steps: List<MissionType>, val recheck: Boolean) {
    LIGHT_WAKE("Ringan", listOf(MissionType.FACE_EYES, MissionType.MEMORY_GRID), false),
    ANTI_SLEEP("Anti-Rebahan", listOf(MissionType.FACE_EYES, MissionType.BODY_MOTION, MissionType.MEMORY_GRID), true),
    EXTREME("Ekstrem", listOf(MissionType.LIGHT_CHECK, MissionType.QR_SCAN, MissionType.BODY_MOTION, MissionType.MEMORY_GRID), true)
}

data class AlarmGroup(
    val id: Long = 0L,
    val name: String,
    val iconType: GroupIconType = GroupIconType.CLOCK,
    val isEnabled: Boolean = true,
    val isExpanded: Boolean = true,
    val sortOrder: Int = 0
)

data class AlarmItem(
    val id: Long = 0L,
    val groupId: Long,
    val hour: Int,
    val minute: Int,
    val label: String,
    val repeatDays: Set<DayOfWeek>,
    val isEnabled: Boolean = true,
    val preReminderMinutes: Int = 15,
    val preReminderMode: PreReminderMode = PreReminderMode.SILENT_BANNER,
    val missions: List<MissionType> = listOf(MissionType.FACE_EYES, MissionType.BODY_MOTION, MissionType.MEMORY_GRID),
    val recheckEnabled: Boolean = true,
    val skipNextDateEpochDay: Long? = null,
    val ringtoneUri: String = "",
    val ringtoneTitle: String = "Default Sistem",
    val volumePercent: Int = 85,
    val crescendoEnabled: Boolean = true,
    val vibrateEnabled: Boolean = true,
    val specificDateEpochDay: Long? = null
)

data class AlarmGroupWithAlarms(
    val group: AlarmGroup,
    val alarms: List<AlarmItem>
)

data class WorldCity(
    val id: String,
    val city: String,
    val country: String,
    val zoneId: String
)

data class WorldSyncStatus(
    val isOnlineSynced: Boolean = false,
    val networkOffsetMs: Long = 0L,
    val lastSyncedEpochMs: Long = 0L,
    val isSyncing: Boolean = false
)

data class UserPreferences(
    val themeId: AppThemeId = AppThemeId.SLATE_ATELIER,
    val brightnessMode: ThemeBrightnessMode = ThemeBrightnessMode.DARK,
    val clockDisplayMode: ClockDisplayMode = ClockDisplayMode.DIGITAL,
    val analogDialStyle: AnalogDialStyle = AnalogDialStyle.MINIMAL,
    val showSeconds: Boolean = true,
    val worldClockDisplayMode: ClockDisplayMode = ClockDisplayMode.DIGITAL,
    val selectedWorldCityIds: List<String> = listOf("tokyo", "makkah", "london", "newyork"),
    val defaultMissions: List<MissionType> = listOf(MissionType.FACE_EYES, MissionType.BODY_MOTION, MissionType.MEMORY_GRID),
    val defaultRecheckEnabled: Boolean = true,
    val registeredQrValue: String = "",
    val internetSyncEnabled: Boolean = true,
    val defaultRingtoneUri: String = "",
    val defaultRingtoneTitle: String = "Default Sistem",
    val defaultVolumePercent: Int = 85
)
