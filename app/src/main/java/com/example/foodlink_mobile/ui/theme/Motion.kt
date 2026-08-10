package com.example.foodlink_mobile.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.IntOffset

/**
 * MOTION SPEC — sumber tunggal semua durasi & kurva animasi aplikasi.
 *
 * Kenapa dipusatkan: kalau tiap layar menentukan durasi sendiri, aplikasi terasa
 * "acak" — satu transisi 150ms, transisi lain 400ms. Telegram terasa menyatu justru
 * karena semua gerakannya memakai bahasa yang sama.
 *
 * PRINSIP YANG DIPAKAI (meniru karakter Telegram):
 *
 * 1. CEPAT. Durasi 150-300ms. Di atas ~350ms animasi mulai terasa lambat, bukan halus.
 *
 * 2. ASIMETRIS. Masuk lebih lambat dari keluar. Elemen yang pergi tidak perlu
 *    ditunggu — mempercepat exit membuat UI terasa responsif.
 *
 * 3. EMPHASIZED EASING, bukan linear. Kurva Material 3 Expressive: mulai lambat,
 *    percepat di tengah, melambat halus di akhir. Linear terasa mekanis.
 *
 * 4. SPRING untuk gestur/sentuhan. Apapun yang merespons jari harus pakai fisika,
 *    bukan durasi tetap — inilah yang membuat interaksi terasa "nyata".
 */
object Motion {

    // ---------- DURASI ----------
    const val DURATION_INSTANT = 100   // ripple, perubahan warna
    const val DURATION_FAST = 150      // press feedback, fade kecil
    const val DURATION_MEDIUM = 250    // standar transisi layar
    const val DURATION_SLOW = 350      // pergerakan elemen besar
    const val DURATION_SHIMMER = 1200  // satu putaran shimmer

    // ---------- EASING ----------
    /** Standar Material 3 Expressive: untuk elemen yang masuk & menetap. */
    val EmphasizedDecelerate: Easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)

    /** Untuk elemen yang keluar layar — mempercepat di akhir agar cepat hilang. */
    val EmphasizedAccelerate: Easing = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)

    /** Kurva serbaguna untuk perubahan dalam layar (fade, resize). */
    val Standard: Easing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)

    // ---------- SPRING ----------
    /**
     * Spring untuk press feedback tombol.
     * dampingRatio tinggi = nyaris tanpa pantulan. Tombol yang memantul terasa
     * seperti mainan; kita hanya ingin sedikit "hidup".
     */
    fun <T> springPress(): FiniteAnimationSpec<T> = spring(
        dampingRatio = 0.75f,
        stiffness = Spring.StiffnessMediumLow
    )

    /**
     * Spring untuk bottom sheet & dialog.
     * Sedikit pantulan (0.68) memberi kesan bobot fisik saat sheet berhenti.
     */
    fun <T> springSheet(): FiniteAnimationSpec<T> = spring(
        dampingRatio = 0.68f,
        stiffness = Spring.StiffnessLow
    )

    /** Spring lembut tanpa pantulan — untuk perubahan ukuran/posisi konten. */
    fun <T> springSmooth(): FiniteAnimationSpec<T> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    // ---------- TWEEN SIAP PAKAI ----------
    fun <T> enterSpec(): FiniteAnimationSpec<T> =
        tween(DURATION_MEDIUM, easing = EmphasizedDecelerate)

    fun <T> exitSpec(): FiniteAnimationSpec<T> =
        tween(DURATION_FAST, easing = EmphasizedAccelerate)  // exit lebih cepat: prinsip #2

    fun <T> fadeSpec(): FiniteAnimationSpec<T> =
        tween(DURATION_MEDIUM, easing = Standard)

    /** Spec khusus pergeseran posisi (slide), pakai IntOffset. */
    fun slideSpec(): FiniteAnimationSpec<IntOffset> =
        tween(DURATION_MEDIUM, easing = EmphasizedDecelerate)

    // ---------- SKALA PRESS ----------
    /**
     * 0.96f, bukan 0.90f. Skala yang terlalu kecil membuat tombol terasa "jatuh".
     * Telegram memakai penyusutan sangat halus — cukup terasa, tidak mengganggu.
     */
    const val PRESS_SCALE = 0.96f

    /** Skala saat ikon tab bottom-nav terpilih. */
    const val NAV_ICON_SELECTED_SCALE = 1.12f

    // ---------- STAGGER LIST ----------
    /**
     * Jeda antar item saat list pertama muncul.
     * 28ms cukup untuk memberi kesan berurutan tanpa membuat item terakhir
     * terasa lama menunggu. Dibatasi maksimum agar list panjang tidak lambat.
     */
    const val STAGGER_DELAY_MS = 28
    const val STAGGER_MAX_ITEMS = 8  // item ke-9 dst muncul bersamaan
}
