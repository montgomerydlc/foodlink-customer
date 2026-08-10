package com.example.foodlink_mobile.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

/**
 * SHIMMER — placeholder berkilau saat konten masih dimuat.
 *
 * KENAPA DIBUAT MANUAL, BUKAN PAKAI LIBRARY:
 * com.facebook.shimmer adalah library View-system; ia bekerja dengan membungkus
 * ViewGroup dan tidak bisa dipakai di Compose. Implementasi native ini menghasilkan
 * efek yang sama dengan 0 KB tambahan pada APK.
 *
 * KENAPA SHIMMER, BUKAN SPINNER:
 * Spinner hanya berkata "tunggu". Shimmer berkata "tunggu, DAN beginilah bentuk
 * yang akan datang". Saat data tiba, layout tidak melompat karena ruangnya sudah
 * dipesan — inilah penyebab utama layar terasa "kaget" saat loading selesai.
 *
 * PERFORMA:
 * Satu rememberInfiniteTransition dipakai bersama oleh semua elemen di dalam satu
 * komposisi. Animasi hanya menggeser Offset gradient di tahap draw — tidak ada
 * relayout, jadi biayanya nyaris nol meski ada 10 placeholder sekaligus.
 */
@Composable
fun shimmerBrush(): Brush {
    val base = MaterialTheme.colorScheme.surfaceVariant
    // Sorotan disesuaikan otomatis: lebih terang di tema terang, lebih gelap di
    // tema gelap. Tanpa ini, shimmer putih akan menyilaukan di dark mode.
    val highlight = if (base.luminance() > 0.5f) {
        MaterialTheme.colorScheme.surface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.22f)
    }

    val transition = rememberInfiniteTransition(label = "shimmer")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = com.example.foodlink_mobile.ui.theme.Motion.DURATION_SHIMMER,
                easing = androidx.compose.animation.core.LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerProgress"
    )

    // Sapuan diagonal. Rentang -400..1200 memberi jeda kosong di antara sapuan,
    // supaya kilau terasa seperti gelombang yang melintas, bukan kedipan terus-menerus.
    val x = -400f + progress * 1600f
    return Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(x, 0f),
        end = Offset(x + 400f, 400f)
    )
}

/**
 * Kotak placeholder shimmer. Pakai untuk membangun skeleton layar.
 *
 * Contoh skeleton kartu produk:
 *   ShimmerBox(Modifier.fillMaxWidth().height(110.dp))          // area foto
 *   ShimmerBox(Modifier.fillMaxWidth(0.7f).height(14.dp))       // baris nama
 *   ShimmerBox(Modifier.fillMaxWidth(0.4f).height(12.dp))       // baris harga
 */
@Composable
fun ShimmerBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(8.dp)
) {
    Box(modifier = modifier.background(brush = shimmerBrush(), shape = shape))
}

/**
 * Varian yang menerima brush dari luar.
 *
 * Kalau satu skeleton punya banyak baris, panggil shimmerBrush() SEKALI di induk
 * lalu teruskan ke sini. Semua baris jadi bergerak sefase — sapuan kilau melintas
 * sebagai satu gelombang utuh, bukan tiap baris berkilau sendiri-sendiri.
 */
@Composable
fun ShimmerBox(
    brush: Brush,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(8.dp)
) {
    Box(modifier = modifier.background(brush = brush, shape = shape))
}
