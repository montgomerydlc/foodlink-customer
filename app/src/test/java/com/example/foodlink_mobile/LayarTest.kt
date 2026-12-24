package com.example.foodlink_mobile

import android.app.Activity
import android.content.Intent
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.bantuan.TesDenganServer
import com.example.foodlink_mobile.bantuan.contoh
import com.example.foodlink_mobile.data.Produk
import com.example.foodlink_mobile.ui.flashsale.FlashSaleActivity
import com.google.gson.reflect.TypeToken
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** Membuka setiap layar dengan jawaban asli server, supaya layar yang kosong atau menutup aplikasi ketahuan. */
class LayarTest : TesDenganServer() {

    @get:Rule(order = 1)
    val compose = createEmptyComposeRule()

    @Before
    fun siapkanJawaban() = mapOf(
        "profile" to "profil",
        "mitra" to "mitra",
        "mitra/1/produk" to "produk_toko",
        "mitra/1/ulasan" to "ulasan_toko",
        "produk/flashsale" to "flashsale",
        "produk/donasi" to "donasi",
        "vouchers" to "voucher",
        "transaksi/history" to "riwayat",
        "transaksi/LUNAS" to "detail_lunas",
        "transaksi/BATAL" to "detail_batal",
        "transaksi/MENUNGGU" to "detail_menunggu_va",
        "transaksi/MENUNGGU/status" to "status_menunggu",
        "wallet/topup" to "topup_daftar",
        "wallet/mutasi" to "mutasi"
    ).forEach { (alamat, isi) -> server.jawab("GET /api/$alamat", contoh(isi)) }

    private fun tunggu(vararg teks: String) = teks.forEach { dicari ->
        compose.waitUntil("Teks \"$dicari\" tidak tampil", 10_000) {
            compose.onAllNodesWithText(dicari, substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun buka(intent: Intent, vararg teks: String, lalu: () -> Unit = {}) {
        ActivityScenario.launch<Activity>(intent).use {
            tunggu(*teks)
            lalu()
        }
    }

    private fun intent(layar: Class<*>) = Intent(app, layar)

    @Test
    fun `beranda, riwayat, dan profil`() = buka(intent(DashboardActivity::class.java), "Top Up", "950.430") {
        compose.onNodeWithText("History").performClick()
        tunggu("Riwayat Transaksi", "24 Des 2026, 03.15")
        compose.onNodeWithText("Profile").performClick()
        tunggu("Pembeli Contoh")
    }

    @Test
    fun belanja() {
        buka(intent(ShopListActivity::class.java), "Dapur Contoh", "5,0")
        buka(UlasanTokoActivity.intent(app, 1, "Dapur Contoh"), "Pembeli C.")
        buka(intent(FlashSaleActivity::class.java), "Kopi Susu", "Rp 10.000")
        buka(intent(DonationProductActivity::class.java), "Donat Hari Ini", "Gratis")
        buka(intent(VoucherActivity::class.java), "DISKON10K", "Sisa kuota: 100")
        buka(ShopDetailActivity.intent(app, 1, "Dapur Contoh", "FOODLINK20"), "FOODLINK20", "26 Des 21.00")
    }

    @Test
    fun pembayaran() {
        val produk: List<Produk> =
            ApiClient.gson.fromJson(contoh("produk_toko"), object : TypeToken<List<Produk>>() {}.type)
        val intent = PaymentActivity.intent(app, listOf(produk.last() to 2), "FOODLINK20")

        buka(intent, "Terjadi gangguan", "Coba lagi") {
            server.jawab("POST /api/transaksi/hitung", contoh("hitung"))
            compose.onNodeWithText("Coba lagi").performScrollTo().performClick()
            tunggu("-Rp 4.800", "Rp 2.112", "Rp 22.312")
        }
    }

    @Test
    fun pesanan() {
        buka(DetailTransaksiActivity.intent(app, "LUNAS"), "PEMBAYARAN SUKSES", "6UUQNT", "Tunjukkan kode ini")
        buka(DetailTransaksiActivity.intent(app, "BATAL"), "DIBATALKAN", "Dibatalkan oleh pembeli.")
        buka(DetailTransaksiActivity.intent(app, "MENUNGGU"), "BCA Virtual Account", "12345678901", "Bayar Sekarang")
        buka(DetailTransaksiActivity.intent(app, "SALAH"), "Terjadi gangguan", "Coba lagi")
        buka(SuccessActivity.intent(app, "FL-1", 22_312), "Pembayaran Berhasil", "Rp 22.312")
        buka(intent(RatingReviewActivity::class.java), "Roti Tawar Gandum")
        buka(RatingReviewActivity.intent(app, "LUNAS", "Dapur Contoh"), "Dapur Contoh", "Kirim Ulasan")
    }

    @Test
    fun `poin dan chat`() {
        buka(intent(TopUpActivity::class.java), "950.430", "50.000")
        buka(intent(AiChatActivity::class.java), "FoodLink AI Assistant")
    }

    @Test
    fun akun() {
        buka(intent(AccountSettingsActivity::class.java), "pembeli@contoh.test", "081200000001")
        buka(intent(EditProfileActivity::class.java), "Pembeli Contoh", "Simpan Perubahan")
        buka(intent(CustomerServiceActivity::class.java), "WhatsApp", "FoodLink AI Assistant")
        buka(intent(PrivacyPolicyActivity::class.java), "Informasi Pribadi")
        buka(intent(SecurityActivity::class.java), "Ubah Kata Sandi") {
            compose.onNodeWithText("Hapus Akun Permanen").performClick()
            compose.onNode(hasSetTextAction()).assertExists("Hapus akun harus meminta password")
        }
    }

    @Test
    fun `sebelum masuk`() {
        session.logout()
        buka(intent(LoginActivity::class.java), "Selamat Datang")
        buka(LoginActivity2.intentMasukUlang(app, "Sesi berakhir"), "Sesi berakhir", "Lupa password?")
        buka(intent(RegisterActivity::class.java), "Nomor Telepon (opsional)")
        buka(intent(LupaSandiActivity::class.java), "Kirim Tautan")
    }
}
