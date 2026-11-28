package org.basnalcorp.shared.systems.handwritten

import org.basnalcorp.shared.systems.configurations.ConfigurationKeys
import org.basnalcorp.shared.systems.configurations.IConfigurationSystem
import org.basnalcorp.shared.systems.configurations.readFloatOrDefault
import org.basnalcorp.shared.systems.configurations.readIntOrDefault
import org.basnalcorp.shared.systems.configurations.readStringOrDefault

/**
 * Fixed logical page size for Chronicle ink. Stroke [StrokePoint] x/y are always in this space
 * (default 595×842, A4 at 72dpi). The UI letterboxes that page inside the card; resizing the card
 * does not change stored coordinates.
 */
data class HandwrittenConfig(
    val defaultColor: Long,
    val defaultThickness: Float,
    val canvasWidth: Int,
    val canvasHeight: Int,
) {
    companion object {
        const val DEFAULT_CANVAS_WIDTH = 595
        const val DEFAULT_CANVAS_HEIGHT = 842

        /** Default pen: blue (ARGB), thickness 3. */
        const val DEFAULT_PEN_COLOR = 0xFF0000FFL
        const val DEFAULT_PEN_THICKNESS = 3f

        fun default(): HandwrittenConfig = HandwrittenConfig(
            defaultColor = DEFAULT_PEN_COLOR,
            defaultThickness = DEFAULT_PEN_THICKNESS,
            canvasWidth = DEFAULT_CANVAS_WIDTH,
            canvasHeight = DEFAULT_CANVAS_HEIGHT,
        )

        fun from(configuration: IConfigurationSystem): HandwrittenConfig = HandwrittenConfig(
            defaultColor = parsePenColor(
                configuration.readStringOrDefault(ConfigurationKeys.HANDWRITTEN_PEN_COLOR, ""),
            ) ?: DEFAULT_PEN_COLOR,
            defaultThickness = configuration.readFloatOrDefault(
                ConfigurationKeys.HANDWRITTEN_PEN_WIDTH,
                DEFAULT_PEN_THICKNESS,
            ).coerceIn(1f, 12f),
            canvasWidth = configuration.readIntOrDefault(
                ConfigurationKeys.HANDWRITTEN_CANVAS_WIDTH,
                DEFAULT_CANVAS_WIDTH,
            ),
            canvasHeight = configuration.readIntOrDefault(
                ConfigurationKeys.HANDWRITTEN_CANVAS_HEIGHT,
                DEFAULT_CANVAS_HEIGHT,
            ),
        )

        /** Encodes ARGB long as 8-digit hex (no 0x prefix). */
        fun encodePenColor(color: Long): String =
            (color and 0xFFFFFFFFL).toString(16).padStart(8, '0')

        fun parsePenColor(raw: String): Long? {
            val trimmed = raw.trim().removePrefix("0x").removePrefix("0X")
            if (trimmed.isEmpty()) return null
            return trimmed.toLongOrNull(16)?.and(0xFFFFFFFFL)
        }
    }
}
