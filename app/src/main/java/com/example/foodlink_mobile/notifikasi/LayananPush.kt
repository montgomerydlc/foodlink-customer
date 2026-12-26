package com.example.foodlink_mobile.notifikasi

import android.annotation.SuppressLint
import com.example.foodlink_mobile.data.Siaran
import com.example.foodlink_mobile.utils.SessionManager
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/** Menerima notifikasi yang dikirim server lewat Firebase. */
@SuppressLint("MissingFirebaseInstanceTokenRefresh") // Kirimannya lewat topik, jadi server tidak menyimpan token.
class LayananPush : FirebaseMessagingService() {

    override fun onMessageReceived(pesan: RemoteMessage) {
        val siaran = keSiaran(pesan.data) ?: return
        if (SessionManager(this).isLogin()) Notifikasi.terima(this, siaran)
    }

    companion object {
        /** Semua nilai dari Firebase berupa teks. Yang kosong berarti null di server. */
        fun keSiaran(data: Map<String, String>): Siaran? {
            return Siaran(
                id = data["id"]?.toIntOrNull() ?: return null,
                judul = data["judul"] ?: return null,
                isi = data["isi"].orEmpty(),
                pengirim = data["pengirim"]?.ifEmpty { null },
                mitraId = data["mitra_id"]?.toIntOrNull(),
                waktu = data["waktu"]?.ifEmpty { null }
            )
        }
    }
}
