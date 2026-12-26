package com.example.foodlink_mobile.utils

import android.app.Activity
import android.app.ActivityOptions
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.view.View
import android.widget.Toast
import androidx.core.app.ActivityOptionsCompat
import androidx.core.net.toUri
import com.example.foodlink_mobile.R
import com.example.foodlink_mobile.data.Mitra
import java.util.Locale

/**
 * Helper transisi Activity untuk layar yang masih XML.
 *
 * KONTEKS:
 * Sebagian besar transisi kini sudah otomatis lewat windowAnimationStyle di
 * themes.xml, jadi ke-19 Activity langsung dapat slide+parallax tanpa perubahan kode.
 * File ini untuk kasus yang butuh perlakuan khusus: shared element dan modal.
 *
 * MASALAH YANG DIPERBAIKI:
 * PrivacyPolicyActivity.kt:21 dan SecurityActivity.kt:21 memanggil
 *   overridePendingTransition(android.R.anim.fade_in, android.R.anim.slide_out_right)
 * Pasangan itu tidak nyambung — layar masuk memudar sementara layar keluar menggeser,
 * dua bahasa gerak berbeda dalam satu transisi. Sekarang keduanya seragam.
 */

/**
 * Pindah layar dengan SHARED ELEMENT — elemen yang sama (mis. foto produk)
 * terbang dari layar asal ke layar tujuan.
 *
 * KENAPA INI TERASA MAHAL:
 * Transisi biasa memutus konteks; user harus mencari lagi di mana objek yang tadi
 * diklik. Shared element menjaga objeknya tetap terlihat sepanjang perpindahan,
 * jadi otak tidak pernah kehilangan jejak. Inilah yang membuat detail produk
 * terasa "membuka", bukan "berganti".
 *
 * SYARAT: view asal dan view tujuan harus punya android:transitionName yang SAMA.
 *
 * Contoh pemakaian di ShopListActivity:
 *   startActivityWithSharedElement(intent, holder.imgToko, "toko_${mitra.id}")
 */
fun Activity.startActivityWithSharedElement(
    intent: Intent,
    sharedView: View,
    transitionName: String
) {
    sharedView.transitionName = transitionName
    intent.putExtra(EXTRA_TRANSITION_NAME, transitionName)

    val options = ActivityOptionsCompat.makeSceneTransitionAnimation(
        this, sharedView, transitionName
    )
    startActivity(intent, options.toBundle())
}

/** Versi beberapa elemen sekaligus (mis. foto + judul ikut terbang bersama). */
fun Activity.startActivityWithSharedElements(
    intent: Intent,
    vararg sharedViews: Pair<View, String>
) {
    sharedViews.forEach { (view, name) -> view.transitionName = name }

    @Suppress("UNCHECKED_CAST")
    val pairs: Array<androidx.core.util.Pair<View, String>> =
        sharedViews.map { androidx.core.util.Pair(it.first, it.second) }.toTypedArray()

    val options = ActivityOptionsCompat.makeSceneTransitionAnimation(this, *pairs)
    startActivity(intent, options.toBundle())
}

/**
 * Buka layar sebagai MODAL: fade + scale, bukan slide.
 * Cocok untuk layar yang muncul "di atas" alur (AiChat, Success, konfirmasi).
 */
fun Activity.startActivityModal(intent: Intent) {
    val animasi = ActivityOptions.makeCustomAnimation(this, R.anim.fade_scale_in, R.anim.hold)
    startActivity(intent, animasi.toBundle())
}

/** Buka aplikasi lain. Ponsel yang tidak punya aplikasinya mendapat [pesanGagal], bukan aplikasi yang tertutup. */
fun Context.bukaLuar(intent: Intent, pesanGagal: String) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, pesanGagal, Toast.LENGTH_SHORT).show()
    }
}

/** Petunjuk arah di Google Maps, atau di browser bila aplikasinya tidak ada. */
fun Context.bukaPetunjukArah(toko: Mitra) {
    // Titik dari peta lebih tepat daripada alamat yang diketik.
    val tujuan = if (toko.latitude != null && toko.longitude != null) {
        "%.6f,%.6f".format(Locale.US, toko.latitude, toko.longitude)
    } else {
        "${toko.nama}, ${toko.alamat.orEmpty()}"
    }
    val alamat = "https://www.google.com/maps/dir/".toUri().buildUpon()
        .appendQueryParameter("api", "1")
        .appendQueryParameter("destination", tujuan)
        .build()
    bukaLuar(Intent(Intent.ACTION_VIEW, alamat), "Tidak ada aplikasi untuk membuka peta")
}

/** Nomornya disiapkan di aplikasi telepon; pengguna sendiri yang menekan panggil. */
fun Context.siapkanTelepon(nomor: String) =
    bukaLuar(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", nomor, null)), "Tidak ada aplikasi telepon")

/** Tutup layar modal dengan animasi menyusut. */
fun Activity.finishModal() = tutup(R.anim.hold, R.anim.fade_scale_out)

/**
 * Tutup layar dengan slide ke kanan.
 * Ini pengganti yang benar untuk pemanggilan overridePendingTransition
 * yang pasangannya keliru di PrivacyPolicyActivity & SecurityActivity.
 */
fun Activity.finishSmooth() = tutup(R.anim.slide_in_left, R.anim.slide_out_right)

/**
 * Membungkus perbedaan API.
 *
 * overridePendingTransition sudah deprecated di Android 14 (API 34) dan diganti
 * overrideActivityTransition, yang harus dipasang SEBELUM finish().
 */
@Suppress("DEPRECATION")
private fun Activity.tutup(enterAnim: Int, exitAnim: Int) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        overrideActivityTransition(Activity.OVERRIDE_TRANSITION_CLOSE, enterAnim, exitAnim)
        finish()
    } else {
        finish()
        overridePendingTransition(enterAnim, exitAnim)
    }
}

const val EXTRA_TRANSITION_NAME = "extra_transition_name"
