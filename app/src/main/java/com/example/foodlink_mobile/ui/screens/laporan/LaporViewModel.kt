package com.example.foodlink_mobile.ui.screens.laporan

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.data.AlasanLaporan
import com.example.foodlink_mobile.data.LaporanRequest
import com.example.foodlink_mobile.utils.Resource
import com.example.foodlink_mobile.utils.SessionManager
import com.example.foodlink_mobile.utils.ambil
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Laporan pembeli tentang sebuah toko atau produk, yang akan diperiksa admin. */
class LaporViewModel(app: Application) : AndroidViewModel(app) {

    /**
     * Diisi salah satunya, [produkId] atau [mitraId].
     *
     * @property nama yang tampil di judul formulir
     * @property terkirim ucapan terima kasih dari server, menggantikan formulirnya
     */
    data class Formulir(
        val nama: String,
        val produkId: Int? = null,
        val mitraId: Int? = null,
        val alasan: AlasanLaporan? = null,
        val keterangan: String = "",
        val sedangMengirim: Boolean = false,
        val galat: String? = null,
        val terkirim: String? = null
    ) {
        /** Alasan "Lainnya" tidak berarti apa-apa bagi admin tanpa penjelasan. */
        val wajibKeterangan: Boolean get() = alasan == AlasanLaporan.Lainnya
        val siapKirim: Boolean
            get() = alasan != null && !sedangMengirim && (!wajibKeterangan || keterangan.isNotBlank())
    }

    private val session = SessionManager(app.applicationContext)

    private val _formulir = MutableStateFlow<Formulir?>(null)

    /** null selama tidak ada yang dilaporkan. */
    val formulir: StateFlow<Formulir?> = _formulir.asStateFlow()

    fun laporkanProduk(id: Int, nama: String) {
        _formulir.value = Formulir(nama, produkId = id)
    }

    fun laporkanToko(id: Int, nama: String) {
        _formulir.value = Formulir(nama, mitraId = id)
    }

    fun pilihAlasan(alasan: AlasanLaporan) = _formulir.update { it?.copy(alasan = alasan, galat = null) }

    fun ubahKeterangan(teks: String) =
        _formulir.update { it?.copy(keterangan = teks.take(MAKS_KETERANGAN), galat = null) }

    fun tutup() {
        _formulir.value = null
    }

    fun kirim() {
        val isi = _formulir.value?.takeIf { it.siapKirim } ?: return
        val dikirim = isi.copy(sedangMengirim = true, galat = null)
        _formulir.value = dikirim

        viewModelScope.launch {
            val permintaan = LaporanRequest(
                produkId = isi.produkId,
                mitraId = isi.mitraId,
                alasan = isi.alasan!!.kunci,
                keterangan = isi.keterangan.trim().ifEmpty { null }
            )
            val hasil = ApiClient.instance.laporkan(session.bearer(), permintaan).ambil()

            // Pengguna bisa sudah menutup formulirnya, atau malah sedang mengisi laporan yang lain.
            _formulir.update { sekarang ->
                when {
                    sekarang != dikirim -> sekarang
                    hasil is Resource.Success -> dikirim.copy(
                        sedangMengirim = false,
                        terkirim = hasil.data.message ?: "Terima kasih, laporan Anda sudah diterima."
                    )
                    else -> dikirim.copy(sedangMengirim = false, galat = (hasil as Resource.Error).message)
                }
            }
        }
    }

    companion object {
        const val MAKS_KETERANGAN = 1000
    }
}
