package com.tzerone.tzmarker.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object StudioIcons {

    private fun outlineIcon(
        name: String,
        block: ImageVector.Builder.() -> Unit,
    ): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply(block).build()
    }

    private fun ImageVector.Builder.strokePath(pathData: String, strokeWidth: Float = 2f) {
        val nodes = androidx.compose.ui.graphics.vector.PathParser().parsePathString(pathData).toNodes()
        addPath(
            pathData = nodes,
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = strokeWidth,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
    }

    private fun ImageVector.Builder.fillPath(pathData: String) {
        val nodes = androidx.compose.ui.graphics.vector.PathParser().parsePathString(pathData).toNodes()
        addPath(
            pathData = nodes,
            fill = SolidColor(Color.Black),
        )
    }

    val BrandPen: ImageVector by lazy {
        outlineIcon("BrandPen") {
            strokePath("M15,4 L20,9 L9.5,19.5 L4,20 L4.5,14.5 Z")
            strokePath("M12.5,6.5 L17.5,11.5")
            strokePath("M4.5,20.5 C8.5,22.5 14,21.5 20,18.5")
        }
    }

    val Home: ImageVector by lazy {
        outlineIcon("Home") {
            strokePath("M3,10.5 L12,3 L21,10.5 V20 A1,1 0 0,1 20,21 H15 V14 H9 V21 H4 A1,1 0 0,1 3,20 Z")
        }
    }

    val Settings: ImageVector by lazy {
        outlineIcon("Settings") {
            strokePath("M12,9 A3,3 0 1,0 12,15 A3,3 0 1,0 12,9 Z")
            strokePath("M19.4,15 A1.65,1.65 0 0,0 19.73,16.82 L19.79,16.88 A2,2 0 1,1 16.96,19.71 L16.9,19.65 A1.65,1.65 0 0,0 15.08,19.98 A1.65,1.65 0 0,0 14,21.5 V21.65 A2,2 0 1,1 10,21.65 V21.5 A1.65,1.65 0 0,0 8.92,19.98 A1.65,1.65 0 0,0 7.1,20.31 L7.04,20.37 A2,2 0 1,1 4.21,17.54 L4.27,17.48 A1.65,1.65 0 0,0 3.94,15.66 A1.65,1.65 0 0,0 2.5,14.6 H2.35 A2,2 0 1,1 2.35,10.6 H2.5 A1.65,1.65 0 0,0 3.94,9.54 A1.65,1.65 0 0,0 3.61,7.72 L3.55,7.66 A2,2 0 1,1 6.38,4.83 L6.44,4.89 A1.65,1.65 0 0,0 8.26,4.56 A1.65,1.65 0 0,0 9.34,3.04 V2.89 A2,2 0 1,1 13.34,2.89 V3.04 A1.65,1.65 0 0,0 14.42,4.56 A1.65,1.65 0 0,0 16.24,4.23 L16.3,4.17 A2,2 0 1,1 19.13,7 L19.07,7.06 A1.65,1.65 0 0,0 19.4,8.88 A1.65,1.65 0 0,0 20.92,9.96 H21.07 A2,2 0 1,1 21.07,13.96 H20.92 A1.65,1.65 0 0,0 19.4,15 Z")
        }
    }

    val Help: ImageVector by lazy {
        outlineIcon("Help") {
            strokePath("M12,3 A9,9 0 1,0 12,21 A9,9 0 1,0 12,3 Z")
            strokePath("M9.5,9.5 A2.5,2.5 0 0,1 14.2,10.5 C14.2,12 12,12.5 12,14")
            strokePath("M12,17.2 L12,17.3")
        }
    }

    val Play: ImageVector by lazy {
        outlineIcon("Play") {
            strokePath("M7,5 L19,12 L7,19 Z")
        }
    }

    val Stop: ImageVector by lazy {
        outlineIcon("Stop") {
            strokePath("M6,6 H18 V18 H6 Z")
        }
    }

    val Sparkles: ImageVector by lazy {
        outlineIcon("Sparkles") {
            strokePath("M12,3 L14.2,9.8 L21,12 L14.2,14.2 L12,21 L9.8,14.2 L3,12 L9.8,9.8 Z")
        }
    }

    val Palette: ImageVector by lazy {
        outlineIcon("Palette") {
            strokePath("M12,3 A9,9 0 1,0 12,21 C13.4,21 14,20 14,19 C14,18.4 13.7,17.9 13.4,17.5 C13.1,17.1 12.9,16.6 12.9,16 C12.9,14.9 13.8,14 14.9,14 H17 C19.8,14 21,12.2 21,9.5 C21,5.6 17,3 12,3 Z")
        }
    }

    val BrushSize: ImageVector by lazy {
        outlineIcon("BrushSize") {
            strokePath("M4,18 H20 M4,12 H16 M4,6 H11")
        }
    }

    val Bubble: ImageVector by lazy {
        outlineIcon("Bubble") {
            strokePath("M12,4 A8,8 0 1,0 12,20 A8,8 0 1,0 12,4 Z")
            strokePath("M12,8 A4,4 0 1,0 12,16 A4,4 0 1,0 12,8 Z")
        }
    }

    val Theme: ImageVector by lazy {
        outlineIcon("Theme") {
            strokePath("M12,4 A8,8 0 1,0 12,20 A8,8 0 1,0 12,4 Z")
            strokePath("M12,4 V20")
        }
    }

    val Language: ImageVector by lazy {
        outlineIcon("Language") {
            strokePath("M12,3 A9,9 0 1,0 12,21 A9,9 0 1,0 12,3 Z")
            strokePath("M3,12 H21")
            strokePath("M12,3 C14.8,6.5 14.8,17.5 12,21 C9.2,17.5 9.2,6.5 12,3 Z")
        }
    }

    val Layers: ImageVector by lazy {
        outlineIcon("Layers") {
            strokePath("M12,3 L21,8 L12,13 L3,8 Z")
            strokePath("M3,12 L12,17 L21,12")
            strokePath("M3,16 L12,21 L21,16")
        }
    }

    val Bell: ImageVector by lazy {
        outlineIcon("Bell") {
            strokePath("M18,15 V10 A6,6 0 1,0 6,10 V15 L4,17 H20 Z")
            strokePath("M10,20 A2,2 0 0,0 14,20")
        }
    }

    val Battery: ImageVector by lazy {
        outlineIcon("Battery") {
            strokePath("M3,7 H19 V17 H3 Z")
            strokePath("M21,10 V14")
            strokePath("M11,9 L9,12 H13 L11,15")
        }
    }

    val ShieldAlert: ImageVector by lazy {
        outlineIcon("ShieldAlert") {
            strokePath("M12,3 L20,6 V12 C20,16.5 16.6,20.2 12,21.5 C7.4,20.2 4,16.5 4,12 V6 Z")
            strokePath("M12,8 V13")
            strokePath("M12,16.5 V16.6")
        }
    }

    val ChevronRight: ImageVector by lazy {
        outlineIcon("ChevronRight") {
            strokePath("M9,6 L15,12 L9,18")
        }
    }

    val ChevronDown: ImageVector by lazy {
        outlineIcon("ChevronDown") {
            strokePath("M6,9 L12,15 L18,9")
        }
    }

    val ChevronUp: ImageVector by lazy {
        outlineIcon("ChevronUp") {
            strokePath("M6,15 L12,9 L18,15")
        }
    }

    val Timer: ImageVector by lazy {
        outlineIcon("Timer") {
            strokePath("M12,6 V12 L16,14")
            strokePath("M12,3 A9,9 0 1,0 21,12 A9,9 0 0,0 12,3 Z")
        }
    }

    val Stylus: ImageVector by lazy {
        outlineIcon("Stylus") {
            strokePath("M17,3 L21,7 L8,20 H4 V16 Z")
            strokePath("M4,21 H20")
        }
    }

    val Vibrate: ImageVector by lazy {
        outlineIcon("Vibrate") {
            strokePath("M8,5 H16 V19 H8 Z")
            strokePath("M4,8 V16 M20,8 V16")
        }
    }

    val Trash: ImageVector by lazy {
        outlineIcon("Trash") {
            strokePath("M3,6 H21 M8,6 V4 H16 V6 M6,6 L7,20 H17 L18,6")
        }
    }

    val Reset: ImageVector by lazy {
        outlineIcon("Reset") {
            strokePath("M3,12 A9,9 0 1,0 6,5.6 L3,8 M3,3 V8 H8")
        }
    }

    val Opacity: ImageVector by lazy {
        outlineIcon("Opacity") {
            strokePath("M12,3 C12,3 6,10.5 6,14.5 A6,6 0 1,0 18,14.5 C18,10.5 12,3 12,3 Z")
        }
    }

    val AppIcon: ImageVector by lazy {
        outlineIcon("AppIcon") {
            strokePath("M5,4 H19 A2,2 0 0,1 21,6 V18 A2,2 0 0,1 19,20 H5 A2,2 0 0,1 3,18 V6 A2,2 0 0,1 5,4 Z")
            strokePath("M15,8 L10,13 L9,15 L11,14 L16,9 Z")
        }
    }

    val Info: ImageVector by lazy {
        outlineIcon("Info") {
            strokePath("M12,3 A9,9 0 1,0 12,21 A9,9 0 1,0 12,3 Z")
            strokePath("M12,11 V16")
            strokePath("M12,8 V8.1")
        }
    }

    val Check: ImageVector by lazy {
        outlineIcon("Check") {
            strokePath("M5,13 L9.5,17.5 L19,7")
        }
    }

    val Touch: ImageVector by lazy {
        outlineIcon("Touch") {
            strokePath("M9,11 V6 A2,2 0 0,1 13,6 V11 M13,9 A2,2 0 0,1 17,9 V11 M17,10 A2,2 0 0,1 21,10 V15 C21,19 18,22 14,22 H12 C9.5,22 7.5,20.5 6,18.5 L3.5,15 A1.8,1.8 0 0,1 6.2,12.7 L9,15")
        }
    }

    val Photo: ImageVector by lazy {
        outlineIcon("Photo") {
            strokePath("M4,5 H20 V19 H4 Z")
            strokePath("M8.5,10 A1.5,1.5 0 1,0 8.5,10.01")
            strokePath("M4,16 L9,11 L14,16 L17,13 L20,16")
        }
    }

    val Move: ImageVector by lazy {
        outlineIcon("Move") {
            strokePath("M12,3 V21 M3,12 H21")
            strokePath("M9,6 L12,3 L15,6 M9,18 L12,21 L15,18 M6,9 L3,12 L6,15 M18,9 L21,12 L18,15")
        }
    }

    val Close: ImageVector by lazy {
        outlineIcon("Close") {
            strokePath("M18,6 L6,18", strokeWidth = 2.2f)
            strokePath("M6,6 L18,18", strokeWidth = 2.2f)
        }
    }

    val Phone: ImageVector by lazy {
        outlineIcon("Phone") {
            strokePath("M7,2 H17 A2,2 0 0,1 19,4 V20 A2,2 0 0,1 17,22 H7 A2,2 0 0,1 5,20 V4 A2,2 0 0,1 7,2 Z", strokeWidth = 1.8f)
            strokePath("M12,18 H12.01", strokeWidth = 2.0f)
        }
    }

    val User: ImageVector by lazy {
        outlineIcon("User") {
            strokePath("M20,21 V19 A4,4 0 0,0 16,15 H8 A4,4 0 0,0 4,19 V21", strokeWidth = 1.8f)
            strokePath("M12,3 A4,4 0 1,0 12,11 A4,4 0 1,0 12,3 Z", strokeWidth = 1.8f)
        }
    }

    val Facebook: ImageVector by lazy {
        outlineIcon("Facebook") {
            fillPath("M24 12.073c0-6.627-5.373-12-12-12s-12 5.373-12 12c0 5.99 4.388 10.954 10.125 11.854v-8.385H7.078v-3.47h3.047V9.43c0-3.007 1.792-4.669 4.533-4.669 1.312 0 2.686.235 2.686.235v2.953H15.83c-1.491 0-1.956.925-1.956 1.874v2.25h3.328l-.532 3.47h-2.796v8.385C19.612 23.027 24 18.062 24 12.073z")
        }
    }

    val Instagram: ImageVector by lazy {
        outlineIcon("Instagram") {
            fillPath("M12 2.163c3.204 0 3.584.012 4.85.07 3.252.148 4.771 1.691 4.919 4.919.058 1.265.069 1.645.069 4.849 0 3.205-.012 3.584-.069 4.849-.149 3.225-1.664 4.771-4.919 4.919-1.266.058-1.644.07-4.85.07-3.204 0-3.584-.012-4.849-.07-3.26-.149-4.771-1.699-4.919-4.92-.058-1.265-.07-1.644-.07-4.849 0-3.204.013-3.583.07-4.849.149-3.227 1.664-4.771 4.919-4.919 1.266-.057 1.645-.069 4.849-.069zm0-2.163c-3.259 0-3.667.014-4.947.072-4.358.2-6.78 2.618-6.98 6.98-.059 1.281-.073 1.689-.073 4.948 0 3.259.014 3.668.072 4.948.2 4.358 2.618 6.78 6.98 6.98 1.281.058 1.689.072 4.948.072 3.259 0 3.668-.014 4.948-.072 4.354-.2 6.782-2.618 6.979-6.98.059-1.28.073-1.689.073-4.948 0-3.259-.014-3.667-.072-4.947-.196-4.354-2.617-6.78-6.979-6.98-1.281-.059-1.69-.073-4.949-.073zm0 5.838c-3.403 0-6.162 2.759-6.162 6.162s2.759 6.163 6.162 6.163 6.162-2.759 6.162-6.163c0-3.403-2.759-6.162-6.162-6.162zm0 10.162c-2.209 0-4-1.79-4-4 0-2.209 1.791-4 4-4s4 1.791 4 4c0 2.21-1.791 4-4 4zm6.406-11.845c-.796 0-1.441.645-1.441 1.44s.645 1.44 1.441 1.44c.795 0 1.439-.645 1.439-1.44s-.644-1.44-1.439-1.44z")
        }
    }

    val YouTube: ImageVector by lazy {
        outlineIcon("YouTube") {
            fillPath("M23.498 6.186a3.016 3.016 0 0 0-2.122-2.136C19.505 3.545 12 3.545 12 3.545s-7.505 0-9.377.505A3.017 3.017 0 0 0 .502 6.186C0 8.07 0 12 0 12s0 3.93.502 5.814a3.016 3.016 0 0 0 2.122 2.136c1.871.505 9.376.505 9.376.505s7.505 0 9.377-.505a3.015 3.015 0 0 0 2.122-2.136C24 15.93 24 12 24 12s0-3.93-.502-5.814zM9.545 15.568V8.432L15.818 12l-6.273 3.568z")
        }
    }

    val Telegram: ImageVector by lazy {
        outlineIcon("Telegram") {
            fillPath("M11.944 0A12 12 0 0 0 0 12a12 12 0 0 0 12 12 12 12 0 0 0 12-12A12 12 0 0 0 12 0a12 12 0 0 0-.056 0zm5.262 7.172c.189.04.288.197.234.398l-2.023 9.531c-.057.26-.264.384-.525.268l-3.23-1.423-1.558 1.501c-.173.167-.323.235-.55.235l.23-3.27 5.952-5.378c.26-.233-.057-.362-.404-.132l-7.362 4.636-3.172-.991c-.26-.08-.268-.264 0-.374l12.414-4.783c.175-.067.356-.035.498.022z")
        }
    }
}
