package com.terjaga.alarm.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.core.content.ContextCompat
import com.terjaga.alarm.R

object NotificationLogoHelper {
    @Volatile
    private var cachedLogo: Bitmap? = null

    fun getNotificationLogoBitmap(context: Context): Bitmap? {
        cachedLogo?.let { if (!it.isRecycled) return it }
        return runCatching {
            val drawable = ContextCompat.getDrawable(context, R.drawable.ic_terjaga_logo_badge) ?: return null
            val sizePx = (context.resources.displayMetrics.density * 64f).toInt().coerceIn(128, 256)
            val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, sizePx, sizePx)
            drawable.draw(canvas)
            cachedLogo = bitmap
            bitmap
        }.getOrNull()
    }
}
