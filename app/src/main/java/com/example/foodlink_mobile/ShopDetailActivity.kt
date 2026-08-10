package com.example.foodlink_mobile

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.foodlink_mobile.ui.screens.shopdetail.ShopDetailScreen
import com.example.foodlink_mobile.ui.screens.shopdetail.ShopDetailViewModel
import com.example.foodlink_mobile.ui.theme.FoodLinkTheme
import com.example.foodlink_mobile.utils.finishSmooth

/**
 * Detail Toko — sekarang layar Compose.
 *
 * Ekstra intent dipertahankan PERSIS dari ShopDetailActivity lama:
 * MITRA_ID dan MITRA_NAME. Jadi setiap caller yang mengirim intent ke sini
 * (ShopList, FlashSale, Donation, Home) tetap berfungsi tanpa perubahan.
 *
 * Pembayaran tidak diubah sama sekali: LIST_PRODUK, LIST_QTY, TOTAL_HARGA
 * dikirim ke PaymentActivity persis seperti sebelumnya, lengkap dengan penyalinan
 * fotoUrl = null yang mencegah TransactionTooLargeException.
 */
class ShopDetailActivity : ComponentActivity() {

    private val viewModel: ShopDetailViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val mitraId = intent.getIntExtra("MITRA_ID", 0)
        val namaToko = intent.getStringExtra("MITRA_NAME") ?: "Detail Toko"

        viewModel.muat(mitraId)

        setContent {
            FoodLinkTheme {
                ShopDetailScreen(
                    namaToko = namaToko,
                    viewModel = viewModel,
                    onBack = { finishSmooth() },
                    onCheckout = { listProduk, listQty, totalHarga ->
                        val intent = Intent(this, PaymentActivity::class.java)

                        // WAJIB DIPERTAHANKAN: fotoUrl di-null-kan sebelum dikirim.
                        // Foto produk bisa berupa string Base64 >1MB; Binder punya
                        // batas transaksi ~1MB untuk SELURUH intent, jadi mengirimnya
                        // apa adanya membuat aplikasi crash dengan
                        // TransactionTooLargeException. Ini perbaikan yang sudah ada
                        // di kode lama (ShopDetailActivity.goToPayment) dan tidak
                        // boleh hilang saat migrasi.
                        val produkBersih = ArrayList(listProduk.map { it.copy(fotoUrl = null) })

                        intent.putParcelableArrayListExtra("LIST_PRODUK", produkBersih)
                        intent.putIntegerArrayListExtra("LIST_QTY", ArrayList(listQty))
                        intent.putExtra("TOTAL_HARGA", totalHarga)
                        startActivity(intent)
                    }
                )
            }
        }
    }
}
