package com.terjaga.alarm.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.terjaga.alarm.AppContainer
import com.terjaga.alarm.data.model.AlarmGroupWithAlarms
import com.terjaga.alarm.data.model.AlarmItem
import com.terjaga.alarm.data.model.AnalogDialStyle
import com.terjaga.alarm.data.model.AppThemeId
import com.terjaga.alarm.data.model.ClockDisplayMode
import com.terjaga.alarm.data.model.GroupIconType
import com.terjaga.alarm.data.model.MissionPreset
import com.terjaga.alarm.data.model.MissionType
import com.terjaga.alarm.data.model.ThemeBrightnessMode
import com.terjaga.alarm.data.model.UserPreferences
import com.terjaga.alarm.data.model.WorldSyncStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek

data class MainUiState(
    val groupsWithAlarms: List<AlarmGroupWithAlarms> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val worldSyncStatus: WorldSyncStatus = WorldSyncStatus(),
    val worldSearchQuery: String = "",
    val worldTravelHours: Int = 0
)

class MainViewModel(private val container: AppContainer) : ViewModel() {

    private val repo = container.repository
    private val prefs = container.preferences
    private val worldSync = container.worldTimeSyncService

    private val syncStatusFlow = MutableStateFlow(WorldSyncStatus())
    private val worldSearchFlow = MutableStateFlow("")
    private val worldTravelHoursFlow = MutableStateFlow(0)

    val uiState: StateFlow<MainUiState> = combine(
        repo.groupsWithAlarms,
        prefs.preferencesFlow,
        syncStatusFlow,
        worldSearchFlow,
        worldTravelHoursFlow
    ) { groups, userPrefs, sync, search, travel ->
        MainUiState(
            groupsWithAlarms = groups,
            preferences = userPrefs,
            worldSyncStatus = sync,
            worldSearchQuery = search,
            worldTravelHours = travel
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState()
    )

    init {
        viewModelScope.launch {
            repo.ensureSeeded()
        }
        syncWorldTime()
    }

    fun toggleClockDisplayMode() {
        val current = uiState.value.preferences.clockDisplayMode
        val next = if (current == ClockDisplayMode.DIGITAL) ClockDisplayMode.ANALOG else ClockDisplayMode.DIGITAL
        viewModelScope.launch { prefs.setClockDisplayMode(next) }
    }

    fun setClockDisplayMode(mode: ClockDisplayMode) {
        viewModelScope.launch { prefs.setClockDisplayMode(mode) }
    }

    fun setWorldClockDisplayMode(mode: ClockDisplayMode) {
        viewModelScope.launch { prefs.setWorldClockDisplayMode(mode) }
    }

    fun toggleGroupExpanded(groupId: Long, expanded: Boolean) {
        viewModelScope.launch { repo.toggleGroupExpanded(groupId, expanded) }
    }

    fun toggleGroupEnabled(groupId: Long, enabled: Boolean) {
        viewModelScope.launch { repo.toggleGroupEnabled(groupId, enabled) }
    }

    fun createGroup(name: String, iconType: GroupIconType) {
        viewModelScope.launch { repo.createGroup(name, iconType) }
    }

    fun updateGroup(group: com.terjaga.alarm.data.model.AlarmGroup) {
        viewModelScope.launch { repo.updateGroup(group) }
    }

    fun deleteGroup(groupId: Long) {
        viewModelScope.launch { repo.deleteGroup(groupId) }
    }

    fun toggleAlarmEnabled(alarmId: Long, enabled: Boolean) {
        viewModelScope.launch { repo.toggleAlarmEnabled(alarmId, enabled) }
    }

    fun setAlarmsEnabled(alarmIds: List<Long>, enabled: Boolean) {
        viewModelScope.launch { repo.setAlarmsEnabled(alarmIds, enabled) }
    }

    fun deleteAlarms(alarmIds: List<Long>) {
        viewModelScope.launch { repo.deleteAlarms(alarmIds) }
    }

    fun moveAlarmsToGroup(alarmIds: List<Long>, targetGroupId: Long) {
        viewModelScope.launch { repo.moveAlarmsToGroup(alarmIds, targetGroupId) }
    }

    fun updateAlarmsRepeatDays(alarmIds: List<Long>, days: Set<DayOfWeek>) {
        viewModelScope.launch { repo.updateAlarmsRepeatDays(alarmIds, days) }
    }

    fun saveAlarm(item: AlarmItem) {
        viewModelScope.launch { repo.saveAlarm(item) }
    }

    fun deleteAlarm(alarmId: Long) {
        viewModelScope.launch { repo.deleteAlarm(alarmId) }
    }

    fun setThemeId(themeId: AppThemeId) {
        viewModelScope.launch { prefs.setThemeId(themeId) }
    }

    fun setBrightnessMode(mode: ThemeBrightnessMode) {
        viewModelScope.launch { prefs.setBrightnessMode(mode) }
    }

    fun setAnalogDialStyle(style: AnalogDialStyle) {
        viewModelScope.launch { prefs.setAnalogDialStyle(style) }
    }

    fun setShowSeconds(show: Boolean) {
        viewModelScope.launch { prefs.setShowSeconds(show) }
    }

    fun applyMissionPreset(preset: MissionPreset) {
        viewModelScope.launch { prefs.setDefaultMissions(preset.steps, preset.recheck) }
    }

    fun toggleDefaultMission(mission: MissionType) {
        val current = uiState.value.preferences.defaultMissions.toMutableList()
        if (mission in current) {
            if (current.size > 1) current.remove(mission)
        } else {
            current.add(mission)
        }
        val recheck = uiState.value.preferences.defaultRecheckEnabled
        viewModelScope.launch { prefs.setDefaultMissions(current, recheck) }
    }

    fun moveDefaultMission(index: Int, delta: Int) {
        val list = uiState.value.preferences.defaultMissions.toMutableList()
        val target = index + delta
        if (index in list.indices && target in list.indices) {
            val item = list.removeAt(index)
            list.add(target, item)
            val recheck = uiState.value.preferences.defaultRecheckEnabled
            viewModelScope.launch { prefs.setDefaultMissions(list, recheck) }
        }
    }

    fun setDefaultRecheck(enabled: Boolean) {
        val current = uiState.value.preferences.defaultMissions
        viewModelScope.launch { prefs.setDefaultMissions(current, enabled) }
    }

    fun setRegisteredQr(value: String) {
        viewModelScope.launch { prefs.setRegisteredQrValue(value) }
    }

    fun setDefaultRingtone(uri: String, title: String) {
        viewModelScope.launch { prefs.setDefaultRingtone(uri, title) }
    }

    fun setDefaultVolumePercent(volumePercent: Int) {
        viewModelScope.launch { prefs.setDefaultVolumePercent(volumePercent) }
    }

    fun setWorldSearchQuery(query: String) {
        worldSearchFlow.value = query
    }

    fun setWorldTravelHours(hours: Int) {
        worldTravelHoursFlow.value = hours
    }

    fun addWorldCity(cityId: String) {
        val list = uiState.value.preferences.selectedWorldCityIds.toMutableList()
        if (cityId !in list) {
            list.add(cityId)
            worldSearchFlow.value = ""
            viewModelScope.launch { prefs.setSelectedWorldCityIds(list) }
        }
    }

    fun removeWorldCity(cityId: String) {
        val list = uiState.value.preferences.selectedWorldCityIds.filterNot { it == cityId }
        viewModelScope.launch { prefs.setSelectedWorldCityIds(list) }
    }

    fun syncWorldTime() {
        viewModelScope.launch {
            syncStatusFlow.value = syncStatusFlow.value.copy(isSyncing = true)
            val result = worldSync.syncUtcOffset()
            syncStatusFlow.value = result
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(container) as T
        }
    }
}
