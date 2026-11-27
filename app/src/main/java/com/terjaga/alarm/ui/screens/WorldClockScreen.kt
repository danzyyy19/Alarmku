package com.terjaga.alarm.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.terjaga.alarm.data.model.ClockDisplayMode
import com.terjaga.alarm.data.model.UserPreferences
import com.terjaga.alarm.data.model.WorldSyncStatus
import com.terjaga.alarm.data.network.WorldCityDirectory
import com.terjaga.alarm.data.network.WorldTimeSyncService
import com.terjaga.alarm.ui.components.AnalogClockDial
import com.terjaga.alarm.ui.components.rememberCurrentZonedTime
import com.terjaga.alarm.ui.icons.AppIcons
import com.terjaga.alarm.ui.theme.LocalTerjagaColors
import java.time.Instant
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorldClockScreen(
    preferences: UserPreferences,
    syncStatus: WorldSyncStatus,
    searchQuery: String,
    travelHours: Int,
    onSearchChange: (String) -> Unit,
    onAddCity: (String) -> Unit,
    onRemoveCity: (String) -> Unit,
    onTravelHoursChange: (Int) -> Unit,
    onToggleDisplayMode: (ClockDisplayMode) -> Unit,
    onSyncNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val nowZdt = rememberCurrentZonedTime()
    val baseInstant = remember(nowZdt.second, nowZdt.minute) { Instant.now() }
    val ext = LocalTerjagaColors.current

    val selectedCities = remember(preferences.selectedWorldCityIds) {
        preferences.selectedWorldCityIds.mapNotNull { WorldCityDirectory.findById(it) }
    }
    val addableCities = remember(preferences.selectedWorldCityIds, searchQuery) {
        val q = searchQuery.trim().lowercase()
        WorldCityDirectory.catalog.filter { city ->
            city.id !in preferences.selectedWorldCityIds &&
                (q.isEmpty() || city.city.lowercase().contains(q) || city.country.lowercase().contains(q))
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "world_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Jam Dunia",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onSyncNow)
                            .padding(vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.WifiSync,
                            contentDescription = "Sinkronisasi",
                            tint = if (syncStatus.isOnlineSynced) ext.success else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = when {
                                syncStatus.isSyncing -> "Sinkronisasi..."
                                syncStatus.isOnlineSynced -> "Online · Tersinkron"
                                else -> "Offline · Zona Lokal"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (syncStatus.isOnlineSynced) ext.success else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ext.subtleSurface,
                    border = BorderStroke(1.dp, ext.border)
                ) {
                    Row(modifier = Modifier.padding(3.dp)) {
                        val isDigital = preferences.worldClockDisplayMode == ClockDisplayMode.DIGITAL
                        FilterChipIcon(
                            selected = isDigital,
                            icon = AppIcons.DigitalDigits,
                            onClick = { onToggleDisplayMode(ClockDisplayMode.DIGITAL) }
                        )
                        FilterChipIcon(
                            selected = !isDigital,
                            icon = AppIcons.ClockDial,
                            onClick = { onToggleDisplayMode(ClockDisplayMode.ANALOG) }
                        )
                    }
                }
            }
        }

        // Search
        item(key = "world_search") {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Cari kota atau negara") },
                leadingIcon = {
                    Icon(
                        imageVector = AppIcons.Search,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(AppIcons.Close, contentDescription = "Bersihkan", modifier = Modifier.size(16.dp))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Addable cities strip
        if (addableCities.isNotEmpty()) {
            item(key = "world_addable") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    addableCities.take(6).forEach { city ->
                        FilterChip(
                            selected = false,
                            onClick = { onAddCity(city.id) },
                            label = { Text(city.city) },
                            leadingIcon = {
                                Icon(AppIcons.Plus, contentDescription = null, modifier = Modifier.size(14.dp))
                            }
                        )
                    }
                }
            }
        }

        // Compact Time Converter Slider
        item(key = "world_slider") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ext.subtleSurface,
                border = BorderStroke(1.dp, ext.border)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (travelHours == 0) "Waktu Sekarang" else "+${travelHours} jam",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (travelHours != 0) {
                            IconButton(
                                onClick = { onTravelHoursChange(0) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = AppIcons.Close,
                                    contentDescription = "Reset",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    Slider(
                        value = travelHours.toFloat(),
                        onValueChange = { onTravelHoursChange(it.roundToInt()) },
                        valueRange = 0f..23f,
                        steps = 22
                    )
                }
            }
        }

        // City Cards
        items(selectedCities, key = { it.id }) { city ->
            val computed = WorldTimeSyncService.computeCityTime(
                city = city,
                networkOffsetMs = syncStatus.networkOffsetMs,
                travelHoursOffset = travelHours,
                baseInstant = baseInstant
            )
            val zdt = computed.zonedDateTime
            val diffText = when {
                computed.hourDiffFromLocal == 0 -> "Sama"
                computed.hourDiffFromLocal > 0 -> "+${computed.hourDiffFromLocal}j"
                else -> "${computed.hourDiffFromLocal}j"
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.border)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (computed.isDaytime) AppIcons.Sun else AppIcons.Moon,
                            contentDescription = null,
                            tint = if (computed.isDaytime) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = city.city,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${computed.dayRelation} · $diffText",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (preferences.worldClockDisplayMode == ClockDisplayMode.DIGITAL) {
                            Text(
                                text = String.format("%02d:%02d", zdt.hour, zdt.minute),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        } else {
                            AnalogClockDial(
                                hours = zdt.hour,
                                minutes = zdt.minute,
                                seconds = zdt.second,
                                dialStyle = preferences.analogDialStyle,
                                showSeconds = false,
                                size = 50.dp
                            )
                            Spacer(Modifier.width(2.dp))
                            Text(
                                text = String.format("%02d:%02d", zdt.hour, zdt.minute),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        IconButton(
                            onClick = { onRemoveCity(city.id) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.Close,
                                contentDescription = "Hapus ${city.city}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterChipIcon(
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
