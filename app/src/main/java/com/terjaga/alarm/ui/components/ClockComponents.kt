package com.terjaga.alarm.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.terjaga.alarm.data.model.AnalogDialStyle
import com.terjaga.alarm.ui.theme.LocalTerjagaColors
import kotlinx.coroutines.delay
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun rememberCurrentZonedTime(tickMillis: Long = 1000L): ZonedDateTime {
    var nowEpoch by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(tickMillis) {
        while (true) {
            nowEpoch = System.currentTimeMillis()
            delay(tickMillis)
        }
    }
    return remember(nowEpoch) { ZonedDateTime.now() }
}

private val DATE_FORMATTER = DateTimeFormatter.ofPattern("EEEE, d MMM", Locale("id", "ID"))

@Composable
fun DigitalClockHero(
    now: ZonedDateTime,
    showSeconds: Boolean,
    modifier: Modifier = Modifier
) {
    val hm = remember(now.hour, now.minute) {
        String.format("%02d:%02d", now.hour, now.minute)
    }
    val sec = remember(now.second) {
        String.format("%02d", now.second)
    }
    val dateLabel = remember(now.dayOfYear, now.year) {
        now.format(DATE_FORMATTER)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = hm,
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (showSeconds) {
                Text(
                    text = " $sec",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = dateLabel,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun AnalogClockDial(
    hours: Int,
    minutes: Int,
    seconds: Int,
    dialStyle: AnalogDialStyle,
    showSeconds: Boolean,
    size: Dp = 176.dp,
    modifier: Modifier = Modifier
) {
    val faceColor = MaterialTheme.colorScheme.surface
    val borderColor = LocalTerjagaColors.current.border
    val handColor = MaterialTheme.colorScheme.onSurface
    val mutedTickColor = MaterialTheme.colorScheme.onSurfaceVariant
    val accentColor = MaterialTheme.colorScheme.primary

    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val radius = (this.size.minDimension / 2f) - 4.dp.toPx()

        drawCircle(
            color = faceColor,
            radius = radius,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = borderColor,
            radius = radius,
            center = Offset(cx, cy),
            style = Stroke(width = 1.5.dp.toPx())
        )

        val tickRadius = radius * 0.90f
        for (i in 0 until 60) {
            val isMajor = i % 5 == 0
            if (dialStyle == AnalogDialStyle.MINIMAL && !isMajor) continue
            val angleRad = Math.toRadians((i * 6.0) - 90.0)
            val innerR = if (isMajor) tickRadius - (radius * 0.14f) else tickRadius - (radius * 0.065f)
            val start = Offset(
                cx + (cos(angleRad) * innerR).toFloat(),
                cy + (sin(angleRad) * innerR).toFloat()
            )
            val end = Offset(
                cx + (cos(angleRad) * tickRadius).toFloat(),
                cy + (sin(angleRad) * tickRadius).toFloat()
            )
            drawLine(
                color = if (isMajor) handColor.copy(alpha = 0.85f) else mutedTickColor.copy(alpha = 0.45f),
                start = start,
                end = end,
                strokeWidth = if (isMajor) (if (size > 90.dp) 2.dp.toPx() else 1.3.dp.toPx()) else 1.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        val hourAngle = Math.toRadians(((hours % 12) * 30.0) + (minutes * 0.5) - 90.0)
        val minAngle = Math.toRadians((minutes * 6.0) + (seconds * 0.1) - 90.0)
        val secAngle = Math.toRadians((seconds * 6.0) - 90.0)

        drawLine(
            color = handColor,
            start = Offset(cx, cy),
            end = Offset(
                cx + (cos(hourAngle) * radius * 0.52f).toFloat(),
                cy + (sin(hourAngle) * radius * 0.52f).toFloat()
            ),
            strokeWidth = if (size > 90.dp) 3.8.dp.toPx() else 2.2.dp.toPx(),
            cap = StrokeCap.Round
        )

        drawLine(
            color = handColor,
            start = Offset(cx, cy),
            end = Offset(
                cx + (cos(minAngle) * radius * 0.76f).toFloat(),
                cy + (sin(minAngle) * radius * 0.76f).toFloat()
            ),
            strokeWidth = if (size > 90.dp) 2.5.dp.toPx() else 1.6.dp.toPx(),
            cap = StrokeCap.Round
        )

        if (showSeconds) {
            val tailAngle = secAngle + Math.PI
            drawLine(
                color = accentColor,
                start = Offset(
                    cx + (cos(tailAngle) * radius * 0.18f).toFloat(),
                    cy + (sin(tailAngle) * radius * 0.18f).toFloat()
                ),
                end = Offset(
                    cx + (cos(secAngle) * radius * 0.84f).toFloat(),
                    cy + (sin(secAngle) * radius * 0.84f).toFloat()
                ),
                strokeWidth = if (size > 90.dp) 1.6.dp.toPx() else 1.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        drawCircle(
            color = accentColor,
            radius = if (size > 90.dp) 4.dp.toPx() else 2.2.dp.toPx(),
            center = Offset(cx, cy)
        )
    }
}
