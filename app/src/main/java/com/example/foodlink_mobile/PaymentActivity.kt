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
import com.example.foodlink_mobile.data.*
import com.example.foodlink_mobile.databinding.ActivityPaymentBinding
import com.example.foodlink_mobile.utils.LoadingDialog
import com.example.foodlink_mobile.utils.SessionManager
import com.google.android.material.bottomsheet.BottomSheetDialog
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
import androidx.recyclerview.widget.RecyclerView
import android.view.View

class PaymentActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPaymentBinding
    private var listProduk = ArrayList<Produk>()
    private var listQty = ArrayList<Int>()
    private var totalHarga: Int = 0
    private var totalBayar: Int = 0
    private var nominalDiskon: Int = 0
    private var selectedVoucher: VoucherModel? = null
    
    private lateinit var sessionManager: SessionManager
    private lateinit var loadingDialog: LoadingDialog

    // Simpan kode transaksi setelah checkout berhasil
    private var currentKodeTransaksi: String? = null
    private var currentSnapToken: String? = null

    private val voucherLauncher =
        registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == RESULT_OK) {
                val code = result.data?.getStringExtra("SELECTED_VOUCHER_CODE")
                if (!code.isNullOrEmpty()) {
                    binding.etVoucherCode.setText(code)
                    applyVoucherByCode(code)
                }
            }
        }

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
        loadingDialog = LoadingDialog(this)
        initMidtransSdk()

        listProduk = intent.getParcelableArrayListExtra("LIST_PRODUK") ?: ArrayList()
        listQty = intent.getIntegerArrayListExtra("LIST_QTY") ?: ArrayList()
        totalHarga = intent.getIntExtra("TOTAL_HARGA", 0)
        totalBayar = totalHarga

        if (listProduk.isEmpty() || listQty.isEmpty()) {
            Toast.makeText(this, "Data transaksi kosong", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        binding.rvCheckoutItems.layoutManager = LinearLayoutManager(this)
        binding.rvCheckoutItems.adapter = CartAdapter(listProduk, listQty)
        updateTotalUI()
        binding.btnBackPayment.setOnClickListener { finish() }

        binding.btnPayNow.setOnClickListener {
            val isMidtransSelected = binding.rbPayMidtrans.isChecked
            prosesPembayaran(isMidtransSelected)
        }

        binding.btnApplyVoucher.setOnClickListener {
            val code = binding.etVoucherCode.text.toString().trim()
            if (code.isNotEmpty()) {
                applyVoucherByCode(code)
            }
        }

        binding.btnCariVoucher.setOnClickListener {
            val intent = Intent(this, VoucherActivity::class.java)
            val mitraId = listProduk.firstOrNull()?.mitraId ?: 0
            intent.putExtra("MITRA_ID", mitraId)
            voucherLauncher.launch(intent)
        }
    }

    private fun updateTotalUI() {
        binding.tvFinalTotal.text = formatRupiah(totalBayar)
        if (nominalDiskon > 0) {
            binding.layoutDiscount.visibility = View.VISIBLE
            binding.tvVoucherDiscount.text = "-${formatRupiah(nominalDiskon)}"
        } else {
            binding.layoutDiscount.visibility = View.GONE
        }
    }

    private fun applyVoucherByCode(code: String) {
        val mitraId = listProduk.firstOrNull()?.mitraId ?: 0
        val token = sessionManager.getToken() ?: return

        loadingDialog.show("Memvalidasi voucher...")
        val request = CekVoucherRequest(code, mitraId, totalHarga.toDouble())
        
        ApiClient.instance.cekVoucher("Bearer $token", request).enqueue(object : Callback<CekVoucherResponse> {
            override fun onResponse(call: Call<CekVoucherResponse>, response: Response<CekVoucherResponse>) {
                loadingDialog.hide()
                if (response.isSuccessful && response.body()?.success == true) {
                    val voucher = response.body()?.data
                    if (voucher != null) {
                        applyVoucherLocally(voucher)
                        Toast.makeText(this@PaymentActivity, "Voucher berhasil dipasang!", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    val msg = response.body()?.message ?: "Voucher tidak valid"
                    Toast.makeText(this@PaymentActivity, msg, Toast.LENGTH_SHORT).show()
                }
            }
            override fun onFailure(call: Call<CekVoucherResponse>, t: Throwable) {
                loadingDialog.hide()
                Toast.makeText(this@PaymentActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun applyVoucherLocally(voucher: VoucherModel) {
        // 1. Validasi Minimal Belanja
        if (totalHarga < voucher.minimalBelanja) {
            Toast.makeText(this, "Minimal belanja belum tercapai", Toast.LENGTH_SHORT).show()
            return
        }

        // 2. Cek Alokasi Menu Tertentu (Hanya jika belum divalidasi backend)
        if (voucher.alokasi == "menu_tertentu") {
            val targetedProductId = voucher.produkId
            val hasProduct = if (targetedProductId != null) {
                listProduk.any { it.produkId == targetedProductId }
            } else {
                false
            }

            if (!hasProduct) {
                Toast.makeText(this, "Voucher ini hanya untuk produk tertentu", Toast.LENGTH_SHORT).show()
                return
            }
        }

        // 3. Hitung Diskon
        selectedVoucher = voucher
        binding.etVoucherCode.setText(voucher.kodeVoucher)
        
        nominalDiskon = if (voucher.nominalPotonganDihitung != null) {
            voucher.nominalPotonganDihitung
        } else if (voucher.tipePotongan == "persentase") {
            val persen = voucher.nilaiPotongan.toDoubleOrNull() ?: 0.0
            (totalHarga * (persen / 100)).toInt()
        } else {
            voucher.nilaiPotongan.toDoubleOrNull()?.toInt() ?: 0
        }

        totalBayar = totalHarga - nominalDiskon
        if (totalBayar < 0) totalBayar = 0
        
        updateTotalUI()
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
        loadingDialog.show("Memproses pembayaran...")

        val itemsToSend = listProduk.mapIndexed { i, produk ->
            CheckoutItem(produk.produkId, listQty[i])
        }
        val requestBody = CheckoutRequest(itemsToSend)

        if (isMidtrans) {
            ApiClient.instance.checkout("Bearer $token", requestBody)
                .enqueue(object : Callback<Map<String, Any>> {
                    override fun onResponse(call: Call<Map<String, Any>>, response: Response<Map<String, Any>>) {
                        loadingDialog.hide()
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
                        loadingDialog.hide()
                        Toast.makeText(this@PaymentActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
                        resetButton()
                    }
                })
        } else {
            ApiClient.instance.checkoutPoin("Bearer $token", requestBody)
                .enqueue(object : Callback<Map<String, Any>> {
                    override fun onResponse(call: Call<Map<String, Any>>, response: Response<Map<String, Any>>) {
                        loadingDialog.hide()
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
                        loadingDialog.hide()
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
        intent.putExtra("TOTAL", totalBayar) // Pakai totalBayar yang sudah didiskon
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