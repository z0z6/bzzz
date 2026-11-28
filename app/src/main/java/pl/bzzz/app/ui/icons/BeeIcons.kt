package pl.bzzz.app.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Własny, liniowy zestaw ikon w duchu SF Symbols (siatka 24×24, kreska 1,8).
 * Kolor nadaje `Icon(tint = …)`.
 */
object BeeIcons {

    private fun circle(cx: Float, cy: Float, r: Float): String =
        "M${cx - r} $cy A$r $r 0 1 0 ${cx + r} $cy A$r $r 0 1 0 ${cx - r} $cy Z"

    private fun icon(name: String, vararg paths: String, filled: List<String> = emptyList(), stroke: Float = 1.8f): ImageVector {
        val b = ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        )
        paths.forEach { d ->
            b.addPath(
                pathData = addPathNodes(d),
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = stroke,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            )
        }
        filled.forEach { d ->
            b.addPath(pathData = addPathNodes(d), fill = SolidColor(Color.Black))
        }
        return b.build()
    }

    private const val CLOUD_LOW = "M7 18 H17 A4 4 0 0 0 17.5 10.03 A5.5 5.5 0 0 0 6.7 11.05 A3.5 3.5 0 0 0 7 18 Z"
    private const val CLOUD_HIGH = "M7 15 H17 A4 4 0 0 0 17.5 7.03 A5.5 5.5 0 0 0 6.7 8.05 A3.5 3.5 0 0 0 7 15 Z"

    val Bee: ImageVector by lazy {
        icon(
            "Bee",
            "M12 8.5 A4 5.5 0 1 1 12 19.5 A4 5.5 0 1 1 12 8.5 Z",
            "M8.3 12.5 H15.7", "M8.1 15.5 H15.9",
            circle(12f, 6.3f, 1.8f),
            "M8.5 10 C4 9 2.5 5.5 5 4.5 C7 3.8 8.5 6.5 9.5 9",
            "M15.5 10 C20 9 21.5 5.5 19 4.5 C17 3.8 15.5 6.5 14.5 9",
            "M12 19.5 V21"
        )
    }

    val Hive: ImageVector by lazy {
        icon("Hive", "M3 10 L12 4 L21 10", "M5 10 V20 H19 V10", "M5 14.5 H19", "M10 20 V17.5 H14 V20")
    }

    val Honeycomb: ImageVector by lazy {
        icon(
            "Honeycomb",
            "M12 4 L18.93 8 L18.93 16 L12 20 L5.07 16 L5.07 8 Z",
            "M12 8.5 L15 10.25 L15 13.75 L12 15.5 L9 13.75 L9 10.25 Z"
        )
    }

    val Mite: ImageVector by lazy {
        icon(
            "Mite",
            "M6 13 A6 4.5 0 1 1 18 13 A6 4.5 0 1 1 6 13 Z",
            "M6.8 10.8 L3.5 8.5", "M6 13 L2.8 13", "M6.8 15.2 L3.5 17.5",
            "M17.2 10.8 L20.5 8.5", "M18 13 L21.2 13", "M17.2 15.2 L20.5 17.5",
            "M10.5 8.7 L10 6.5", "M13.5 8.7 L14 6.5"
        )
    }

    val Bacteria: ImageVector by lazy {
        icon(
            "Bacteria",
            "M8 7 H16 A5 5 0 0 1 16 17 H8 A5 5 0 0 1 8 7 Z",
            circle(9f, 12f, 1f), circle(13f, 10.5f, 1f), circle(15.5f, 13.5f, 1f)
        )
    }

    val Virus: ImageVector by lazy {
        icon(
            "Virus",
            circle(12f, 12f, 5f),
            "M12 7 V3.5", "M12 17 V20.5", "M7 12 H3.5", "M17 12 H20.5",
            "M8.5 8.5 L6 6", "M15.5 15.5 L18 18", "M8.5 15.5 L6 18", "M15.5 8.5 L18 6",
            "M11 3.5 H13", "M11 20.5 H13", "M3.5 11 V13", "M20.5 11 V13"
        )
    }

    val Spore: ImageVector by lazy {
        icon("Spore", circle(9f, 10f, 4f), circle(16f, 14f, 3f), circle(9.5f, 17.5f, 2f), circle(16.5f, 6.5f, 1.6f))
    }

    val Moth: ImageVector by lazy {
        icon(
            "Moth",
            "M12 8 V18",
            "M12 10 C8 4 3 5 4 10 C4.5 13 8 13 12 12",
            "M12 10 C16 4 21 5 20 10 C19.5 13 16 13 12 12",
            "M12 13 C9 14 6 16 7.5 18.5 C9 20 11 17 12 15",
            "M12 13 C15 14 18 16 16.5 18.5 C15 20 13 17 12 15",
            "M11.5 8 L10 5", "M12.5 8 L14 5"
        )
    }

    val Beetle: ImageVector by lazy {
        icon(
            "Beetle",
            "M7 13 A5 6.5 0 1 0 17 13 A5 6.5 0 1 0 7 13 Z",
            "M12 6.5 V19.5", circle(12f, 5f, 2f),
            "M7.3 11 L4 9.5", "M7 14 L3.5 14", "M7.6 17 L4.5 19",
            "M16.7 11 L20 9.5", "M17 14 L20.5 14", "M16.4 17 L19.5 19",
            "M11 3.2 L9.5 1.8", "M13 3.2 L14.5 1.8"
        )
    }

    val Hornet: ImageVector by lazy {
        icon(
            "Hornet",
            "M12 9 C15 9 16.5 13 15 17 C14 19.5 12 21.5 12 21.5 C12 21.5 10 19.5 9 17 C7.5 13 9 9 12 9 Z",
            "M8.8 13 H15.2", "M9.2 16 H14.8",
            circle(12f, 6.6f, 2f),
            "M9 10.5 C5 10.5 2.5 7.5 4 6 C5.5 4.8 8 7.5 9.8 9.6",
            "M15 10.5 C19 10.5 21.5 7.5 20 6 C18.5 4.8 16 7.5 14.2 9.6"
        )
    }

    val Spray: ImageVector by lazy {
        icon(
            "Spray",
            "M8 9 H14 V20 A1 1 0 0 1 13 21 H9 A1 1 0 0 1 8 20 Z",
            "M9.5 9 V6.5 H12.5 V9", "M12.5 7.5 H14.5",
            "M17 5 V5.1", "M19.5 3.5 V3.6", "M19.5 6.5 V6.6", "M17 8 V8.1", "M20 9.5 V9.6"
        )
    }

    val Shield: ImageVector by lazy {
        icon(
            "Shield",
            "M12 3 L19 6 V11.5 C19 16 16 19.5 12 21 C8 19.5 5 16 5 11.5 V6 Z",
            "M9 12 L11.2 14.2 L15.5 9.8"
        )
    }

    val Map: ImageVector by lazy {
        icon("Map", "M3 6.5 L9 4 L15 6.5 L21 4 V17.5 L15 20 L9 17.5 L3 20 Z", "M9 4 V17.5", "M15 6.5 V20")
    }

    val Pin: ImageVector by lazy {
        icon("Pin", "M12 21 C12 21 5 14.5 5 9.5 A7 7 0 0 1 19 9.5 C19 14.5 12 21 12 21 Z", circle(12f, 9.5f, 2.5f))
    }

    val Crosshair: ImageVector by lazy {
        icon(
            "Crosshair",
            circle(12f, 12f, 6.5f), circle(12f, 12f, 1.5f),
            "M12 2.5 V5.5", "M12 18.5 V21.5", "M2.5 12 H5.5", "M18.5 12 H21.5"
        )
    }

    val Cloud: ImageVector by lazy { icon("Cloud", CLOUD_LOW) }

    val CloudSun: ImageVector by lazy {
        icon(
            "CloudSun",
            "M8.5 19 H17.5 A3.5 3.5 0 0 0 17.9 12.03 A4.8 4.8 0 0 0 8.6 12.9 A3.1 3.1 0 0 0 8.5 19 Z",
            "M9.6 9.2 A3.5 3.5 0 0 0 3.6 11.6",
            "M6.5 3.5 V4.8", "M2.2 6.2 L3.2 7.1", "M10.8 6.2 L9.8 7.1", "M1.5 10.5 H2.8"
        )
    }

    val Rain: ImageVector by lazy {
        icon("Rain", CLOUD_HIGH, "M8.5 18 L7.5 20.5", "M12.5 18 L11.5 20.5", "M16.5 18 L15.5 20.5")
    }

    val Storm: ImageVector by lazy {
        icon("Storm", CLOUD_HIGH, "M12.5 15.5 L10.5 18.5 H13.5 L11.5 21.5")
    }

    val Snow: ImageVector by lazy {
        icon("Snow", CLOUD_HIGH, "M8 19 V19.1", "M12 18 V18.1", "M16 19 V19.1", "M10 21.5 V21.6", "M14 21.5 V21.6")
    }

    val Fog: ImageVector by lazy {
        icon("Fog", CLOUD_HIGH, "M5 18 H19", "M7 21 H17")
    }

    val Sun: ImageVector by lazy {
        icon(
            "Sun",
            circle(12f, 12f, 4f),
            "M12 2.5 V4.5", "M12 19.5 V21.5", "M2.5 12 H4.5", "M19.5 12 H21.5",
            "M5.3 5.3 L6.7 6.7", "M17.3 17.3 L18.7 18.7", "M5.3 18.7 L6.7 17.3", "M17.3 6.7 L18.7 5.3"
        )
    }

    val Snowflake: ImageVector by lazy {
        icon(
            "Snowflake",
            "M12 3 V21", "M4.2 7.5 L19.8 16.5", "M4.2 16.5 L19.8 7.5",
            "M9.5 4.5 L12 6.5 L14.5 4.5", "M9.5 19.5 L12 17.5 L14.5 19.5"
        )
    }

    val Wind: ImageVector by lazy {
        icon("Wind", "M3 9 H14 A3 3 0 1 0 11 6", "M3 13 H18 A3 3 0 1 1 15 16", "M3 17 H9")
    }

    val Thermometer: ImageVector by lazy {
        icon(
            "Thermometer",
            "M14 14.5 V5 A2 2 0 0 0 10 5 V14.5 A4 4 0 1 0 14 14.5 Z",
            "M12 9 V16"
        )
    }

    val Drop: ImageVector by lazy {
        icon("Drop", "M12 3.5 C12 3.5 6 10 6 14 A6 6 0 0 0 18 14 C18 10 12 3.5 12 3.5 Z")
    }

    val Book: ImageVector by lazy {
        icon(
            "Book",
            "M12 6.5 C10 5 7 4.5 4 5 V18.5 C7 18 10 18.5 12 20 C14 18.5 17 18 20 18.5 V5 C17 4.5 14 5 12 6.5 Z",
            "M12 6.5 V20"
        )
    }

    val Sliders: ImageVector by lazy {
        icon(
            "Sliders",
            "M4 7 H14", "M18 7 H20", circle(16f, 7f, 2f),
            "M4 17 H8", "M12 17 H20", circle(10f, 17f, 2f),
            "M4 12 H5.5", "M9.5 12 H20", circle(7.5f, 12f, 2f)
        )
    }

    val Home: ImageVector by lazy {
        icon("Home", "M3.5 11 L12 4 L20.5 11", "M5.5 9.5 V20 H18.5 V9.5", "M10 20 V14.5 H14 V20")
    }

    val Calendar: ImageVector by lazy {
        icon(
            "Calendar",
            "M4 6.5 A1.5 1.5 0 0 1 5.5 5 H18.5 A1.5 1.5 0 0 1 20 6.5 V19 A1.5 1.5 0 0 1 18.5 20.5 H5.5 A1.5 1.5 0 0 1 4 19 Z",
            "M4 9.5 H20", "M8 3.5 V6.5", "M16 3.5 V6.5",
            "M8 13 V13.1", "M12 13 V13.1", "M16 13 V13.1", "M8 16.5 V16.6", "M12 16.5 V16.6"
        )
    }

    val Flask: ImageVector by lazy {
        icon(
            "Flask",
            "M9.5 3.5 H14.5",
            "M10.5 3.5 V9 L5 19 A1.5 1.5 0 0 0 6.3 21 H17.7 A1.5 1.5 0 0 0 19 19 L13.5 9 V3.5",
            "M7.5 15 H16.5"
        )
    }

    val Leaf: ImageVector by lazy {
        icon("Leaf", "M5 19 C5 10 10 5 20 4 C19.5 14 14 19 5 19 Z", "M5 19 L13 11")
    }

    val EyeSlash: ImageVector by lazy {
        icon(
            "EyeSlash",
            "M2.5 12 C5 7.5 8.5 5.5 12 5.5 C15.5 5.5 19 7.5 21.5 12 C19 16.5 15.5 18.5 12 18.5 C8.5 18.5 5 16.5 2.5 12 Z",
            circle(12f, 12f, 3f),
            "M4 20 L20 4"
        )
    }

    val Bell: ImageVector by lazy {
        icon("Bell", "M6 16 V11 A6 6 0 0 1 18 11 V16 L19.5 18 H4.5 Z", "M10 20.5 A2 2 0 0 0 14 20.5")
    }

    val Warning: ImageVector by lazy {
        icon("Warning", "M12 3.5 L21 19.5 H3 Z", "M12 9.5 V14", "M12 17 V17.1")
    }

    val Info: ImageVector by lazy {
        icon("Info", circle(12f, 12f, 9f), "M12 11 V16.5", "M12 7.8 V7.9")
    }

    val Send: ImageVector by lazy {
        icon("Send", "M21 3 L10 14", "M21 3 L14.5 21 L10 14 L3 9.5 Z")
    }

    val Plus: ImageVector by lazy { icon("Plus", "M12 5 V19", "M5 12 H19", stroke = 2.2f) }
    val Close: ImageVector by lazy { icon("Close", "M6 6 L18 18", "M18 6 L6 18", stroke = 2.0f) }
    val Check: ImageVector by lazy { icon("Check", "M5 12.5 L10 17.5 L19 7", stroke = 2.2f) }
    val ChevronRight: ImageVector by lazy { icon("ChevronRight", "M9 5 L16 12 L9 19", stroke = 2.0f) }
    val ChevronLeft: ImageVector by lazy { icon("ChevronLeft", "M15 5 L8 12 L15 19", stroke = 2.2f) }
    val Search: ImageVector by lazy { icon("Search", circle(10.5f, 10.5f, 6f), "M15 15 L20 20") }
    val Trash: ImageVector by lazy {
        icon("Trash", "M4 6.5 H20", "M9.5 6.5 V4 H14.5 V6.5", "M6 6.5 L7 20 H17 L18 6.5", "M10 10 V16.5", "M14 10 V16.5")
    }
    val Refresh: ImageVector by lazy {
        icon("Refresh", "M20 12 A8 8 0 1 1 17.66 6.34", "M18 2.5 V6.5 H14")
    }
    val Server: ImageVector by lazy {
        icon(
            "Server",
            "M4 5.5 A1.5 1.5 0 0 1 5.5 4 H18.5 A1.5 1.5 0 0 1 20 5.5 V9.5 A1.5 1.5 0 0 1 18.5 11 H5.5 A1.5 1.5 0 0 1 4 9.5 Z",
            "M4 14.5 A1.5 1.5 0 0 1 5.5 13 H18.5 A1.5 1.5 0 0 1 20 14.5 V18.5 A1.5 1.5 0 0 1 18.5 20 H5.5 A1.5 1.5 0 0 1 4 18.5 Z",
            "M7.5 7.5 V7.6", "M7.5 16.5 V16.6"
        )
    }
    val ThumbUp: ImageVector by lazy {
        icon(
            "ThumbUp",
            "M7 10.5 V20 H4.5 V10.5 Z",
            "M7 10.5 L11 3.5 C12.5 3.5 13.5 4.6 13 6.3 L12.2 9.5 H18.2 A2 2 0 0 1 20.1 12 L18.6 18.5 A2 2 0 0 1 16.7 20 H7"
        )
    }

    val Camera: ImageVector by lazy {
        icon(
            "Camera",
            "M3.5 8 A1.5 1.5 0 0 1 5 6.5 H8 L9.5 4.5 H14.5 L16 6.5 H19 A1.5 1.5 0 0 1 20.5 8 V18 A1.5 1.5 0 0 1 19 19.5 H5 A1.5 1.5 0 0 1 3.5 18 Z",
            circle(12f, 13f, 3.6f)
        )
    }
    val Image: ImageVector by lazy {
        icon(
            "Image",
            "M4 6.5 A1.5 1.5 0 0 1 5.5 5 H18.5 A1.5 1.5 0 0 1 20 6.5 V17.5 A1.5 1.5 0 0 1 18.5 19 H5.5 A1.5 1.5 0 0 1 4 17.5 Z",
            "M4 16 L9 11 L13 15 L15.5 12.5 L20 17",
            circle(15.5f, 9f, 1.5f)
        )
    }
    val Sparkles: ImageVector by lazy {
        icon(
            "Sparkles",
            "M12 3 L13.8 9.2 L20 11 L13.8 12.8 L12 19 L10.2 12.8 L4 11 L10.2 9.2 Z",
            "M19 3 V6", "M17.5 4.5 H20.5", "M5 17 V20", "M3.5 18.5 H6.5"
        )
    }
    val Link: ImageVector by lazy {
        icon(
            "Link",
            "M10 14 L14 10",
            "M8.5 11.5 L6.5 13.5 A3.2 3.2 0 0 0 10.5 17.5 L12.5 15.5",
            "M11.5 8.5 L13.5 6.5 A3.2 3.2 0 0 1 17.5 10.5 L15.5 12.5"
        )
    }
    val Bulb: ImageVector by lazy {
        icon(
            "Bulb",
            "M9 17 H15", "M10 20 H14",
            "M9 17 C9 14.5 6 13 6 9.5 A6 6 0 0 1 18 9.5 C18 13 15 14.5 15 17"
        )
    }
    val Pill: ImageVector by lazy {
        icon(
            "Pill",
            "M6.2 13.2 L13.2 6.2 A3.25 3.25 0 0 1 17.8 10.8 L10.8 17.8 A3.25 3.25 0 0 1 6.2 13.2 Z",
            "M9.7 9.7 L14.3 14.3"
        )
    }
    val Speaker: ImageVector by lazy {
        icon(
            "Speaker",
            "M4 9.5 H7.5 L12 5.5 V18.5 L7.5 14.5 H4 Z",
            "M15.5 9 A4 4 0 0 1 15.5 15",
            "M18 6.5 A7.5 7.5 0 0 1 18 17.5"
        )
    }
    val Play: ImageVector by lazy { icon("Play", "M8 5.5 L18.5 12 L8 18.5 Z") }
    val Stethoscope: ImageVector by lazy {
        icon(
            "Stethoscope",
            "M6 3.5 V9 A4 4 0 0 0 14 9 V3.5",
            "M10 13 V15.5 A4.5 4.5 0 0 0 19 15.5 V13",
            circle(19f, 11f, 2f)
        )
    }
}
