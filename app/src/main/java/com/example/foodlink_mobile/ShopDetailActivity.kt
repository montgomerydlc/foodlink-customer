package com.example.foodlink_mobile

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.foodlink_mobile.data.Produk
import com.example.foodlink_mobile.ui.screens.laporan.DialogLapor
import com.example.foodlink_mobile.ui.screens.laporan.LaporViewModel
import com.example.foodlink_mobile.ui.screens.produk.ProdukDetailViewModel
import com.example.foodlink_mobile.ui.screens.shopdetail.AksiToko
import com.example.foodlink_mobile.ui.screens.shopdetail.ShopDetailScreen
import com.example.foodlink_mobile.ui.screens.shopdetail.ShopDetailViewModel
import com.example.foodlink_mobile.ui.theme.FoodLinkTheme
import com.example.foodlink_mobile.utils.LokasiPembeli
import com.example.foodlink_mobile.utils.bukaPetunjukArah
import com.example.foodlink_mobile.utils.finishSmooth
import com.example.foodlink_mobile.utils.siapkanTelepon

/** Halaman satu toko: kontaknya, produknya, dan keranjangnya. */
class ShopDetailActivity : AppCompatActivity(), PerluLogin {

    private val viewModel: ShopDetailViewModel by viewModels()
    private val detail: ProdukDetailViewModel by viewModels()
    private val lapor: LaporViewModel by viewModels()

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

        if (savedInstanceState == null) {
            intent.getIntExtra(EXTRA_PRODUK, 0).takeIf { it != 0 }?.let(viewModel::titip)
            if (kodeVoucher != null) viewModel.tampilkanPesan("Voucher $kodeVoucher akan dipasang saat pembayaran")
        }
        viewModel.muat(mitraId)

        setContent {
            FoodLinkTheme {
                val pembeli by LokasiPembeli.titik.collectAsStateWithLifecycle()

                ShopDetailScreen(
                    namaToko = namaToko,
                    viewModel = viewModel,
                    detail = detail,
                    pembeli = pembeli,
                    aksi = remember {
                        AksiToko(
                            lihatUlasan = { startActivity(UlasanTokoActivity.intent(this, mitraId, namaToko)) },
                            petunjukArah = { bukaPetunjukArah(it) },
                            telepon = { siapkanTelepon(it) },
                            laporkan = { lapor.laporkanToko(mitraId, namaToko) }
                        )
                    },
                    onBack = { finishSmooth() },
                    onLaporProduk = { lapor.laporkanProduk(it.produkId, it.namaProduk) },
                    onCheckout = { keranjang ->
                        pembayaran.launch(
                            PaymentActivity.intent(this, keranjang.map { (p, qty) -> p.ringkas() to qty }, kodeVoucher)
                        )
                    }
                )
                DialogLapor(lapor)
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
        private const val EXTRA_PRODUK = "PRODUK_ID"

        /**
         * @param kodeVoucher dipasang otomatis saat pembayaran
         * @param produkId langsung masuk keranjang
         */
        fun intent(
            context: Context,
            mitraId: Int,
            nama: String?,
            kodeVoucher: String? = null,
            produkId: Int? = null
        ): Intent =
            Intent(context, ShopDetailActivity::class.java)
                .putExtra(EXTRA_MITRA, mitraId)
                .putExtra(EXTRA_NAMA, nama)
                .putExtra(EXTRA_VOUCHER, kodeVoucher)
                .putExtra(EXTRA_PRODUK, produkId ?: 0)
    }
}
