package com.example.foodlink_mobile

import android.Manifest
import android.location.Location
import android.location.LocationManager
import android.os.SystemClock
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.bantuan.TesDenganServer
import com.example.foodlink_mobile.bantuan.contoh
import com.example.foodlink_mobile.bantuan.sampai
import com.example.foodlink_mobile.data.AlasanLaporan
import com.example.foodlink_mobile.data.Produk
import com.example.foodlink_mobile.ui.components.UiState
import com.example.foodlink_mobile.ui.screens.laporan.LaporViewModel
import com.example.foodlink_mobile.ui.screens.produk.ProdukDetailViewModel
import com.example.foodlink_mobile.ui.screens.shopdetail.ShopDetailViewModel
import com.example.foodlink_mobile.ui.screens.shoplist.ShopListViewModel
import com.example.foodlink_mobile.utils.LokasiPembeli
import com.example.foodlink_mobile.utils.Titik
import com.example.foodlink_mobile.utils.terdekatDulu
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.Shadows.shadowOf

/** Toko terdekat, detail produk, keranjang dari katalog, dan laporan. */
class BelanjaTest : TesDenganServer() {

    private val produkToko: List<Produk> =
        ApiClient.gson.fromJson(contoh("produk_toko"), object : TypeToken<List<Produk>>() {}.type)
    private val roti = produkToko.single { it.namaProduk == "Roti Tawar Gandum" }

    // ----------------------------------------------------------------- LOKASI

    /** Posisi pembeli tersimpan selama aplikasi hidup, jadi dikosongkan supaya tes lain tidak ikut berubah. */
    @After
    @Suppress("UNCHECKED_CAST")
    fun lupakanPosisi() {
        val titik = LokasiPembeli::class.java.getDeclaredField("_titik").apply { isAccessible = true }
        (titik.get(null) as MutableStateFlow<Titik?>).value = null
    }

    private fun pembeliDi(lintang: Double, bujur: Double) {
        shadowOf(app).grantPermissions(Manifest.permission.ACCESS_COARSE_LOCATION)
        val manajer = shadowOf(app.getSystemService(LocationManager::class.java))
        manajer.setProviderEnabled(LocationManager.NETWORK_PROVIDER, true)
        manajer.simulateLocation(
            Location(LocationManager.NETWORK_PROVIDER).apply {
                latitude = lintang
                longitude = bujur
                time = System.currentTimeMillis()
                elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
            }
        )
        runBlocking { LokasiPembeli.perbarui(app) }
    }

    @Test
    fun `toko terdekat tampil lebih dulu dan yang belum mengisi peta paling akhir`() {
        val jawaban = """[
            {"mitra_id":1,"nama_mitra":"Tanpa peta"},
            {"mitra_id":2,"nama_mitra":"Jakarta","latitude":-6.2,"longitude":106.8},
            {"mitra_id":3,"nama_mitra":"Bandung","latitude":-6.92,"longitude":107.61}
        ]"""
        server.jawab("GET /api/mitra", jawaban)
        val vm = ShopListViewModel(app).apply { muat() }
        fun nama() = (vm.state.value as? UiState.Success)?.data?.map { it.nama }

        sampai { nama() != null }
        assertEquals("Tanpa posisi, urutannya dari server", listOf("Tanpa peta", "Jakarta", "Bandung"), nama())

        pembeliDi(-6.91, 107.61)
        sampai { nama()?.first() != "Tanpa peta" }
        assertEquals(listOf("Bandung", "Jakarta", "Tanpa peta"), nama())
        assertEquals(1, server.jumlah("GET /api/mitra"))
        assertTrue("Posisi pembeli tidak ikut dikirim", server.permintaan.none { "107.6" in it.query + it.isi })
    }

    @Test
    fun `tanpa izin lokasi daftar toko tetap jalan`() {
        runBlocking { LokasiPembeli.perbarui(app) }
        assertNull(LokasiPembeli.titik.value)
        assertEquals(produkToko, produkToko.terdekatDulu(null))
    }

    @Test
    fun `jarak garis lurus`() {
        val bandung = Titik(-6.914744, 107.60981)
        assertEquals(0f, bandung.jarakKe(bandung), 0f)
        assertEquals(1_106f, bandung.jarakKe(Titik(-6.904744, 107.60981)), 5f)
        assertNull(roti.copy(latitude = null).jarakDari(bandung))
        assertNull(roti.jarakDari(null))
    }

    // ----------------------------------------------------------------- DETAIL PRODUK

    @Test
    fun `detail produk disamakan dengan server`() {
        server.jawab("GET /api/produk/1", contoh("detail_produk"))
        server.jawab("GET /api/produk/1/ulasan", contoh("ulasan_produk"))
        val vm = ProdukDetailViewModel(app)
        vm.buka(roti.copy(stok = 99))
        val dibuka = vm.terbuka.value!!
        assertEquals("Isi dari daftar langsung tampil", 99, dibuka.produk.value.stok)

        sampai { dibuka.produk.value.kategori != null && dibuka.ringkasan.value != null }
        assertEquals(11, dibuka.produk.value.stok)
        assertEquals(8, dibuka.produk.value.terjual)
        assertEquals(1, dibuka.ringkasan.value!!.jumlahUlasan)
        assertEquals("Pembeli C.", (dibuka.ulasan.state.value as UiState.Success).data.daftar.single().nama)

        vm.tutup()
        assertNull(vm.terbuka.value)
    }

    @Test
    fun `produk yang sudah ditarik tampil sebagai habis`() {
        server.jawab("GET /api/produk/1", """{"message":"Produk tidak ditemukan atau tidak tersedia"}""", kode = 404)
        val vm = ProdukDetailViewModel(app).apply { buka(roti) }
        sampai { vm.terbuka.value!!.produk.value.stok == 0 }

        // Gangguan server bukan berarti produknya habis.
        server.jawab("GET /api/produk/1", "", kode = 500)
        vm.buka(roti)
        sampai { server.jumlah("GET /api/produk/1") == 2 }
        assertEquals(roti.stok, vm.terbuka.value!!.produk.value.stok)
    }

    @Test
    fun `produk dari katalog langsung masuk keranjang sekali saja`() {
        server.jawab("GET /api/mitra/1/produk", contoh("produk_toko"))
        server.jawab("GET /api/mitra/1", contoh("detail_toko"))
        val vm = ShopDetailViewModel(app)
        vm.titip(roti.produkId)
        vm.muat(1)
        sampai { vm.qty.value.isNotEmpty() }
        assertEquals(mapOf(roti.produkId to 1), vm.qty.value)
        assertEquals(roti.harga, vm.totalHarga())

        vm.kosongkanKeranjang()
        vm.muatUlang()
        sampai { server.jumlah("GET /api/mitra/1/produk") == 2 }
        assertTrue(vm.qty.value.isEmpty())
    }

    // ----------------------------------------------------------------- LAPORAN

    private val laporan = "POST /api/laporan"

    @Test
    fun `laporan terkirim sekali walau diketuk berkali-kali`() {
        server.jawab(laporan, contoh("laporan"), kode = 201)
        val vm = LaporViewModel(app)
        vm.laporkanProduk(1, "Roti Tawar Gandum")
        vm.kirim()
        assertEquals("Alasan harus dipilih dulu", 0, server.jumlah(laporan))

        vm.pilihAlasan(AlasanLaporan.TidakSesuai)
        repeat(3) { vm.kirim() }
        sampai { vm.formulir.value!!.terkirim != null }

        assertEquals(1, server.jumlah(laporan))
        assertEquals("""{"produk_id":1,"alasan":"tidak_sesuai"}""", server.terakhir(laporan).isi)
        assertEquals("Bearer token-contoh", server.terakhir(laporan).token)
    }

    @Test
    fun `alasan lainnya wajib dijelaskan`() {
        val vm = LaporViewModel(app)
        vm.laporkanToko(1, "Dapur Contoh")
        vm.pilihAlasan(AlasanLaporan.Lainnya)
        vm.ubahKeterangan("   ")
        assertFalse(vm.formulir.value!!.siapKirim)

        vm.ubahKeterangan("a".repeat(1_500))
        assertTrue(vm.formulir.value!!.siapKirim)
        assertEquals("Batas panjang di server", 1_000, vm.formulir.value!!.keterangan.length)
    }

    @Test
    fun `laporan yang ditolak menampilkan alasannya dan bisa ditutup`() {
        server.jawab(laporan, contoh("laporan_ditolak"), kode = 409)
        val vm = LaporViewModel(app)
        vm.laporkanToko(1, "Dapur Contoh")
        vm.pilihAlasan(AlasanLaporan.Penipuan)
        vm.kirim()
        sampai { vm.formulir.value!!.galat != null }
        assertEquals("Anda sudah melaporkan ini. Laporannya sedang diperiksa admin.", vm.formulir.value!!.galat)
        assertEquals("""{"mitra_id":1,"alasan":"penipuan"}""", server.terakhir(laporan).isi)

        vm.kirim()
        vm.tutup()
        sampai { server.jumlah(laporan) == 2 }
        assertNull("Yang sudah ditutup tidak muncul lagi", vm.formulir.value)
    }

    @Test
    fun `jawaban laporan yang lama tidak masuk ke laporan berikutnya`() {
        server.jawab(laporan, contoh("laporan"), kode = 201)
        val vm = LaporViewModel(app)
        vm.laporkanProduk(1, "Roti Tawar Gandum")
        vm.pilihAlasan(AlasanLaporan.TidakSesuai)
        vm.kirim()
        // Formulirnya ditutup sebelum dijawab, lalu produk lain dilaporkan.
        vm.laporkanProduk(2, "Kopi Susu")
        sampai { server.jumlah(laporan) == 1 }

        server.jawab(laporan, contoh("laporan_ditolak"), kode = 409)
        vm.pilihAlasan(AlasanLaporan.Penipuan)
        vm.kirim()
        sampai { vm.formulir.value!!.galat != null }
        assertNull(vm.formulir.value!!.terkirim)
    }
}
