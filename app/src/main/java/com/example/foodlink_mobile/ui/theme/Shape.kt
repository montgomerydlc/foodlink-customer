package com.example.foodlink_mobile.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Radius sudut yang konsisten.
 * Sebelumnya tiap layout XML menulis cardCornerRadius sendiri (8dp, 12dp, 16dp, 20dp
 * tercampur) sehingga kartu terlihat tidak seragam antar layar.
 */
val FoodLinkShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),   // chip, badge kecil
    small = RoundedCornerShape(10.dp),       // tombol
    medium = RoundedCornerShape(14.dp),      // kartu produk/toko
    large = RoundedCornerShape(20.dp),       // bottom sheet, dialog
    extraLarge = RoundedCornerShape(28.dp)   // elemen hero
)
