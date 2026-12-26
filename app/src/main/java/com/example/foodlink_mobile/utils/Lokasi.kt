package com.example.foodlink_mobile.utils

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

/** Sebuah titik di peta. */
data class Titik(val lintang: Double, val bujur: Double) {

    /** Jarak garis lurus, dalam meter. */
    fun jarakKe(lain: Titik): Float {
        val hasil = FloatArray(1)
        Location.distanceBetween(lintang, bujur, lain.lintang, lain.bujur, hasil)
        return hasil[0]
    }
}

/** Toko, atau produk yang diambil di sebuah toko. Letaknya null bila mitranya belum mengisi peta. */
interface Berlokasi {
    val latitude: Double?
    val longitude: Double?

    /** Jarak dari pembeli, atau null bila salah satu letaknya belum diketahui. */
    fun jarakDari(pembeli: Titik?): Float? {
        val lintang = latitude ?: return null
        val bujur = longitude ?: return null
        return pembeli?.jarakKe(Titik(lintang, bujur))
    }
}

/** Yang belum diketahui letaknya tetap tampil, di urutan paling akhir. */
fun <T : Berlokasi> List<T>.terdekatDulu(pembeli: Titik?): List<T> =
    if (pembeli == null) this else sortedBy { it.jarakDari(pembeli) ?: Float.MAX_VALUE }

/**
 * Posisi pembeli, untuk mengurutkan toko dari yang terdekat. Jaraknya dihitung di ponsel ini:
 * posisi pembeli tidak dikirim ke server dan hilang saat aplikasinya ditutup.
 */
object LokasiPembeli {

    val IZIN = arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)

    /** Posisi yang lebih baru dari ini tidak perlu dicari ulang. */
    private val MASIH_BARU = TimeUnit.MINUTES.toNanos(3)

    /** Satu pencarian saja: layar yang dibuka kemudian menunggu, lalu memakai hasil yang sama. */
    private val giliran = Mutex()

    private val _titik = MutableStateFlow<Titik?>(null)
    val titik: StateFlow<Titik?> = _titik.asStateFlow()

    private val _sedangMencari = MutableStateFlow(false)
    val sedangMencari: StateFlow<Boolean> = _sedangMencari.asStateFlow()

    fun diizinkan(context: Context): Boolean = IZIN.any { punya(context, it) }

    /** Pengguna bisa mematikan lokasi untuk seluruh ponsel walau aplikasinya sudah diizinkan. */
    fun menyala(context: Context): Boolean = LocationManagerCompat.isLocationEnabled(manajer(context))

    /** Posisi terakhir yang diketahui ponsel langsung dipakai, lalu dicari yang terbaru. */
    @SuppressLint("MissingPermission") // Diperiksa oleh penyedia().
    suspend fun perbarui(context: Context) = giliran.withLock {
        val manajer = manajer(context)
        val penyedia = penyedia(context, manajer)

        val terakhir = penyedia.mapNotNull { manajer.getLastKnownLocation(it) }
            .maxByOrNull { it.elapsedRealtimeNanos }
        if (terakhir != null) {
            _titik.value = terakhir.keTitik()
            if (SystemClock.elapsedRealtimeNanos() - terakhir.elapsedRealtimeNanos < MASIH_BARU) return@withLock
        }

        _sedangMencari.value = true
        try {
            tercepat(context, manajer, penyedia)?.let { _titik.value = it.keTitik() }
        } finally {
            _sedangMencari.value = false
        }
    }

    /** Penyedia lokasi yang menyala dan boleh dipakai. */
    private fun penyedia(context: Context, manajer: LocationManager): List<String> {
        if (!diizinkan(context)) return emptyList()

        return buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(LocationManager.FUSED_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            // Sebelum Android 12, GPS menolak aplikasi yang hanya diizinkan melihat lokasi perkiraan.
            if (punya(context, Manifest.permission.ACCESS_FINE_LOCATION)) add(LocationManager.GPS_PROVIDER)
        }.filter { it in manajer.allProviders && manajer.isProviderEnabled(it) }
    }

    /**
     * Semua penyedia ditanya sekaligus dan jawaban pertama yang dipakai. Di ponsel tanpa layanan
     * Google, penyedia gabungan bisa diam sampai batas waktunya padahal GPS sudah tahu posisinya.
     */
    private suspend fun tercepat(context: Context, manajer: LocationManager, penyedia: List<String>): Location? =
        channelFlow {
            penyedia.forEach { launch { sekarang(context, manajer, it)?.let { lokasi -> send(lokasi) } } }
        }.firstOrNull()

    /** @return null bila posisinya tidak ketemu dalam 30 detik */
    @SuppressLint("MissingPermission")
    private suspend fun sekarang(context: Context, manajer: LocationManager, penyedia: String): Location? =
        suspendCancellableCoroutine { lanjut ->
            val batal = CancellationSignal()
            lanjut.invokeOnCancellation { batal.cancel() }
            LocationManagerCompat.getCurrentLocation(
                manajer, penyedia, batal, ContextCompat.getMainExecutor(context)
            ) { lokasi -> if (lanjut.isActive) lanjut.resume(lokasi) }
        }

    private fun manajer(context: Context) = context.getSystemService(LocationManager::class.java)

    private fun punya(context: Context, izin: String): Boolean =
        ContextCompat.checkSelfPermission(context, izin) == PackageManager.PERMISSION_GRANTED

    private fun Location.keTitik() = Titik(latitude, longitude)
}
