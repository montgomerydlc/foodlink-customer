package com.example.foodlink_mobile.notifikasi

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.foodlink_mobile.NotifikasiActivity
import com.example.foodlink_mobile.R
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.data.Siaran
import com.example.foodlink_mobile.utils.Resource
import com.example.foodlink_mobile.utils.SessionManager
import com.example.foodlink_mobile.utils.ambil
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import java.util.concurrent.TimeUnit

/**
 * Notifikasi dari superadmin, admin, dan mitra di panel notifikasi ponsel.
 *
 * Isinya diperiksa berkala ke server. Setelah Firebase disiapkan, server juga mengirimnya saat itu
 * juga ([LayananPush]). Keduanya lewat sini, jadi notifikasi yang sama tidak tampil dua kali.
 */
object Notifikasi {

    /** Sama dengan topik di foodlink-web (app/Services/PushService.php). */
    private const val TOPIK = "siaran"
    private const val SALURAN = "siaran"
    private const val JADWAL = "periksa-notifikasi"

    /** Ponsel yang lama tidak tersambung tidak dibanjiri semuanya sekaligus. */
    private const val MAKS_SEKALI_TAMPIL = 3

    /** Dipanggil setiap beranda dibuka oleh pengguna yang sudah masuk. */
    fun nyalakan(context: Context) {
        val adaPush = FirebaseApp.getApps(context).isNotEmpty()
        if (adaPush) FirebaseMessaging.getInstance().subscribeToTopic(TOPIK)

        // 15 menit adalah jarak terpendek yang diizinkan Android. Dengan push, pemeriksaan ini hanya
        // cadangan untuk kiriman yang tidak sampai.
        val menit = if (adaPush) 6 * 60L else 15L
        val pemeriksaan = PeriodicWorkRequestBuilder<PemeriksaNotifikasi>(menit, TimeUnit.MINUTES)
            .setConstraints(Constraints(requiredNetworkType = NetworkType.CONNECTED))
            .build()
        WorkManager.getInstance(context)
            .enqueueUniquePeriodicWork(JADWAL, ExistingPeriodicWorkPolicy.UPDATE, pemeriksaan)
    }

    fun matikan(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(JADWAL)
    }

    /**
     * Mengambil daftar terbaru dan memunculkan yang belum pernah dilihat ponsel ini di panel.
     *
     * @param munculkan false bila pengguna langsung membacanya di layar yang meminta daftar ini
     */
    suspend fun periksa(context: Context, munculkan: Boolean = true): Resource<List<Siaran>> {
        val hasil = ApiClient.instance.getNotifikasi().ambil()
        if (hasil !is Resource.Success) return hasil

        catat(context, hasil.data, munculkan)
        return Resource.Success(CatatanNotifikasi(context).denganKiriman(hasil.data))
    }

    /** Bergantian dengan [terima], supaya kabar yang datang lewat dua jalan tidak tampil dua kali. */
    @Synchronized
    private fun catat(context: Context, daftar: List<Siaran>, munculkan: Boolean) {
        val catatan = CatatanNotifikasi(context)
        // Pada pemeriksaan pertama setelah aplikasi dipasang, semuanya kabar lama.
        catatan.diketahui?.takeIf { munculkan }?.let { lama ->
            daftar.filter { it.id !in lama }.take(MAKS_SEKALI_TAMPIL).reversed().forEach { tampilkan(context, it) }
        }
        catatan.tandaiDiketahui(daftar)
    }

    /** Kiriman langsung dari server. */
    @Synchronized
    fun terima(context: Context, siaran: Siaran) {
        val catatan = CatatanNotifikasi(context)
        val lama = catatan.diketahui
        if (lama != null && siaran.id in lama) return

        catatan.simpanKiriman(siaran)
        tampilkan(context, siaran)
        // Sebelum pemeriksaan pertama, catatannya dibiarkan kosong supaya kabar lama tidak ikut tampil.
        if (lama != null) catatan.tandaiDiketahui(listOf(siaran))
    }

    @SuppressLint("MissingPermission") // areNotificationsEnabled() juga memeriksa izinnya.
    private fun tampilkan(context: Context, siaran: Siaran) {
        val manajer = NotificationManagerCompat.from(context)
        if (!manajer.areNotificationsEnabled()) return

        manajer.createNotificationChannel(
            NotificationChannelCompat.Builder(SALURAN, NotificationManagerCompat.IMPORTANCE_HIGH)
                .setName("Info dan promo")
                .setDescription("Kabar dari FoodLink dan toko")
                .build()
        )

        val buka = PendingIntent.getActivity(
            context,
            0,
            NotifikasiActivity.intent(context, siaran),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        manajer.notify(
            siaran.id,
            NotificationCompat.Builder(context, SALURAN)
                .setSmallIcon(R.drawable.ic_notifikasi)
                .setColor(ContextCompat.getColor(context, R.color.green_primary))
                .setContentTitle(siaran.judul)
                .setContentText(siaran.isi)
                .setSubText(siaran.pengirim)
                .setStyle(NotificationCompat.BigTextStyle().bigText(siaran.isi))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(buka)
                .setAutoCancel(true)
                .build()
        )
    }
}

/** Dijalankan Android secara berkala, juga saat aplikasinya tertutup. */
class PemeriksaNotifikasi(context: Context, parameter: WorkerParameters) : CoroutineWorker(context, parameter) {

    override suspend fun doWork(): Result {
        if (SessionManager(applicationContext).isLogin()) {
            Notifikasi.periksa(applicationContext)
        } else {
            Notifikasi.matikan(applicationContext)
        }
        // Yang gagal tidak perlu diulang, karena pemeriksaan berikutnya tidak lama lagi.
        return Result.success()
    }
}
