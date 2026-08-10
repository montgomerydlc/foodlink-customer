package com.example.foodlink_mobile.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp

/**
 * Skala tipografi.
 *
 * Catatan dari audit: layout lama memakai ukuran 8sp dan 9sp (item_produk.xml:48,102)
 * yang di bawah ambang keterbacaan. Skala ini menaikkannya ke minimum 11sp
 * tanpa mengubah hierarki visual.
 *
 * lineHeightStyle Trim.None + Alignment.Center membuat teks multi-baris rata secara
 * optik — detail kecil yang membuat layout terasa "rapi" tanpa user tahu sebabnya.
 */
private val defaultLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None
)

private fun style(
    size: Int,
    lineHeight: Int,
    weight: FontWeight,
    letterSpacing: Double = 0.0
) = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = letterSpacing.sp,
    lineHeightStyle = defaultLineHeightStyle
)

val FoodLinkTypography = Typography(
    // Judul besar (nama toko di header detail)
    headlineMedium = style(26, 32, FontWeight.Bold, (-0.4)),
    headlineSmall = style(22, 28, FontWeight.Bold, (-0.2)),

    // Judul seksi ("Flash Sale", "Toko Terdekat")
    titleLarge = style(18, 24, FontWeight.Bold, (-0.1)),
    titleMedium = style(16, 22, FontWeight.SemiBold),
    titleSmall = style(14, 20, FontWeight.SemiBold),

    // Isi konten
    bodyLarge = style(15, 22, FontWeight.Normal),
    bodyMedium = style(13, 19, FontWeight.Normal),   // deskripsi produk (dulu 11sp)
    bodySmall = style(12, 17, FontWeight.Normal),

    // Label tombol & badge
    labelLarge = style(14, 18, FontWeight.SemiBold, 0.1),
    labelMedium = style(12, 16, FontWeight.Medium, 0.2),
    labelSmall = style(11, 14, FontWeight.Medium, 0.3)  // badge (dulu 8sp - terlalu kecil)
)
