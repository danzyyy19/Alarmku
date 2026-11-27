package com.terjaga.alarm.ui.components

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.terjaga.alarm.engine.RingtoneCatalog
import com.terjaga.alarm.engine.RingtoneOption
import com.terjaga.alarm.engine.RingtonePreviewPlayer
import com.terjaga.alarm.ui.icons.AppIcons
import com.terjaga.alarm.ui.theme.LocalTerjagaColors

@Composable
fun RingtonePickerDialog(
    selectedUri: String,
    selectedTitle: String,
    previewVolumePercent: Int,
    onDismiss: () -> Unit,
    onSelect: (uri: String, title: String) -> Unit
) {
    val context = LocalContext.current
    val ext = LocalTerjagaColors.current
    var deviceRingtones by remember {
        mutableStateOf(listOf(RingtoneOption(uri = "", title = "Default Sistem", category = "Sistem")))
    }
    val previewPlayer = remember { RingtonePreviewPlayer(context) }

    LaunchedEffect(Unit) {
        deviceRingtones = withContext(Dispatchers.IO) {
            RingtoneCatalog.loadDeviceRingtones(context)
        }
    }

    var currentUri by remember { mutableStateOf(selectedUri) }
    var currentTitle by remember { mutableStateOf(selectedTitle.ifBlank { "Default Sistem" }) }
    var playingUri by remember { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Semua") }

    DisposableEffect(Unit) {
        onDispose { previewPlayer.stop() }
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val uriStr = uri.toString()
            val title = RingtoneCatalog.resolveDisplayTitle(context, uriStr)
            currentUri = uriStr
            currentTitle = title
            playingUri = uriStr
            previewPlayer.play(uriStr, previewVolumePercent)
        }
    }

    val allOptions = remember(deviceRingtones, currentUri, currentTitle) {
        val exists = deviceRingtones.any { it.uri == currentUri }
        if (exists || currentUri.isBlank()) {
            deviceRingtones
        } else {
            listOf(
                RingtoneOption(uri = currentUri, title = currentTitle, category = "File Lokal")
            ) + deviceRingtones
        }
    }

    val filteredOptions = remember(allOptions, searchQuery, selectedCategory) {
        val q = searchQuery.trim().lowercase()
        allOptions.filter { opt ->
            val catOk = selectedCategory == "Semua" || opt.category == selectedCategory
            val queryOk = q.isEmpty() || opt.title.lowercase().contains(q)
            catOk && queryOk
        }
    }

    Dialog(
        onDismissRequest = {
            previewPlayer.stop()
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.84f),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, ext.border)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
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
                            modifier = Modifier.size(20.dp)
                        )
                        Text("Pilih Nada Alarm", style = MaterialTheme.typography.titleLarge)
                    }
                    IconButton(onClick = {
                        previewPlayer.stop()
                        onDismiss()
                    }) {
                        Icon(AppIcons.Close, contentDescription = "Tutup")
                    }
                }

                Spacer(Modifier.height(10.dp))

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Cari nada alarm...") },
                    leadingIcon = { Icon(AppIcons.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(AppIcons.Close, contentDescription = "Bersihkan", modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Semua", "Alarm", "Nada Dering").forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) }
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                OutlinedButton(
                    onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(AppIcons.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Pilih File Audio Lokal (MP3/WAV)")
                }

                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = ext.border)
                Spacer(Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredOptions, key = { it.uri + "_" + it.title }) { option ->
                        val isSelected = option.uri == currentUri
                        val isPlaying = playingUri == option.uri
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    currentUri = option.uri
                                    currentTitle = option.title
                                    if (isPlaying) {
                                        previewPlayer.stop()
                                        playingUri = null
                                    } else {
                                        playingUri = option.uri
                                        previewPlayer.play(option.uri, previewVolumePercent)
                                    }
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else ext.subtleSurface,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else ext.border
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (isPlaying) AppIcons.StopSquare else AppIcons.Play,
                                                contentDescription = if (isPlaying) "Hentikan pratinjau" else "Putar pratinjau",
                                                tint = if (isPlaying) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = option.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = option.category,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                if (isSelected) {
                                    Icon(
                                        imageVector = AppIcons.Check,
                                        contentDescription = "Dipilih",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TextButton(
                        onClick = {
                            previewPlayer.stop()
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Batal")
                    }
                    Button(
                        onClick = {
                            previewPlayer.stop()
                            onSelect(currentUri, currentTitle)
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Gunakan")
                    }
                }
            }
        }
    }
}
