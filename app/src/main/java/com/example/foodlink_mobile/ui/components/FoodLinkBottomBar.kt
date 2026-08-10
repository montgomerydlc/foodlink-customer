package com.example.foodlink_mobile.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.foodlink_mobile.R
import com.example.foodlink_mobile.ui.theme.Motion

/**
 * Satu tab di bottom navigation.
 *
 * Ikonnya tetap memakai drawable yang sudah ada di project (icons8_*) supaya
 * identitas visual aplikasi tidak berubah — yang berubah hanya cara ia bergerak.
 */
enum class FoodLinkTab(
    val route: String,
    @DrawableRes val icon: Int,
    val label: String
) {
    Home("home", R.drawable.icons8_home_72, "Home"),
    History("history", R.drawable.icons8_history_72, "History"),
    Profile("profile", R.drawable.icons8_profile_72, "Profile")
}

/**
 * Bottom navigation dengan micro-interaction.
 *
 * MASALAH YANG DIPERBAIKI (dari audit):
 * DashboardActivity.kt:94-129 — updateNavUI() melakukan 6x findViewById SETIAP tap,
 * lalu setColorFilter() dan setTextColor() secara LANGSUNG. Warna berganti dalam
 * 1 frame: hijau -> abu-abu tanpa perantara. Inilah yang membuat navigasi terasa
 * "kaku" — tidak ada satu pun frame transisi yang memberi tahu mata bahwa
 * sesuatu sedang berpindah.
 *
 * YANG SEKARANG TERJADI SAAT TAB DIPILIH (semua berjalan bersamaan, ~250ms):
 * 1. Warna ikon & teks di-interpolasi (animateColorAsState), bukan diganti.
 * 2. Ikon membesar 1.12x dengan spring — memberi kesan tab "terangkat".
 * 3. Pil latar (indicator) melebar dari 0dp ke 42dp di belakang ikon.
 * 4. Label menebal.
 *
 * PERFORMA:
 * Skala dipasang lewat graphicsLayer (tahap draw), bukan Modifier.size() (tahap
 * layout). Kalau memakai size(), setiap frame animasi memaksa pengukuran ulang
 * seluruh baris nav. Dengan graphicsLayer, layout dihitung sekali dan sisanya
 * hanya menggambar — inilah yang menjaga 60fps.
 */
@Composable
fun FoodLinkBottomBar(
    selected: FoodLinkTab,
    onTabSelected: (FoodLinkTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        // Elevasi tonal Material 3: bar mendapat nuansa warna primer yang sangat
        // tipis, bukan bayangan keras 16dp seperti sebelumnya.
        tonalElevation = 3.dp,
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                // Menghormati gesture bar / tombol navigasi sistem.
                // Menggantikan setOnApplyWindowInsetsListener manual di
                // DashboardActivity.kt:41-46.
                .navigationBarsPadding()
                .height(64.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FoodLinkTab.entries.forEach { tab ->
                BottomBarItem(
                    tab = tab,
                    selected = tab == selected,
                    onClick = { onTabSelected(tab) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun BottomBarItem(
    tab: FoodLinkTab,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }

    // Warna dianimasikan, bukan di-set. Inilah pengganti setColorFilter().
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = Motion.fadeSpec(),
        label = "navColor"
    )

    // Ikon terpilih sedikit membesar, dengan pantulan halus dari spring.
    val iconScale by animateFloatAsState(
        targetValue = if (selected) Motion.NAV_ICON_SELECTED_SCALE else 1f,
        animationSpec = Motion.springPress(),
        label = "navIconScale"
    )

    // Pil indikator melebar dari nol. Lebar (bukan alpha) yang dianimasikan
    // supaya terbaca sebagai objek yang tumbuh dari titik yang ditekan.
    val pillWidth by animateDpAsState(
        targetValue = if (selected) 42.dp else 0.dp,
        animationSpec = Motion.springPress(),
        label = "navPill"
    )

    val pillColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = Motion.fadeSpec(),
        label = "navPillColor"
    )

    Column(
        modifier = modifier
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.Tab,
                interactionSource = interactionSource,
                // indication = null: ripple persegi panjang setinggi bar terlihat
                // kasar. Pil indikator + skala sudah memberi umpan balik yang lebih
                // baik dan lebih terarah.
                indication = null
            )
            .pressScale(interactionSource, scaleDown = 0.92f)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.height(28.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(pillWidth)
                    .height(28.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(pillColor)
            )
            Icon(
                painter = painterResource(tab.icon),
                contentDescription = tab.label,
                tint = contentColor,
                modifier = Modifier
                    .size(22.dp)
                    .graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                    }
            )
        }
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.padding(top = 3.dp)
        )
    }
}
