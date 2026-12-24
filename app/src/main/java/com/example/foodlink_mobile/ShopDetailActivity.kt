package com.example.foodlink_mobile

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.example.foodlink_mobile.data.Produk
import com.example.foodlink_mobile.ui.screens.shopdetail.ShopDetailScreen
import com.example.foodlink_mobile.ui.screens.shopdetail.ShopDetailViewModel
import com.example.foodlink_mobile.ui.theme.FoodLinkTheme
import com.example.foodlink_mobile.utils.finishSmooth

/** Daftar produk satu toko beserta keranjangnya. */
class ShopDetailActivity : ComponentActivity(), PerluLogin {

    private val viewModel: ShopDetailViewModel by viewModels()

    private val pembayaran =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { hasil ->
            // Pesanannya sudah dibuat: keranjang yang masih terisi mengundang pemesanan ganda.
            if (hasil.resultCode == RESULT_OK) viewModel.kosongkanKeranjang()
            viewModel.muatUlang()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val mitraId = intent.getIntExtra(EXTRA_MITRA, 0)
        val namaToko = intent.getStringExtra(EXTRA_NAMA) ?: "Detail Toko"
        val kodeVoucher = intent.getStringExtra(EXTRA_VOUCHER)

        viewModel.muat(mitraId)
        if (savedInstanceState == null && kodeVoucher != null) {
            viewModel.tampilkanPesan("Voucher $kodeVoucher akan dipasang saat pembayaran")
        }

        setContent {
            FoodLinkTheme {
                ShopDetailScreen(
                    namaToko = namaToko,
                    viewModel = viewModel,
                    onBack = { finishSmooth() },
                    onLihatUlasan = { startActivity(UlasanTokoActivity.intent(this, mitraId, namaToko)) },
                    onCheckout = { keranjang ->
                        pembayaran.launch(
                            PaymentActivity.intent(this, keranjang.map { (p, qty) -> p.ringkas() to qty }, kodeVoucher)
                        )
                    }
                )
            }
        }
    }

    /**
     * Foto lama bisa berupa teks Base64 lebih dari 1 MB, sedangkan Android menutup aplikasi bila
     * data yang dikirim ke layar lain melewati batas itu. Yang boleh ikut hanya alamat fotonya.
     */
    private fun Produk.ringkas(): Produk =
        if (fotoUrl?.startsWith("data:") == true) copy(fotoUrl = null) else this

    companion object {
        private const val EXTRA_MITRA = "MITRA_ID"
        private const val EXTRA_NAMA = "MITRA_NAME"
        private const val EXTRA_VOUCHER = "KODE_VOUCHER"

        /** @param kodeVoucher dipasang otomatis saat pembayaran */
        fun intent(context: Context, mitraId: Int, nama: String?, kodeVoucher: String? = null): Intent =
            Intent(context, ShopDetailActivity::class.java)
                .putExtra(EXTRA_MITRA, mitraId)
                .putExtra(EXTRA_NAMA, nama)
                .putExtra(EXTRA_VOUCHER, kodeVoucher)
    }
}
