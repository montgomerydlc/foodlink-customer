package com.example.foodlink_mobile.utils

import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.example.foodlink_mobile.BuildConfig
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.data.InfoMidtrans
import com.example.foodlink_mobile.data.TagihanMidtrans
import com.midtrans.sdk.uikit.api.model.CustomColorTheme
import com.midtrans.sdk.uikit.external.UiKitApi

/**
 * Membuka halaman bayar Midtrans untuk pesanan maupun top up.
 *
 * SDK Midtrans dikunci ke satu mode, sandbox atau produksi. Bila server memakai mode yang lain,
 * token pembayarannya tidak dikenal SDK, jadi yang dibuka adalah halaman bayar di browser.
 *
 * Hasil yang dilaporkan SDK sengaja diabaikan. Lunas atau tidaknya ditanyakan ke server saat
 * layar pemanggil tampil kembali, karena hanya server yang menerima kepastian dari Midtrans.
 *
 * Buat sebagai properti Activity: pendaftarannya harus selesai sebelum Activity dimulai.
 */
class PembukaMidtrans(private val activity: ComponentActivity) {

    private val peluncur =
        activity.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { }

    /** @return false bila tidak ada cara untuk membukanya */
    fun buka(tagihan: TagihanMidtrans): Boolean {
        val info = tagihan.midtrans
        val bisaPakaiSdk = info != null &&
            info.produksi == BuildConfig.MIDTRANS_PRODUKSI &&
            !info.clientKey.isNullOrBlank()

        return (bisaPakaiSdk && bukaSdk(info!!, tagihan.snapToken)) || bukaBrowser(tagihan.redirectUrl)
    }

    private fun bukaSdk(info: InfoMidtrans, snapToken: String): Boolean = runCatching {
        UiKitApi.Builder()
            .withContext(activity.applicationContext)
            .withMerchantUrl("${ApiClient.BASE_URL}api/")
            .withMerchantClientKey(info.clientKey!!)
            .withColorTheme(CustomColorTheme("#5CAB56", "#488E43", "#5CAB56"))
            .enableLog(BuildConfig.DEBUG)
            .build()

        UiKitApi.getDefaultInstance().startPaymentUiFlow(
            activity = activity,
            launcher = peluncur,
            snapToken = snapToken
        )
    }.onFailure { Log.w("Midtrans", "SDK tidak bisa dibuka, memakai browser", it) }.isSuccess

    private fun bukaBrowser(alamat: String?): Boolean {
        if (alamat.isNullOrBlank()) return false
        return runCatching {
            activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(alamat)))
        }.isSuccess
    }
}
