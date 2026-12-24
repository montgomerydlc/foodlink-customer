package com.example.foodlink_mobile

import com.example.foodlink_mobile.utils.PesanGalat
import com.google.gson.JsonSyntaxException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.EOFException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLHandshakeException

class PesanGalatTest {

    @Test
    fun `kegagalan teknis diterjemahkan tanpa rinciannya`() {
        assertEquals(PesanGalat.TANPA_KONEKSI, PesanGalat.dari(UnknownHostException("www.foodlinkmeal.xyz")))
        assertEquals(PesanGalat.TERLALU_LAMA, PesanGalat.dari(SocketTimeoutException("timeout")))
        assertEquals(PesanGalat.JARINGAN_TIDAK_AMAN, PesanGalat.dari(SSLHandshakeException("chain")))
        assertEquals(PesanGalat.UMUM, PesanGalat.dari(JsonSyntaxException("Expected BEGIN_OBJECT")))
        assertEquals(PesanGalat.UMUM, PesanGalat.dari(EOFException()))
        assertEquals(PesanGalat.UMUM, PesanGalat.dari(NullPointerException("x")))
    }

    @Test
    fun `pesan server dipakai apa adanya, isi lain diabaikan`() {
        assertEquals("Email wajib.", PesanGalat.dariIsi("""{"message":"Data salah","errors":{"email":["Email wajib."]}}"""))
        assertEquals("Stok habis", PesanGalat.dariIsi("""{"success":false,"message":"Stok habis"}"""))
        listOf(null, "", "<html>504</html>", "[]", "null", """{"message":""}""", """{"message":null}""", """{"error":{"code":"502"}}""")
            .forEach { assertNull(it, PesanGalat.dariIsi(it)) }
    }
}
