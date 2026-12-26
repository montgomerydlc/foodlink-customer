package com.example.foodlink_mobile

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.foodlink_mobile.ui.screens.detail.DetailTransaksiScreen
import com.example.foodlink_mobile.ui.screens.detail.DetailTransaksiViewModel
import com.example.foodlink_mobile.ui.screens.detail.DialogGantiMetode
import com.example.foodlink_mobile.ui.screens.detail.DialogInfo
import com.example.foodlink_mobile.ui.screens.detail.DialogKonfirmasi
import com.example.foodlink_mobile.ui.theme.FoodLinkTheme
import com.example.foodlink_mobile.utils.PembukaMidtrans
import com.example.foodlink_mobile.utils.finishSmooth

/**
 * Detail pesanan. Semua pembayaran Midtrans dibuka dari layar ini, termasuk yang baru saja
 * checkout: pesanannya sudah tersimpan di server, jadi menutup halaman bayar tidak menghilangkannya.
 */
class DetailTransaksiActivity : AppCompatActivity(), PerluLogin {

    private val viewModel: DetailTransaksiViewModel by viewModels()
    private val midtrans = PembukaMidtrans(this)

    private val peluncurUlasan =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { hasil ->
            if (hasil.resultCode == RESULT_OK) viewModel.muatUlang()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        viewModel.mulai(
            kode = intent.getStringExtra(EXTRA_KODE).orEmpty(),
            // Kalau Android membuat ulang layar ini, halaman bayarnya tidak dibuka sendiri lagi.
            langsungBayar = savedInstanceState == null && intent.getBooleanExtra(EXTRA_LANGSUNG_BAYAR, false)
        )

        setContent {
            FoodLinkTheme {
                val state by viewModel.state.collectAsStateWithLifecycle()
                val hitungMundur by viewModel.hitungMundur.collectAsStateWithLifecycle()
                val menyegarkan by viewModel.sedangMenyegarkan.collectAsStateWithLifecycle()
                val proses by viewModel.proses.collectAsStateWithLifecycle()
                val dialog by viewModel.dialog.collectAsStateWithLifecycle()
                val pesan by viewModel.pesan.collectAsStateWithLifecycle()
                val aksi by viewModel.aksi.collectAsStateWithLifecycle()

                LaunchedEffect(aksi) {
                    val perintah = aksi ?: return@LaunchedEffect
                    viewModel.aksiSelesai()
                    when (perintah) {
                        is DetailTransaksiViewModel.Aksi.BukaMidtrans ->
                            if (!midtrans.buka(perintah.tagihan)) viewModel.gagalMembukaPembayaran()

                        is DetailTransaksiViewModel.Aksi.KeHalamanSukses -> {
                            startActivity(
                                SuccessActivity.intent(
                                    this@DetailTransaksiActivity, perintah.kodeTransaksi, perintah.totalBayar
                                )
                            )
                            finish()
                        }

                        DetailTransaksiViewModel.Aksi.Tutup -> finishSmooth()
                    }
                }

                DetailTransaksiScreen(
                    state = state,
                    hitungMundur = hitungMundur,
                    sedangMenyegarkan = menyegarkan,
                    proses = proses,
                    pesan = pesan,
                    onPesanDitampilkan = { viewModel.pesanDitampilkan() },
                    onBack = { finishSmooth() },
                    onMuatUlang = { viewModel.muatUlang() },
                    onBayar = { viewModel.bayarSekarang() },
                    onCekStatus = { viewModel.cekStatus() },
                    onGantiMetode = { viewModel.bukaGantiMetode() },
                    onBatalkan = { viewModel.mintaKonfirmasiBatal() },
                    onSalin = { label, isi ->
                        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText(label, isi))
                        viewModel.tampilkanPesan("$label disalin")
                    },
                    onTelepon = { nomor ->
                        runCatching { startActivity(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", nomor, null))) }
                            .onFailure { viewModel.tampilkanPesan("Nomor toko: $nomor") }
                    },
                    onBeriUlasan = { data ->
                        peluncurUlasan.launch(
                            RatingReviewActivity.intent(this, data.kodeTransaksi, data.mitraNama)
                        )
                    }
                )

                when (val d = dialog) {
                    is DetailTransaksiViewModel.Dialog.KonfirmasiBatal -> DialogKonfirmasi(
                        judul = "Batalkan Transaksi",
                        isi = "Apakah Anda yakin ingin membatalkan transaksi ini?",
                        labelYa = "Ya, Batalkan",
                        onYa = { viewModel.batalkanTransaksi() },
                        onTutup = { viewModel.tutupDialog() }
                    )

                    is DetailTransaksiViewModel.Dialog.GantiMetode -> DialogGantiMetode(
                        saldoPoin = d.saldoPoin,
                        gagalMuat = d.gagalMuat,
                        totalBayar = viewModel.totalBayar(),
                        onPilihPoin = { viewModel.bayarDenganPoin() },
                        onPilihMidtrans = { viewModel.pilihMidtransDariGantiMetode() },
                        onTutup = { viewModel.tutupDialog() }
                    )

                    is DetailTransaksiViewModel.Dialog.Info -> DialogInfo(
                        judul = d.judul,
                        isi = d.isi,
                        onTutup = { viewModel.tutupDialog() }
                    )

                    null -> Unit
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.saatTampil()
    }

    companion object {
        private const val EXTRA_KODE = "KODE_TRANSAKSI"
        private const val EXTRA_LANGSUNG_BAYAR = "LANGSUNG_BAYAR"

        fun intent(context: Context, kodeTransaksi: String, langsungBayar: Boolean = false): Intent =
            Intent(context, DetailTransaksiActivity::class.java)
                .putExtra(EXTRA_KODE, kodeTransaksi)
                .putExtra(EXTRA_LANGSUNG_BAYAR, langsungBayar)
    }
}
