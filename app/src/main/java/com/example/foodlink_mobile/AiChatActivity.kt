package com.example.foodlink_mobile

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.foodlink_mobile.ui.screens.chat.AiChatScreen
import com.example.foodlink_mobile.ui.screens.chat.AiChatViewModel
import com.example.foodlink_mobile.ui.theme.FoodLinkTheme
import com.example.foodlink_mobile.utils.finishSmooth

/**
 * AI CHAT — terakhir yang bermigrasi dari View system ke Compose.
 *
 * Percakapan disimpan di ViewModel, jadi tidak hilang saat layar diputar
 * (versi XML lama menyimpan `messages` di Activity dan mulai kosong lagi
 * setiap rotasi). Request yang sedang berjalan ikut dibatalkan otomatis
 * oleh viewModelScope saat layar ditutup.
 */
class AiChatActivity : AppCompatActivity(), PerluLogin {

    private val viewModel: AiChatViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FoodLinkTheme {
                val pesan by viewModel.pesan.collectAsStateWithLifecycle()
                val draf by viewModel.draf.collectAsStateWithLifecycle()
                val sedangMengetik by viewModel.sedangMengetik.collectAsStateWithLifecycle()
                val sisaPesan by viewModel.sisaPesan.collectAsStateWithLifecycle()

                AiChatScreen(
                    pesan = pesan,
                    draf = draf,
                    sedangMengetik = sedangMengetik,
                    sisaPesan = sisaPesan,
                    onDrafBerubah = viewModel::ubahDraf,
                    onKirim = viewModel::kirim,
                    onKembali = { finishSmooth() }
                )
            }
        }
    }
}
