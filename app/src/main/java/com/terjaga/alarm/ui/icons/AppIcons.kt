package com.terjaga.alarm.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import com.terjaga.alarm.data.model.GroupIconType
import com.terjaga.alarm.data.model.MissionType

/**
 * Hand-crafted minimalist vector icon suite (24dp viewport, uniform 1.85dp round strokes, subtle duotone depth).
 */
object AppIcons {

    private fun buildIcon(
        name: String,
        block: ImageVector.Builder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply(block).build()

    private fun ImageVector.Builder.strokePath(
        width: Float = 1.85f,
        fillAlpha: Float = 0f,
        body: PathBuilder.() -> Unit
    ) {
        path(
            fill = if (fillAlpha > 0f) SolidColor(Color.Black) else null,
            fillAlpha = fillAlpha,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = width,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = body
        )
    }

    val AlarmOutline: ImageVector by lazy {
        buildIcon("AlarmOutline") {
            strokePath(fillAlpha = 0.08f) {
                moveTo(12f, 5f)
                arcTo(8f, 8f, 0f, true, true, 11.99f, 5f)
                close()
            }
            strokePath {
                moveTo(12f, 9f)
                lineTo(12f, 13f)
                lineTo(14.8f, 14.6f)
                moveTo(5.2f, 3.3f)
                lineTo(2.4f, 6.1f)
                moveTo(18.8f, 3.3f)
                lineTo(21.6f, 6.1f)
                moveTo(6.2f, 19.6f)
                lineTo(4.6f, 21.3f)
                moveTo(17.8f, 19.6f)
                lineTo(19.4f, 21.3f)
            }
        }
    }

    val AlarmFilled: ImageVector by lazy {
        buildIcon("AlarmFilled") {
            strokePath(fillAlpha = 0.22f, width = 2.0f) {
                moveTo(12f, 5f)
                arcTo(8f, 8f, 0f, true, true, 11.99f, 5f)
                close()
            }
            strokePath(width = 2.0f) {
                moveTo(12f, 9f)
                lineTo(12f, 13f)
                lineTo(14.8f, 14.6f)
                moveTo(5.2f, 3.3f)
                lineTo(2.4f, 6.1f)
                moveTo(18.8f, 3.3f)
                lineTo(21.6f, 6.1f)
            }
        }
    }

    val GlobeOutline: ImageVector by lazy {
        buildIcon("GlobeOutline") {
            strokePath(fillAlpha = 0.08f) {
                moveTo(12f, 3f)
                arcTo(9f, 9f, 0f, true, true, 11.99f, 3f)
                close()
            }
            strokePath {
                moveTo(3.5f, 9.5f)
                lineTo(20.5f, 9.5f)
                moveTo(3.5f, 14.5f)
                lineTo(20.5f, 14.5f)
                moveTo(12f, 3f)
                curveTo(15f, 6.5f, 15f, 17.5f, 12f, 21f)
                moveTo(12f, 3f)
                curveTo(9f, 6.5f, 9f, 17.5f, 12f, 21f)
            }
        }
    }

    val GlobeFilled: ImageVector by lazy {
        buildIcon("GlobeFilled") {
            strokePath(fillAlpha = 0.22f, width = 2.0f) {
                moveTo(12f, 3f)
                arcTo(9f, 9f, 0f, true, true, 11.99f, 3f)
                close()
            }
            strokePath(width = 1.9f) {
                moveTo(3.5f, 9.5f)
                lineTo(20.5f, 9.5f)
                moveTo(3.5f, 14.5f)
                lineTo(20.5f, 14.5f)
                moveTo(12f, 3f)
                curveTo(15f, 6.5f, 15f, 17.5f, 12f, 21f)
                moveTo(12f, 3f)
                curveTo(9f, 6.5f, 9f, 17.5f, 12f, 21f)
            }
        }
    }

    val ShieldCheckOutline: ImageVector by lazy {
        buildIcon("ShieldCheckOutline") {
            strokePath(fillAlpha = 0.08f) {
                moveTo(12f, 3f)
                lineTo(19f, 6f)
                lineTo(19f, 11.5f)
                curveTo(19f, 16f, 16f, 19.6f, 12f, 21f)
                curveTo(8f, 19.6f, 5f, 16f, 5f, 11.5f)
                lineTo(5f, 6f)
                close()
            }
            strokePath {
                moveTo(9.2f, 12f)
                lineTo(11.2f, 14f)
                lineTo(15.2f, 10f)
            }
        }
    }

    val ShieldCheckFilled: ImageVector by lazy {
        buildIcon("ShieldCheckFilled") {
            strokePath(fillAlpha = 0.22f, width = 2.0f) {
                moveTo(12f, 3f)
                lineTo(19f, 6f)
                lineTo(19f, 11.5f)
                curveTo(19f, 16f, 16f, 19.6f, 12f, 21f)
                curveTo(8f, 19.6f, 5f, 16f, 5f, 11.5f)
                lineTo(5f, 6f)
                close()
            }
            strokePath(width = 2.1f) {
                moveTo(9.2f, 12f)
                lineTo(11.2f, 14f)
                lineTo(15.2f, 10f)
            }
        }
    }

    val PaletteOutline: ImageVector by lazy {
        buildIcon("PaletteOutline") {
            strokePath(fillAlpha = 0.08f) {
                moveTo(12f, 21f)
                arcTo(9f, 9f, 0f, true, true, 21f, 12f)
                curveTo(21f, 13.7f, 19.6f, 14.8f, 18f, 14.8f)
                lineTo(16f, 14.8f)
                curveTo(14.7f, 14.8f, 13.8f, 15.8f, 13.8f, 17f)
                curveTo(13.8f, 18.2f, 14.8f, 19.1f, 14.8f, 20f)
                curveTo(14.8f, 20.6f, 13.7f, 21f, 12f, 21f)
                close()
            }
            strokePath(width = 2.2f) {
                moveTo(8.5f, 10.5f)
                lineTo(8.51f, 10.5f)
                moveTo(12f, 7.6f)
                lineTo(12.01f, 7.6f)
                moveTo(15.6f, 10.2f)
                lineTo(15.61f, 10.2f)
                moveTo(8.8f, 14.8f)
                lineTo(8.81f, 14.8f)
            }
        }
    }

    val PaletteFilled: ImageVector by lazy {
        buildIcon("PaletteFilled") {
            strokePath(fillAlpha = 0.22f, width = 2.0f) {
                moveTo(12f, 21f)
                arcTo(9f, 9f, 0f, true, true, 21f, 12f)
                curveTo(21f, 13.7f, 19.6f, 14.8f, 18f, 14.8f)
                lineTo(16f, 14.8f)
                curveTo(14.7f, 14.8f, 13.8f, 15.8f, 13.8f, 17f)
                curveTo(13.8f, 18.2f, 14.8f, 19.1f, 14.8f, 20f)
                curveTo(14.8f, 20.6f, 13.7f, 21f, 12f, 21f)
                close()
            }
            strokePath(width = 2.3f) {
                moveTo(8.5f, 10.5f)
                lineTo(8.51f, 10.5f)
                moveTo(12f, 7.6f)
                lineTo(12.01f, 7.6f)
                moveTo(15.6f, 10.2f)
                lineTo(15.61f, 10.2f)
                moveTo(8.8f, 14.8f)
                lineTo(8.81f, 14.8f)
            }
        }
    }

    val Briefcase: ImageVector by lazy {
        buildIcon("Briefcase") {
            strokePath(fillAlpha = 0.10f) {
                moveTo(4f, 7f)
                lineTo(20f, 7f)
                arcTo(2f, 2f, 0f, false, true, 22f, 9f)
                lineTo(22f, 18f)
                arcTo(2f, 2f, 0f, false, true, 20f, 20f)
                lineTo(4f, 20f)
                arcTo(2f, 2f, 0f, false, true, 2f, 18f)
                lineTo(2f, 9f)
                arcTo(2f, 2f, 0f, false, true, 4f, 7f)
                close()
            }
            strokePath {
                moveTo(8.5f, 7f)
                lineTo(8.5f, 5f)
                arcTo(1.5f, 1.5f, 0f, false, true, 10f, 3.5f)
                lineTo(14f, 3.5f)
                arcTo(1.5f, 1.5f, 0f, false, true, 15.5f, 5f)
                lineTo(15.5f, 7f)
                moveTo(2f, 12.5f)
                lineTo(22f, 12.5f)
            }
        }
    }

    val Sun: ImageVector by lazy {
        buildIcon("Sun") {
            strokePath(fillAlpha = 0.14f) {
                moveTo(12f, 7.5f)
                arcTo(4.5f, 4.5f, 0f, true, true, 11.99f, 7.5f)
                close()
            }
            strokePath {
                moveTo(12f, 2.5f)
                lineTo(12f, 4.2f)
                moveTo(12f, 19.8f)
                lineTo(12f, 21.5f)
                moveTo(4.2f, 12f)
                lineTo(2.5f, 12f)
                moveTo(21.5f, 12f)
                lineTo(19.8f, 12f)
                moveTo(5.3f, 5.3f)
                lineTo(6.5f, 6.5f)
                moveTo(17.5f, 17.5f)
                lineTo(18.7f, 18.7f)
                moveTo(18.7f, 5.3f)
                lineTo(17.5f, 6.5f)
                moveTo(6.5f, 17.5f)
                lineTo(5.3f, 18.7f)
            }
        }
    }

    val Moon: ImageVector by lazy {
        buildIcon("Moon") {
            strokePath(fillAlpha = 0.14f) {
                moveTo(20.5f, 13.2f)
                arcTo(8.5f, 8.5f, 0f, true, true, 10.8f, 3.5f)
                arcTo(6.8f, 6.8f, 0f, false, false, 20.5f, 13.2f)
                close()
            }
        }
    }

    val HeartPulse: ImageVector by lazy {
        buildIcon("HeartPulse") {
            strokePath(fillAlpha = 0.10f) {
                moveTo(12f, 20.2f)
                curveTo(12f, 20.2f, 4f, 15.2f, 4f, 9.2f)
                arcTo(4.3f, 4.3f, 0f, false, true, 12f, 6.8f)
                arcTo(4.3f, 4.3f, 0f, false, true, 20f, 9.2f)
                curveTo(20f, 15.2f, 12f, 20.2f, 12f, 20.2f)
                close()
            }
            strokePath {
                moveTo(7.5f, 11.5f)
                lineTo(9.8f, 11.5f)
                lineTo(11.1f, 9.2f)
                lineTo(12.9f, 13.8f)
                lineTo(14.2f, 11.5f)
                lineTo(16.5f, 11.5f)
            }
        }
    }

    val Book: ImageVector by lazy {
        buildIcon("Book") {
            strokePath(fillAlpha = 0.10f) {
                moveTo(3f, 5f)
                curveTo(6.5f, 4f, 10f, 4.5f, 12f, 6.5f)
                lineTo(12f, 19.5f)
                curveTo(10f, 17.8f, 6.5f, 17.5f, 3f, 18.5f)
                close()
                moveTo(21f, 5f)
                curveTo(17.5f, 4f, 14f, 4.5f, 12f, 6.5f)
                lineTo(12f, 19.5f)
                curveTo(14f, 17.8f, 17.5f, 17.5f, 21f, 18.5f)
                close()
            }
        }
    }

    val Dumbbell: ImageVector by lazy {
        buildIcon("Dumbbell") {
            strokePath {
                moveTo(6.5f, 7.5f)
                lineTo(6.5f, 16.5f)
                moveTo(4f, 9.5f)
                lineTo(4f, 14.5f)
                moveTo(17.5f, 7.5f)
                lineTo(17.5f, 16.5f)
                moveTo(20f, 9.5f)
                lineTo(20f, 14.5f)
                moveTo(6.5f, 12f)
                lineTo(17.5f, 12f)
            }
        }
    }

    val ClockDial: ImageVector by lazy {
        buildIcon("ClockDial") {
            strokePath(fillAlpha = 0.08f) {
                moveTo(12f, 3f)
                arcTo(9f, 9f, 0f, true, true, 11.99f, 3f)
                close()
            }
            strokePath {
                moveTo(12f, 7f)
                lineTo(12f, 12f)
                lineTo(15.6f, 14f)
            }
        }
    }

    val DigitalDigits: ImageVector by lazy {
        buildIcon("DigitalDigits") {
            strokePath(fillAlpha = 0.08f) {
                moveTo(4.5f, 5.5f)
                lineTo(19.5f, 5.5f)
                arcTo(2f, 2f, 0f, false, true, 21.5f, 7.5f)
                lineTo(21.5f, 16.5f)
                arcTo(2f, 2f, 0f, false, true, 19.5f, 18.5f)
                lineTo(4.5f, 18.5f)
                arcTo(2f, 2f, 0f, false, true, 2.5f, 16.5f)
                lineTo(2.5f, 7.5f)
                arcTo(2f, 2f, 0f, false, true, 4.5f, 5.5f)
                close()
            }
            strokePath(width = 1.75f) {
                moveTo(6.2f, 9.5f)
                lineTo(9.4f, 9.5f)
                lineTo(9.4f, 14.5f)
                lineTo(6.2f, 14.5f)
                close()
                moveTo(14.6f, 9.5f)
                lineTo(17.8f, 9.5f)
                lineTo(17.8f, 14.5f)
                lineTo(14.6f, 14.5f)
                close()
            }
            strokePath(width = 2.0f) {
                moveTo(12f, 10.3f)
                lineTo(12.01f, 10.3f)
                moveTo(12f, 13.7f)
                lineTo(12.01f, 13.7f)
            }
        }
    }

    val PreBell: ImageVector by lazy {
        buildIcon("PreBell") {
            strokePath(fillAlpha = 0.12f) {
                moveTo(18f, 10f)
                arcTo(6f, 6f, 0f, false, false, 6f, 10f)
                curveTo(6f, 15f, 4f, 17f, 4f, 17f)
                lineTo(20f, 17f)
                curveTo(20f, 17f, 18f, 15f, 18f, 10f)
                close()
            }
            strokePath {
                moveTo(10.2f, 20f)
                arcTo(2f, 2f, 0f, false, false, 13.8f, 20f)
            }
        }
    }

    val FaceScan: ImageVector by lazy {
        buildIcon("FaceScan") {
            strokePath {
                moveTo(4f, 8f)
                lineTo(4f, 5.5f)
                arcTo(1.5f, 1.5f, 0f, false, true, 5.5f, 4f)
                lineTo(8f, 4f)
                moveTo(16f, 4f)
                lineTo(18.5f, 4f)
                arcTo(1.5f, 1.5f, 0f, false, true, 20f, 5.5f)
                lineTo(20f, 8f)
                moveTo(20f, 16f)
                lineTo(20f, 18.5f)
                arcTo(1.5f, 1.5f, 0f, false, true, 18.5f, 20f)
                lineTo(16f, 20f)
                moveTo(8f, 20f)
                lineTo(5.5f, 20f)
                arcTo(1.5f, 1.5f, 0f, false, true, 4f, 18.5f)
                lineTo(4f, 16f)
                moveTo(9f, 10f)
                lineTo(9.1f, 10f)
                moveTo(15f, 10f)
                lineTo(15.1f, 10f)
                moveTo(9.5f, 14.5f)
                curveTo(10.8f, 16f, 13.2f, 16f, 14.5f, 14.5f)
            }
        }
    }

    val BodyMotion: ImageVector by lazy {
        buildIcon("BodyMotion") {
            strokePath {
                moveTo(2.5f, 12f)
                lineTo(6.5f, 12f)
                lineTo(9.2f, 5.5f)
                lineTo(14.5f, 18.5f)
                lineTo(17.5f, 12f)
                lineTo(21.5f, 12f)
            }
        }
    }

    val QrScan: ImageVector by lazy {
        buildIcon("QrScan") {
            strokePath(fillAlpha = 0.12f) {
                moveTo(4f, 4f)
                lineTo(9.5f, 4f)
                lineTo(9.5f, 9.5f)
                lineTo(4f, 9.5f)
                close()
                moveTo(14.5f, 4f)
                lineTo(20f, 4f)
                lineTo(20f, 9.5f)
                lineTo(14.5f, 9.5f)
                close()
                moveTo(4f, 14.5f)
                lineTo(9.5f, 14.5f)
                lineTo(9.5f, 20f)
                lineTo(4f, 20f)
                close()
            }
            strokePath {
                moveTo(14.5f, 14.5f)
                lineTo(17f, 14.5f)
                lineTo(17f, 17f)
                lineTo(14.5f, 17f)
                close()
                moveTo(19.5f, 14.5f)
                lineTo(19.5f, 20f)
                lineTo(14.5f, 20f)
            }
        }
    }

    val LightBulb: ImageVector by lazy {
        buildIcon("LightBulb") {
            strokePath(fillAlpha = 0.12f) {
                moveTo(9f, 15.5f)
                curveTo(7.2f, 14.2f, 6.2f, 12.1f, 6.5f, 9.8f)
                arcTo(5.5f, 5.5f, 0f, false, true, 17.5f, 9.8f)
                curveTo(17.8f, 12.1f, 16.8f, 14.2f, 15f, 15.5f)
                lineTo(14.5f, 18f)
                lineTo(9.5f, 18f)
                close()
            }
            strokePath {
                moveTo(10f, 21f)
                lineTo(14f, 21f)
                moveTo(12f, 2f)
                lineTo(12f, 3.2f)
            }
        }
    }

    val MemoryGrid: ImageVector by lazy {
        buildIcon("MemoryGrid") {
            strokePath(fillAlpha = 0.12f) {
                moveTo(4f, 4f)
                lineTo(8.5f, 4f)
                lineTo(8.5f, 8.5f)
                lineTo(4f, 8.5f)
                close()
                moveTo(10f, 10f)
                lineTo(14f, 10f)
                lineTo(14f, 14f)
                lineTo(10f, 14f)
                close()
                moveTo(15.5f, 15.5f)
                lineTo(20f, 15.5f)
                lineTo(20f, 20f)
                lineTo(15.5f, 20f)
                close()
            }
            strokePath {
                moveTo(15.5f, 4f)
                lineTo(20f, 4f)
                lineTo(20f, 8.5f)
                lineTo(15.5f, 8.5f)
                close()
                moveTo(4f, 15.5f)
                lineTo(8.5f, 15.5f)
                lineTo(8.5f, 20f)
                lineTo(4f, 20f)
                close()
            }
        }
    }

    val ReCheck: ImageVector by lazy {
        buildIcon("ReCheck") {
            strokePath {
                moveTo(20f, 12f)
                arcTo(8f, 8f, 0f, true, true, 17.6f, 6.3f)
                moveTo(20f, 4f)
                lineTo(20f, 7.5f)
                lineTo(16.5f, 7.5f)
                moveTo(9.5f, 12.2f)
                lineTo(11.3f, 14f)
                lineTo(15f, 10f)
            }
        }
    }

    val Plus: ImageVector by lazy {
        buildIcon("Plus") {
            strokePath(width = 2.1f) {
                moveTo(12f, 5f)
                lineTo(12f, 19f)
                moveTo(5f, 12f)
                lineTo(19f, 12f)
            }
        }
    }

    val Check: ImageVector by lazy {
        buildIcon("Check") {
            strokePath(width = 2.2f) {
                moveTo(5f, 12.5f)
                lineTo(9.8f, 17f)
                lineTo(19f, 7.5f)
            }
        }
    }

    val Close: ImageVector by lazy {
        buildIcon("Close") {
            strokePath(width = 2.0f) {
                moveTo(6.5f, 6.5f)
                lineTo(17.5f, 17.5f)
                moveTo(17.5f, 6.5f)
                lineTo(6.5f, 17.5f)
            }
        }
    }

    val ChevronUp: ImageVector by lazy {
        buildIcon("ChevronUp") {
            strokePath(width = 2.0f) {
                moveTo(6.5f, 14.5f)
                lineTo(12f, 9f)
                lineTo(17.5f, 14.5f)
            }
        }
    }

    val ChevronDown: ImageVector by lazy {
        buildIcon("ChevronDown") {
            strokePath(width = 2.0f) {
                moveTo(6.5f, 9.5f)
                lineTo(12f, 15f)
                lineTo(17.5f, 9.5f)
            }
        }
    }

    val Search: ImageVector by lazy {
        buildIcon("Search") {
            strokePath {
                moveTo(11f, 4f)
                arcTo(7f, 7f, 0f, true, true, 10.99f, 4f)
                close()
                moveTo(16.2f, 16.2f)
                lineTo(20.5f, 20.5f)
            }
        }
    }

    val Trash: ImageVector by lazy {
        buildIcon("Trash") {
            strokePath {
                moveTo(4.5f, 6.5f)
                lineTo(19.5f, 6.5f)
                moveTo(9.5f, 6.5f)
                lineTo(9.5f, 4f)
                lineTo(14.5f, 4f)
                lineTo(14.5f, 6.5f)
                moveTo(6.5f, 6.5f)
                lineTo(7.5f, 20f)
                lineTo(16.5f, 20f)
                lineTo(17.5f, 6.5f)
            }
        }
    }

    val WifiSync: ImageVector by lazy {
        buildIcon("WifiSync") {
            strokePath {
                moveTo(4.5f, 10.5f)
                curveTo(8.5f, 6.5f, 15.5f, 6.5f, 19.5f, 10.5f)
                moveTo(7.8f, 13.8f)
                curveTo(10f, 11.5f, 14f, 11.5f, 16.2f, 13.8f)
                moveTo(12f, 17.8f)
                lineTo(12.1f, 17.8f)
            }
        }
    }

    val Play: ImageVector by lazy {
        buildIcon("Play") {
            strokePath(fillAlpha = 0.2f) {
                moveTo(7f, 5.5f)
                lineTo(18.5f, 12f)
                lineTo(7f, 18.5f)
                close()
            }
        }
    }

    val VolumeWave: ImageVector by lazy {
        buildIcon("VolumeWave") {
            strokePath(fillAlpha = 0.14f) {
                moveTo(11f, 5f)
                lineTo(6.5f, 9f)
                lineTo(3f, 9f)
                lineTo(3f, 15f)
                lineTo(6.5f, 15f)
                lineTo(11f, 19f)
                close()
            }
            strokePath {
                moveTo(15f, 8.8f)
                curveTo(16.6f, 10.5f, 16.6f, 13.5f, 15f, 15.2f)
                moveTo(18.2f, 6f)
                curveTo(21f, 9.2f, 21f, 14.8f, 18.2f, 18f)
            }
        }
    }

    val MusicNote: ImageVector by lazy {
        buildIcon("MusicNote") {
            strokePath(fillAlpha = 0.14f) {
                moveTo(7f, 17f)
                arcTo(2.5f, 2.5f, 0f, true, true, 6.99f, 17f)
                close()
                moveTo(17f, 15.5f)
                arcTo(2.5f, 2.5f, 0f, true, true, 16.99f, 15.5f)
                close()
            }
            strokePath {
                moveTo(9.5f, 17f)
                lineTo(9.5f, 5.5f)
                lineTo(19.5f, 4f)
                lineTo(19.5f, 15.5f)
                moveTo(9.5f, 9f)
                lineTo(19.5f, 7.5f)
            }
        }
    }

    val Checklist: ImageVector by lazy {
        buildIcon("Checklist") {
            strokePath {
                moveTo(4f, 6.5f)
                lineTo(5.8f, 8.3f)
                lineTo(9f, 4.8f)
                moveTo(12f, 6.8f)
                lineTo(20f, 6.8f)
                moveTo(4f, 12.5f)
                lineTo(5.8f, 14.3f)
                lineTo(9f, 10.8f)
                moveTo(12f, 12.8f)
                lineTo(20f, 12.8f)
                moveTo(4f, 18.5f)
                lineTo(5.8f, 20.3f)
                lineTo(9f, 16.8f)
                moveTo(12f, 18.8f)
                lineTo(20f, 18.8f)
            }
        }
    }

    val FolderMove: ImageVector by lazy {
        buildIcon("FolderMove") {
            strokePath(fillAlpha = 0.10f) {
                moveTo(3f, 7f)
                arcTo(2f, 2f, 0f, false, true, 5f, 5f)
                lineTo(9.5f, 5f)
                lineTo(11.5f, 7.5f)
                lineTo(19f, 7.5f)
                arcTo(2f, 2f, 0f, false, true, 21f, 9.5f)
                lineTo(21f, 17.5f)
                arcTo(2f, 2f, 0f, false, true, 19f, 19.5f)
                lineTo(5f, 19.5f)
                arcTo(2f, 2f, 0f, false, true, 3f, 17.5f)
                close()
            }
            strokePath {
                moveTo(9f, 13.5f)
                lineTo(15f, 13.5f)
                moveTo(12.5f, 11f)
                lineTo(15f, 13.5f)
                lineTo(12.5f, 16f)
            }
        }
    }

    val Calendar: ImageVector by lazy {
        buildIcon("Calendar") {
            strokePath(fillAlpha = 0.08f) {
                moveTo(4f, 6.5f)
                lineTo(20f, 6.5f)
                arcTo(2f, 2f, 0f, false, true, 22f, 8.5f)
                lineTo(22f, 18.5f)
                arcTo(2f, 2f, 0f, false, true, 20f, 20.5f)
                lineTo(4f, 20.5f)
                arcTo(2f, 2f, 0f, false, true, 2f, 18.5f)
                lineTo(2f, 8.5f)
                arcTo(2f, 2f, 0f, false, true, 4f, 6.5f)
                close()
            }
            strokePath {
                moveTo(7.5f, 3.5f)
                lineTo(7.5f, 6.5f)
                moveTo(16.5f, 3.5f)
                lineTo(16.5f, 6.5f)
                moveTo(2f, 10.5f)
                lineTo(22f, 10.5f)
            }
        }
    }

    val StopSquare: ImageVector by lazy {
        buildIcon("StopSquare") {
            strokePath(fillAlpha = 0.25f) {
                moveTo(7f, 7f)
                lineTo(17f, 7f)
                lineTo(17f, 17f)
                lineTo(7f, 17f)
                close()
            }
        }
    }

    val Edit: ImageVector by lazy {
        buildIcon("Edit") {
            strokePath {
                moveTo(15.5f, 4.5f)
                lineTo(19.5f, 8.5f)
                lineTo(8.5f, 19.5f)
                lineTo(4f, 20f)
                lineTo(4.5f, 15.5f)
                close()
                moveTo(13.2f, 6.8f)
                lineTo(17.2f, 10.8f)
            }
        }
    }

    fun forGroup(type: GroupIconType): ImageVector = when (type) {
        GroupIconType.WORK -> Briefcase
        GroupIconType.WEEKEND -> Sun
        GroupIconType.HEALTH -> HeartPulse
        GroupIconType.STUDY -> Book
        GroupIconType.FITNESS -> Dumbbell
        GroupIconType.CLOCK -> ClockDial
    }

    fun forMission(type: MissionType): ImageVector = when (type) {
        MissionType.FACE_EYES -> FaceScan
        MissionType.BODY_MOTION -> BodyMotion
        MissionType.QR_SCAN -> QrScan
        MissionType.LIGHT_CHECK -> LightBulb
        MissionType.MEMORY_GRID -> MemoryGrid
    }
}
