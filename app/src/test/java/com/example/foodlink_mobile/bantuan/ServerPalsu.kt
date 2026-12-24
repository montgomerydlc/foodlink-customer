package com.example.foodlink_mobile.bantuan

import android.os.Looper
import com.example.foodlink_mobile.api.ApiClient
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import okhttp3.mockwebserver.SocketPolicy
import org.junit.rules.ExternalResource
import org.robolectric.Shadows.shadowOf
import java.net.URLDecoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

/** Jawaban asli server FoodLink yang disimpan di src/test/resources/server. */
fun contoh(nama: String): String =
    requireNotNull(ServerPalsu::class.java.getResource("/server/$nama.json")) { "Tidak ada contoh $nama" }.readText()

/** Menggantikan server FoodLink selama tes. Alamat yang belum diatur dijawab 500. */
class ServerPalsu : ExternalResource() {

    /** @property isi isi permintaan, dengan kolom formulir yang sudah didekode */
    data class Permintaan(val alamat: String, val query: String, val isi: String, val token: String?)

    private val server = MockWebServer()
    private val jawaban = ConcurrentHashMap<String, MockResponse>()
    val permintaan = CopyOnWriteArrayList<Permintaan>()

    /** @param alamat misalnya "GET /api/profile"; jawabannya dipakai sampai diganti */
    fun jawab(alamat: String, isi: String, kode: Int = 200) {
        jawaban[alamat] = MockResponse().setResponseCode(kode).setBody(isi)
    }

    /** Permintaannya sampai di server, tetapi sambungannya putus sebelum dijawab. */
    fun putuskan(alamat: String) {
        jawaban[alamat] = MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AFTER_REQUEST)
    }

    fun jumlah(alamat: String): Int = permintaan.count { it.alamat == alamat }

    fun terakhir(alamat: String): Permintaan = permintaan.last { it.alamat == alamat }

    override fun before() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val url = request.requestUrl!!
                val alamat = "${request.method} ${url.encodedPath}"
                val formulir = request.getHeader("Content-Type").orEmpty().contains("form-urlencoded")
                val isi = request.body.readUtf8().let { if (formulir) URLDecoder.decode(it, "UTF-8") else it }

                permintaan += Permintaan(alamat, url.query.orEmpty(), isi, request.getHeader("Authorization"))
                return jawaban["$alamat?${url.query}"] ?: jawaban[alamat] ?: MockResponse().setResponseCode(500)
            }
        }
        server.start()
        ApiClient.instance = ApiClient.buat(server.url("/").toString())
    }

    override fun after() {
        server.shutdown()
        ApiClient.instance = ApiClient.buat(ApiClient.BASE_URL)
    }
}

/** Menunggu jawaban server palsu sampai di ViewModel, sambil menjalankan antrean layar utama. */
fun sampai(kondisi: () -> Boolean) {
    val batas = System.nanoTime() + 10_000_000_000
    while (true) {
        shadowOf(Looper.getMainLooper()).idle()
        if (kondisi()) return
        check(System.nanoTime() < batas) { "Terlalu lama menunggu" }
        Thread.sleep(5)
    }
}
