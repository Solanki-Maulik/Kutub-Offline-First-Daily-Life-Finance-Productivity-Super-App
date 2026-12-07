package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// =========================================================================
// Kutub Signature Palette — Modern Fintech Emerald-Teal + Warm Gold Accent
// Light Mode: Crisp Alabaster Canvas (#F4F6F9) + Pure Elevated Surfaces
// Dark Mode:  Deep Obsidian (#0B0F14) + Layered Charcoal Cards (#141B23)
// =========================================================================

// Light Color Scheme Tokens
val primaryLight = Color(0xFF0D7A67)
val onPrimaryLight = Color(0xFFFFFFFF)
val primaryContainerLight = Color(0xFFD6F5EC)
val onPrimaryContainerLight = Color(0xFF03382E)

val secondaryLight = Color(0xFF2F5BEA)
val onSecondaryLight = Color(0xFFFFFFFF)
val secondaryContainerLight = Color(0xFFE6EEFF)
val onSecondaryContainerLight = Color(0xFF0D246B)

val tertiaryLight = Color(0xFFD97706)
val onTertiaryLight = Color(0xFFFFFFFF)
val tertiaryContainerLight = Color(0xFFFEF3C7)
val onTertiaryContainerLight = Color(0xFF451A03)

val errorLight = Color(0xFFDC2626)
val onErrorLight = Color(0xFFFFFFFF)
val errorContainerLight = Color(0xFFFEE2E2)
val onErrorContainerLight = Color(0xFF7F1D1D)

val backgroundLight = Color(0xFFF3F6F9)
val onBackgroundLight = Color(0xFF0F172A)
val surfaceLight = Color(0xFFFFFFFF)
val onSurfaceLight = Color(0xFF0F172A)
val surfaceVariantLight = Color(0xFFEBF0F5)
val onSurfaceVariantLight = Color(0xFF475569)
val surfaceContainerLowestLight = Color(0xFFFFFFFF)
val surfaceContainerLowLight = Color(0xFFF8FAFC)
val surfaceContainerLight = Color(0xFFF1F5F9)
val surfaceContainerHighLight = Color(0xFFE2E8F0)
val outlineLight = Color(0xFFCBD5E1)
val outlineVariantLight = Color(0xFFE2E8F0)

// Dark Color Scheme Tokens (Rich Obsidian — No Generic Purple)
val primaryDark = Color(0xFF34D399)
val onPrimaryDark = Color(0xFF022C22)
val primaryContainerDark = Color(0xFF0C3F35)
val onPrimaryContainerDark = Color(0xFFA7F3D0)

val secondaryDark = Color(0xFF7AA2FF)
val onSecondaryDark = Color(0xFF081B4B)
val secondaryContainerDark = Color(0xFF1A2B52)
val onSecondaryContainerDark = Color(0xFFDCE6FF)

val tertiaryDark = Color(0xFFFBBF24)
val onTertiaryDark = Color(0xFF3F1D04)
val tertiaryContainerDark = Color(0xFF422C08)
val onTertiaryContainerDark = Color(0xFFFEF3C7)

val errorDark = Color(0xFFF87171)
val onErrorDark = Color(0xFF450A0A)
val errorContainerDark = Color(0xFF5C1515)
val onErrorContainerDark = Color(0xFFFECACA)

val backgroundDark = Color(0xFF0B0F14)
val onBackgroundDark = Color(0xFFF1F5F9)
val surfaceDark = Color(0xFF131A22)
val onSurfaceDark = Color(0xFFF1F5F9)
val surfaceVariantDark = Color(0xFF1C2530)
val onSurfaceVariantDark = Color(0xFF94A3B8)
val surfaceContainerLowestDark = Color(0xFF0D1218)
val surfaceContainerLowDark = Color(0xFF131A22)
val surfaceContainerDark = Color(0xFF18212C)
val surfaceContainerHighDark = Color(0xFF212D3B)
val outlineDark = Color(0xFF334155)
val outlineVariantDark = Color(0xFF233040)

// Brand Hero Gradient & Semantic Accent Stops
val HeroEmeraldStart = Color(0xFF07443A)
val HeroEmeraldMid = Color(0xFF0D7A67)
val HeroEmeraldEnd = Color(0xFF149E84)

val HeroDarkEmeraldStart = Color(0xFF082E28)
val HeroDarkEmeraldMid = Color(0xFF0C4A3F)
val HeroDarkEmeraldEnd = Color(0xFF0F6B5A)

/**
 * Custom UI Color Accent Palettes selectable by the user alongside Day/Night/System mode.
 */
enum class AppThemePalette(
    val id: String,
    val displayName: String,
    val swatchColor: Color,
    val primaryLight: Color,
    val primaryContainerLight: Color,
    val onPrimaryContainerLight: Color,
    val primaryDark: Color,
    val primaryContainerDark: Color,
    val onPrimaryContainerDark: Color,
    val heroLightStops: List<Color>,
    val heroDarkStops: List<Color>
) {
    EMERALD(
        id = "EMERALD",
        displayName = "Emerald Teal",
        swatchColor = Color(0xFF0D7A67),
        primaryLight = Color(0xFF0D7A67),
        primaryContainerLight = Color(0xFFD6F5EC),
        onPrimaryContainerLight = Color(0xFF03382E),
        primaryDark = Color(0xFF34D399),
        primaryContainerDark = Color(0xFF0C3F35),
        onPrimaryContainerDark = Color(0xFFA7F3D0),
        heroLightStops = listOf(Color(0xFF07443A), Color(0xFF0D7A67), Color(0xFF149E84)),
        heroDarkStops = listOf(Color(0xFF082E28), Color(0xFF0C4A3F), Color(0xFF0F6B5A))
    ),
    OCEAN(
        id = "OCEAN",
        displayName = "Ocean Blue",
        swatchColor = Color(0xFF1D4ED8),
        primaryLight = Color(0xFF1D4ED8),
        primaryContainerLight = Color(0xFFDBEAFE),
        onPrimaryContainerLight = Color(0xFF1E3A8A),
        primaryDark = Color(0xFF60A5FA),
        primaryContainerDark = Color(0xFF172E5C),
        onPrimaryContainerDark = Color(0xFFDBEAFE),
        heroLightStops = listOf(Color(0xFF0F296B), Color(0xFF1D4ED8), Color(0xFF2563EB)),
        heroDarkStops = listOf(Color(0xFF0C1D4A), Color(0xFF153275), Color(0xFF1D4ED8))
    ),
    ROYAL(
        id = "ROYAL",
        displayName = "Royal Indigo",
        swatchColor = Color(0xFF6D28D9),
        primaryLight = Color(0xFF6D28D9),
        primaryContainerLight = Color(0xFFEDE9FE),
        onPrimaryContainerLight = Color(0xFF3B0764),
        primaryDark = Color(0xFFA78BFA),
        primaryContainerDark = Color(0xFF2E165B),
        onPrimaryContainerDark = Color(0xFFEDE9FE),
        heroLightStops = listOf(Color(0xFF3B0764), Color(0xFF6D28D9), Color(0xFF7C3AED)),
        heroDarkStops = listOf(Color(0xFF240946), Color(0xFF3B1370), Color(0xFF5B21B6))
    ),
    CRIMSON(
        id = "CRIMSON",
        displayName = "Crimson Rose",
        swatchColor = Color(0xFFBE123C),
        primaryLight = Color(0xFFBE123C),
        primaryContainerLight = Color(0xFFFFE4E6),
        onPrimaryContainerLight = Color(0xFF4C0519),
        primaryDark = Color(0xFFFB7185),
        primaryContainerDark = Color(0xFF541124),
        onPrimaryContainerDark = Color(0xFFFFE4E6),
        heroLightStops = listOf(Color(0xFF690822), Color(0xFFBE123C), Color(0xFFE11D48)),
        heroDarkStops = listOf(Color(0xFF3D0716), Color(0xFF690E27), Color(0xFF9F1239))
    ),
    AMBER(
        id = "AMBER",
        displayName = "Sunset Gold",
        swatchColor = Color(0xFFB45309),
        primaryLight = Color(0xFFB45309),
        primaryContainerLight = Color(0xFFFEF3C7),
        onPrimaryContainerLight = Color(0xFF451A03),
        primaryDark = Color(0xFFFBBF24),
        primaryContainerDark = Color(0xFF4A2506),
        onPrimaryContainerDark = Color(0xFFFEF3C7),
        heroLightStops = listOf(Color(0xFF6B2E04), Color(0xFFB45309), Color(0xFFD97706)),
        heroDarkStops = listOf(Color(0xFF3D1A03), Color(0xFF6B2E04), Color(0xFF92400E))
    );

    companion object {
        fun fromId(id: String?): AppThemePalette =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: EMERALD
    }
}

fun resolveHeroGradientStops(paletteId: String?, isDark: Boolean): List<Color> {
    val palette = AppThemePalette.fromId(paletteId)
    return if (isDark) palette.heroDarkStops else palette.heroLightStops
}
