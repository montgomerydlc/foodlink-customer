package com.example.foodlink_mobile

import com.example.foodlink_mobile.bantuan.TesDenganServer
import com.example.foodlink_mobile.bantuan.contoh
import com.example.foodlink_mobile.bantuan.sampai
import com.example.foodlink_mobile.ui.components.UiState
import com.example.foodlink_mobile.ui.screens.topup.TopUpViewModel
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class TopUpTest : TesDenganServer() {

    private val buat = "POST /api/wallet/topup"
    private val cek = "GET /api/wallet/topup/" + JSONObject(contoh("topup_baru")).getString("topup_id")

    @Before
    fun siapkan() {
        server.jawab("GET /api/profile", contoh("profil"))
        server.jawab("GET /api/wallet/topup", contoh("topup_daftar"))
        server.jawab("GET /api/wallet/mutasi", contoh("mutasi"))
        server.jawab(buat, contoh("topup_baru"))
    }

    private fun layar() = TopUpViewModel(app).apply {
        saatTampil()
        sampai { topUp.state.value is UiState.Success && mutasi.state.value is UiState.Success }
    }

    private fun TopUpViewModel.buatTopUp() {
        ubahJumlah("50000")
        buat()
        sampai { tagihan.value != null }
        tagihanDibuka(berhasil = true)
    }

    @Test
    fun `jumlah di luar batas ditolak sebelum dikirim`() {
        val vm = layar()
        listOf("" to "minimal Rp 10.000", "9999" to "minimal Rp 10.000", "10000001" to "maksimal Rp 10.000.000").forEach { (jumlah, pesan) ->
            vm.ubahJumlah(jumlah)
            vm.buat()
            assertTrue(vm.form.value.galat!!, vm.form.value.galat!!.contains(pesan))
        }
        assertEquals(0, server.jumlah(buat))
    }

    @Test
    fun `kolom jumlah hanya menerima angka`() {
        val vm = layar()
        vm.ubahJumlah("Rp 0050.000,-")
        assertEquals("50000", vm.form.value.jumlah)
        vm.ubahJumlah("99999999999999")
        assertEquals(999_999_999, vm.form.value.nilai)
    }

    @Test
    fun `poin bertambah setelah kembali dari halaman bayar`() {
        val vm = layar()
        repeat(2) { vm.ubahJumlah("50000"); vm.buat() }
        sampai { vm.tagihan.value != null }
        assertEquals("""{"amount":50000}""", server.terakhir(buat).isi)
        assertEquals("Ketukan ganda tidak membuat dua tagihan", 1, server.jumlah(buat))
        vm.tagihanDibuka(berhasil = true)
        assertEquals("", vm.form.value.jumlah)

        server.jawab(cek, contoh("topup_berhasil"))
        vm.saatTampil()
        sampai { vm.pesan.value != null }
        assertEquals("Top up berhasil. 50.000 poin sudah masuk.", vm.pesan.value)
        assertEquals(JSONObject(contoh("topup_berhasil")).getInt("poin_sekarang"), vm.poin.value)

        vm.pesanDitampilkan()
        vm.saatTampil()
        sampai { server.jumlah("GET /api/profile") == 2 }
        assertEquals("Yang sudah selesai tidak ditanyakan lagi", 1, server.jumlah(cek))
    }

    @Test
    fun `kembali tanpa membayar tidak menampilkan pesan`() {
        server.jawab(cek, contoh("topup_menunggu"))
        val vm = layar()
        vm.buatTopUp()
        vm.saatTampil()
        sampai { server.jumlah("GET /api/wallet/topup") == 2 }
        assertNull(vm.pesan.value)

        val belumDibayar = com.example.foodlink_mobile.api.ApiClient.gson.fromJson(
            contoh("topup_menunggu"), com.example.foodlink_mobile.data.TopUp::class.java
        )
        vm.cekStatus(belumDibayar)
        sampai { vm.pesan.value != null }
        assertEquals("Pembayaran belum kami terima.", vm.pesan.value)

        vm.bayar(belumDibayar)
        assertNotNull(vm.tagihan.value)
        vm.tagihanDibuka(berhasil = false)
        assertNull(vm.tagihan.value)
        assertEquals("Halaman pembayaran tidak bisa dibuka.", vm.pesan.value)
    }

    @Test
    fun `penolakan server ditampilkan dan isiannya tidak hilang`() {
        server.jawab(buat, contoh("topup_ditolak"), kode = 422)
        val vm = layar()
        vm.ubahJumlah("20000")
        vm.buat()
        sampai { vm.pesan.value != null && !vm.sedangProses.value }
        assertEquals("20000", vm.form.value.jumlah)
        assertNull(vm.tagihan.value)
    }
}
