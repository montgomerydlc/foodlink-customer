package com.example.foodlink_mobile

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.app.TaskStackBuilder
import com.example.foodlink_mobile.ui.screens.sukses.SuksesScreen
import com.example.foodlink_mobile.ui.theme.FoodLinkTheme
import com.example.foodlink_mobile.utils.Formatters
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Halaman sukses. Hanya dibuka setelah server menyatakan pesanannya lunas. */
class SuccessActivity : AppCompatActivity(), PerluLogin {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val total = intent.getIntExtra(EXTRA_TOTAL, 0)
        val kode = intent.getStringExtra(EXTRA_KODE).orEmpty()
        val tanggal = intent.getStringExtra(EXTRA_TANGGAL).orEmpty()

        // Tombol back diarahkan ke beranda, bukan kembali ke pesanan yang sudah selesai dibayar.
        onBackPressedDispatcher.addCallback(this) { keBeranda() }

        setContent {
            FoodLinkTheme {
                SuksesScreen(
                    total = total,
                    kodeTransaksi = kode,
                    tanggal = tanggal,
                    onLihatPesanan = { keDetailPesanan(kode) },
                    onKembali = { keBeranda() },
                    onBagikan = { bagikan(total, kode, tanggal) }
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

    /** Beranda ikut disiapkan di bawahnya, supaya tombol back dari detail tidak menutup aplikasi. */
    private fun keDetailPesanan(kode: String) {
        TaskStackBuilder.create(this)
            .addNextIntent(Intent(this, DashboardActivity::class.java))
            .addNextIntent(DetailTransaksiActivity.intent(this, kode))
            .startActivities()
        finish()
    }

    private fun bagikan(total: Int, kode: String, tanggal: String) {
        val teks = buildString {
            appendLine("Pembayaran FoodLink berhasil!")
            appendLine("Total: ${Formatters.rupiah(total)}")
            appendLine("ID Transaksi: $kode")
            append("Tanggal: $tanggal")
        }
        val kirim = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, teks)
        }
        startActivity(Intent.createChooser(kirim, "Bagikan bukti transaksi"))
    }

    companion object {
        private const val EXTRA_TOTAL = "TOTAL"
        private const val EXTRA_KODE = "TRX_ID"
        private const val EXTRA_TANGGAL = "DATE"

        /** Layar belanja sebelumnya ikut ditutup supaya keranjang yang sudah dibayar tidak terbuka lagi. */
        fun intent(context: Context, kodeTransaksi: String, totalBayar: Int): Intent {
            val tanggal = SimpleDateFormat("dd MMM yyyy - HH.mm", Locale.forLanguageTag("id-ID")).format(Date())
            return Intent(context, SuccessActivity::class.java)
                .putExtra(EXTRA_TOTAL, totalBayar)
                .putExtra(EXTRA_KODE, kodeTransaksi)
                .putExtra(EXTRA_TANGGAL, tanggal)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        }
    }
}
