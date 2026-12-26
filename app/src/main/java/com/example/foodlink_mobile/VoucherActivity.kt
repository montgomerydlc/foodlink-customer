package com.example.foodlink_mobile

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResult
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.foodlink_mobile.data.VoucherModel
import com.example.foodlink_mobile.ui.screens.voucher.VoucherListViewModel
import com.example.foodlink_mobile.ui.screens.voucher.VoucherScreen
import com.example.foodlink_mobile.ui.theme.FoodLinkTheme
import com.example.foodlink_mobile.utils.finishSmooth

/**
 * Daftar voucher, dengan dua kegunaan:
 * - dari layar pembayaran ([intentPilih]): kodenya dikembalikan lewat [kodeTerpilih];
 * - dari beranda: toko pemilik voucher dibuka, dan kodenya dibawa sampai pembayaran.
 */
class VoucherActivity : AppCompatActivity(), PerluLogin {

    private val viewModel: VoucherListViewModel by viewModels()

    private val mitraId: Int?
        get() = intent.getIntExtra(EXTRA_MITRA, -1).takeIf { it != -1 }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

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
                    onUse = { gunakan(it) }
                )
            }
        }
    }

    private fun gunakan(voucher: VoucherModel) {
        if (mitraId == null) {
            startActivity(
                ShopDetailActivity.intent(this, voucher.mitraId, voucher.mitra?.nama, voucher.kodeVoucher)
            )
        } else {
            setResult(RESULT_OK, Intent().putExtra(HASIL_KODE, voucher.kodeVoucher))
            finishSmooth()
        }
    }

    companion object {
        private const val EXTRA_MITRA = "MITRA_ID"
        private const val HASIL_KODE = "SELECTED_VOUCHER_CODE"

        /** Untuk memilih voucher milik satu toko. */
        fun intentPilih(context: Context, mitraId: Int): Intent =
            Intent(context, VoucherActivity::class.java).putExtra(EXTRA_MITRA, mitraId)

        /** @return null bila pengguna kembali tanpa memilih */
        fun kodeTerpilih(hasil: ActivityResult): String? =
            if (hasil.resultCode == RESULT_OK) hasil.data?.getStringExtra(HASIL_KODE) else null
    }
}
