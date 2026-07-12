package com.example.foodlink_mobile

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.foodlink_mobile.adapter.CartAdapter
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.api.CheckoutItem
import com.example.foodlink_mobile.api.CheckoutRequest
import com.example.foodlink_mobile.data.Produk
import com.example.foodlink_mobile.databinding.ActivityPaymentBinding
import com.example.foodlink_mobile.utils.SessionManager
import com.midtrans.sdk.uikit.api.model.CustomColorTheme
import com.midtrans.sdk.uikit.api.model.TransactionResult
import com.midtrans.sdk.uikit.external.UiKitApi
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PaymentActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPaymentBinding
    private var listProduk = ArrayList<Produk>()
    private var listQty = ArrayList<Int>()
    private var totalHarga: Int = 0
    private lateinit var sessionManager: SessionManager

    // Simpan kode transaksi setelah checkout berhasil
    private var currentKodeTransaksi: String? = null
    private var currentSnapToken: String? = null

    private val midtransLauncher =
        registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()) { result ->
            val transactionResult =
                result.data?.getParcelableExtra<TransactionResult>("UiKitConstants.key_transaction_result")

            val trxId = currentKodeTransaksi ?: transactionResult?.transactionId ?: "-"

            if (transactionResult != null) {
                when (transactionResult.status) {
                    "success", "settlement", "capture" -> {
                        Toast.makeText(this, "Pembayaran Berhasil!", Toast.LENGTH_SHORT).show()
                        pindahKeHalamanSukses(trxId)
                    }
                    "pending", "canceled" -> {
                        // User menutup UI Midtrans atau memilih bayar nanti via VA
                        Toast.makeText(this, "Silakan selesaikan pembayaran Anda.", Toast.LENGTH_SHORT).show()
                        pindahKeDetailTransaksi(trxId)
                    }
                    "failed", "deny", "expire" -> {
                        Toast.makeText(this, "Pembayaran Gagal: ${transactionResult.message}", Toast.LENGTH_SHORT).show()
                        resetButton()
                    }
                    else -> resetButton()
                }
            } else {
                // User menekan tombol back hardware tanpa memilih apapun
                pindahKeDetailTransaksi(trxId)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPaymentBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionManager = SessionManager(this)
        initMidtransSdk()

        listProduk = intent.getParcelableArrayListExtra("LIST_PRODUK") ?: ArrayList()
        listQty = intent.getIntegerArrayListExtra("LIST_QTY") ?: ArrayList()
        totalHarga = intent.getIntExtra("TOTAL_HARGA", 0)

        if (listProduk.isEmpty() || listQty.isEmpty()) {
            Toast.makeText(this, "Data transaksi kosong", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        binding.rvCheckoutItems.layoutManager = LinearLayoutManager(this)
        binding.rvCheckoutItems.adapter = CartAdapter(listProduk, listQty)
        binding.tvFinalTotal.text = formatRupiah(totalHarga)
        binding.btnBackPayment.setOnClickListener { finish() }

        binding.btnPayNow.setOnClickListener {
            val isMidtransSelected = binding.rbPayMidtrans.isChecked
            prosesPembayaran(isMidtransSelected)
        }
    }

    private fun initMidtransSdk() {
        UiKitApi.Builder()
            .withContext(this.applicationContext)
            .withMerchantUrl("${ApiClient.BASE_URL}api/")
            .withMerchantClientKey("SB-Mid-client-0ejbvLI8UmZum-0R")
            .withColorTheme(CustomColorTheme("#5CAB56", "#488E43", "#5CAB56"))
            .enableLog(true)
            .build()
    }

    private fun prosesPembayaran(isMidtrans: Boolean) {
        val token = sessionManager.getToken() ?: run {
            Toast.makeText(this, "Sesi habis, silakan login ulang", Toast.LENGTH_SHORT).show()
            return
        }

        binding.btnPayNow.isEnabled = false
        binding.btnPayNow.text = "Memproses..."

        val itemsToSend = listProduk.mapIndexed { i, produk ->
            CheckoutItem(produk.produkId, listQty[i])
        }
        val requestBody = CheckoutRequest(itemsToSend)

        if (isMidtrans) {
            ApiClient.instance.checkout("Bearer $token", requestBody)
                .enqueue(object : Callback<Map<String, Any>> {
                    override fun onResponse(call: Call<Map<String, Any>>, response: Response<Map<String, Any>>) {
                        if (response.isSuccessful) {
                            val body = response.body()
                            val snapToken = body?.get("snap_token")?.toString()
                            currentKodeTransaksi = body?.get("transaksi_id")?.toString()
                            currentSnapToken = snapToken

                            if (!snapToken.isNullOrEmpty()) {
                                UiKitApi.getDefaultInstance().startPaymentUiFlow(
                                    activity = this@PaymentActivity,
                                    launcher = midtransLauncher,
                                    snapToken = snapToken
                                )
                            } else {
                                Toast.makeText(this@PaymentActivity, "Gagal mendapat token pembayaran", Toast.LENGTH_SHORT).show()
                                resetButton()
                            }
                        } else {
                            Toast.makeText(this@PaymentActivity, "Gagal: ${response.code()}", Toast.LENGTH_SHORT).show()
                            resetButton()
                        }
                    }

                    override fun onFailure(call: Call<Map<String, Any>>, t: Throwable) {
                        Toast.makeText(this@PaymentActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
                        resetButton()
                    }
                })
        } else {
            ApiClient.instance.checkoutPoin("Bearer $token", requestBody)
                .enqueue(object : Callback<Map<String, Any>> {
                    override fun onResponse(call: Call<Map<String, Any>>, response: Response<Map<String, Any>>) {
                        if (response.isSuccessful) {
                            val kode = response.body()?.get("transaksi_id")?.toString()
                                ?: "TRX-${System.currentTimeMillis()}"
                            Toast.makeText(this@PaymentActivity, "Pembayaran poin berhasil!", Toast.LENGTH_SHORT).show()
                            pindahKeHalamanSukses(kode)
                        } else {
                            val errorMsg = response.errorBody()?.string() ?: "Gagal"
                            Toast.makeText(this@PaymentActivity, "Gagal: $errorMsg", Toast.LENGTH_LONG).show()
                            resetButton()
                        }
                    }

                    override fun onFailure(call: Call<Map<String, Any>>, t: Throwable) {
                        Toast.makeText(this@PaymentActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
                        resetButton()
                    }
                })
        }
    }

    private fun resetButton() {
        binding.btnPayNow.isEnabled = true
        binding.btnPayNow.text = "Bayar Sekarang"
    }

    private fun pindahKeDetailTransaksi(trxId: String) {
        if (trxId != "-") {
            val intent = Intent(this, DetailTransaksiActivity::class.java)
            intent.putExtra("KODE_TRANSAKSI", trxId)
            startActivity(intent)
            finish()
        } else {
            resetButton()
        }
    }

    private fun pindahKeHalamanSukses(trxId: String) {
        val intent = Intent(this, SuccessActivity::class.java)
        intent.putExtra("TOTAL", totalHarga)
        intent.putExtra("TRX_ID", trxId)
        val sdf = SimpleDateFormat("dd MMM yyyy - HH.mm", Locale.getDefault())
        intent.putExtra("DATE", sdf.format(Date()))
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    private fun formatRupiah(number: Int): String {
        val localeID = Locale("in", "ID")
        val format = NumberFormat.getCurrencyInstance(localeID)
        return format.format(number).replace("Rp", "Rp ")
    }
}