package com.example.foodlink_mobile.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.foodlink_mobile.ui.theme.Motion

/**
 * Top bar tunggal untuk semua layar detail.
 *
 * MASALAH YANG DIPERBAIKI (dari audit):
 * Tombol back di ShopListActivity.kt:25, FlashSaleActivity.kt:34,
 * DonationProductActivity.kt:37 dan ShopDetailActivity semuanya bertipe
 * `CardView`. CardView BUKAN tombol: tidak punya ripple, tidak punya state
 * pressed, tidak punya peran aksesibilitas. User menekan dan tidak ada
 * satu pun umpan balik visual — layar hanya berganti. Ini penyumbang besar
 * kesan "mati" yang Anda rasakan.
 *
 * Di sini tombol back memakai bouncyClickable: ripple + skala turun 0.96
 * lewat graphicsLayer (fase draw, tanpa relayout).
 *
 * ELEVASI YANG BEREAKSI PADA SCROLL:
 * Saat konten masih di puncak, bar menyatu dengan latar (elevasi 0). Begitu
 * user menggulir, garis batas dan elevasi muncul dengan animasi. Ini memberi
 * petunjuk kedalaman: bar mengambang DI ATAS konten. Bar statis membuat layar
 * terasa seperti gambar; bar yang bereaksi membuatnya terasa seperti lapisan.
 */
@Composable
fun FoodLinkTopBar(
    title: String,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    scrolled: Boolean = false,
    actions: @Composable () -> Unit = {}
) {
    val elevation by animateDpAsState(
        targetValue = if (scrolled) 3.dp else 0.dp,
        animationSpec = Motion.springSmooth(),
        label = "topBarElevation"
    )
    val container by animateColorAsState(
        targetValue = if (scrolled) {
            MaterialTheme.colorScheme.surface
        } else {
            MaterialTheme.colorScheme.background
        },
        animationSpec = Motion.fadeSpec(),
        label = "topBarColor"
    )

    Surface(color = container, tonalElevation = elevation, shadowElevation = elevation) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(MaterialTheme.shapes.medium)
                    .bouncyClickable(onClick = onBackClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Kembali",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(Modifier.width(8.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            actions()
        }
    }
}

/**
 * true begitu list tidak lagi di posisi paling atas.
 *
 * Dibaca di dalam `remember { derivedStateOf { ... } }` agar top bar hanya
 * direkomposisi ketika nilai boolean-nya BERUBAH — bukan pada setiap piksel
 * scroll. Tanpa derivedStateOf, satu gestur scroll memicu ratusan rekomposisi
 * dan justru menciptakan jank yang ingin kita hilangkan.
 */
@Composable
fun LazyListState.isScrolled(): Boolean {
    val state = remember(this) {
        derivedStateOf {
            firstVisibleItemIndex > 0 || firstVisibleItemScrollOffset > 4
        }
    }
    return state.value
}

/** Versi grid dari [isScrolled]. */
@Composable
fun LazyGridState.isScrolled(): Boolean {
    val state = remember(this) {
        derivedStateOf {
            firstVisibleItemIndex > 0 || firstVisibleItemScrollOffset > 4
        }
    }
    return state.value
}

/** Pemisah tipis yang muncul/menghilang halus, dipakai di bawah top bar. */
@Composable
fun SoftDivider(visible: Boolean, modifier: Modifier = Modifier) {
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = Motion.fadeSpec(),
        label = "dividerAlpha"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .alpha(alpha)
            .background(MaterialTheme.colorScheme.outlineVariant)
    )
}
