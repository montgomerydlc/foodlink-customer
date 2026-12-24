package com.example.foodlink_mobile

import com.example.foodlink_mobile.bantuan.TesDenganServer
import com.example.foodlink_mobile.bantuan.contoh
import com.example.foodlink_mobile.bantuan.sampai
import com.example.foodlink_mobile.ui.screens.chat.AiChatViewModel
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatTest : TesDenganServer() {

    private val alamat = "POST /api/chat"

    private fun AiChatViewModel.kirimTeks(teks: String) {
        ubahDraf(teks)
        kirim()
        sampai { !sedangMengetik.value }
    }

    @Test
    fun `percakapan dilanjutkan memakai nomor sesi dari server`() {
        server.jawab(alamat, contoh("chat"))
        val vm = AiChatViewModel(app)
        vm.kirimTeks(" Hitung hpp ")
        assertEquals("""{"message":"Hitung hpp"}""", server.terakhir(alamat).isi)
        assertEquals("Bearer token-contoh", server.terakhir(alamat).token)

        vm.kirimTeks("Lanjut")
        val jawaban = JSONObject(contoh("chat"))
        assertEquals(jawaban.getInt("session_id"), JSONObject(server.terakhir(alamat).isi).getInt("session_id"))
        assertEquals(jawaban.getJSONObject("limit").getInt("remaining"), vm.sisaPesan.value)
        assertEquals(listOf("assistant", "user", "assistant", "user", "assistant"), vm.pesan.value.map { it.role })
        assertFalse(vm.pesan.value.last().content.contains("```"))
    }

    @Test
    fun `alasan gagal ditampilkan dan pesannya bisa langsung dikirim ulang`() {
        server.jawab(alamat, """{"success":false,"reply":"Jatah habis.","message":"Jatah habis."}""", kode = 429)
        val vm = AiChatViewModel(app)
        vm.kirimTeks("Halo")

        assertEquals("system", vm.pesan.value.last().role)
        assertEquals("Jatah habis.", vm.pesan.value.last().content)
        assertEquals("Halo", vm.draf.value)
    }

    @Test
    fun `pesan kosong atau terlalu panjang tidak dikirim`() {
        val vm = AiChatViewModel(app)
        listOf("   ", "a".repeat(AiChatViewModel.MAKS_KARAKTER + 1)).forEach { vm.kirimTeks(it) }
        assertEquals(0, server.jumlah(alamat))
        assertEquals(1, vm.pesan.value.size)
        assertTrue("Tulisannya tidak boleh hilang", vm.draf.value.length > AiChatViewModel.MAKS_KARAKTER)
    }
}
