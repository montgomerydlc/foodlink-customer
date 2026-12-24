package com.example.foodlink_mobile

import android.content.Intent
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.api.keluar
import com.example.foodlink_mobile.bantuan.TesDenganServer
import com.example.foodlink_mobile.bantuan.contoh
import com.example.foodlink_mobile.bantuan.sampai
import com.example.foodlink_mobile.utils.PesanGalat
import com.example.foodlink_mobile.utils.Resource
import com.example.foodlink_mobile.utils.ambil
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf

class SesiTest : TesDenganServer() {

    private fun layarBerikutnya(): Intent? = shadowOf(app).nextStartedActivity

    private fun ambilProfil() = runBlocking { ApiClient.instance.getProfile(session.bearer()).ambil() }

    @Test
    fun `sesi berakhir mengembalikan pengguna ke halaman masuk`() {
        server.jawab("GET /api/profile", contoh("sesi_berakhir"), kode = 401)

        assertEquals(401, (ambilProfil() as Resource.Error).code)
        sampai { !session.isLogin() }

        val intent = layarBerikutnya()!!
        assertEquals(LoginActivity2::class.java.name, intent.component!!.className)
        assertTrue(intent.flags and Intent.FLAG_ACTIVITY_CLEAR_TASK != 0)
        assertTrue(intent.extras!!.keySet().any { intent.getStringExtra(it) == PesanGalat.SESI_BERAKHIR })
    }

    @Test
    fun `akun diblokir dikeluarkan beserta alasannya`() {
        server.jawab("GET /api/profile", """{"success":false,"message":"Akun Anda diblokir: penipuan"}""", kode = 403)

        ambilProfil()
        sampai { !session.isLogin() }
        val intent = layarBerikutnya()!!
        assertTrue(intent.extras!!.keySet().any { intent.getStringExtra(it) == "Akun Anda diblokir: penipuan" })
    }

    @Test
    fun `penyaring jaringan yang menjawab 403 tidak mengeluarkan pengguna`() {
        server.jawab("GET /api/profile", "<html>Forbidden</html>", kode = 403)

        ambilProfil()
        repeat(5) { sampai { true } }
        assertTrue(session.isLogin())
        assertNull(layarBerikutnya())
    }

    @Test
    fun `jawaban terlambat dari sesi lama tidak mengeluarkan sesi baru`() {
        server.jawab("GET /api/profile", contoh("sesi_berakhir"), kode = 401)

        runBlocking { ApiClient.instance.getProfile("Bearer token-lama").ambil() }
        repeat(5) { sampai { true } }
        assertTrue(session.isLogin())
    }

    @Test
    fun `layar yang perlu login tidak bisa dibuka setelah sesi berakhir`() {
        session.logout()
        val layar = Robolectric.buildActivity(AccountSettingsActivity::class.java).create().start().get()
        assertEquals(LoginActivity2::class.java.name, shadowOf(layar).nextStartedActivity.component!!.className)
    }

    @Test
    fun `mengetuk ikon saat aplikasi masih terbuka kembali ke layar terakhir`() {
        val ikon = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        fun buka(diAtasLayarLain: Boolean) = Robolectric.buildActivity(LoginActivity::class.java, ikon)
            .also { shadowOf(it.get()).setIsTaskRoot(!diAtasLayarLain) }.create().get()

        val diAtas = buka(diAtasLayarLain = true)
        assertTrue(diAtas.isFinishing)
        assertNull(shadowOf(diAtas).nextStartedActivity)

        val baru = shadowOf(buka(diAtasLayarLain = false)).nextStartedActivity
        assertEquals(DashboardActivity::class.java.name, baru.component!!.className)
    }

    @Test
    fun `keluar mencabut token di server`() {
        server.jawab("POST /api/logout", contoh("keluar"))

        session.keluar()

        assertFalse(session.isLogin())
        assertNull(session.getToken())
        sampai { server.jumlah("POST /api/logout") == 1 }
        assertEquals("Bearer token-contoh", server.terakhir("POST /api/logout").token)
    }

    @Test
    fun `sesi dari versi aplikasi lama tetap terbaca`() {
        app.getSharedPreferences("foodlink_session", 0).edit()
            .putString("jenis_kelamin", "-").putString("nomor_telepon", "-").commit()
        assertNull(session.getGender())
        assertNull(session.getPhone())
    }

    @Test
    fun `checkout tidak terkirim dua kali saat sambungan putus`() {
        server.jawab("GET /api/profile", contoh("profil"))
        ambilProfil() // Sambungan yang sudah terbuka inilah yang dulu dipakai ulang lalu dicoba lagi.
        server.putuskan("POST /api/logout")

        val hasil = runBlocking { ApiClient.instance.logout(session.bearer()).ambil() } as Resource.Error

        assertEquals(PesanGalat.TANPA_KONEKSI, hasil.message)
        assertNull(hasil.code)
        assertEquals(1, server.jumlah("POST /api/logout"))
    }
}
