package com.example.foodlink_mobile

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import com.example.foodlink_mobile.ui.screens.detail.DetailTransaksiScreen
import com.example.foodlink_mobile.ui.screens.detail.DetailTransaksiViewModel
import com.example.foodlink_mobile.ui.screens.detail.DialogGantiMetode
import com.example.foodlink_mobile.ui.screens.detail.DialogInfo
import com.example.foodlink_mobile.ui.screens.detail.DialogKonfirmasi
import com.example.foodlink_mobile.ui.theme.FoodLinkTheme
import com.example.foodlink_mobile.utils.finishSmooth
import com.midtrans.sdk.uikit.api.model.CustomColorTheme
import com.midtrans.sdk.uikit.api.model.TransactionResult
import com.midtrans.sdk.uikit.external.UiKitApi
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Detail Transaksi — sekarang layar Compose.
 *
 * MENGGANTIKAN: activity_detail_transaksi.xml + item_detail_produk.xml +
 * dialog_ganti_metode.xml.
 *
 * BATAS YANG SENGAJA DIJAGA:
 * Permukaan Midtrans tidak disentuh — initMidtransSdk() dengan merchant URL,
 * client key dan CustomColorTheme yang sama; midtransLauncher membaca extra
 * "UiKitConstants.key_transaction_result" yang sama; startPaymentUiFlow dipanggil
 * dengan argumen yang sama. Yang berpindah hanya dari mana snapToken berasal.
 *
 * KONTRAK INTENT DIPERTAHANKAN PERSIS:
 * - masuk: KODE_TRANSAKSI (dikirim PaymentActivity & HistoryFragment)
 * - keluar ke SuccessActivity: TOTAL, TRX_ID, DATE + flag CLEAR_TOP|NEW_TASK
 */
class DetailTransaksiActivity : ComponentActivity() {

    private val viewModel: DetailTransaksiViewModel by viewModels()

    private val midtransLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            @Suppress("DEPRECATION")
            val transactionResult = result.data
                ?.getParcelableExtra<TransactionResult>("UiKitConstants.key_transaction_result")

            viewModel.hasilMidtrans(transactionResult?.status)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        initMidtransSdk()

        viewModel.mulai(intent.getStringExtra("KODE_TRANSAKSI") ?: "")

        setContent {
            FoodLinkTheme {
                val state by viewModel.state.collectAsStateWithLifecycle()
                val hitungMundur by viewModel.hitungMundur.collectAsStateWithLifecycle()
                val menyegarkan by viewModel.sedangMenyegarkan.collectAsStateWithLifecycle()
                val cekStatus by viewModel.sedangCekStatus.collectAsStateWithLifecycle()
                val batalkan by viewModel.sedangBatalkan.collectAsStateWithLifecycle()
                val dialog by viewModel.dialog.collectAsStateWithLifecycle()
                val pesan by viewModel.pesan.collectAsStateWithLifecycle()
                val aksi by viewModel.aksi.collectAsStateWithLifecycle()

                LaunchedEffect(aksi) {
                    when (val a = aksi) {
                        is DetailTransaksiViewModel.Aksi.BukaMidtrans -> {
                            viewModel.aksiSelesai()
                            UiKitApi.getDefaultInstance().startPaymentUiFlow(
                                activity = this@DetailTransaksiActivity,
                                launcher = midtransLauncher,
                                snapToken = a.snapToken
                            )
                        }

                        is DetailTransaksiViewModel.Aksi.KeHalamanSukses -> {
                            viewModel.aksiSelesai()
                            pindahKeHalamanSukses(a.kodeTransaksi, a.totalBayar)
                        }

                        DetailTransaksiViewModel.Aksi.Tutup -> {
                            viewModel.aksiSelesai()
                            finishSmooth()
                        }

                        null -> Unit
                    }
                }

                DetailTransaksiScreen(
                    state = state,
                    hitungMundur = hitungMundur,
                    sedangMenyegarkan = menyegarkan,
                    sedangCekStatus = cekStatus,
                    sedangBatalkan = batalkan,
                    pesan = pesan,
                    onPesanDitampilkan = { viewModel.pesanDitampilkan() },
                    onBack = { finishSmooth() },
                    onMuatUlang = { viewModel.muatUlang() },
                    onBayarUlang = { viewModel.bayarUlang() },
                    onCekStatus = { viewModel.cekStatus() },
                    onGantiMetode = { viewModel.bukaGantiMetode() },
                    onBatalkan = { viewModel.mintaKonfirmasiBatal() },
                    onSalinVa = { nomor ->
                        val clipboard =
                            getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("Nomor VA", nomor))
                        viewModel.tampilkanPesan("Berhasil disalin")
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

    private fun pindahKeHalamanSukses(trxId: String, totalBayar: Int) {
        val intent = Intent(this, SuccessActivity::class.java)
        intent.putExtra("TOTAL", totalBayar)
        intent.putExtra("TRX_ID", trxId)
        val sdf = SimpleDateFormat("dd MMM yyyy - HH.mm", Locale.getDefault())
        intent.putExtra("DATE", sdf.format(Date()))
        intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
        startActivity(intent)
        finish()
    }
}
