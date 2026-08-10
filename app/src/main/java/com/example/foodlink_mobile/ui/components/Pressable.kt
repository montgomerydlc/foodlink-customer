package com.example.foodlink_mobile.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.example.foodlink_mobile.ui.theme.Motion

/**
 * Menyusutkan elemen sedikit saat ditekan, dengan animasi spring.
 *
 * MASALAH YANG DIPERBAIKI (dari audit):
 * 22 layout memakai androidx.cardview.widget.CardView lama. CardView TIDAK punya
 * ripple bawaan dan tidak punya state-layer. Tombol back/filter di ShopListActivity
 * (ShopListActivity.kt:25-26) adalah CardView dengan setOnClickListener — jadi
 * saat ditekan benar-benar tidak ada reaksi visual apapun. Terasa mati.
 *
 * KENAPA SPRING, BUKAN TWEEN:
 * Sentuhan adalah gerakan fisik. Spring melanjutkan momentum dari posisi saat ini,
 * jadi kalau user melepas jari di tengah animasi, gerakannya tetap mulus. Tween
 * dengan durasi tetap akan "menyentak" saat arah berubah di tengah jalan.
 *
 * PERFORMA:
 * graphicsLayer hanya mengubah matriks transform pada tahap DRAW — tidak memicu
 * recomposition maupun relayout. Ini kunci animasi 60fps: yang mahal adalah
 * layout, bukan menggambar ulang.
 */
@Composable
fun Modifier.pressScale(
    interactionSource: InteractionSource,
    scaleDown: Float = Motion.PRESS_SCALE
): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) scaleDown else 1f,
        animationSpec = Motion.springPress(),
        label = "pressScale"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Clickable lengkap: ripple + scale spring + haptic halus.
 *
 * Pakai ini sebagai pengganti setiap CardView/LinearLayout yang diberi
 * setOnClickListener di kode lama.
 *
 * @param haptic ketukan sangat halus saat ditekan. Telegram memakai ini pada aksi
 *   penting — memberi konfirmasi fisik bahwa sentuhan terdaftar, terasa jauh lebih
 *   "mahal". Matikan untuk elemen yang sering ditekan berulang (mis. tombol +/- qty)
 *   agar tidak mengganggu.
 */
@Composable
fun Modifier.bouncyClickable(
    enabled: Boolean = true,
    scaleDown: Float = Motion.PRESS_SCALE,
    haptic: Boolean = false,
    onClick: () -> Unit
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    val hapticFeedback = LocalHapticFeedback.current

    return this
        .pressScale(interactionSource, scaleDown)
        .clickable(
            interactionSource = interactionSource,
            indication = LocalIndication.current, // ripple sesuai tema
            enabled = enabled
        ) {
            if (haptic) hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
        }
}

/**
 * Varian tanpa ripple — untuk elemen yang sudah punya background sendiri
 * (mis. kartu bergambar penuh) di mana ripple justru mengotori visual.
 */
@Composable
fun Modifier.scaleOnlyClickable(
    enabled: Boolean = true,
    scaleDown: Float = Motion.PRESS_SCALE,
    onClick: () -> Unit
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    return this
        .pressScale(interactionSource, scaleDown)
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = onClick
        )
}
