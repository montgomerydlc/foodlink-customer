package com.example.foodlink_mobile.ui.components

import android.util.Base64
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImagePainter
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import coil.request.ImageRequest
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.ui.theme.Motion

/**
 * Memuat gambar dengan crossfade + skeleton shimmer.
 *
 * MASALAH YANG DIPERBAIKI (dari audit):
 * 1. Nol .transition(withCrossFade()) di seluruh project -> gambar POP-IN mendadak.
 *    Ini salah satu penyumbang terbesar kesan "statis". Mata menangkap perubahan
 *    mendadak sebagai kesalahan; fade 250ms membuatnya terbaca sebagai kedatangan.
 * 2. Placeholder memakai R.drawable.ic_launcher_foreground (ImageHelper.kt:25,41;
 *    CartAdapter.kt:57; DonationProductAdapter.kt:58; FlashSaleAdapter.kt:58) —
 *    ikon aplikasi dipasang sebagai placeholder foto makanan.
 *
 * KENAPA COIL:
 * Crossfade adalah satu parameter, sudah sadar-Compose, dan otomatis membatalkan
 * request saat composable keluar layar — penting untuk list yang di-scroll cepat,
 * karena request yang tidak dibatalkan akan merebut bandwidth item yang terlihat.
 *
 * KENAPA ADA ANIMASI SKALA:
 * Selain fade, gambar naik dari 1.04x ke 1.0x. Gerakan mikro ini meniru "settle"
 * pada foto Telegram — otak membacanya sebagai objek yang mendarat, bukan tempelan.
 *
 * @param ikonKosong ditampilkan bila memang tidak ada fotonya, karena tidak ada yang ditunggu
 */
@Composable
fun SmoothAsyncImage(
    imageSource: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    shape: androidx.compose.ui.graphics.Shape? = null,
    ikonKosong: ImageVector = Icons.Rounded.Restaurant
) {
    val context = LocalContext.current

    // Normalisasi sumber gambar — logika ini dipindahkan dari ImageHelper.kt
    // agar Base64 dari API tetap didukung persis seperti sebelumnya.
    val model = remember(imageSource) {
        when {
            imageSource.isNullOrEmpty() -> null
            imageSource.startsWith("data:image") -> runCatching {
                Base64.decode(imageSource.substringAfter(","), Base64.DEFAULT)
            }.getOrNull()
            imageSource.startsWith("http") -> imageSource
            else -> "${ApiClient.BASE_URL}storage/$imageSource"
        }
    }

    val boxModifier = if (shape != null) modifier.clip(shape) else modifier

    if (model == null) {
        Box(
            modifier = boxModifier.background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = ikonKosong,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(28.dp)
            )
        }
        return
    }

    Box(modifier = boxModifier, contentAlignment = Alignment.Center) {
        SubcomposeAsyncImage(
            model = ImageRequest.Builder(context)
                .data(model)
                .crossfade(Motion.DURATION_MEDIUM) // <-- inti perbaikan pop-in
                .build(),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = Modifier.fillMaxSize()
        ) {
            when (painter.state) {
                is AsyncImagePainter.State.Loading -> {
                    // Skeleton, bukan spinner: ruang sudah dipesan sehingga
                    // layout tidak melompat saat gambar tiba.
                    ShimmerBox(modifier = Modifier.fillMaxSize(), shape = RectangleFallback)
                }

                is AsyncImagePainter.State.Error -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BrokenImage,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                is AsyncImagePainter.State.Success -> {
                    // Animasi harus dipicu SETELAH komposisi pertama. Kalau
                    // targetValue langsung 1f sejak awal, animateFloatAsState
                    // tidak punya jarak untuk dianimasikan dan efeknya tidak muncul.
                    var settled by remember { mutableStateOf(false) }
                    LaunchedEffect(Unit) { settled = true }

                    val scale by animateFloatAsState(
                        targetValue = if (settled) 1f else 1.04f,
                        animationSpec = Motion.springSmooth(),
                        label = "imageSettle"
                    )
                    SubcomposeAsyncImageContent(
                        modifier = Modifier.graphicsLayer {
                            // 1.04 -> 1.0: efek "mendarat" seperti foto di Telegram
                            scaleX = scale
                            scaleY = scale
                        }
                    )
                }

                is AsyncImagePainter.State.Empty -> {
                    ShimmerBox(modifier = Modifier.fillMaxSize(), shape = RectangleFallback)
                }
            }
        }
    }
}

/** Shimmer di dalam gambar mengikuti bentuk induknya, jadi tidak perlu radius sendiri. */
private val RectangleFallback = androidx.compose.foundation.shape.RoundedCornerShape(0.dp)
