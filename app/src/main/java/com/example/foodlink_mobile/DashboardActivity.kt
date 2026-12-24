package com.example.foodlink_mobile

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.foodlink_mobile.ui.dashboard.DashboardScreen
import com.example.foodlink_mobile.ui.dashboard.DashboardViewModel
import com.example.foodlink_mobile.ui.flashsale.FlashSaleActivity
import com.example.foodlink_mobile.ui.screens.home.HomeActions
import com.example.foodlink_mobile.ui.screens.profile.ProfileActions
import com.example.foodlink_mobile.ui.theme.FoodLinkTheme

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
class DashboardActivity : ComponentActivity(), PerluLogin {

    // by viewModels(): ViewModel terikat pada Activity, bukan pada layar. Inilah
    // yang membuat data bertahan saat berpindah tab — perbaikan langsung atas
    // pemanggilan API berulang di kode lama.
    private val viewModel: DashboardViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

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
                        topUp = { buka(TopUpActivity::class.java) }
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
