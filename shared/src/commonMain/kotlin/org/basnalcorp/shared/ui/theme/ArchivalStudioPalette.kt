package org.basnalcorp.shared.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Archival Studio design tokens ("tactile stationery on a drafting mat").
 */
object ArchivalStudioPalette {

    // Sidebar
    val SidebarTeal = Color(0xFF132A32)
    val SidebarTealHover = Color(0xFF1B3944)
    val SidebarBorder = Color(0xFF0D1E24)
    val SidebarCream = Color(0xFFF7F5F0)
    val SidebarMuted = Color(0xFF9DB2B8)

    // Drafting mat workspace
    val MatTopLeft = Color(0xFFE4EAE6)
    val MatCenter = Color(0xFFD9E1DC)
    val MatBottomRight = Color(0xFFCCD6D0)
    val MatMicroGrid = Color(0xFF132A32)

    // Paper
    val PaperIvory = Color(0xFFFAF7F0)
    val PaperCard = Color(0xFFF4EFE4)
    val HairlineRule = Color(0xFFD0C7B6)
    val GridDot = Color(0xFFD8D0C0)

    // Ink & type
    val IronGallInk = Color(0xFF1A2230)
    val MutedGraphite = Color(0xFF6B665C)
    val MarigoldAccent = Color(0xFFF2A93B)
    val RibbonCrimson = Color(0xFFB8332A)

    // Fountain pen swatches
    val InkIronGall = IronGallInk
    val InkEmerald = Color(0xFF1E6B52)
    val InkCobalt = Color(0xFF25589B)
    val InkCoral = Color(0xFFD95338)
    val InkOchre = Color(0xFFC87D1E)

    // Jewel cloth covers (cyclical assignment)
    val ClothEmerald = Color(0xFF1E6B52)
    val ClothBurntCoral = Color(0xFFD95338)
    val ClothRoyalCobalt = Color(0xFF25589B)
    val ClothSaffronMarigold = Color(0xFFE09626)
    val ClothDeepPlum = Color(0xFF6B366E)

    val clothCoverColors: List<Color> = listOf(
        ClothEmerald,
        ClothBurntCoral,
        ClothRoyalCobalt,
        ClothSaffronMarigold,
        ClothDeepPlum,
    )

    fun clothForIndex(index: Int): Color = clothCoverColors[index.mod(clothCoverColors.size)]
}