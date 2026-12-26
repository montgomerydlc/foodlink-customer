package com.example.foodlink_mobile

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.foodlink_mobile.ui.screens.ulasan.BelumDiulasScreen
import com.example.foodlink_mobile.ui.screens.ulasan.BelumDiulasViewModel
import com.example.foodlink_mobile.ui.screens.ulasan.RatingReviewScreen
import com.example.foodlink_mobile.ui.screens.ulasan.RatingReviewViewModel
import com.example.foodlink_mobile.ui.theme.FoodLinkTheme
import com.example.foodlink_mobile.utils.finishSmooth

/**
 * Mengulas pesanan yang sudah diambil.
 *
 * Dibuka dari detail pesanan lewat [intent]. Dari menu profil dibuka tanpa kode pesanan, jadi
 * yang tampil lebih dulu adalah daftar pesanan yang belum diulas.
 */
class RatingReviewActivity : AppCompatActivity(), PerluLogin {

    private val formViewModel: RatingReviewViewModel by viewModels()
    private val daftarViewModel: BelumDiulasViewModel by viewModels()

    private val peluncurForm =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { hasil ->
            if (hasil.resultCode == RESULT_OK) daftarViewModel.pesanan.muatDariAwal()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val kode = intent.getStringExtra(EXTRA_KODE)
        setContent {
            FoodLinkTheme {
                if (kode == null) PilihPesanan() else FormUlasan(kode)
            }
        }
    }

    @Composable
    private fun PilihPesanan() {
        val state by daftarViewModel.pesanan.state.collectAsStateWithLifecycle()

        BelumDiulasScreen(
            state = state,
            onMuatUlang = { daftarViewModel.pesanan.muat() },
            onMuatLagi = { daftarViewModel.pesanan.muatLagi() },
            onPilih = { peluncurForm.launch(intent(this, it.kodeTransaksi, it.namaToko)) },
            onKembali = { finishSmooth() }
        )
    }

    @Composable
    private fun FormUlasan(kode: String) {
        val form by formViewModel.form.collectAsStateWithLifecycle()
        val galat by formViewModel.galat.collectAsStateWithLifecycle()
        val sedangKirim by formViewModel.sedangKirim.collectAsStateWithLifecycle()
        val terkirim by formViewModel.terkirim.collectAsStateWithLifecycle()

        LaunchedEffect(terkirim) {
            terkirim?.let {
                Toast.makeText(this@RatingReviewActivity, it, Toast.LENGTH_LONG).show()
                setResult(RESULT_OK)
                finishSmooth()
            }
        }

        RatingReviewScreen(
            namaToko = intent.getStringExtra(EXTRA_TOKO),
            form = form,
            galat = galat,
            sedangKirim = sedangKirim,
            onRatingBerubah = { formViewModel.ubahRating(it) },
            onUlasanBerubah = { formViewModel.ubahKomentar(it) },
            onKirim = { formViewModel.kirim(kode) },
            onKembali = { finishSmooth() }
        )
    }

    companion object {
        private const val EXTRA_KODE = "KODE_TRANSAKSI"
        private const val EXTRA_TOKO = "NAMA_TOKO"

        /** Mengulas satu pesanan. Hasilnya RESULT_OK setelah ulasannya tersimpan. */
        fun intent(context: Context, kodeTransaksi: String, namaToko: String?): Intent =
            Intent(context, RatingReviewActivity::class.java)
                .putExtra(EXTRA_KODE, kodeTransaksi)
                .putExtra(EXTRA_TOKO, namaToko)
    }
}
