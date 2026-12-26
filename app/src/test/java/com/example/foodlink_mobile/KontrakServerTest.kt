package com.example.foodlink_mobile

import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.bantuan.contoh
import com.example.foodlink_mobile.data.ApiResponse
import com.example.foodlink_mobile.data.ChatResponse
import com.example.foodlink_mobile.data.CheckoutResponse
import com.example.foodlink_mobile.data.DetailTransaksiResponse
import com.example.foodlink_mobile.data.Halaman
import com.example.foodlink_mobile.data.HitungResponse
import com.example.foodlink_mobile.data.Mitra
import com.example.foodlink_mobile.data.MutasiPoin
import com.example.foodlink_mobile.data.Produk
import com.example.foodlink_mobile.data.Siaran
import com.example.foodlink_mobile.data.Slide
import com.example.foodlink_mobile.data.StatusPesananResponse
import com.example.foodlink_mobile.data.TopUp
import com.example.foodlink_mobile.data.Transaksi
import com.example.foodlink_mobile.data.UlasanTokoResponse
import com.example.foodlink_mobile.data.VoucherResponse
import com.example.foodlink_mobile.utils.PesanGalat
import com.google.gson.reflect.TypeToken
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Kelas data aplikasi harus cocok dengan jawaban asli server. */
class KontrakServerTest {

    private inline fun <reified T> baca(json: String): T =
        ApiClient.gson.fromJson(json, object : TypeToken<T>() {}.type)

    private inline fun <reified T> bacaContoh(nama: String): T = baca(contoh(nama))

    @Test
    fun `masuk dan profil`() {
        val masuk = bacaContoh<ApiResponse>("login")
        assertEquals("token-contoh", masuk.token)
        assertEquals("Pembeli Contoh", masuk.user?.namaLengkap)
        assertEquals("081200000001", masuk.user?.nomorTelepon)
        assertNull(masuk.user?.jenisKelamin)

        val profil = bacaContoh<ApiResponse>("profil")
        assertNull(profil.token)
        assertTrue(profil.user!!.poin > 0)
    }

    @Test
    fun toko() {
        val toko = bacaContoh<List<Mitra>>("mitra").first()
        assertEquals("Dapur Contoh", toko.nama)
        assertEquals(5.0, toko.rating!!, 0.0)
        assertEquals(1, toko.jumlahUlasan)
        assertEquals(11, toko.terjual)
        assertEquals(listOf(-6.914744, 107.60981), listOf(toko.latitude, toko.longitude))
        assertNull("Kategori hanya dikirim di halaman toko", toko.kategori)

        val detail = bacaContoh<Mitra>("detail_toko")
        assertEquals(toko, detail.copy(kategori = null))
        assertEquals("Restoran", detail.kategori)
        assertEquals("http://contoh.test/storage/mitra/header.jpg", detail.fotoHeader)
        assertEquals("08:00", detail.jamBuka)
    }

    @Test
    fun `toko dan produk dari server yang belum diperbarui`() {
        val toko = baca<Mitra>("""{"mitra_id":1,"nama_mitra":"Dapur"}""")
        assertNull(toko.latitude)
        assertEquals(0, toko.terjual)
        assertEquals(0, baca<Produk>("""{"produk_id":7,"nama_produk":"Nasi"}""").terjual)
    }

    @Test
    fun `slider dan notifikasi`() {
        val (resmi, mitra) = bacaContoh<List<Slide>>("slider")
        assertNull(resmi.mitraId)
        assertEquals("Dapur Contoh", mitra.namaToko)
        assertEquals("http://contoh.test/storage/slider/b.jpg", mitra.gambar)

        val kabar = bacaContoh<List<Siaran>>("notifikasi")
        assertEquals(Siaran(1, "Roti tersisa sedikit", "Stok hari ini tinggal beberapa bungkus.", "Dapur Contoh", 1, "23 Des 2026, 16:30"), kabar.last())
        assertNull(kabar.first().mitraId)
    }

    @Test
    fun `harga yang tampil adalah harga yang ditagih`() {
        val produk = bacaContoh<List<Produk>>("produk_toko").associateBy { it.namaProduk }
        assertEquals(12_000, produk.getValue("Roti Tawar Gandum").harga)
        assertEquals(0, produk.getValue("Donat Hari Ini").harga)
        assertEquals("2026-12-26 21:00:00", produk.getValue("Roti Tawar Gandum").waktuAmbilSelesai)

        assertEquals(produk.getValue("Donat Hari Ini"), bacaContoh<List<Produk>>("donasi").single())
        assertTrue(bacaContoh<List<Produk>>("flashsale").all { it.tipePenawaran != "Donasi" })

        val roti = produk.getValue("Roti Tawar Gandum")
        assertEquals(8, roti.terjual)
        assertEquals(roti, bacaContoh<Produk>("detail_produk").copy(kategori = null))
        assertEquals(1, bacaContoh<UlasanTokoResponse>("ulasan_produk").ulasan!!.isi.size)
    }

    @Test
    fun `produk dari server lama tanpa deskripsi dan dengan angka desimal`() {
        val produk = baca<Produk>(
            """{"produk_id":7,"nama_produk":"Nasi","deskripsi":null,"harga_normal":"20000.00",
                "harga_diskon":12500.5,"stok_tersisa":3,"foto_produk":null,"mitra_id":1}"""
        )
        assertEquals(12_501, produk.harga)
        assertEquals("foto", produk.copy(fotoUrl = "foto").fotoUrl) // Dulu gagal di sini karena deskripsi null.

        val tanpaDiskon = baca<Produk>("""{"produk_id":7,"nama_produk":"Nasi","harga_normal":20000,"harga_diskon":0}""")
        assertEquals(20_000, tanpaDiskon.harga)
    }

    @Test
    fun `rincian biaya dengan dan tanpa voucher`() {
        val dengan = bacaContoh<HitungResponse>("hitung")
        assertEquals("FOODLINK20", dengan.kodeVoucher)
        with(dengan.rincian) {
            assertEquals(listOf(24_000, 4_800, 2_112, 1_000, 22_312), listOf(totalProduk, potonganVoucher, biayaPpn, biayaLayanan, totalBayar))
        }

        val ditolak = bacaContoh<HitungResponse>("hitung_voucher_ditolak")
        assertNull(ditolak.kodeVoucher)
        assertNotNull(ditolak.pesanVoucher)
        assertEquals(27_640, ditolak.rincian.totalBayar)
    }

    @Test
    fun `hasil checkout`() {
        assertEquals("Paid", bacaContoh<CheckoutResponse>("checkout_poin").status)
        assertEquals("Pending", bacaContoh<CheckoutResponse>("checkout_midtrans").status)
        with(bacaContoh<CheckoutResponse>("checkout_gratis")) {
            assertEquals("Paid", status)
            assertEquals(0, totalBayar)
        }
    }

    @Test
    fun `kode pengambilan hanya ada setelah lunas`() {
        val lunas = bacaContoh<DetailTransaksiResponse>("detail_lunas")
        assertEquals("6UUQNT", lunas.kodeAmbil)
        assertFalse(lunas.menungguBayar)
        assertNull(lunas.tagihan)

        val menunggu = bacaContoh<DetailTransaksiResponse>("detail_menunggu")
        assertNull(menunggu.kodeAmbil)
        assertTrue(menunggu.menungguBayar && menunggu.bisaDibatalkan)
        assertEquals("token-contoh", menunggu.tagihan?.snapToken)
        assertEquals("kunci-klien-contoh", menunggu.tagihan?.midtrans?.clientKey)
        assertTrue(menunggu.sisaDetik!! in 86_000L..86_400L)

        val batal = bacaContoh<DetailTransaksiResponse>("detail_batal")
        assertNull(batal.kodeAmbil)
        assertNull(batal.tagihan)
        assertNotNull(batal.alasanBatal)
    }

    @Test
    fun `nomor virtual account dikirim bersama nama banknya`() {
        val detail = bacaContoh<DetailTransaksiResponse>("detail_menunggu_va")
        assertEquals("12345678901", detail.vaNumber)
        assertEquals("bca", detail.bank)
        assertEquals("bank_transfer", detail.paymentType)
        assertEquals("Roti Tawar Gandum", detail.items.single().namaProduk)
    }

    @Test
    fun `status pesanan`() {
        assertEquals("Paid", bacaContoh<StatusPesananResponse>("status_lunas").status)
        assertEquals(22_312, bacaContoh<StatusPesananResponse>("status_menunggu").totalHarga)
    }

    @Test
    fun riwayat() {
        val halaman = bacaContoh<Halaman<Transaksi>>("riwayat")
        assertFalse(halaman.adaLagi)
        assertEquals(halaman.total, halaman.isi.size)
        with(halaman.isi.first()) {
            assertEquals("Batal", statusPesanan)
            assertEquals("GAGAL", status)
            assertTrue(waktu!!.matches(Regex("""\d{4}-\d\d-\d\d \d\d:\d\d:\d\d""")))
        }
    }

    @Test
    fun `top up dan mutasi poin`() {
        val baru = bacaContoh<TopUp>("topup_baru")
        assertTrue(baru.menunggu)
        assertNotNull(baru.tagihan)

        val berhasil = bacaContoh<TopUp>("topup_berhasil")
        assertTrue(berhasil.berhasil)
        assertNull(berhasil.tagihan)
        assertNotNull(berhasil.poinSekarang)

        assertEquals(baru.id, bacaContoh<Halaman<TopUp>>("topup_daftar").isi.first().id)

        val mutasi = bacaContoh<Halaman<MutasiPoin>>("mutasi").isi
        assertEquals(50_000, mutasi.first().jumlah)
        assertTrue(mutasi.any { it.jumlah < 0 })
    }

    @Test
    fun `voucher, ulasan, dan chat`() {
        val voucher = bacaContoh<VoucherResponse>("voucher").data!!.first()
        assertEquals("DISKON10K", voucher.kodeVoucher)
        assertEquals(100, voucher.sisaKuota)

        val ulasan = bacaContoh<UlasanTokoResponse>("ulasan_toko")
        assertEquals(listOf(5, 4, 3, 2, 1), ulasan.perBintang!!.map { it.bintang })
        assertEquals("Pembeli C.", ulasan.ulasan!!.isi.single().nama)

        val chat = bacaContoh<ChatResponse>("chat")
        assertNotNull(chat.sessionId)
        assertTrue(chat.reply!!.isNotBlank())
        assertEquals(50, chat.limit!!.maksimal)
    }

    @Test
    fun `alasan penolakan server sampai ke pengguna`() {
        val pesan = listOf(
            "login_salah", "daftar_ditolak", "stok_kurang", "batal_ditolak", "ulasan_ditolak",
            "topup_ditolak", "chat_ditolak", "hapus_akun_ditolak", "sesi_berakhir", "laporan_ditolak"
        ).associateWith { PesanGalat.dariIsi(contoh(it)) }

        assertEquals("Email atau Password salah", pesan["login_salah"])
        assertEquals("Kata sandi saat ini salah.", pesan["hapus_akun_ditolak"])
        assertTrue(pesan["topup_ditolak"]!!.contains("minimal Rp 10.000"))
        assertTrue(pesan.toString(), pesan.values.none { it.isNullOrBlank() })
    }
}
