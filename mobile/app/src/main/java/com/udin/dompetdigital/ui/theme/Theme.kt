package com.udin.dompetdigital.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Palet warna mewah Navy-Gold ("DompetKu") sesuai mockup UI final.
 * Navy dalam (#091936 - #112A56) berpadu dengan aksen emas (#DFB145 - #F3CE68) dan latar bersih (#F5F7FA).
 */
object DompetColors {
    val White = Color(0xFFFFFFFF)
    val BlackText = Color(0xFF0E1D3A)
    val GreyText = Color(0xFF7B879B)
    val LightBackground = Color(0xFFF5F7FA)

    // Palet utama DompetKu Luxury Navy & Gold
    val NavyDark = Color(0xFF081733)
    val NavyPrimary = Color(0xFF0E234A)
    val NavyCard = Color(0xFF132D5E)
    val GoldPrimary = Color(0xFFDAB046)
    val GoldBright = Color(0xFFF4CF6B)
    val GoldDark = Color(0xFFA77E20)
    val GoldSoftBg = Color(0xFFFFF8E7)

    // Alias kompatibilitas untuk layar lain agar konsisten dengan tema Navy-Gold
    val DarkBackground = NavyDark
    val BlueAccent = GoldBright
    val BorderFocus = GoldPrimary
    val BorderSubtle = Color(0xFFE7ECF3)
    val PurplePrimary = GoldPrimary
    val GreenSuccess = Color(0xFF22B07D)
    val RedError = Color(0xFFFF2566)
    val NumberButtonDark = Color(0xFF122852)
}

private val LightColors = lightColorScheme(
    primary = DompetColors.GoldPrimary,
    onPrimary = DompetColors.White,
    secondary = DompetColors.NavyPrimary,
    background = DompetColors.LightBackground,
    onBackground = DompetColors.BlackText,
    surface = DompetColors.White,
    onSurface = DompetColors.BlackText,
    error = DompetColors.RedError,
)

private val DompetTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        color = DompetColors.BlackText,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        color = DompetColors.BlackText,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        color = DompetColors.BlackText,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        color = DompetColors.BlackText,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        color = DompetColors.GreyText,
    ),
)

@Composable
fun DompetDigitalTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = DompetTypography,
        content = content,
    )
}
