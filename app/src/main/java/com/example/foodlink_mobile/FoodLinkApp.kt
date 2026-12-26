package com.example.foodlink_mobile

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.utils.ModeTema
import com.example.foodlink_mobile.utils.PesanGalat
import com.example.foodlink_mobile.utils.SessionManager

/** Penanda layar yang hanya boleh dibuka oleh pengguna yang sudah masuk. */
interface PerluLogin

/**
 * Mengembalikan pengguna ke halaman masuk begitu sesinya tidak berlaku lagi, dari layar mana pun.
 */
class FoodLinkApp : Application() {

    private lateinit var session: SessionManager

    override fun onCreate() {
        super.onCreate()
        ModeTema.tersimpan(this).terapkan(this)
        session = SessionManager(this)

        val utama = Handler(Looper.getMainLooper())
        ApiClient.saatSesiDitolak = { token, pesan -> utama.post { akhiriSesi(token, pesan) } }

        registerActivityLifecycleCallbacks(object : LayarDimulai() {
            override fun onActivityStarted(activity: Activity) {
                // Sesi bisa berakhir saat aplikasi di latar belakang, ketika Android tidak
                // mengizinkan pindah layar. Diperiksa lagi begitu pengguna kembali.
                if (activity is PerluLogin && !session.isLogin()) {
                    activity.startActivity(LoginActivity2.intentMasukUlang(activity, PesanGalat.SESI_BERAKHIR))
                }
            }
        })
    }

    private fun akhiriSesi(token: String, pesan: String) {
        // Jawaban yang terlambat dari sesi sebelumnya tidak boleh mengeluarkan pengguna yang baru masuk.
        if (session.getToken() != token) return

        session.logout()
        startActivity(LoginActivity2.intentMasukUlang(this, pesan))
    }

    private abstract class LayarDimulai : ActivityLifecycleCallbacks {
        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
        override fun onActivityResumed(activity: Activity) = Unit
        override fun onActivityPaused(activity: Activity) = Unit
        override fun onActivityStopped(activity: Activity) = Unit
        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
        override fun onActivityDestroyed(activity: Activity) = Unit
    }
}
