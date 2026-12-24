package com.example.foodlink_mobile

import android.os.Looper
import com.example.foodlink_mobile.bantuan.TesDenganServer
import com.example.foodlink_mobile.bantuan.contoh
import com.example.foodlink_mobile.bantuan.sampai
import com.example.foodlink_mobile.data.DetailTransaksiResponse
import com.example.foodlink_mobile.ui.components.UiState
import com.example.foodlink_mobile.ui.screens.detail.DetailTransaksiViewModel
import com.example.foodlink_mobile.ui.screens.detail.DetailTransaksiViewModel.Aksi
import com.example.foodlink_mobile.ui.screens.detail.DetailTransaksiViewModel.Dialog
import com.example.foodlink_mobile.ui.screens.ulasan.RatingReviewViewModel
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.Shadows.shadowOf
import java.time.Duration

class PesananTest : TesDenganServer() {

    private val kode = "FL-1"
    private val detail = "GET /api/transaksi/$kode"
    private val status = "GET /api/transaksi/$kode/status"
    private val batal = "POST /api/transaksi/$kode/batal"
    private val bayarPoin = "POST /api/transaksi/$kode/bayar-poin"
    private val ulasan = "POST /api/transaksi/$kode/ulasan"

    private val DetailTransaksiViewModel.data: DetailTransaksiResponse?
        get() = (state.value as? UiState.Success)?.data

    private fun layarDetail(contohDetail: String, langsungBayar: Boolean = false): DetailTransaksiViewModel {
        server.jawab(detail, contoh(contohDetail))
        return DetailTransaksiViewModel(app).apply {
            mulai(kode, langsungBayar)
            sampai { data != null }
        }
    }

    @Test
    fun `hitung mundur berhenti di nol tanpa memuat ulang terus-menerus`() {
        server.jawab(detail, JSONObject(contoh("detail_menunggu")).put("sisa_detik", 400).toString())
        val vm = DetailTransaksiViewModel(app)
        vm.mulai(kode)
        sampai { vm.hitungMundur.value != null }
        assertEquals("00:06:40", vm.hitungMundur.value!!.teks)
        assertFalse(vm.hitungMundur.value!!.mendesak)

        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(101))
        assertTrue(vm.hitungMundur.value!!.mendesak)

        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMinutes(10))
        assertEquals("00:00:00", vm.hitungMundur.value!!.teks)
        assertTrue(vm.hitungMundur.value!!.habis)
        assertEquals(1, server.jumlah(detail))
    }

    @Test
    fun `setelah checkout halaman bayar langsung dibuka`() {
        val vm = layarDetail("detail_menunggu", langsungBayar = true)
        sampai { vm.aksi.value != null }
        assertEquals("token-contoh", (vm.aksi.value as Aksi.BukaMidtrans).tagihan.snapToken)

        assertNull(layarDetail("detail_lunas", langsungBayar = true).aksi.value)
    }

    @Test
    fun `lunas atau belum ditentukan server saat layar tampil kembali`() {
        server.jawab(status, contoh("status_menunggu"))
        val vm = layarDetail("detail_menunggu")

        vm.saatTampil()
        sampai { vm.proses.value == null && server.jumlah(detail) == 2 }
        assertNull("Pemeriksaan otomatis tidak perlu memberi tahu apa-apa", vm.pesan.value)

        server.jawab(status, contoh("status_lunas"))
        repeat(2) { vm.saatTampil() }
        sampai { vm.aksi.value != null }
        assertEquals(Aksi.KeHalamanSukses(kode, JSONObject(contoh("status_lunas")).getInt("total_harga")), vm.aksi.value)
        assertEquals(2, server.jumlah(status))
    }

    @Test
    fun `pesanan yang sudah selesai urusannya tidak ditanyakan lagi`() {
        val vm = layarDetail("detail_lunas")
        vm.saatTampil()
        sampai { true }
        assertEquals(0, server.jumlah(status))
        assertNull(vm.hitungMundur.value)
    }

    @Test
    fun `cek status memberi tahu hasilnya`() {
        server.jawab(status, contoh("status_menunggu"))
        val vm = layarDetail("detail_menunggu")
        vm.cekStatus()
        vm.cekStatus()
        assertEquals("Tunggu sebentar, permintaan sebelumnya masih diproses.", vm.pesan.value)
        sampai { vm.proses.value == null }
        assertEquals("Pembayaran belum kami terima.", vm.pesan.value)

        server.jawab(status, """{"status":"Batal","alasan_batal":"Batas waktu pembayaran habis","total_harga":1}""")
        server.jawab(detail, contoh("detail_batal"))
        vm.cekStatus()
        sampai { vm.proses.value == null }
        assertEquals("Batas waktu pembayaran habis", vm.pesan.value)
        assertEquals("Batal", vm.data!!.status)
    }

    @Test
    fun `batalkan pesanan`() {
        server.jawab(batal, contoh("batal"))
        val vm = layarDetail("detail_menunggu")
        vm.mintaKonfirmasiBatal()
        assertEquals(Dialog.KonfirmasiBatal, vm.dialog.value)

        server.jawab(detail, contoh("detail_batal"))
        vm.batalkanTransaksi()
        sampai { vm.proses.value == null }
        assertNull(vm.dialog.value)
        assertEquals("Batal", vm.data!!.status)
        assertEquals(JSONObject(contoh("batal")).getString("message"), vm.pesan.value)
        assertNull("Hitung mundurnya ikut berhenti", vm.hitungMundur.value)
    }

    @Test
    fun `ganti ke poin hanya sekali walau diketuk berkali-kali`() {
        server.jawab("GET /api/profile", contoh("profil"))
        server.jawab(bayarPoin, """{"message":"ok","status":"Paid"}""")
        val vm = layarDetail("detail_menunggu")

        vm.bukaGantiMetode()
        sampai { (vm.dialog.value as Dialog.GantiMetode).saldoPoin != null }
        repeat(3) { vm.bayarDenganPoin() }
        sampai { vm.aksi.value != null }

        assertEquals(Aksi.KeHalamanSukses(kode, 22_312), vm.aksi.value)
        assertEquals(1, server.jumlah(bayarPoin))
    }

    @Test
    fun `gagal menyegarkan tidak menghapus pesanan yang sudah tampil`() {
        val vm = layarDetail("detail_menunggu")
        server.jawab(detail, "", kode = 500)
        vm.muatUlang()
        sampai { vm.pesan.value != null }
        assertNotNull(vm.data)
        assertFalse(vm.sedangMenyegarkan.value)
    }

    @Test
    fun `nama cara bayar`() {
        val dasar = layarDetail("detail_menunggu_va").data!!
        fun label(jenis: String?, bank: String? = null) =
            DetailTransaksiViewModel.labelMetode(dasar.copy(paymentType = jenis, bank = bank))

        assertEquals("BCA Virtual Account", DetailTransaksiViewModel.labelMetode(dasar))
        assertEquals("Mandiri Bill", label("echannel", "mandiri"))
        assertEquals("Alfamart", label("cstore", "alfamart"))
        assertEquals("QRIS", label("qris"))
        assertEquals("Midtrans", label(null))
    }

    // ----------------------------------------------------------------- ULASAN

    @Test
    fun `ulasan benar-benar dikirim`() {
        server.jawab(ulasan, """{"message":"Terima kasih, ulasan Anda sudah tersimpan."}""", kode = 201)
        val vm = RatingReviewViewModel(app)
        vm.kirim(kode)
        assertNotNull(vm.form.value.galatRating)
        assertEquals(0, server.jumlah(ulasan))

        vm.ubahRating(4); vm.ubahKomentar("  Enak  ")
        repeat(2) { vm.kirim(kode) }
        sampai { vm.terkirim.value != null }

        assertEquals(1, server.jumlah(ulasan))
        assertEquals("""{"rating":4,"komentar":"Enak"}""", server.terakhir(ulasan).isi)
    }

    @Test
    fun `ulasan yang ditolak menampilkan alasannya`() {
        server.jawab(ulasan, contoh("ulasan_ditolak"), kode = 400)
        val vm = RatingReviewViewModel(app)
        vm.ubahRating(5)
        vm.kirim(kode)
        sampai { vm.galat.value != null }
        assertEquals("Pesanan baru bisa diulas setelah diambil.", vm.galat.value)
        assertNull(vm.terkirim.value)
    }
}
