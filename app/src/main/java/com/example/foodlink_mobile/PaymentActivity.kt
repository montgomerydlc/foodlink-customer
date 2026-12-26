package com.example.foodlink_mobile

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.content.IntentCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.foodlink_mobile.data.Produk
import com.example.foodlink_mobile.ui.screens.payment.PaymentScreen
import com.example.foodlink_mobile.ui.screens.payment.PaymentViewModel
import com.example.foodlink_mobile.ui.theme.FoodLinkTheme
import com.example.foodlink_mobile.utils.finishSmooth

/**
 * Pembayaran: memeriksa biaya, memasang voucher, lalu membuat pesanan. Halaman bayar Midtrans
 * dibuka oleh DetailTransaksiActivity setelah pesanannya jadi.
 */
class PaymentActivity : AppCompatActivity(), PerluLogin {

    private val viewModel: PaymentViewModel by viewModels()

    private val voucherLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            VoucherActivity.kodeTerpilih(result)?.let { viewModel.applyVoucher(it) }
        }

    private val topUpLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            viewModel.hitungUlang() // Saldo poin di layar ini ikut dari hasil hitungan.
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        viewModel.mulai(
            listProduk = IntentCompat.getParcelableArrayListExtra(intent, EXTRA_PRODUK, Produk::class.java).orEmpty(),
            listQty = intent.getIntegerArrayListExtra(EXTRA_QTY).orEmpty(),
            kodeVoucher = intent.getStringExtra(EXTRA_VOUCHER)
        )

        setContent {
            FoodLinkTheme {
                val items by viewModel.items.collectAsStateWithLifecycle()
                val biaya by viewModel.biaya.collectAsStateWithLifecycle()
                val kode by viewModel.kodeVoucher.collectAsStateWithLifecycle()
                val menghitung by viewModel.sedangMenghitung.collectAsStateWithLifecycle()
                val validasi by viewModel.sedangValidasiVoucher.collectAsStateWithLifecycle()
                val memproses by viewModel.sedangMemproses.collectAsStateWithLifecycle()
                val midtrans by viewModel.metodeMidtrans.collectAsStateWithLifecycle()
                val pesan by viewModel.pesan.collectAsStateWithLifecycle()
                val aksi by viewModel.aksi.collectAsStateWithLifecycle()

                LaunchedEffect(aksi) {
                    val perintah = aksi ?: return@LaunchedEffect
                    viewModel.aksiSelesai()
                    when (perintah) {
                        is PaymentViewModel.Aksi.KeHalamanSukses -> {
                            startActivity(
                                SuccessActivity.intent(
                                    this@PaymentActivity, perintah.kodeTransaksi, perintah.totalBayar
                                )
                            )
                            finish()
                        }

                        is PaymentViewModel.Aksi.BayarLewatMidtrans -> {
                            setResult(RESULT_OK) // Memberi tahu layar toko bahwa pesanannya jadi.
                            startActivity(
                                DetailTransaksiActivity.intent(
                                    this@PaymentActivity, perintah.kodeTransaksi, langsungBayar = true
                                )
                            )
                            finish()
                        }

                        PaymentViewModel.Aksi.Tutup -> finishSmooth()
                    }
                }

                PaymentScreen(
                    items = items,
                    biaya = biaya,
                    kodeVoucher = kode,
                    onKodeVoucherChange = viewModel::setKodeVoucher,
                    sedangMenghitung = menghitung,
                    sedangValidasiVoucher = validasi,
                    sedangMemproses = memproses,
                    metodeMidtrans = midtrans,
                    onMetodeChange = viewModel::setMetode,
                    onApplyVoucher = { viewModel.applyVoucher() },
                    onCariVoucher = {
                        voucherLauncher.launch(VoucherActivity.intentPilih(this, viewModel.mitraIdAktif()))
                    },
                    onHapusVoucher = { viewModel.hapusVoucher() },
                    onTopUp = { topUpLauncher.launch(Intent(this, TopUpActivity::class.java)) },
                    onHitungUlang = { viewModel.hitungUlang() },
                    onBayar = { viewModel.bayar() },
                    onBack = { finishSmooth() },
                    pesan = pesan,
                    onPesanDitampilkan = { viewModel.pesanDitampilkan() }
                )
            }
        }
    }

    companion object {
        private const val EXTRA_PRODUK = "LIST_PRODUK"
        private const val EXTRA_QTY = "LIST_QTY"
        private const val EXTRA_VOUCHER = "KODE_VOUCHER"

        fun intent(context: Context, keranjang: List<Pair<Produk, Int>>, kodeVoucher: String?): Intent =
            Intent(context, PaymentActivity::class.java)
                .putParcelableArrayListExtra(EXTRA_PRODUK, ArrayList(keranjang.map { it.first }))
                .putIntegerArrayListExtra(EXTRA_QTY, ArrayList(keranjang.map { it.second }))
                .putExtra(EXTRA_VOUCHER, kodeVoucher)
    }
}
