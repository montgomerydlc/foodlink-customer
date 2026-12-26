package com.example.foodlink_mobile.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Warna status pesanan dan pembayaran. Di tema gelap teksnya lebih terang; warna yang sama untuk
 * kedua tema membuatnya tenggelam di latar gelap.
 */
enum class NadaStatus(private val terang: Color, private val gelap: Color) {
    Menunggu(Color(0xFFF57C00), Color(0xFFFFB74D)),
    Info(Color(0xFF1976D2), Color(0xFF90CAF9)),
    Berhasil(Color(0xFF388E3C), Color(0xFF81C784)),
    Gagal(Color(0xFFD32F2F), Color(0xFFEF9A9A)),
    Netral(Color(0xFF616161), Color(0xFFBDBDBD));

    val teks: Color
        @Composable get() = if (isSystemInDarkTheme()) gelap else terang

    val latar: Color
        @Composable get() = teks.copy(alpha = 0.25f)
}
