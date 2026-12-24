package com.example.foodlink_mobile.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.foodlink_mobile.ui.theme.Motion
import com.example.foodlink_mobile.utils.Resource

/**
 * Status pemuatan data. Menggantikan pola lama:
 *   progressBar.visibility = View.VISIBLE ... View.GONE
 * yang tersebar 37 kali di seluruh project (mis. ShopListActivity.kt:93,97,115),
 * di mana setiap perubahan terjadi secara POTONG tanpa transisi.
 */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
    data object Empty : UiState<Nothing>
}

/** Jawaban server berupa daftar, sebagai status layar. */
fun <T> Resource<List<T>>.keUiState(): UiState<List<T>> = when (this) {
    is Resource.Success -> if (data.isEmpty()) UiState.Empty else UiState.Success(data)
    is Resource.Error -> UiState.Error(message)
}

/**
 * Menganimasikan pergantian loading -> sukses -> error.
 *
 * KENAPA PENTING:
 * Perubahan mendadak memaksa mata mencari ulang posisi konten. Crossfade singkat
 * memberi otak jejak kontinuitas — layar terbaca sebagai satu benda yang berubah,
 * bukan dua layar berbeda yang saling menimpa.
 *
 * DETAIL YANG MEMBUATNYA TERASA BENAR:
 * - Konten baru masuk sambil naik sedikit (slideInVertically) -> arah ke atas
 *   dibaca sebagai "maju/selesai".
 * - Error masuk dengan scaleIn dari 0.92 -> terasa lebih tegas, menarik perhatian.
 * - SizeTransform pakai spring: saat tinggi konten berubah (skeleton -> list),
 *   kontainer ikut menyesuaikan secara mulus, tidak melompat.
 */
@OptIn(ExperimentalAnimationApi::class)
@Composable
fun <T> StateContent(
    state: UiState<T>,
    modifier: Modifier = Modifier,
    loading: @Composable () -> Unit,
    error: @Composable (String) -> Unit,
    empty: @Composable () -> Unit = {},
    success: @Composable (T) -> Unit
) {
    AnimatedContent(
        targetState = state,
        modifier = modifier,
        transitionSpec = {
            val enter = fadeIn(Motion.enterSpec()) + slideInVertically(
                animationSpec = Motion.slideSpec(),
                initialOffsetY = { it / 14 } // geser halus; terlalu jauh terasa "melompat"
            )
            val exit = fadeOut(Motion.exitSpec())

            val enterFinal = if (targetState is UiState.Error) {
                fadeIn(Motion.enterSpec()) + scaleIn(
                    animationSpec = Motion.enterSpec(),
                    initialScale = 0.92f
                )
            } else enter

            (enterFinal togetherWith exit).using(
                SizeTransform(clip = false) { _, _ ->
                    tween(Motion.DURATION_MEDIUM, easing = Motion.EmphasizedDecelerate)
                }
            )
        },
        // contentKey mencegah animasi berjalan ulang saat isi data berubah
        // tapi JENIS state-nya tetap sama (mis. list di-refresh saat sudah Success).
        contentKey = { s ->
            when (s) {
                is UiState.Loading -> "loading"
                is UiState.Success -> "success"
                is UiState.Error -> "error"
                is UiState.Empty -> "empty"
            }
        },
        label = "stateTransition"
    ) { target ->
        when (target) {
            is UiState.Loading -> loading()
            is UiState.Success -> success(target.data)
            is UiState.Error -> error(target.message)
            is UiState.Empty -> empty()
        }
    }
}

/**
 * Slide-up + fade untuk elemen tunggal (banner, tombol mengambang, pesan error inline).
 * Dipakai lewat AnimatedVisibility agar elemen tidak muncul/hilang secara potong.
 */
val slideUpEnter = fadeIn(Motion.enterSpec()) + slideInVertically(
    animationSpec = Motion.slideSpec(),
    initialOffsetY = { it / 3 }
)

val slideDownExit = fadeOut(Motion.exitSpec()) + slideOutVertically(
    animationSpec = tween(Motion.DURATION_FAST, easing = Motion.EmphasizedAccelerate),
    targetOffsetY = { it / 3 }
)
