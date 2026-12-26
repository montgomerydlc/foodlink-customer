package com.example.foodlink_mobile

import android.app.Notification
import android.app.NotificationManager
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.TestListenableWorkerBuilder
import com.example.foodlink_mobile.bantuan.TesDenganServer
import com.example.foodlink_mobile.bantuan.contoh
import com.example.foodlink_mobile.bantuan.sampai
import com.example.foodlink_mobile.data.Siaran
import com.example.foodlink_mobile.notifikasi.CatatanNotifikasi
import com.example.foodlink_mobile.notifikasi.LayananPush
import com.example.foodlink_mobile.notifikasi.Notifikasi
import com.example.foodlink_mobile.notifikasi.PemeriksaNotifikasi
import com.example.foodlink_mobile.ui.components.UiState
import com.example.foodlink_mobile.ui.screens.notifikasi.NotifikasiViewModel
import com.example.foodlink_mobile.utils.Resource
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf

class NotifikasiTest : TesDenganServer() {

    private val alamat = "GET /api/notifikasi"
    private val manajer = app.getSystemService(NotificationManager::class.java)

    private val tampil: List<String?>
        get() = shadowOf(manajer).allNotifications.map { it.extras.getString(Notification.EXTRA_TITLE) }.sortedBy { it }

    /** Seperti server, yang terbaru lebih dulu. */
    private fun serverBerisi(vararg id: Int) = server.jawab(
        alamat,
        id.sortedDescending().joinToString(",", "[", "]") {
            """{"id":$it,"judul":"Kabar $it","isi":"Isi","pengirim":"FoodLink","mitra_id":null,"waktu":"26 Des 2026, 10:00"}"""
        }
    )

    private fun periksa() = runBlocking { Notifikasi.periksa(app) }

    private fun push(id: Int) = Robolectric.buildService(LayananPush::class.java).create().get().onMessageReceived(
        RemoteMessage.Builder("contoh")
            .setData(mapOf("id" to "$id", "judul" to "Kabar $id", "isi" to "Isi", "pengirim" to "FoodLink", "mitra_id" to "", "waktu" to ""))
            .build()
    )

    @Test
    fun `hanya kabar baru yang tampil dan hanya sekali`() {
        serverBerisi(1, 2)
        periksa()
        assertTrue("Kabar sebelum aplikasi dipasang tidak ditampilkan", tampil.isEmpty())

        serverBerisi(1, 2, 3)
        repeat(2) { periksa() }
        assertEquals(listOf("Kabar 3"), tampil)
        assertNull("Daftarnya sama untuk semua orang, jadi token pengguna tidak ikut dikirim", server.terakhir(alamat).token)
    }

    @Test
    fun `ponsel yang lama mati tidak dibanjiri`() {
        serverBerisi(1)
        periksa()
        serverBerisi(*(1..20).toList().toIntArray())
        periksa()
        assertEquals(listOf("Kabar 18", "Kabar 19", "Kabar 20"), tampil)
    }

    @Test
    fun `server yang tertinggal tidak menampilkan kabar lama lagi`() {
        serverBerisi(1, 2, 3)
        periksa()
        serverBerisi(1, 2)
        periksa()
        serverBerisi(1, 2, 3)
        periksa()
        assertTrue(tampil.isEmpty())
    }

    @Test
    fun `gagal memeriksa tidak mengubah catatan`() {
        server.jawab(alamat, "", kode = 500)
        periksa()
        assertNull(CatatanNotifikasi(app).diketahui)
    }

    @Test
    fun `push dan pemeriksaan berkala tidak menampilkan kabar yang sama dua kali`() {
        serverBerisi(1)
        periksa()
        push(2)
        assertEquals(listOf("Kabar 2"), tampil)
        manajer.cancelAll()

        serverBerisi(1, 2)
        periksa()
        push(2)
        assertTrue(tampil.isEmpty())
    }

    @Test
    fun `push yang datang sebelum pemeriksaan pertama tetap tampil`() {
        push(5)
        assertEquals(listOf("Kabar 5"), tampil)
        serverBerisi(4, 5)
        periksa()
        assertEquals("Kabar 4 sudah lama terbit", listOf("Kabar 5"), tampil)
    }

    @Test
    fun `kabar dari push ada di daftarnya walau jawaban server tertinggal`() {
        val daftar = { (periksa() as Resource.Success).data.map { it.id } }
        serverBerisi(1)
        periksa()
        push(2)
        push(3)
        assertEquals(listOf(3, 2, 1), daftar())

        serverBerisi(1, 2, 3)
        assertEquals("Tidak dobel setelah server menyusul", listOf(3, 2, 1), daftar())
    }

    /** Dengan intent yang sama persis, Android hanya memunculkan layar terakhir, bukan halaman Notifikasi. */
    @Test
    fun `setiap kabar yang diketuk punya intent sendiri`() {
        push(1)
        push(2)
        val (satu, dua) = shadowOf(manajer).allNotifications.map { shadowOf(it.contentIntent).savedIntent }
        assertFalse(satu.filterEquals(dua))
        assertEquals(satu.component, dua.component)
    }

    @Test
    fun `setelah keluar dari akun tidak ada kabar lagi`() {
        val jadwal = { WorkManager.getInstance(app).getWorkInfosForUniqueWork("periksa-notifikasi").get().map { it.state } }
        Notifikasi.nyalakan(app)
        Notifikasi.nyalakan(app)
        assertEquals(listOf(WorkInfo.State.ENQUEUED), jadwal())

        session.logout()
        push(6)
        runBlocking { TestListenableWorkerBuilder<PemeriksaNotifikasi>(app).build().doWork() }

        assertTrue(tampil.isEmpty())
        assertEquals(0, server.jumlah(alamat))
        assertEquals(listOf(WorkInfo.State.CANCELLED), jadwal())
    }

    @Test
    fun `yang belum dibaca ditandai sekali saja`() {
        server.jawab(alamat, contoh("notifikasi"))
        val pertama = NotifikasiViewModel(app)
        sampai { pertama.baru.value.size == 2 }

        // Tetap ditandai selama halamannya terbuka.
        pertama.muat()
        sampai { server.jumlah(alamat) == 2 }
        assertEquals(setOf(1, 2), pertama.baru.value)

        val kedua = NotifikasiViewModel(app)
        sampai { kedua.state.value is UiState.Success }
        assertTrue(kedua.baru.value.isEmpty())
    }

    @Test
    fun `kabar yang terbaca di halamannya tidak ikut muncul di panel`() {
        serverBerisi(1)
        periksa()
        serverBerisi(1, 2)
        val halaman = NotifikasiViewModel(app)
        sampai { halaman.state.value is UiState.Success }
        periksa()
        assertTrue(tampil.isEmpty())
    }

    @Test
    fun `isi push dari server`() {
        val lengkap = mapOf(
            "id" to "7", "judul" to "Roti", "isi" to "Tersisa sedikit", "pengirim" to "Dapur Contoh",
            "mitra_id" to "1", "waktu" to "26 Des 2026, 16:51"
        )
        assertEquals(Siaran(7, "Roti", "Tersisa sedikit", "Dapur Contoh", 1, "26 Des 2026, 16:51"), LayananPush.keSiaran(lengkap))
        assertNull(LayananPush.keSiaran(lengkap + ("mitra_id" to ""))!!.mitraId)
        assertNull(LayananPush.keSiaran(mapOf("judul" to "Tanpa id")))
    }
}
