package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Brand Palette
val BrandNavy = Color(0xFF06111B)
val BrandEmerald = Color(0xFF0FA968)
val BrandGold = Color(0xFFE9C16A)

// Dark Theme Tokens (Primary Stitch Design Aesthetic)
val DarkPrimary = Color(0xFF5BDE97)
val DarkOnPrimary = Color(0xFF00391F)
val DarkPrimaryContainer = Color(0xFF0FA968)
val DarkOnPrimaryContainer = Color(0xFF00341C)

val DarkSecondary = Color(0xFFE9C16A)
val DarkOnSecondary = Color(0xFF3F2E00)
val DarkSecondaryContainer = Color(0xFF6F5300)
val DarkOnSecondaryContainer = Color(0xFFF0C870)

val DarkError = Color(0xFFFFB4AB)
val DarkOnError = Color(0xFF690005)

val DarkBackground = Color(0xFF06111B)
val DarkOnBackground = Color(0xFFD8E4F2)

val DarkSurface = Color(0xFF06111B)
val DarkSurfaceDim = Color(0xFF050F19)
val DarkSurfaceBright = Color(0xFF2F3A46)
val DarkSurfaceContainerLowest = Color(0xFF050F19)
val DarkSurfaceContainerLow = Color(0xFF121D27)
val DarkSurfaceContainer = Color(0xFF16212B)
val DarkSurfaceContainerHigh = Color(0xFF202B36)
val DarkSurfaceContainerHighest = Color(0xFF2B3641)
val DarkOnSurface = Color(0xFFD8E4F2)

val DarkSurfaceVariant = Color(0xFF3D4A40)
val DarkOnSurfaceVariant = Color(0xFFBCCABE)
val DarkOutline = Color(0xFF869489)
val DarkOutlineVariant = Color(0xFF3D4A40)

// Light Theme Tokens
val LightPrimary = Color(0xFF006D40)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFF0FA968)
val LightOnPrimaryContainer = Color(0xFF00341C)

val LightSecondary = Color(0xFF775A08)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFFED57B)
val LightOnSecondaryContainer = Color(0xFF785B09)

val LightError = Color(0xFFBA1A1A)
val LightOnError = Color(0xFFFFFFFF)

val LightBackground = Color(0xFFF7F9FF)
val LightOnBackground = Color(0xFF121D27)

val LightSurface = Color(0xFFF7F9FF)
val LightSurfaceDim = Color(0xFFD0DBEA)
val LightSurfaceBright = Color(0xFFF7F9FF)
val LightSurfaceContainerLowest = Color(0xFFFFFFFF)
val LightSurfaceContainerLow = Color(0xFFEDF4FF)
val LightSurfaceContainer = Color(0xFFE4EFFE)
val LightSurfaceContainerHigh = Color(0xFFDEE9F8)
val LightSurfaceContainerHighest = Color(0xFFD8E4F2)
val LightOnSurface = Color(0xFF121D27)

val LightSurfaceVariant = Color(0xFFD8E6D9)
val LightOnSurfaceVariant = Color(0xFF3D4A40)
val LightOutline = Color(0xFF6D7A70)
val LightOutlineVariant = Color(0xFFBCCABE)

// Hadith Authenticity Grade Badge Palettes
data class HadithGradePalette(
    val container: Color,
    val border: Color,
    val content: Color
)

private val DarkSahihPalette = HadithGradePalette(
    container = Color(0xFF0B3B24),
    border = Color(0xFF238653),
    content = Color(0xFF5BDE97)
)
private val LightSahihPalette = HadithGradePalette(
    container = Color(0xFFE4F6EC),
    border = Color(0xFF5EB986),
    content = Color(0xFF0A5C34)
)

private val DarkHasanPalette = HadithGradePalette(
    container = Color(0xFF09383A),
    border = Color(0xFF1F8A8C),
    content = Color(0xFF5CE1D8)
)
private val LightHasanPalette = HadithGradePalette(
    container = Color(0xFFE0F5F5),
    border = Color(0xFF5BB7B8),
    content = Color(0xFF0B5F62)
)

private val DarkDaifPalette = HadithGradePalette(
    container = Color(0xFF3E2907),
    border = Color(0xFFAA7318),
    content = Color(0xFFF6BC48)
)
private val LightDaifPalette = HadithGradePalette(
    container = Color(0xFFFFF3DA),
    border = Color(0xFFDDA137),
    content = Color(0xFF8A5100)
)

private val DarkMawduPalette = HadithGradePalette(
    container = Color(0xFF421216),
    border = Color(0xFFB33840),
    content = Color(0xFFFF8E90)
)
private val LightMawduPalette = HadithGradePalette(
    container = Color(0xFFFDE7E9),
    border = Color(0xFFD87078),
    content = Color(0xFF9E1822)
)

fun hadithGradePalette(grade: com.example.data.HadithGrade, isDark: Boolean): HadithGradePalette =
    when (grade) {
        com.example.data.HadithGrade.SAHIH -> if (isDark) DarkSahihPalette else LightSahihPalette
        com.example.data.HadithGrade.HASAN -> if (isDark) DarkHasanPalette else LightHasanPalette
        com.example.data.HadithGrade.DAIF -> if (isDark) DarkDaifPalette else LightDaifPalette
        com.example.data.HadithGrade.MAWDU -> if (isDark) DarkMawduPalette else LightMawduPalette
    }
