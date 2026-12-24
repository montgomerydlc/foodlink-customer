package com.example.foodlink_mobile.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColors = lightColorScheme(
    primary = GreenPrimary,
    onPrimary = Color.White,
    primaryContainer = GreenContainer,
    onPrimaryContainer = GreenDark,
    secondary = GreenDark,
    onSecondary = Color.White,
    secondaryContainer = GreenSoft,
    onSecondaryContainer = GreenDark,
    tertiary = ExpiryOrange,
    background = SurfaceDim,
    onBackground = TextPrimary,
    surface = Surface,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceVariant,
    onSurfaceVariant = TextSecondary,
    // Latar dialog dan menu. Tanpa ini Material memakai ungu muda bawaannya.
    surfaceContainerLow = Surface,
    surfaceContainer = Surface,
    surfaceContainerHigh = Surface,
    surfaceContainerHighest = SurfaceVariant,
    outline = OutlineSoft,
    outlineVariant = OutlineSoft,
    error = ErrorRed,
    errorContainer = ErrorSoft,
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = GreenPrimaryDark,
    onPrimary = Color(0xFF0B2A0B),
    primaryContainer = Color(0xFF2E4D2A),
    onPrimaryContainer = GreenSoft,
    secondary = Color(0xFF8FC98A),
    onSecondary = Color(0xFF0B2A0B),
    secondaryContainer = Color(0xFF2E4D2A),
    onSecondaryContainer = GreenSoft,
    background = SurfaceDark,
    onBackground = TextPrimaryDark,
    surface = SurfaceDimDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainerLow = SurfaceDimDark,
    surfaceContainer = SurfaceDimDark,
    surfaceContainerHigh = SurfaceVariantDark,
    surfaceContainerHighest = SurfaceVariantDark,
    outline = Color(0xFF3A3A3A),
    outlineVariant = Color(0xFF333333),
    error = Color(0xFFE57373),
    errorContainer = Color(0xFF4A2020),
    onError = Color(0xFF0B0B0B)
)

/**
 * Theme aplikasi.
 *
 * SEBELUMNYA: themes.xml hanya parent kosong tanpa satu item pun — tidak ada warna,
 * tidak ada bentuk, tidak ada motion. Setiap layar hardcode warna sendiri.
 *
 * SEKARANG: seluruh visual & motion terpusat di sini. MaterialTheme akan dipakai
 * semua layar Compose; nilai-nilainya dibaca juga oleh themes.xml (windowBackground).
 */
@Composable
fun FoodLinkTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        // Sinkronkan warna IKON status bar dengan tema.
        // Tanpa ini, dalam mode gelap ikon status bar tetap gelap di atas
        // background gelap -> tidak terbaca.
        //
        // Catatan: window.statusBarColor sudah deprecated di API 35 karena sistem
        // kini menggambar status bar secara edge-to-edge. Yang benar adalah hanya
        // mengatur kontras ikonnya; warna latar diambil dari konten di belakangnya.
        SideEffect {
            val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = FoodLinkTypography,
        shapes = FoodLinkShapes,
        content = content
    )
}
