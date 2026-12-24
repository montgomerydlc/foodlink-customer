package com.example.foodlink_mobile

import com.example.foodlink_mobile.data.Halaman
import com.example.foodlink_mobile.ui.components.DaftarBerhalaman
import com.example.foodlink_mobile.ui.components.IsiDaftar
import com.example.foodlink_mobile.ui.components.UiState
import com.example.foodlink_mobile.utils.Resource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DaftarBerhalamanTest {

    /** Isi server. Halamannya dipotong tiga-tiga, sama seperti paginasi Laravel. */
    private var isiServer = (1..8).toList()
    private var galat: String? = null
    private val diminta = mutableListOf<Int>()

    private fun TestScope.daftar() = DaftarBerhalaman(this, { angka: Int -> angka }) { halaman ->
        diminta += halaman
        delay(100)
        galat?.let { return@DaftarBerhalaman Resource.Error(it) }
        val potongan = isiServer.chunked(3)
        Resource.Success(Halaman(potongan.getOrNull(halaman - 1), halaman, potongan.size.coerceAtLeast(1), isiServer.size))
    }

    private val DaftarBerhalaman<Int>.isi: IsiDaftar<Int>
        get() = (state.value as UiState.Success).data

    @Test
    fun `halaman berikutnya disambung sampai habis`() = runTest {
        val daftar = daftar()
        daftar.muat(); advanceUntilIdle()
        assertEquals(listOf(1, 2, 3), daftar.isi.daftar)

        repeat(4) { daftar.muatLagi(); advanceUntilIdle() }

        assertEquals((1..8).toList(), daftar.isi.daftar)
        assertFalse(daftar.isi.adaLagi)
        assertEquals(listOf(1, 2, 3), diminta)
    }

    @Test
    fun `data baru di server tidak membuat baris ganda atau macet`() = runTest {
        val daftar = daftar()
        daftar.muat(); advanceUntilIdle()

        isiServer = listOf(101, 102, 103) + isiServer // Halaman 2 sekarang berisi 1, 2, 3 lagi.
        daftar.muatLagi(); advanceUntilIdle()

        assertEquals(listOf(1, 2, 3), daftar.isi.daftar)
        assertEquals("Nomor halaman harus maju supaya sambungannya diminta lagi", 2, daftar.isi.halaman)
        daftar.muatLagi(); advanceUntilIdle()
        assertEquals(listOf(1, 2, 3, 4, 5, 6), daftar.isi.daftar)
    }

    @Test
    fun `gagal menyambung bisa dicoba lagi tanpa berulang sendiri`() = runTest {
        val daftar = daftar()
        daftar.muat(); advanceUntilIdle()

        galat = "Tidak ada internet"
        repeat(2) { daftar.muatLagi() } // Baris penutup dan tombolnya bisa meminta bersamaan.
        advanceUntilIdle()
        assertEquals("Tidak ada internet", daftar.isi.galatSambungan)
        assertEquals(listOf(1, 2, 3), daftar.isi.daftar)
        assertEquals(listOf(1, 2), diminta)

        galat = null
        daftar.muatLagi(); advanceUntilIdle()
        assertNull(daftar.isi.galatSambungan)
        assertEquals((1..6).toList(), daftar.isi.daftar)
    }

    @Test
    fun `menyegarkan mempertahankan sambungan, memuat dari awal membuangnya`() = runTest {
        val daftar = daftar()
        daftar.muat(); advanceUntilIdle()
        daftar.muatLagi(); advanceUntilIdle()

        isiServer = listOf(0) + isiServer - 2
        daftar.segarkan {}
        assertTrue(daftar.sedangMenyegarkan.value)
        advanceUntilIdle()
        assertFalse(daftar.sedangMenyegarkan.value)
        assertEquals(listOf(0, 1, 3, 2, 4, 5, 6), daftar.isi.daftar)

        daftar.muatDariAwal(); advanceUntilIdle()
        assertEquals(listOf(0, 1, 3), daftar.isi.daftar)
        assertEquals(1, daftar.isi.halaman)
    }

    @Test
    fun `gagal menyegarkan tidak menghapus daftar`() = runTest {
        val daftar = daftar()
        galat = "Mati"
        daftar.muat(); advanceUntilIdle()
        assertEquals(UiState.Error("Mati"), daftar.state.value)
        assertFalse(daftar.sudahDimuat)

        galat = null
        daftar.muat(); advanceUntilIdle()
        galat = "Mati lagi"
        var pesan: String? = null
        daftar.segarkan { pesan = it }; advanceUntilIdle()
        assertEquals("Mati lagi", pesan)
        assertEquals(listOf(1, 2, 3), daftar.isi.daftar)
    }

    @Test
    fun `sambungan menunggu penyegaran yang sedang berjalan`() = runTest {
        val daftar = daftar()
        daftar.muat(); advanceUntilIdle()
        daftar.segarkan {}; runCurrent()
        daftar.muatLagi(); advanceUntilIdle()
        assertEquals((1..6).toList(), daftar.isi.daftar)
    }

    @Test
    fun `daftar kosong`() = runTest {
        isiServer = emptyList()
        val daftar = daftar()
        daftar.muat(); advanceUntilIdle()
        assertEquals(UiState.Empty, daftar.state.value)
    }
}
