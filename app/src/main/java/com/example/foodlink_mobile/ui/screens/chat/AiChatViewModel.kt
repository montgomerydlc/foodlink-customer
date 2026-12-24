package com.example.foodlink_mobile.ui.screens.chat

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.data.ChatMessage
import com.example.foodlink_mobile.data.ChatRequest
import com.example.foodlink_mobile.utils.Resource
import com.example.foodlink_mobile.utils.SessionManager
import com.example.foodlink_mobile.utils.ambil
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

    /** Percakapan yang sedang berjalan di server. Server yang mengingat isinya, bukan aplikasi. */
    private var sesiId: Long? = null

    /** Sisa pesan hari ini. null selama server belum memberitahukannya. */
    private val _sisaPesan = MutableStateFlow<Int?>(null)
    val sisaPesan: StateFlow<Int?> = _sisaPesan.asStateFlow()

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
    private fun tambahPesan(role: String, teks: String) {
        _pesan.value = _pesan.value + ChatMessage(role = role, content = teks)
    }

    fun kirim() {
        val teks = _draf.value.trim()
        if (teks.isEmpty() || teks.length > MAKS_KARAKTER || _sedangMengetik.value) return

        // Pesan user muncul SEKETIKA, sebelum request berangkat. Ini yang bikin
        // chat terasa responsif: jari lepas dari tombol, gelembung sudah ada.
        tambahPesan("user", teks)
        _draf.value = ""
        _sedangMengetik.value = true

        viewModelScope.launch {
            when (val hasil = api.chatWithAi(session.bearer(), ChatRequest(teks, sesiId)).ambil()) {
                is Resource.Success -> {
                    sesiId = hasil.data.sessionId ?: sesiId
                    _sisaPesan.value = hasil.data.limit?.sisa ?: _sisaPesan.value
                    tambahPesan(
                        role = "assistant",
                        teks = hasil.data.reply?.takeIf { it.isNotBlank() }?.let(TeksBalasanAi::rapikan)
                            ?: "Maaf, saya tidak bisa merespon saat ini."
                    )
                }

                is Resource.Error -> {
                    tambahPesan("system", hasil.message)
                    // Dikembalikan ke kolom ketik supaya bisa langsung dikirim ulang.
                    if (_draf.value.isEmpty()) _draf.value = teks
                }
            }
            _sedangMengetik.value = false
        }
    }

    companion object {
        /** Batas dari server untuk satu pesan. */
        const val MAKS_KARAKTER = 1000
    }
}
