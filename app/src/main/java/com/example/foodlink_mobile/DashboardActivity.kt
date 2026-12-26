package com.example.foodlink_mobile

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.foodlink_mobile.notifikasi.Notifikasi
import com.example.foodlink_mobile.ui.dashboard.DashboardScreen
import com.example.foodlink_mobile.ui.dashboard.DashboardViewModel
import com.example.foodlink_mobile.ui.flashsale.FlashSaleActivity
import com.example.foodlink_mobile.ui.screens.home.HomeActions
import com.example.foodlink_mobile.ui.screens.profile.ProfileActions
import com.example.foodlink_mobile.ui.theme.FoodLinkTheme
import com.example.foodlink_mobile.utils.IzinSekali
import com.example.foodlink_mobile.utils.SessionManager

/**
 * Dashboard — sekarang sepenuhnya Compose.
 *
 * APA YANG DIHAPUS DARI VERSI LAMA (dan kenapa):
 *
 * 1. setContentView(R.layout.activity_dashboard) + 3 Fragment.
 *    Setiap tap tab memanggil `loadFragment(HomeFragment())` — instance BARU,
 *    lalu .replace() memusnahkan yang lama. fragment_home.xml (375 baris,
 *    22 ViewGroup bersarang) di-inflate ulang dari nol SETIAP KALI. Inflate XML
 *    berjalan sinkron di main thread; layout sebesar itu memakan puluhan
 *    milidetik, sementara anggaran satu frame hanya 16ms. Ini sumber jank
 *    terbesar di aplikasi, dan sekarang hilang sepenuhnya.
 *
 * 2. updateNavUI() dengan 6x findViewById + setColorFilter langsung.
 *    Diganti FoodLinkBottomBar yang menginterpolasi warna & skala.
 *
 * 3. Dua setOnApplyWindowInsetsListener manual.
 *    Diganti statusBarsPadding()/navigationBarsPadding() di masing-masing layar.
 *
 * 4. Kembali ke tab Home setelah rotasi layar.
 *    Tab aktif sekarang disimpan lewat rememberSaveable.
 *
 * HomeFragment/HistoryFragment/ProfileFragment beserta layout XML-nya sudah
 * dihapus setelah migrasi selesai — tidak ada lagi rujukan ke sana.
 */
class DashboardActivity : AppCompatActivity(), PerluLogin {

    // by viewModels(): ViewModel terikat pada Activity, bukan pada layar. Inilah
    // yang membuat data bertahan saat berpindah tab — perbaikan langsung atas
    // pemanggilan API berulang di kode lama.
    private val viewModel: DashboardViewModel by viewModels()

    private val mintaIzinNotifikasi = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        siapkanNotifikasi()

        setContent {
            FoodLinkTheme {
                val sudahKeluar by viewModel.sudahKeluar.collectAsStateWithLifecycle()

                LaunchedEffect(sudahKeluar) {
                    if (sudahKeluar) kembaliKeLogin()
                }

                DashboardScreen(
                    viewModel = viewModel,
                    homeActions = HomeActions(
                        bukaFlashSale = { buka(FlashSaleActivity::class.java) },
                        bukaDonasi = { buka(DonationProductActivity::class.java) },
                        bukaToko = { buka(ShopListActivity::class.java) },
                        bukaVoucher = { buka(VoucherActivity::class.java) },
                        bukaPencarian = { buka(ShopListActivity::class.java) },
                        bukaProfil = { buka(AccountSettingsActivity::class.java) },
                        bukaNotifikasi = { buka(NotifikasiActivity::class.java) },
                        topUp = { buka(TopUpActivity::class.java) },
                        kunjungiToko = { mitraId, nama ->
                            startActivity(ShopDetailActivity.intent(this, mitraId, nama))
                        }
                    ),
                    profileActions = ProfileActions(
                        bukaPengaturanAkun = { buka(AccountSettingsActivity::class.java) },
                        bukaPoin = { buka(TopUpActivity::class.java) },
                        bukaRating = { buka(RatingReviewActivity::class.java) },
                        bukaCustomerService = { buka(CustomerServiceActivity::class.java) },
                        bukaPrivacyPolicy = { buka(PrivacyPolicyActivity::class.java) },
                        bukaKeamanan = { buka(SecurityActivity::class.java) },
                        logout = { viewModel.logout() }
                    ),
                    onTransaksiClick = { trx ->
                        startActivity(DetailTransaksiActivity.intent(this, trx.kodeTransaksi))
                    },
                    onAiChatClick = { buka(AiChatActivity::class.java) }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.saatTampil()
    }

    private fun siapkanNotifikasi() {
        if (!SessionManager(this).isLogin()) return
        Notifikasi.nyalakan(this)

        // Android 13 ke atas baru menampilkan notifikasi setelah diizinkan pengguna.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
            IzinSekali.giliranBertanya(this, IzinSekali.NOTIFIKASI)
        ) {
            mintaIzinNotifikasi.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun buka(target: Class<*>) {
        // Transisi slide + parallax datang otomatis dari windowAnimationStyle
        // di themes.xml (Tahap 1) — tidak perlu dipanggil per Activity.
        startActivity(Intent(this, target))
    }

    private fun kembaliKeLogin() {
        startActivity(
            Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
        )
        finish()
    }

    companion object {
        /** Riwayat layarnya dikosongkan supaya tombol kembali tidak membuka halaman masuk lagi. */
        fun intentSetelahMasuk(context: Context): Intent =
            Intent(context, DashboardActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    }
}
