package com.terjaga.alarm.engine

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.provider.OpenableColumns
import kotlin.math.roundToInt

data class RingtoneOption(
    val uri: String,
    val title: String,
    val category: String
)

object RingtoneCatalog {

    fun loadDeviceRingtones(context: Context): List<RingtoneOption> {
        val result = mutableListOf(
            RingtoneOption(uri = "", title = "Default Sistem", category = "Sistem")
        )
        val seenUris = hashSetOf("")

        fun collectByType(type: Int, category: String) {
            runCatching {
                val manager = RingtoneManager(context).apply { setType(type) }
                val cursor = manager.cursor
                cursor?.use { c ->
                    while (c.moveToNext()) {
                        val pos = c.position
                        val title = c.getString(RingtoneManager.TITLE_COLUMN_INDEX)?.trim().orEmpty()
                        val uri = runCatching { manager.getRingtoneUri(pos)?.toString().orEmpty() }.getOrDefault("")
                        if (uri.isNotEmpty() && uri !in seenUris) {
                            seenUris.add(uri)
                            result.add(
                                RingtoneOption(
                                    uri = uri,
                                    title = title.ifEmpty { "Nada $category" },
                                    category = category
                                )
                            )
                        }
                    }
                }
            }
        }

        collectByType(RingtoneManager.TYPE_ALARM, "Alarm")
        collectByType(RingtoneManager.TYPE_RINGTONE, "Nada Dering")
        return result
    }

    fun resolveDisplayTitle(context: Context, uriString: String): String {
        if (uriString.isBlank()) return "Default Sistem"
        val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return "Nada Kustom"
        runCatching {
            if (uri.scheme == "content") {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) {
                            val name = cursor.getString(idx)?.trim().orEmpty()
                            if (name.isNotEmpty()) {
                                return name.substringBeforeLast('.')
                            }
                        }
                    }
                }
            }
        }
        runCatching {
            val ringtone = RingtoneManager.getRingtone(context, uri)
            val title = ringtone?.getTitle(context)?.trim().orEmpty()
            if (title.isNotEmpty()) return title
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.') ?: "Nada Kustom"
    }
}

class RingtonePreviewPlayer(private val context: Context) {
    private var player: MediaPlayer? = null
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var savedStreamVolume: Int? = null

    fun play(uriString: String, volumePercent: Int) {
        stop()
        val uri = uriString.takeIf { it.isNotBlank() }?.let { runCatching { Uri.parse(it) }.getOrNull() }
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ?: return

        applyPreviewVolume(volumePercent)

        val ok = startUri(uri, volumePercent)
        if (!ok && uriString.isNotBlank()) {
            val fallback = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            if (fallback != null) startUri(fallback, volumePercent)
        }
    }

    fun updateVolume(volumePercent: Int) {
        val ratio = (volumePercent.coerceIn(10, 100) / 100f)
        if (savedStreamVolume != null) {
            applyPreviewVolume(volumePercent)
        } else {
            runCatching { player?.setVolume(ratio, ratio) }
        }
    }

    private fun applyPreviewVolume(volumePercent: Int) {
        runCatching {
            if (savedStreamVolume == null) {
                savedStreamVolume = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)
            }
            val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM).coerceAtLeast(1)
            val targetIdx = ((volumePercent.coerceIn(10, 100) / 100f) * maxVol).roundToInt().coerceIn(1, maxVol)
            audioManager.setStreamVolume(AudioManager.STREAM_ALARM, targetIdx, 0)
        }
    }

    private fun startUri(uri: Uri, volumePercent: Int): Boolean {
        return runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(context.applicationContext, uri)
                isLooping = true
                val scalar = (volumePercent.coerceIn(10, 100) / 100f)
                setVolume(if (savedStreamVolume != null) 1.0f else scalar, if (savedStreamVolume != null) 1.0f else scalar)
                prepare()
                start()
            }
            player = mp
            true
        }.getOrDefault(false)
    }

    fun stop() {
        runCatching {
            player?.stop()
            player?.release()
        }
        player = null
        savedStreamVolume?.let { prev ->
            runCatching { audioManager.setStreamVolume(AudioManager.STREAM_ALARM, prev, 0) }
        }
        savedStreamVolume = null
    }
}
