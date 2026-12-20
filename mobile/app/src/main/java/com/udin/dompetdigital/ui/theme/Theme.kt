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
 * Palet warna aplikasi Dompet Digital mengacu langsung ke referensi UI Bank Sha.
 * Dipakai di seluruh komponen dan layar Jetpack Compose agar tampilan konsisten.
 */
object DompetColors {
    val White = Color(0xFFFFFFFF)
    val BlackText = Color(0xFF14193F)
    val GreyText = Color(0xFFA4A8AE)
    val LightBackground = Color(0xFFF6F8FB)
    val DarkBackground = Color(0xFF020518)
    val BlueAccent = Color(0xFF53C1F9)
    val BorderFocus = Color(0xFF3783FB)
    val BorderSubtle = Color(0xFFEFEEF1)
    val PurplePrimary = Color(0xFF5142E6)
    val GreenSuccess = Color(0xFF22B07D)
    val RedError = Color(0xFFFF2566)
    val NumberButtonDark = Color(0xFF1A1D2E)
}

private val LightColors = lightColorScheme(
    primary = DompetColors.PurplePrimary,
    onPrimary = DompetColors.White,
    secondary = DompetColors.BlueAccent,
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
