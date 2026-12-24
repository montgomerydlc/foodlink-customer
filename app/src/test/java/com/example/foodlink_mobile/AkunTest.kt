package com.example.foodlink_mobile

import com.example.foodlink_mobile.bantuan.TesDenganServer
import com.example.foodlink_mobile.bantuan.contoh
import com.example.foodlink_mobile.bantuan.sampai
import com.example.foodlink_mobile.ui.screens.akun.AkunViewModel
import com.example.foodlink_mobile.ui.screens.auth.AuthViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AkunTest : TesDenganServer() {

    private val masuk = "POST /api/login"
    private val daftar = "POST /api/register"
    private val ubahProfil = "PUT /api/profile/update"
    private val hapusAkun = "POST /api/profile/hapus"

    // ------------------------------------------------------------------ MASUK

    @Test
    fun `masuk menyimpan seluruh data profil`() {
        session.logout()
        server.jawab(masuk, contoh("login"))
        val vm = AuthViewModel(app)

        vm.ubahEmailMasuk(" pembeli@contoh.test ")
        vm.ubahPasswordMasuk(" sandi berspasi ")
        vm.kirimMasuk()
        sampai { vm.sudahMasuk.value }

        assertTrue(session.isLogin())
        assertEquals("081200000001", session.getPhone())
        assertEquals(
            "Kata sandi harus dikirim persis seperti yang diketik",
            "email=pembeli@contoh.test&password= sandi berspasi ",
            server.terakhir(masuk).isi
        )
    }

    @Test
    fun `sandi salah menampilkan pesan server dan tidak dianggap sesi berakhir`() {
        session.logout()
        server.jawab(masuk, contoh("login_salah"), kode = 401)
        val vm = AuthViewModel(app)

        vm.ubahEmailMasuk("a@b.test")
        vm.ubahPasswordMasuk("salah")
        repeat(3) { vm.kirimMasuk() }
        sampai { vm.galat.value != null }

        assertEquals("Email atau Password salah", vm.galat.value)
        assertFalse(vm.sudahMasuk.value || session.isLogin())
        assertEquals("Ketukan beruntun hanya mengirim satu permintaan", 1, server.jumlah(masuk))
    }

    // ----------------------------------------------------------------- DAFTAR

    private fun AuthViewModel.isiDaftar() {
        ubahNamaDaftar("Budi"); ubahEmailDaftar("budi@contoh.test")
        ubahPasswordDaftar("rahasia123"); ubahKonfirmasiDaftar("rahasia123")
    }

    @Test
    fun `pendaftar langsung masuk`() {
        session.logout()
        server.jawab(daftar, contoh("login"), kode = 201)
        val vm = AuthViewModel(app)
        vm.isiDaftar()
        vm.kirimDaftar()
        sampai { vm.sudahMasuk.value }

        assertTrue(session.isLogin())
        with(server.terakhir(daftar).isi) {
            assertFalse("Data opsional yang kosong tidak dikirim", contains("nomor_telepon") || contains("jenis_kelamin"))
        }
    }

    @Test
    fun `telepon dan jenis kelamin ikut terkirim bila diisi`() {
        server.jawab(daftar, contoh("daftar_ditolak"), kode = 422)
        val vm = AuthViewModel(app)
        vm.isiDaftar()
        vm.ubahTeleponDaftar("0812 "); vm.ubahGenderDaftar("Perempuan")
        vm.kirimDaftar()
        sampai { vm.galat.value != null }

        assertTrue(server.terakhir(daftar).isi.contains("nomor_telepon=0812&jenis_kelamin=Perempuan"))
        vm.ubahGenderDaftar("Perempuan")
        assertEquals("Mengetuk pilihan yang sama membatalkannya", "", vm.daftar.value.gender)
    }

    @Test
    fun `isian yang salah ditandai tanpa bertanya ke server`() {
        val vm = AuthViewModel(app)
        vm.ubahPasswordDaftar("pendek"); vm.ubahKonfirmasiDaftar("beda")
        vm.kirimDaftar()

        with(vm.daftar.value) {
            listOf(galatNama, galatEmail, galatPassword, galatKonfirmasi).forEach { assertNotNull(it) }
        }
        assertEquals(0, server.jumlah(daftar))
    }

    @Test
    fun `lupa kata sandi`() {
        server.jawab("POST /api/forgot-password", """{"message":"Tautan sudah kami kirim."}""")
        val vm = AuthViewModel(app)
        vm.kirimLupaSandi()
        assertNotNull(vm.lupaSandi.value.galatEmail)

        vm.ubahEmailLupaSandi("budi@contoh.test")
        vm.kirimLupaSandi()
        sampai { vm.lupaSandi.value.terkirim != null }
        assertEquals("Tautan sudah kami kirim.", vm.lupaSandi.value.terkirim)
    }

    // ----------------------------------------------------------------- PROFIL

    @Test
    fun `ganti nama tidak meminta kata sandi`() {
        server.jawab(ubahProfil, contoh("profil"))
        val vm = AkunViewModel(app)
        vm.ubahNama("Nama Baru")
        assertFalse(vm.form.value.perluSandiSaatIni)
        vm.simpan()
        sampai { vm.aksi.value is AkunViewModel.Aksi.Tersimpan }

        val isi = server.terakhir(ubahProfil).isi
        assertTrue(isi.contains("nama_lengkap=Nama Baru"))
        assertFalse(isi, isi.contains("password"))
        assertEquals("Data dari server yang dipakai", "Pembeli Contoh", session.getNama())
    }

    @Test
    fun `ganti email atau kata sandi harus menyertakan kata sandi lama`() {
        server.jawab(ubahProfil, contoh("profil"))
        val vm = AkunViewModel(app)
        vm.ubahEmail("PEMBELI@contoh.test")
        assertFalse("Hanya beda huruf besar", vm.form.value.perluSandiSaatIni)

        vm.ubahEmail("baru@contoh.test"); vm.ubahPassword("sandi baru ")
        vm.simpan()
        assertNotNull(vm.form.value.galatSandiSaatIni)
        assertEquals(0, server.jumlah(ubahProfil))

        vm.ubahSandiSaatIni("sandi lama")
        vm.simpan()
        sampai { vm.aksi.value != null }
        assertTrue(
            server.terakhir(ubahProfil).isi
                .endsWith("current_password=sandi lama&password=sandi baru &password_confirmation=sandi baru ")
        )
    }

    // ------------------------------------------------------------- HAPUS AKUN

    @Test
    fun `hapus akun memakai kata sandi`() {
        server.jawab(hapusAkun, contoh("hapus_akun_ditolak"), kode = 422)
        val vm = AkunViewModel(app)
        vm.mintaHapusAkun()
        vm.konfirmasiHapusAkun()
        assertEquals("Password wajib diisi", vm.hapusAkun.value?.galat)
        assertEquals(0, server.jumlah(hapusAkun))

        vm.ubahSandiHapusAkun("salah")
        repeat(2) { vm.konfirmasiHapusAkun() }
        sampai { vm.hapusAkun.value?.galat != null }
        assertEquals("Kata sandi saat ini salah.", vm.hapusAkun.value?.galat)
        assertEquals(1, server.jumlah(hapusAkun))
        assertTrue(session.isLogin())

        server.jawab(hapusAkun, """{"message":"Akun Anda sudah dihapus."}""")
        vm.ubahSandiHapusAkun("benar")
        vm.konfirmasiHapusAkun()
        sampai { vm.aksi.value != null }
        assertEquals(AkunViewModel.Aksi.KeLogin("Akun Anda sudah dihapus."), vm.aksi.value)
        assertFalse(session.isLogin())
        assertNull(vm.hapusAkun.value)
    }
}
