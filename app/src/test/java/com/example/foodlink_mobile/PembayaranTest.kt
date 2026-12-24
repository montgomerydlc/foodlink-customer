package com.example.foodlink_mobile

import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.bantuan.TesDenganServer
import com.example.foodlink_mobile.bantuan.contoh
import com.example.foodlink_mobile.bantuan.sampai
import com.example.foodlink_mobile.data.HitungResponse
import com.example.foodlink_mobile.data.Produk
import com.example.foodlink_mobile.ui.components.UiState
import com.example.foodlink_mobile.ui.screens.payment.PaymentViewModel
import com.example.foodlink_mobile.ui.screens.shopdetail.ShopDetailViewModel
import com.google.gson.reflect.TypeToken
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PembayaranTest : TesDenganServer() {

    private val hitung = "POST /api/transaksi/hitung"
    private val checkout = "POST /api/transaksi/checkout"
    private val checkoutPoin = "POST /api/transaksi/checkout-poin"
    private val produkToko = "GET /api/mitra/1/produk"

    private val produk: List<Produk> =
        ApiClient.gson.fromJson(contoh("produk_toko"), object : TypeToken<List<Produk>>() {}.type)
    private val roti = produk.first { it.namaProduk == "Roti Tawar Gandum" }

    private val PaymentViewModel.hitungan: HitungResponse?
        get() = (biaya.value as? UiState.Success)?.data

    private fun layarBayar(kodeVoucher: String? = null) = PaymentViewModel(app).apply {
        mulai(listOf(roti), listOf(2), kodeVoucher)
        sampai { biaya.value !is UiState.Loading && !sedangMenghitung.value }
    }

    @Test
    fun `total yang tampil berasal dari server`() {
        server.jawab(hitung, contoh("hitung"))
        val vm = layarBayar(kodeVoucher = " foodlink20 ")

        assertEquals(22_312, vm.hitungan!!.rincian.totalBayar)
        assertEquals("Voucher berhasil dipasang!", vm.pesan.value)

        val kirim = JSONObject(server.terakhir(hitung).isi)
        assertEquals("FOODLINK20", kirim.getString("kode_voucher"))
        assertEquals(2, kirim.getJSONArray("items").getJSONObject(0).getInt("jumlah"))
    }

    @Test
    fun `voucher yang ditolak tidak ikut dibayar`() {
        server.jawab(hitung, contoh("hitung_voucher_ditolak"))
        server.jawab(checkoutPoin, contoh("checkout_poin"))
        val vm = layarBayar(kodeVoucher = "TIDAKADA")

        assertEquals("Kode voucher tidak valid atau tidak tersedia untuk toko ini.", vm.pesan.value)
        vm.bayar()
        sampai { vm.aksi.value != null }
        assertTrue(JSONObject(server.terakhir(checkoutPoin).isi).isNull("kode_voucher"))
    }

    @Test
    fun `bayar dengan poin langsung ke halaman sukses dan hanya sekali`() {
        server.jawab(hitung, contoh("hitung"))
        server.jawab(checkoutPoin, contoh("checkout_poin"))
        val vm = layarBayar(kodeVoucher = "FOODLINK20")

        repeat(3) { vm.bayar() }
        sampai { vm.aksi.value != null }
        vm.bayar()

        assertTrue(vm.aksi.value is PaymentViewModel.Aksi.KeHalamanSukses)
        assertEquals(1, server.jumlah(checkoutPoin))
        assertEquals("FOODLINK20", JSONObject(server.terakhir(checkoutPoin).isi).getString("kode_voucher"))
    }

    @Test
    fun `bayar lewat midtrans membuka pesanan yang sudah dibuat`() {
        server.jawab(hitung, contoh("hitung"))
        server.jawab(checkout, contoh("checkout_midtrans"))
        val vm = layarBayar()
        vm.setMetode(midtrans = true)
        vm.bayar()
        sampai { vm.aksi.value != null }

        val kode = JSONObject(contoh("checkout_midtrans")).getString("kode_transaksi")
        assertEquals(PaymentViewModel.Aksi.BayarLewatMidtrans(kode), vm.aksi.value)
    }

    @Test
    fun `pesanan gratis tidak dikirim ke midtrans`() {
        val gratis = JSONObject(contoh("hitung")).apply { getJSONObject("rincian_biaya").put("total_bayar", 0) }
        server.jawab(hitung, gratis.toString())
        server.jawab(checkoutPoin, contoh("checkout_gratis"))
        val vm = layarBayar()
        vm.setMetode(midtrans = true)
        vm.bayar()
        sampai { vm.aksi.value != null }

        assertEquals(0, server.jumlah(checkout))
        assertEquals(0, (vm.aksi.value as PaymentViewModel.Aksi.KeHalamanSukses).totalBayar)
    }

    @Test
    fun `ditolak server menampilkan alasannya lalu menghitung ulang`() {
        server.jawab(hitung, contoh("hitung"))
        server.jawab(checkoutPoin, contoh("stok_kurang"), kode = 400)
        val vm = layarBayar()
        vm.bayar()
        sampai { server.jumlah(hitung) == 2 && !vm.sedangMenghitung.value }

        assertEquals(JSONObject(contoh("stok_kurang")).getString("message"), vm.pesan.value)
        assertNull(vm.aksi.value)
    }

    @Test
    fun `sambungan putus saat membayar mengingatkan untuk memeriksa riwayat`() {
        server.jawab(hitung, contoh("hitung"))
        server.putuskan(checkoutPoin)
        val vm = layarBayar()
        vm.bayar()
        sampai { !vm.sedangMemproses.value }

        assertTrue(vm.pesan.value!!, vm.pesan.value!!.contains("Riwayat"))
        assertEquals(1, server.jumlah(hitung))
    }

    @Test
    fun `gagal menghitung tidak bisa dibayar sampai dicoba lagi`() {
        val vm = layarBayar(kodeVoucher = "FOODLINK20")
        assertTrue(vm.biaya.value is UiState.Error)
        vm.bayar()
        assertEquals(0, server.jumlah(checkoutPoin))

        server.jawab(hitung, contoh("hitung"))
        vm.hitungUlang()
        sampai { vm.hitungan != null }
        assertEquals("FOODLINK20", JSONObject(server.terakhir(hitung).isi).getString("kode_voucher"))
    }

    @Test
    fun `keranjang mengikuti stok terbaru`() {
        server.jawab(produkToko, contoh("produk_toko"))
        val vm = ShopDetailViewModel(app)
        vm.muat(1)
        sampai { vm.produk.value is UiState.Success }

        vm.setQty(roti, roti.stok + 50)
        assertEquals(roti.stok, vm.qty.value[roti.produkId])
        assertEquals(roti.stok * 12_000, vm.totalHarga())

        server.jawab(produkToko, contoh("produk_toko").replace("\"stok_tersisa\": ${roti.stok}", "\"stok_tersisa\": 2"))
        vm.muatUlang()
        sampai { vm.pesan.value != null }
        assertEquals(mapOf(roti.produkId to 2), vm.qty.value)
    }
}
