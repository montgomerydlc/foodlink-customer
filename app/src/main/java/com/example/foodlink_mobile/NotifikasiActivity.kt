package com.example.foodlink_mobile

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.foodlink_mobile.data.Siaran
import com.example.foodlink_mobile.ui.screens.notifikasi.NotifikasiScreen
import com.example.foodlink_mobile.ui.screens.notifikasi.NotifikasiViewModel
import com.example.foodlink_mobile.ui.theme.FoodLinkTheme
import com.example.foodlink_mobile.utils.finishSmooth
import com.example.foodlink_mobile.utils.intentPengaturanAplikasi

/** Kabar dari FoodLink dan toko. Terbuka dari lonceng di beranda atau dari panel notifikasi ponsel. */
class NotifikasiActivity : AppCompatActivity(), PerluLogin {

    private val viewModel: NotifikasiViewModel by viewModels()
    private var menyala by mutableStateOf(true)
    private var pernahTampil = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        onBackPressedDispatcher.addCallback(this) { kembali() }

        setContent {
            FoodLinkTheme {
                val state by viewModel.state.collectAsStateWithLifecycle()
                val baru by viewModel.baru.collectAsStateWithLifecycle()

                NotifikasiScreen(
                    state = state,
                    baru = baru,
                    onNyalakan = if (menyala) null else ::bukaPengaturanNotifikasi,
                    onMuatUlang = { viewModel.muat() },
                    onKunjungiToko = { siaran ->
                        siaran.mitraId?.let { startActivity(ShopDetailActivity.intent(this, it, siaran.pengirim)) }
                    },
                    onKembali = { kembali() }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val manajer = NotificationManagerCompat.from(this)
        menyala = manajer.areNotificationsEnabled()

        // Panelnya dibersihkan karena isinya terbaca di halaman ini. Selama ditinggalkan bisa ada
        // kabar baru, jadi daftarnya ikut dimuat ulang. Saat pertama dibuka, ViewModel sudah memuatnya.
        manajer.cancelAll()
        if (pernahTampil) viewModel.muat()
        pernahTampil = true
    }

    private fun kembali() {
        // Dibuka dari panel notifikasi saat aplikasinya tertutup: di belakangnya tidak ada layar lain.
        if (isTaskRoot) startActivity(Intent(this, DashboardActivity::class.java))
        finishSmooth()
    }

    private fun bukaPengaturanNotifikasi() = startActivity(
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        } else {
            intentPengaturanAplikasi(this)
        }
    )

    companion object {
        /**
         * Untuk notifikasi [siaran] yang diketuk di panel. Layar yang sedang terbuka di bawahnya, misalnya
         * pembayaran, dibiarkan apa adanya.
         *
         * Action-nya harus berbeda untuk setiap kabar. Bila sama dengan intent yang pertama kali membuka
         * aplikasi, Android hanya memunculkan layar terakhir, bukan halaman ini.
         */
        fun intent(context: Context, siaran: Siaran): Intent =
            Intent(context, NotifikasiActivity::class.java)
                .setAction("siaran-${siaran.id}")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }
}
