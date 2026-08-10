package com.example.foodlink_mobile.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Palet warna FoodLink.
 *
 * SEBELUMNYA: warna hijau ditulis Color.parseColor("#5CAB56") tersebar di Kotlin
 * (DashboardActivity.kt:21, HomeFragment.kt:122) dan hardcode di puluhan XML.
 * Akibatnya warna gampang beda-beda antar layar dan dark mode mustahil.
 *
 * SEKARANG: satu sumber kebenaran. Ganti di sini -> seluruh aplikasi ikut.
 */

// --- Brand ---
val GreenPrimary = Color(0xFF5CAB56)      // hijau utama FoodLink (dari Color.parseColor lama)
val GreenDark = Color(0xFF2D6A4F)         // brand_green
val GreenSoft = Color(0xFFD8F3DC)         // soft_green - background chip/badge
val GreenContainer = Color(0xFFE8F5E9)    // container terang untuk label penawaran

// --- Netral (light) ---
val Surface = Color(0xFFFFFFFF)
val SurfaceDim = Color(0xFFF5F5F5)        // background layar; disamakan dgn windowBackground
val SurfaceVariant = Color(0xFFEEEEEE)    // dasar shimmer
val OutlineSoft = Color(0xFFE0E0E0)

// --- Teks (light) ---
val TextPrimary = Color(0xFF212121)
val TextSecondary = Color(0xFF757575)
val TextTertiary = Color(0xFF9E9E9E)      // warna inactive bottom nav

// --- Semantik ---
val ErrorRed = Color(0xFFE63946)
val ErrorSoft = Color(0xFFFFEBEE)
val ExpiryOrange = Color(0xFFFF3D00)      // teks kadaluarsa di item_produk
val WarningAmber = Color(0xFFFFA000)

// --- Netral (dark) ---
val SurfaceDark = Color(0xFF121212)
val SurfaceDimDark = Color(0xFF1E1E1E)
val SurfaceVariantDark = Color(0xFF2A2A2A)
val TextPrimaryDark = Color(0xFFECECEC)
val TextSecondaryDark = Color(0xFFB0B0B0)
val GreenPrimaryDark = Color(0xFF7CC576)  // dinaikkan lightness-nya agar kontras di background gelap
