package com.example.foodlink_mobile

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.foodlink_mobile.ui.screens.sukses.SuksesScreen
import com.example.foodlink_mobile.ui.theme.FoodLinkTheme
import com.example.foodlink_mobile.utils.Formatters

/**
 * Halaman sukses — sekarang layar Compose.
 *
 * MENGGANTIKAN: activity_success.xml (via ViewBinding).
 *
 * KONTRAK INTENT DIPERTAHANKAN PERSIS:
 * masuk TOTAL (Int), TRX_ID (String), DATE (String) — dikirim PaymentActivity
 * dan DetailTransaksiActivity.
 *
 * TOMBOL BAGIKAN SEKARANG BEKERJA:
 * btnBagikan lama punya setOnClickListener dengan badan kosong
 * (SuccessActivity.kt:38-40) — tombol yang terlihat aktif tapi tidak melakukan
 * apa pun. Sekarang membuka lembar berbagi sistem berisi ringkasan transaksi.
 */
class SuccessActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val total = intent.getIntExtra("TOTAL", 0)
        val trxId = intent.getStringExtra("TRX_ID") ?: "-"
        val tanggal = intent.getStringExtra("DATE") ?: "-"

        /**
         * Tombol back perangkat diarahkan ke beranda, bukan kembali ke layar
         * pembayaran. Jalur dari PaymentActivity memakai CLEAR_TASK sehingga
         * aman, tapi jalur dari DetailTransaksiActivity memakai CLEAR_TOP —
         * tanpa ini, back bisa mendarat di layar transaksi yang sudah selesai.
         *
         * Memakai OnBackPressedDispatcher, bukan override onBackPressed():
         * onBackPressed() sudah deprecated sejak API 33 dan tidak ikut jalur
         * predictive back Android 14+. Dispatcher adalah API yang didukung.
         */
        onBackPressedDispatcher.addCallback(this) { keBeranda() }

        setContent {
            FoodLinkTheme {
                SuksesScreen(
                    total = total,
                    kodeTransaksi = trxId,
                    tanggal = tanggal,
                    onKembali = { keBeranda() },
                    onBagikan = { bagikan(total, trxId, tanggal) }
                )
            }
        }
    }

    private fun keBeranda() {
        val intent = Intent(this, DashboardActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
        startActivity(intent)
        finish()
    }

    private fun bagikan(total: Int, trxId: String, tanggal: String) {
        val teks = buildString {
            appendLine("Pembayaran FoodLink berhasil!")
            appendLine("Total: ${Formatters.rupiah(total)}")
            appendLine("ID Transaksi: $trxId")
            append("Tanggal: $tanggal")
        }
        val kirim = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, teks)
        }
        startActivity(Intent.createChooser(kirim, "Bagikan bukti transaksi"))
    }
}
