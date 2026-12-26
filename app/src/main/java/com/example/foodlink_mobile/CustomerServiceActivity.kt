package com.example.foodlink_mobile

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.remember
import com.example.foodlink_mobile.ui.screens.bantuan.BantuanActions
import com.example.foodlink_mobile.ui.screens.bantuan.CustomerServiceScreen
import com.example.foodlink_mobile.ui.theme.FoodLinkTheme
import com.example.foodlink_mobile.utils.SessionManager
import com.example.foodlink_mobile.utils.finishSmooth
import com.example.foodlink_mobile.utils.startActivityModal

/**
 * Pusat Bantuan — sekarang Compose.
 *
 * MENGGANTIKAN: activity_customer_service.xml.
 *
 * Layar ini juga bisa dibuka sebelum masuk, dari halaman Selamat Datang dan Masuk.
 *
 * PERILAKU YANG DIPERTAHANKAN (nomor, alamat, dan intent sama persis):
 * - WhatsApp ke 6283844092580 dengan teks pembuka yang sama.
 * - Email ke foodlinkmeal@gmail.com lewat createChooser, dengan penanganan
 *   kalau tidak ada aplikasi email terpasang.
 * - Tombol asisten membuka AiChatActivity.
 *
 * YANG DIPERBAIKI: WhatsApp juga diberi penanganan kalau aplikasinya tidak ada.
 * Versi lama langsung startActivity tanpa try — di perangkat tanpa WhatsApp DAN
 * tanpa browser, itu ActivityNotFoundException yang menutup aplikasi.
 */
class CustomerServiceActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            FoodLinkTheme {
                val actions = remember {
                    BantuanActions(
                        kembali = { finishSmooth() },
                        bukaWhatsApp = { bukaWhatsApp() },
                        bukaEmail = { bukaEmail() },
                        bukaAsisten = {
                            startActivityModal(
                                Intent(this@CustomerServiceActivity, AiChatActivity::class.java)
                            )
                        }
                    )
                }
                CustomerServiceScreen(
                    actions = actions,
                    asistenTersedia = remember { SessionManager(this).isLogin() }
                )
            }
        }
    }

    private fun bukaWhatsApp() {
        val nomor = "6283844092580"
        val url = "https://api.whatsapp.com/send?phone=$nomor" +
            "&text=" + Uri.encode("Halo FoodLink, saya butuh bantuan.")
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: Exception) {
            Toast.makeText(this, "Tidak ada aplikasi untuk membuka WhatsApp", Toast.LENGTH_SHORT)
                .show()
        }
    }

    private fun bukaEmail() {
        val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:foodlinkmeal@gmail.com")
            putExtra(Intent.EXTRA_SUBJECT, "Bantuan Aplikasi FoodLink")
        }
        try {
            startActivity(Intent.createChooser(emailIntent, "Pilih Aplikasi Email"))
        } catch (e: Exception) {
            Toast.makeText(this, "Tidak ada aplikasi email yang terpasang", Toast.LENGTH_SHORT)
                .show()
        }
    }
}
