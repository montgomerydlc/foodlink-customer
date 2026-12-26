package com.example.foodlink_mobile

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.foodlink_mobile.ui.screens.topup.TopUpScreen
import com.example.foodlink_mobile.ui.screens.topup.TopUpViewModel
import com.example.foodlink_mobile.ui.theme.FoodLinkTheme
import com.example.foodlink_mobile.utils.PembukaMidtrans
import com.example.foodlink_mobile.utils.finishSmooth

/** Top up Foodlink Points dan riwayat keluar masuknya. */
class TopUpActivity : AppCompatActivity(), PerluLogin {

    private val viewModel: TopUpViewModel by viewModels()
    private val midtrans = PembukaMidtrans(this)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            FoodLinkTheme {
                val poin by viewModel.poin.collectAsStateWithLifecycle()
                val form by viewModel.form.collectAsStateWithLifecycle()
                val sedangProses by viewModel.sedangProses.collectAsStateWithLifecycle()
                val topUp by viewModel.topUp.state.collectAsStateWithLifecycle()
                val mutasi by viewModel.mutasi.state.collectAsStateWithLifecycle()
                val pesan by viewModel.pesan.collectAsStateWithLifecycle()
                val tagihan by viewModel.tagihan.collectAsStateWithLifecycle()

                LaunchedEffect(tagihan) {
                    tagihan?.let { viewModel.tagihanDibuka(midtrans.buka(it)) }
                }

                TopUpScreen(
                    poin = poin,
                    form = form,
                    sedangProses = sedangProses,
                    topUp = topUp,
                    mutasi = mutasi,
                    pesan = pesan,
                    onPesanDitampilkan = { viewModel.pesanDitampilkan() },
                    onJumlahBerubah = { viewModel.ubahJumlah(it) },
                    onTopUp = { viewModel.buat() },
                    onBayar = { viewModel.bayar(it) },
                    onCekStatus = { viewModel.cekStatus(it) },
                    onMuatUlang = { viewModel.muatUlang() },
                    onMuatTopUpLagi = { viewModel.topUp.muatLagi() },
                    onMuatMutasiLagi = { viewModel.mutasi.muatLagi() },
                    onKembali = { finishSmooth() }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.saatTampil()
    }
}
