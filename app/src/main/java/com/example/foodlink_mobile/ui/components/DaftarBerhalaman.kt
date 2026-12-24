package com.example.foodlink_mobile.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.foodlink_mobile.data.Halaman
import com.example.foodlink_mobile.utils.Resource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Isi daftar berhalaman yang sedang tampil. */
data class IsiDaftar<T>(
    val daftar: List<T>,
    val adaLagi: Boolean,
    /** Halaman terakhir yang sudah dimuat. */
    val halaman: Int = 1,
    /** Alasan sambungannya gagal dimuat. Bagian yang sudah tampil tetap ada. */
    val galatSambungan: String? = null
)

/**
 * Daftar yang dikirim server per halaman: riwayat pesanan, top up, mutasi poin, dan ulasan.
 *
 * @param kunci pengenal tiap baris. Data baru di server menggeser isi halaman berikutnya, jadi
 *   baris yang sama bisa terkirim dua kali.
 */
class DaftarBerhalaman<T>(
    private val scope: CoroutineScope,
    private val kunci: (T) -> Any,
    private val ambilHalaman: suspend (Int) -> Resource<Halaman<T>>
) {
    private val _state = MutableStateFlow<UiState<IsiDaftar<T>>>(UiState.Loading)
    val state: StateFlow<UiState<IsiDaftar<T>>> = _state.asStateFlow()

    private val _sedangMenyegarkan = MutableStateFlow(false)
    val sedangMenyegarkan: StateFlow<Boolean> = _sedangMenyegarkan.asStateFlow()

    /** Halaman terakhir yang sudah dimuat. 0 = belum pernah. */
    private var halaman = 0
    private var sedangMuatAwal = false
    private var sedangMuatLagi = false

    /** Memuat ulang dan memuat sambungan berjalan bergantian, supaya hasilnya tidak tertukar. */
    private val giliran = Mutex()

    val sudahDimuat: Boolean get() = halaman > 0

    /** Samakan dengan server tanpa mengganggu daftar yang sudah tampil. */
    fun muat() = muatAwal()

    /** Seperti [muat], tetapi baris yang sudah tidak ada di server ikut hilang dari layar. */
    fun muatDariAwal() = muatAwal(buangLama = true)

    /** Seperti [muat], tetapi atas permintaan pengguna: ada penanda, dan kegagalannya diberitahukan. */
    fun segarkan(saatGagal: (String) -> Unit) {
        _sedangMenyegarkan.value = true
        muatAwal(saatGagal = saatGagal)
    }

    private fun muatAwal(buangLama: Boolean = false, saatGagal: (String) -> Unit = {}) {
        if (sedangMuatAwal) return
        sedangMuatAwal = true
        if (!sudahDimuat) _state.value = UiState.Loading

        scope.launch {
            giliran.withLock {
                when (val hasil = ambilHalaman(1)) {
                    is Resource.Success -> {
                        val lama = isi
                        if (buangLama || halaman <= 1 || lama == null) {
                            halaman = 1
                            tampilkan(hasil.data.isi, hasil.data.adaLagi)
                        } else {
                            // Sambungannya dipertahankan supaya posisi gulir tidak melompat.
                            tampilkan(gabung(hasil.data.isi, lama.daftar), lama.adaLagi)
                        }
                    }

                    is Resource.Error ->
                        if (sudahDimuat) saatGagal(hasil.message) else _state.value = UiState.Error(hasil.message)
                }
            }
            sedangMuatAwal = false
            _sedangMenyegarkan.value = false
        }
    }

    fun muatLagi() {
        if (sedangMuatLagi) return
        sedangMuatLagi = true

        scope.launch {
            giliran.withLock {
                val lama = isi
                if (lama == null || !lama.adaLagi) return@withLock
                if (lama.galatSambungan != null) _state.value = UiState.Success(lama.copy(galatSambungan = null))

                when (val hasil = ambilHalaman(halaman + 1)) {
                    is Resource.Success -> {
                        halaman++
                        tampilkan(gabung(lama.daftar, hasil.data.isi), hasil.data.adaLagi)
                    }

                    is Resource.Error ->
                        _state.value = UiState.Success(lama.copy(galatSambungan = hasil.message))
                }
            }
            sedangMuatLagi = false
        }
    }

    private val isi: IsiDaftar<T>?
        get() = (_state.value as? UiState.Success)?.data

    private fun gabung(depan: List<T>, belakang: List<T>): List<T> = (depan + belakang).distinctBy(kunci)

    private fun tampilkan(daftar: List<T>, adaLagi: Boolean) {
        _state.value =
            if (daftar.isEmpty()) UiState.Empty else UiState.Success(IsiDaftar(daftar, adaLagi, halaman))
    }
}

/** Baris penutup daftar berhalaman. Sambungannya dimuat begitu baris ini terlihat. */
fun LazyListScope.barisMuatLagi(isi: IsiDaftar<*>, onMuatLagi: () -> Unit) {
    if (!isi.adaLagi) return

    item(key = "muat-lagi") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isi.galatSambungan == null) {
                // Dikunci pada nomor halaman: halaman berikutnya dimuat lagi selama baris ini
                // masih terlihat setelah halaman sebelumnya masuk.
                LaunchedEffect(isi.halaman) { onMuatLagi() }
                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
            } else {
                Text(
                    text = isi.galatSambungan,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onMuatLagi) { Text("Coba lagi") }
            }
        }
    }
}
