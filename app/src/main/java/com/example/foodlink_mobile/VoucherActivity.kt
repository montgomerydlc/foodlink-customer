package com.example.foodlink_mobile

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.foodlink_mobile.ui.screens.voucher.VoucherListViewModel
import com.example.foodlink_mobile.ui.screens.voucher.VoucherScreen
import com.example.foodlink_mobile.ui.theme.FoodLinkTheme
import com.example.foodlink_mobile.utils.finishSmooth

/**
 * Daftar Voucher — sekarang layar Compose.
 *
 * KONTRAK DENGAN PaymentActivity DIPERTAHANKAN PERSIS:
 * - masuk: extra "MITRA_ID" (Int; -1 berarti tampilkan semua)
 * - keluar: setResult(RESULT_OK, ...) berisi "SELECTED_VOUCHER_CODE"
 * PaymentActivity.voucherLauncher membaca kunci itu (PaymentActivity.kt:50),
 * jadi nama kunci tidak boleh berubah satu huruf pun.
 *
 * PERBAIKAN KECIL TAPI NYATA:
 * Kode lama menulis extra ke intent MASUK lalu mengirim intent yang sama sebagai
 * hasil (VoucherActivity.kt:77-78). Itu kebetulan bekerja, tapi hasilnya ikut
 * membawa seluruh extra masuk. Di sini hasilnya Intent baru berisi tepat satu
 * kunci yang dijanjikan.
 *
 * Toast "Voucher X dipilih" dihapus: layar langsung tertutup setelahnya, jadi
 * Toast itu muncul melayang di atas layar pembayaran — terbaca seperti bug.
 * Konfirmasi yang sesungguhnya sudah diberikan PaymentActivity lewat
 * "Voucher berhasil dipasang!".
 */
class VoucherActivity : ComponentActivity() {

    private val viewModel: VoucherListViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val mitraId = intent.getIntExtra("MITRA_ID", -1).takeIf { it != -1 }
        viewModel.muat(mitraId)

        setContent {
            FoodLinkTheme {
                val state by viewModel.state.collectAsStateWithLifecycle()
                val pesan by viewModel.pesan.collectAsStateWithLifecycle()

                VoucherScreen(
                    state = state,
                    pesan = pesan,
                    onPesanDitampilkan = { viewModel.pesanDitampilkan() },
                    onBack = { finishSmooth() },
                    onRefresh = { viewModel.muatUlang() },
                    onCopy = { voucher ->
                        val clipboard =
                            getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(
                            ClipData.newPlainText("Voucher Code", voucher.kodeVoucher)
                        )
                        viewModel.tampilkanPesan("Kode ${voucher.kodeVoucher} disalin")
                    },
                    onUse = { voucher ->
                        setResult(
                            RESULT_OK,
                            Intent().putExtra("SELECTED_VOUCHER_CODE", voucher.kodeVoucher)
                        )
                        finishSmooth()
                    }
                )
            }
        }
    }
}
