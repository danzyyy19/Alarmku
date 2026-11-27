package com.terjaga.alarm.ui.screens

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.terjaga.alarm.data.model.AnalogDialStyle
import com.terjaga.alarm.data.model.AppThemeId
import com.terjaga.alarm.data.model.ThemeBrightnessMode
import com.terjaga.alarm.data.model.UserPreferences
import com.terjaga.alarm.ui.icons.AppIcons
import com.terjaga.alarm.ui.theme.LocalTerjagaColors
import com.terjaga.alarm.ui.theme.ThemeCatalog

@Composable
fun ThemeSettingsScreen(
    preferences: UserPreferences,
    onSelectBrightness: (ThemeBrightnessMode) -> Unit,
    onSelectTheme: (AppThemeId) -> Unit,
    onSelectAnalogStyle: (AnalogDialStyle) -> Unit,
    onToggleShowSeconds: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalTerjagaColors.current
    val isCurrentlyDark = when (preferences.brightnessMode) {
        ThemeBrightnessMode.SYSTEM -> isSystemInDarkTheme()
        ThemeBrightnessMode.LIGHT -> false
        ThemeBrightnessMode.DARK -> true
    }

    val themes = buildList {
        add(AppThemeId.SLATE_ATELIER)
        add(AppThemeId.NORDIC_DAWN)
        add(AppThemeId.SAGE_CALM)
        add(AppThemeId.PURE_MIDNIGHT)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            add(AppThemeId.DYNAMIC_YOU)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "theme_header") {
            Text(
                text = "Tema",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Brightness Mode Segmented Bar
        item(key = "brightness_bar") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ext.subtleSurface,
                border = BorderStroke(1.dp, ext.border)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val items = listOf(
                        Triple(ThemeBrightnessMode.SYSTEM, AppIcons.ClockDial, "Sistem"),
                        Triple(ThemeBrightnessMode.LIGHT, AppIcons.Sun, "Terang"),
                        Triple(ThemeBrightnessMode.DARK, AppIcons.Moon, "Gelap")
                    )
                    items.forEach { (mode, icon, label) ->
                        val active = preferences.brightnessMode == mode
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectBrightness(mode) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) MaterialTheme.colorScheme.surface else ext.subtleSurface
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Theme Grid
        item(key = "theme_grid") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                themes.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { themeId ->
                            val active = preferences.themeId == themeId
                            val spec = ThemeCatalog.specFor(themeId)
                            val scheme = if (isCurrentlyDark) spec.darkScheme else spec.lightScheme

                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { onSelectTheme(themeId) },
                                shape = RoundedCornerShape(18.dp),
                                color = if (themeId == AppThemeId.DYNAMIC_YOU) MaterialTheme.colorScheme.surface else scheme.surface,
                                border = BorderStroke(
                                    width = if (active) 2.dp else 1.dp,
                                    color = if (active) MaterialTheme.colorScheme.primary else ext.border
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clip(CircleShape)
                                                    .background(if (themeId == AppThemeId.DYNAMIC_YOU) MaterialTheme.colorScheme.background else scheme.background)
                                                    .border(1.dp, ext.border, CircleShape)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clip(CircleShape)
                                                    .background(if (themeId == AppThemeId.DYNAMIC_YOU) MaterialTheme.colorScheme.primary else scheme.primary)
                                            )
                                        }
                                        if (active) {
                                            Icon(
                                                imageVector = AppIcons.Check,
                                                contentDescription = "Aktif",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = "06:30",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = if (themeId == AppThemeId.DYNAMIC_YOU) MaterialTheme.colorScheme.onSurface else scheme.onSurface
                                    )
                                    Text(
                                        text = themeId.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (themeId == AppThemeId.DYNAMIC_YOU) MaterialTheme.colorScheme.onSurfaceVariant else scheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // Dial & Numeral Controls
        item(key = "dial_controls") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ext.border)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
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
                                imageVector = AppIcons.ClockDial,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text("Dial Analog", style = MaterialTheme.typography.titleMedium)
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ext.subtleSurface
                        ) {
                            Row(modifier = Modifier.padding(3.dp)) {
                                AnalogDialStyle.entries.forEach { style ->
                                    val active = preferences.analogDialStyle == style
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(9.dp))
                                            .clickable { onSelectAnalogStyle(style) },
                                        shape = RoundedCornerShape(9.dp),
                                        color = if (active) MaterialTheme.colorScheme.surface else ext.subtleSurface
                                    ) {
                                        Text(
                                            text = style.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Tampilkan Detik", style = MaterialTheme.typography.titleMedium)
                        Switch(
                            checked = preferences.showSeconds,
                            onCheckedChange = onToggleShowSeconds
                        )
                    }
                }
            }
        }

        // Clean Numeral Verification Card (0 without dot/slash)
        item(key = "numeral_preview") {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = ext.subtleSurface,
                border = BorderStroke(1.dp, ext.border)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "00:05 · 06:30 · 20:00",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "0 1 2 3 4 5 6 7 8 9",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
