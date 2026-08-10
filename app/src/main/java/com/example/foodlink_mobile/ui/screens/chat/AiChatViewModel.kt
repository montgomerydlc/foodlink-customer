package com.example.foodlink_mobile.ui.screens.chat

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.data.ChatHistoryItem
import com.example.foodlink_mobile.data.ChatMessage
import com.example.foodlink_mobile.data.ChatRequest
import com.example.foodlink_mobile.utils.SessionManager
import com.example.foodlink_mobile.utils.awaitResponse
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * VIEWMODEL AI CHAT.
 *
 * KENAPA PERCAKAPAN PERLU VIEWMODEL:
 * Versi lama menyimpan `messages` dan `chatHistory` sebagai field Activity.
 * Rotasi layar = Activity dibuat ulang = SELURUH percakapan hilang, dan user
 * kembali disambut "Halo! Saya FoodLink AI" seolah tidak pernah bertanya apa-apa.
 * ViewModel bertahan melewati perubahan konfigurasi, jadi percakapan utuh.
 *
 * BONUS: request yang sedang jalan ikut dibatalkan lewat viewModelScope kalau
 * layar benar-benar ditutup — tidak ada callback yatim yang menunggu selamanya.
 */
class AiChatViewModel(app: Application) : AndroidViewModel(app) {

    private val api = ApiClient.instance
    private val session = SessionManager(app)

    private val _pesan = MutableStateFlow(
        listOf(
            ChatMessage(
                role = "assistant",
                content = "Halo! Saya FoodLink AI. Ada yang bisa saya bantu terkait " +
                    "pesanan atau informasi aplikasi?"
            )
        )
    )
    val pesan: StateFlow<List<ChatMessage>> = _pesan.asStateFlow()

    /** Konteks yang dikirim ke server; berbeda dari daftar tampilan. */
    private val riwayat = mutableListOf<ChatHistoryItem>()

    private val _sedangMengetik = MutableStateFlow(false)
    val sedangMengetik: StateFlow<Boolean> = _sedangMengetik.asStateFlow()

    private val _draf = MutableStateFlow("")
    val draf: StateFlow<String> = _draf.asStateFlow()

    fun ubahDraf(nilai: String) {
        _draf.value = nilai
    }

    /**
     * Kegagalan ditampilkan sebagai gelembung "system" di dalam percakapan,
     * bukan Toast. Toast hilang dalam 2 detik; kalau user sedang menoleh, ia
     * hanya melihat pertanyaannya menggantung tanpa jawaban dan menyangka
     * aplikasinya menggantung juga. Gelembung tetap terbaca.
     */
    private fun tambahPesanSistem(teks: String) {
        _pesan.value = _pesan.value + ChatMessage(role = "system", content = teks)
    }

    fun kirim() {
        val teks = _draf.value.trim()
        if (teks.isEmpty() || _sedangMengetik.value) return

        // Pesan user muncul SEKETIKA, sebelum request berangkat. Ini yang bikin
        // chat terasa responsif: jari lepas dari tombol, gelembung sudah ada.
        _pesan.value = _pesan.value + ChatMessage(role = "user", content = teks)
        _draf.value = ""
        _sedangMengetik.value = true

        viewModelScope.launch {
            try {
                val token = session.getToken().orEmpty()
                val respons = api.chatWithAi("Bearer $token", ChatRequest(teks, riwayat.toList()))
                    .awaitResponse()
                val badan = respons.body()

                if (respons.isSuccessful && badan?.success == true) {
                    val balasan = badan.reply.ifBlank {
                        "Maaf, saya tidak bisa merespon saat ini."
                    }
                    riwayat.add(ChatHistoryItem("user", teks))
                    riwayat.add(ChatHistoryItem("assistant", balasan))
                    _pesan.value = _pesan.value + ChatMessage(role = "assistant", content = balasan)
                } else {
                    tambahPesanSistem("Gagal mendapatkan respon AI. Coba kirim ulang.")
                }
            } catch (e: Exception) {
                tambahPesanSistem(
                    "Tidak dapat terhubung: ${e.message ?: "periksa koneksi internet Anda"}"
                )
            } finally {
                _sedangMengetik.value = false
            }
        }
    }
}
