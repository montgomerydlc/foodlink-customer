package com.example.foodlink_mobile

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.data.Produk
import com.example.foodlink_mobile.ui.screens.payment.PaymentScreen
import com.example.foodlink_mobile.ui.screens.payment.PaymentViewModel
import com.example.foodlink_mobile.ui.theme.FoodLinkTheme
import com.example.foodlink_mobile.utils.finishSmooth
import com.midtrans.sdk.uikit.api.model.CustomColorTheme
import com.midtrans.sdk.uikit.api.model.TransactionResult
import com.midtrans.sdk.uikit.external.UiKitApi
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Pembayaran — sekarang layar Compose.
 *
 * MENGGANTIKAN: activity_payment.xml + CartAdapter + item_cart_simple.xml.
 *
 * BATAS YANG SENGAJA DIJAGA:
 * Seluruh permukaan Midtrans dibiarkan persis seperti semula — initMidtransSdk()
 * dengan merchant URL, client key dan CustomColorTheme yang sama; midtransLauncher
 * membaca extra "UiKitConstants.key_transaction_result" yang sama; dan
 * startPaymentUiFlow dipanggil dengan argumen yang sama. Yang berpindah hanya dari
 * mana snapToken berasal (sekarang ViewModel). Alur pembayaran adalah bagian yang
 * paling mahal kalau rusak, jadi migrasi UI tidak menyentuh urutan panggilannya.
 *
 * KONTRAK INTENT DIPERTAHANKAN PERSIS:
 * - masuk: LIST_PRODUK, LIST_QTY, TOTAL_HARGA (dikirim ShopDetailActivity)
 * - keluar ke VoucherActivity: MITRA_ID; balasannya SELECTED_VOUCHER_CODE
 * - keluar ke SuccessActivity: TOTAL, TRX_ID, DATE + flag NEW_TASK|CLEAR_TASK
 * - keluar ke DetailTransaksiActivity: KODE_TRANSAKSI
 */
class PaymentActivity : ComponentActivity() {

    private val viewModel: PaymentViewModel by viewModels()

    private val voucherLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                val code = result.data?.getStringExtra("SELECTED_VOUCHER_CODE")
                if (!code.isNullOrEmpty()) {
                    viewModel.applyVoucher(code)
                }
            }
        }

    private val midtransLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            @Suppress("DEPRECATION")
            val transactionResult = result.data
                ?.getParcelableExtra<TransactionResult>("UiKitConstants.key_transaction_result")

            viewModel.hasilMidtrans(
                status = transactionResult?.status,
                message = transactionResult?.message,
                transactionId = transactionResult?.transactionId
            )
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        initMidtransSdk()

        @Suppress("DEPRECATION")
        val listProduk = intent.getParcelableArrayListExtra<Produk>("LIST_PRODUK") ?: arrayListOf()
        val listQty = intent.getIntegerArrayListExtra("LIST_QTY") ?: arrayListOf()
        val totalHarga = intent.getIntExtra("TOTAL_HARGA", 0)

        if (listProduk.isEmpty() || listQty.isEmpty()) {
            viewModel.tutupKarenaKosong()
        } else {
            viewModel.mulai(listProduk, listQty, totalHarga)
        }

        setContent {
            FoodLinkTheme {
                val items by viewModel.items.collectAsStateWithLifecycle()
                val total by viewModel.totalHarga.collectAsStateWithLifecycle()
                val diskon by viewModel.nominalDiskon.collectAsStateWithLifecycle()
                val bayar by viewModel.totalBayar.collectAsStateWithLifecycle()
                val kode by viewModel.kodeVoucher.collectAsStateWithLifecycle()
                val voucher by viewModel.voucherTerpasang.collectAsStateWithLifecycle()
                val validasi by viewModel.sedangValidasiVoucher.collectAsStateWithLifecycle()
                val memproses by viewModel.sedangMemproses.collectAsStateWithLifecycle()
                val midtrans by viewModel.metodeMidtrans.collectAsStateWithLifecycle()
                val pesan by viewModel.pesan.collectAsStateWithLifecycle()
                val aksi by viewModel.aksi.collectAsStateWithLifecycle()

                LaunchedEffect(aksi) {
                    when (val a = aksi) {
                        is PaymentViewModel.Aksi.BukaMidtrans -> {
                            viewModel.aksiSelesai()
                            UiKitApi.getDefaultInstance().startPaymentUiFlow(
                                activity = this@PaymentActivity,
                                launcher = midtransLauncher,
                                snapToken = a.snapToken
                            )
                        }

                        is PaymentViewModel.Aksi.KeHalamanSukses -> {
                            viewModel.aksiSelesai()
                            pindahKeHalamanSukses(a.kodeTransaksi, bayar)
                        }

                        is PaymentViewModel.Aksi.KeDetailTransaksi -> {
                            viewModel.aksiSelesai()
                            pindahKeDetailTransaksi(a.kodeTransaksi)
                        }

                        PaymentViewModel.Aksi.Tutup -> {
                            viewModel.aksiSelesai()
                            finishSmooth()
                        }

                        null -> Unit
                    }
                }

                PaymentScreen(
                    items = items,
                    totalHarga = total,
                    nominalDiskon = diskon,
                    totalBayar = bayar,
                    kodeVoucher = kode,
                    onKodeVoucherChange = viewModel::setKodeVoucher,
                    voucherTerpasang = voucher,
                    sedangValidasiVoucher = validasi,
                    sedangMemproses = memproses,
                    metodeMidtrans = midtrans,
                    onMetodeChange = viewModel::setMetode,
                    onApplyVoucher = { viewModel.applyVoucher() },
                    onCariVoucher = {
                        val intent = Intent(this, VoucherActivity::class.java)
                        intent.putExtra("MITRA_ID", viewModel.mitraIdAktif())
                        voucherLauncher.launch(intent)
                    },
                    onHapusVoucher = { viewModel.hapusVoucher() },
                    onBayar = { viewModel.bayar() },
                    onBack = { finishSmooth() },
                    pesan = pesan,
                    onPesanDitampilkan = { viewModel.pesanDitampilkan() }
                )
            }
        }
    }

    /** Tidak diubah sedikit pun dari versi sebelumnya. */
    private fun initMidtransSdk() {
        UiKitApi.Builder()
            .withContext(this.applicationContext)
            .withMerchantUrl("${ApiClient.BASE_URL}api/")
            .withMerchantClientKey("SB-Mid-client-0ejbvLI8UmZum-0R")
            .withColorTheme(CustomColorTheme("#5CAB56", "#488E43", "#5CAB56"))
            .enableLog(true)
            .build()
    }

    private fun pindahKeDetailTransaksi(trxId: String) {
        val intent = Intent(this, DetailTransaksiActivity::class.java)
        intent.putExtra("KODE_TRANSAKSI", trxId)
        startActivity(intent)
        finish()
    }

    private fun pindahKeHalamanSukses(trxId: String, totalBayar: Int) {
        val intent = Intent(this, SuccessActivity::class.java)
        intent.putExtra("TOTAL", totalBayar) // totalBayar = sudah dikurangi diskon
        intent.putExtra("TRX_ID", trxId)
        val sdf = SimpleDateFormat("dd MMM yyyy - HH.mm", Locale.getDefault())
        intent.putExtra("DATE", sdf.format(Date()))
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}
