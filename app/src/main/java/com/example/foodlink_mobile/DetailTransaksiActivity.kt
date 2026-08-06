package com.example.foodlink_mobile

import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.CountDownTimer
import android.util.Log
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import com.bumptech.glide.Glide
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.api.CheckoutItem
import com.example.foodlink_mobile.data.DetailTransaksiResponse
import com.example.foodlink_mobile.utils.ImageHelper
import com.example.foodlink_mobile.utils.LoadingDialog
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
import java.util.concurrent.TimeUnit

class DetailTransaksiActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView
    private lateinit var imgStatus: ImageView
    private lateinit var tvTanggal: TextView
    private lateinit var tvKodeUnik: TextView
    private lateinit var tvHintKasir: TextView
    private lateinit var tvNamaToko: TextView
    private lateinit var tvAlamatToko: TextView
    private lateinit var layoutItems: LinearLayout
    private lateinit var tvTotalProduk: TextView
    private lateinit var tvBiayaPpn: TextView
    private lateinit var tvBiayaLayanan: TextView
    private lateinit var tvTotalBayar: TextView
    private lateinit var tvMetodePembayaran: TextView

    // Card pending
    private lateinit var cardPendingPayment: CardView
    private lateinit var tvCountdown: TextView
    private lateinit var tvVaLabel: TextView
    private lateinit var layoutVaNumber: LinearLayout
    private lateinit var tvVaNumber: TextView
    private lateinit var btnCopyVa: ImageView
    private lateinit var tvPaymentType: TextView
    private lateinit var btnBayarUlang: Button
    private lateinit var btnGantiMetode: Button
    private lateinit var btnCekStatusDetail: Button
    private lateinit var btnBatalkanTransaksi: Button

    private var kodeTransaksi: String = ""
    private var currentSnapToken: String? = null
    private var currentTotalBayar: Int = 0
    private var countDownTimer: CountDownTimer? = null
    private lateinit var sessionManager: SessionManager
    private lateinit var loadingDialog: LoadingDialog
    private var currentDetailData: DetailTransaksiResponse? = null

    private val midtransLauncher =
        registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()) { result ->
            val transactionResult =
                result.data?.getParcelableExtra<TransactionResult>("UiKitConstants.key_transaction_result")
            when (transactionResult?.status) {
                "success", "settlement", "capture" -> {
                    Toast.makeText(this, "Pembayaran Berhasil!", Toast.LENGTH_SHORT).show()
                    getDetailTransaksi()
                }
                "pending" -> {
                    Toast.makeText(this, "Menunggu konfirmasi pembayaran...", Toast.LENGTH_SHORT).show()
                    getDetailTransaksi()
                }
                else -> {
                    getDetailTransaksi()
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail_transaksi)

        sessionManager = SessionManager(this)
        loadingDialog = LoadingDialog(this)
        initViews()
        initMidtransSdk()

        kodeTransaksi = intent.getStringExtra("KODE_TRANSAKSI") ?: ""
        if (kodeTransaksi.isEmpty()) {
            Toast.makeText(this, "Kode transaksi tidak ditemukan", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        getDetailTransaksi()
    }

    override fun onDestroy() {
        super.onDestroy()
        countDownTimer?.cancel()
    }

    private fun initViews() {
        tvStatus           = findViewById(R.id.tvStatus)
        imgStatus          = findViewById(R.id.imgStatus)
        tvTanggal          = findViewById(R.id.tvTanggal)
        tvKodeUnik         = findViewById(R.id.tvKodeUnik)
        tvHintKasir        = findViewById(R.id.tvHintKasir)
        tvNamaToko         = findViewById(R.id.tvNamaToko)
        tvAlamatToko       = findViewById(R.id.tvAlamatToko)
        layoutItems        = findViewById(R.id.layoutItems)
        tvTotalProduk      = findViewById(R.id.tvTotalProduk)
        tvBiayaPpn         = findViewById(R.id.tvBiayaPpn)
        tvBiayaLayanan     = findViewById(R.id.tvBiayaLayanan)
        tvTotalBayar       = findViewById(R.id.tvTotalBayar)
        tvMetodePembayaran = findViewById(R.id.tvMetodePembayaran)

        cardPendingPayment = findViewById(R.id.cardPendingPayment)
        tvCountdown        = findViewById(R.id.tvCountdown)
        tvVaLabel          = findViewById(R.id.tvVaLabel)
        layoutVaNumber     = findViewById(R.id.layoutVaNumber)
        tvVaNumber         = findViewById(R.id.tvVaNumber)
        btnCopyVa          = findViewById(R.id.btnCopyVa)
        tvPaymentType      = findViewById(R.id.tvPaymentType)
        btnBayarUlang      = findViewById(R.id.btnBayarUlang)
        btnGantiMetode     = findViewById(R.id.btnGantiMetode)
        btnCekStatusDetail = findViewById(R.id.btnCekStatusDetail)
        btnBatalkanTransaksi = findViewById(R.id.btnBatalkanTransaksi)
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

    private fun getDetailTransaksi() {
        val token = sessionManager.getToken() ?: return
        loadingDialog.show("Memuat detail...")
        ApiClient.instance.getDetailTransaksi("Bearer $token", kodeTransaksi)
            .enqueue(object : Callback<DetailTransaksiResponse> {
                override fun onResponse(call: Call<DetailTransaksiResponse>, response: Response<DetailTransaksiResponse>) {
                    loadingDialog.hide()
                    if (response.isSuccessful) {
                        val data = response.body()
                        if (data != null) {
                            currentDetailData = data
                            currentTotalBayar = data.rincianBiaya.totalBayar
                            updateUI(data)
                        }
                    } else {
                        Toast.makeText(this@DetailTransaksiActivity, "Gagal memuat data (${response.code()})", Toast.LENGTH_SHORT).show()
                    }
                }
                override fun onFailure(call: Call<DetailTransaksiResponse>, t: Throwable) {
                    loadingDialog.hide()
                    Toast.makeText(this@DetailTransaksiActivity, "Koneksi gagal: ${t.message}", Toast.LENGTH_SHORT).show()
                }
            })
    }

    private fun updateUI(data: DetailTransaksiResponse) {
        val (statusText, statusColor) = when (data.status) {
            "Paid", "Siap Diambil" -> Pair("PEMBAYARAN SUKSES", "#4CAF50")
            "Selesai"              -> Pair("SELESAI", "#4CAF50")
            "Pending"              -> Pair("MENUNGGU PEMBAYARAN", "#FF9800")
            "Batal"                -> Pair("DIBATALKAN", "#F44336")
            else                   -> Pair(data.status.uppercase(), "#757575")
        }
        tvStatus.text = statusText
        tvStatus.setTextColor(Color.parseColor(statusColor))
        imgStatus.setColorFilter(Color.parseColor(statusColor))

        tvTanggal.text = data.tanggal

        if (data.status == "Pending") {
            tvKodeUnik.text = "Transaksi Anda belum lunas, silakan lunasi terlebih dahulu"
            tvKodeUnik.setTextColor(Color.parseColor("#F44336"))
            tvKodeUnik.textSize = 14f
            tvHintKasir.visibility = View.GONE
        } else {
            tvKodeUnik.text = data.kodeTransaksi
            tvKodeUnik.setTextColor(Color.parseColor("#000000"))
            tvKodeUnik.textSize = 26f
            tvHintKasir.visibility = View.VISIBLE
        }

        tvNamaToko.text          = data.mitraNama
        tvAlamatToko.text        = data.alamatMitra
        tvMetodePembayaran.text  = "Metode: ${data.metodePembayaran ?: "Poin"}"
        tvTotalProduk.text       = formatRupiah(data.rincianBiaya.totalProduk)
        tvBiayaPpn.text          = formatRupiah(data.rincianBiaya.biayaPpn)
        tvBiayaLayanan.text      = formatRupiah(data.rincianBiaya.biayaLayanan)
        tvTotalBayar.text        = formatRupiah(data.rincianBiaya.totalBayar)

        layoutItems.removeAllViews()
        for (item in data.items) {
            val itemView = layoutInflater.inflate(R.layout.item_detail_produk, layoutItems, false)
            itemView.findViewById<TextView>(R.id.tvDetailNama).text      = item.namaProduk
            itemView.findViewById<TextView>(R.id.tvDetailQtyHarga).text  = formatRupiah(item.harga)
            itemView.findViewById<TextView>(R.id.tvQtyProduct).text      = "Jumlah: ${item.qty}"
            itemView.findViewById<TextView>(R.id.tvDetailSubtotal).text  = formatRupiah(item.harga * item.qty)
            val imgProduk = itemView.findViewById<ImageView>(R.id.imgDetailProduk)
            ImageHelper.loadImage(this, item.gambar, imgProduk)
            layoutItems.addView(itemView)
        }

        val isPending = data.status == "Pending"
        cardPendingPayment.visibility = if (isPending) View.VISIBLE else View.GONE

        if (isPending) {
            currentSnapToken = data.snapToken
            mulaiCountdown(data.tanggal)
            tampilkanInfoPembayaran(data)
            setupTombolPending(data)

            if (currentSnapToken.isNullOrEmpty()) {
                btnBayarUlang.visibility = View.GONE
            } else {
                btnBayarUlang.visibility = View.VISIBLE
            }
        } else {
            countDownTimer?.cancel()
        }
    }

    private fun mulaiCountdown(tanggalTransaksi: String?) {
        countDownTimer?.cancel()
        if (tanggalTransaksi.isNullOrEmpty()) {
            tvCountdown.text = "Bayar sebelum: -"
            return
        }
        try {
            // Coba beberapa format tanggal dari server
            val formats = arrayOf("yyyy-MM-dd HH:mm:ss", "dd MMM yyyy, HH:mm", "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'")
            var dateTransaksi: Date? = null

            for (fmt in formats) {
                try {
                    val sdf = SimpleDateFormat(fmt, Locale.getDefault())
                    dateTransaksi = sdf.parse(tanggalTransaksi)
                    if (dateTransaksi != null) break
                } catch (e: Exception) {}
            }

            if (dateTransaksi == null) {
                tvCountdown.text = "Bayar sebelum: $tanggalTransaksi"
                return
            }

            // Force 10 menit dari waktu transaksi
            val sepuluhMenitMs = 10 * 60 * 1000L
            val batasWaktuMs = dateTransaksi.time + sepuluhMenitMs
            val sisaMs = batasWaktuMs - System.currentTimeMillis()

            if (sisaMs <= 0) {
                tvCountdown.text = "Waktu pembayaran habis"
                tvCountdown.setTextColor(Color.parseColor("#F44336"))
                return
            }

            countDownTimer = object : CountDownTimer(sisaMs, 1000) {
                override fun onTick(millisUntilFinished: Long) {
                    val jam    = TimeUnit.MILLISECONDS.toHours(millisUntilFinished)
                    val menit  = TimeUnit.MILLISECONDS.toMinutes(millisUntilFinished) % 60
                    val detik  = TimeUnit.MILLISECONDS.toSeconds(millisUntilFinished) % 60
                    tvCountdown.text = "Bayar sebelum: %02d:%02d:%02d".format(jam, menit, detik)
                    tvCountdown.setTextColor(
                        if (millisUntilFinished < 5 * 60 * 1000) // Merah jika < 5 menit
                            Color.parseColor("#F44336")
                        else
                            Color.parseColor("#BF360C")
                    )
                }
                override fun onFinish() {
                    tvCountdown.text = "Waktu pembayaran habis"
                    tvCountdown.setTextColor(Color.parseColor("#F44336"))
                    getDetailTransaksi() // Refresh status
                }
            }.start()
        } catch (e: Exception) {
            tvCountdown.text = "Bayar sebelum: $tanggalTransaksi"
        }
    }

    private fun tampilkanInfoPembayaran(data: DetailTransaksiResponse) {
        if (!data.vaNumber.isNullOrEmpty()) {
            val bankLabel = formatPaymentType(data)
            tvPaymentType.text    = "Metode: $bankLabel"
            tvVaLabel.text        = "Nomor Virtual Account / Kode Bayar:"
            tvVaNumber.text       = data.vaNumber

            tvPaymentType.visibility  = View.VISIBLE
            tvVaLabel.visibility      = View.VISIBLE
            layoutVaNumber.visibility = View.VISIBLE

            tvMetodePembayaran.text = "Metode: $bankLabel"

            btnCopyVa.setOnClickListener {
                val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clip = ClipData.newPlainText("Nomor VA", data.vaNumber)
                clipboard.setPrimaryClip(clip)
                Toast.makeText(this, "Berhasil disalin", Toast.LENGTH_SHORT).show()
            }
        } else {
            tvPaymentType.visibility  = View.GONE
            tvVaLabel.visibility      = View.GONE
            layoutVaNumber.visibility = View.GONE
        }
    }

    private fun setupTombolPending(data: DetailTransaksiResponse) {
        btnBayarUlang.setOnClickListener {
            val token = currentSnapToken
            if (!token.isNullOrEmpty()) {
                UiKitApi.getDefaultInstance().startPaymentUiFlow(
                    activity = this,
                    launcher = midtransLauncher,
                    snapToken = token
                )
            } else {
                Toast.makeText(this, "Token tidak tersedia", Toast.LENGTH_SHORT).show()
            }
        }

        btnGantiMetode.setOnClickListener {
            tampilkanPopupGantiMetode(data)
        }

        btnCekStatusDetail.setOnClickListener {
            val token = sessionManager.getToken() ?: return@setOnClickListener
            btnCekStatusDetail.text = "Mengecek..."
            btnCekStatusDetail.isEnabled = false

            ApiClient.instance.cekStatusTransaksi("Bearer $token", kodeTransaksi)
                .enqueue(object : Callback<Map<String, Any>> {
                    override fun onResponse(call: Call<Map<String, Any>>, response: Response<Map<String, Any>>) {
                        btnCekStatusDetail.text = "Cek Status Pembayaran"
                        btnCekStatusDetail.isEnabled = true
                        if (response.isSuccessful) {
                            val statusBaru = response.body()?.get("status")?.toString() ?: ""
                            if (statusBaru == "Paid" || statusBaru == "Siap Diambil" || statusBaru == "Selesai") {
                                Toast.makeText(this@DetailTransaksiActivity, "Pembayaran terverifikasi!", Toast.LENGTH_SHORT).show()
                                getDetailTransaksi()
                            } else {
                                Toast.makeText(this@DetailTransaksiActivity, "Pembayaran belum terkonfirmasi", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }

                    override fun onFailure(call: Call<Map<String, Any>>, t: Throwable) {
                        btnCekStatusDetail.text = "Cek Status Pembayaran"
                        btnCekStatusDetail.isEnabled = true
                        Toast.makeText(this@DetailTransaksiActivity, "Koneksi gagal", Toast.LENGTH_SHORT).show()
                    }
                })
        }

        btnBatalkanTransaksi.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Batalkan Transaksi")
                .setMessage("Apakah Anda yakin ingin membatalkan transaksi ini?")
                .setPositiveButton("Ya") { _, _ -> batalkanTransaksi() }
                .setNegativeButton("Tidak", null)
                .show()
        }
    }

    private fun tampilkanPopupGantiMetode(data: DetailTransaksiResponse) {
        val dialogView = layoutInflater.inflate(R.layout.dialog_ganti_metode, null)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .create()

        val layoutPoin      = dialogView.findViewById<LinearLayout>(R.id.layoutPilihPoin)
        val layoutMidtrans  = dialogView.findViewById<LinearLayout>(R.id.layoutPilihMidtrans)
        val tvSaldoPoin     = dialogView.findViewById<TextView>(R.id.tvSaldoPoin)
        val tvCukupTidak    = dialogView.findViewById<TextView>(R.id.tvCukupTidakCukup)
        val btnBatal        = dialogView.findViewById<Button>(R.id.btnBatalGantiMetode)

        val token = sessionManager.getToken() ?: ""
        ApiClient.instance.getProfile("Bearer $token")
            .enqueue(object : Callback<com.example.foodlink_mobile.data.ApiResponse> {
                override fun onResponse(call: Call<com.example.foodlink_mobile.data.ApiResponse>, response: Response<com.example.foodlink_mobile.data.ApiResponse>) {
                    if (response.isSuccessful) {
                        val user = response.body()?.user
                        val poin = user?.poin ?: 0
                        val total = currentTotalBayar
                        tvSaldoPoin.text = "Saldo poin: ${formatRupiah(poin)}"
                        if (poin >= total) {
                            tvCukupTidak.visibility = View.GONE
                            layoutPoin.isEnabled = true
                            layoutPoin.alpha = 1f
                        } else {
                            tvCukupTidak.text = "Poin tidak cukup (butuh ${formatRupiah(total)})"
                            tvCukupTidak.visibility = View.VISIBLE
                            layoutPoin.isEnabled = false
                            layoutPoin.alpha = 0.5f
                        }
                    }
                }
                override fun onFailure(call: Call<com.example.foodlink_mobile.data.ApiResponse>, t: Throwable) {
                    tvSaldoPoin.text = "Gagal memuat saldo"
                }
            })

        layoutPoin.setOnClickListener {
            if (!layoutPoin.isEnabled) return@setOnClickListener
            dialog.dismiss()
            bayarDenganPoinDariDetail(data)
        }

        layoutMidtrans.setOnClickListener {
            dialog.dismiss()
            if (!data.vaNumber.isNullOrEmpty()) {
                // Jika sudah ada VA, beritahu user bahwa mereka harus membatalkan dulu jika ingin ganti bank
                AlertDialog.Builder(this@DetailTransaksiActivity)
                    .setTitle("Ganti Metode Midtrans")
                    .setMessage("Anda sudah memiliki tagihan ${formatPaymentType(data)}. Silakan batalkan transaksi ini terlebih dahulu jika ingin memilih bank lain.")
                    .setPositiveButton("Mengerti", null)
                    .show()
            } else {
                // Belum ada VA (misal baru checkout tapi langsung tutup Midtrans sebelum pilih)
                val token = sessionManager.getToken() ?: return@setOnClickListener
                ApiClient.instance.getDetailTransaksi("Bearer $token", kodeTransaksi)
                    .enqueue(object : Callback<DetailTransaksiResponse> {
                        override fun onResponse(call: Call<DetailTransaksiResponse>, response: Response<DetailTransaksiResponse>) {
                            if (response.isSuccessful) {
                                val dataTerbaru = response.body()
                                val snapToken = dataTerbaru?.snapToken
                                if (!snapToken.isNullOrEmpty()) {
                                    UiKitApi.getDefaultInstance().startPaymentUiFlow(
                                        activity = this@DetailTransaksiActivity,
                                        launcher = midtransLauncher,
                                        snapToken = snapToken
                                    )
                                } else {
                                    Toast.makeText(this@DetailTransaksiActivity, "Token pembayaran tidak tersedia", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                        override fun onFailure(call: Call<DetailTransaksiResponse>, t: Throwable) {
                            Toast.makeText(this@DetailTransaksiActivity, "Gagal menghubungi server", Toast.LENGTH_SHORT).show()
                        }
                    })
            }
        }

        btnBatal.setOnClickListener { dialog.dismiss() }
        dialog.show()
    }

    private fun bayarDenganPoinDariDetail(data: DetailTransaksiResponse) {
        val token = sessionManager.getToken() ?: return

        ApiClient.instance.gantiMetodePoin("Bearer $token", kodeTransaksi)
            .enqueue(object : Callback<Map<String, Any>> {
                override fun onResponse(call: Call<Map<String, Any>>, response: Response<Map<String, Any>>) {
                    if (response.isSuccessful) {
                        Toast.makeText(this@DetailTransaksiActivity, "Berhasil dibayar dengan poin!", Toast.LENGTH_SHORT).show()
                        val intent = Intent(this@DetailTransaksiActivity, SuccessActivity::class.java)
                        intent.putExtra("TOTAL", currentTotalBayar)
                        intent.putExtra("TRX_ID", kodeTransaksi)
                        val sdf = SimpleDateFormat("dd MMM yyyy - HH.mm", Locale.getDefault())
                        intent.putExtra("DATE", sdf.format(Date()))
                        intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
                        startActivity(intent)
                        finish()
                    } else {
                        val err = response.errorBody()?.string() ?: "Gagal"
                        Toast.makeText(this@DetailTransaksiActivity, "Gagal: $err", Toast.LENGTH_LONG).show()
                    }
                }
                override fun onFailure(call: Call<Map<String, Any>>, t: Throwable) {
                    Toast.makeText(this@DetailTransaksiActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
                }
            })
    }

    private fun batalkanTransaksi() {
        val token = sessionManager.getToken() ?: return
        loadingDialog.show("Membatalkan...")
        btnBatalkanTransaksi.isEnabled = false
        val originalText = btnBatalkanTransaksi.text
        btnBatalkanTransaksi.text = "Membatalkan..."

        ApiClient.instance.batalkanTransaksi("Bearer $token", kodeTransaksi)
            .enqueue(object : Callback<Map<String, Any>> {
                override fun onResponse(call: Call<Map<String, Any>>, response: Response<Map<String, Any>>) {
                    loadingDialog.hide()
                    btnBatalkanTransaksi.isEnabled = true
                    btnBatalkanTransaksi.text = originalText
                    if (response.isSuccessful) {
                        Toast.makeText(this@DetailTransaksiActivity, "Transaksi berhasil dibatalkan", Toast.LENGTH_SHORT).show()
                        getDetailTransaksi()
                    } else {
                        val errorBody = response.errorBody()?.string() ?: ""
                        Log.e("CANCEL_ERROR", "Code: ${response.code()}, Body: $errorBody")
                        Toast.makeText(this@DetailTransaksiActivity, "Gagal membatalkan (${response.code()})", Toast.LENGTH_SHORT).show()
                    }
                }
                override fun onFailure(call: Call<Map<String, Any>>, t: Throwable) {
                    loadingDialog.hide()
                    btnBatalkanTransaksi.isEnabled = true
                    btnBatalkanTransaksi.text = originalText
                    Toast.makeText(this@DetailTransaksiActivity, "Koneksi gagal: ${t.message}", Toast.LENGTH_SHORT).show()
                }
            })
    }

    private fun formatPaymentType(data: DetailTransaksiResponse): String {
        val type = data.paymentType?.lowercase() ?: ""
        val bank = data.bank?.uppercase() ?: ""

        return when {
            type.contains("bca") || bank == "BCA" -> "BCA Virtual Account"
            type.contains("bni") || bank == "BNI" -> "BNI Virtual Account"
            type.contains("bri") || bank == "BRI" -> "BRI Virtual Account"
            type.contains("mandiri") || type.contains("echannel") || bank == "MANDIRI" -> "Mandiri Bill"
            type.contains("permata") || bank == "PERMATA" -> "Permata Virtual Account"
            type.contains("gopay") -> "GoPay"
            type.contains("shopeepay") -> "ShopeePay"
            type.contains("qris") -> "QRIS"
            type.contains("cstore") || type.contains("alfamart") || type.contains("indomaret") -> "Gerai Retail (Minimarket)"
            type == "bank_transfer" -> if (bank.isNotEmpty()) "Transfer Bank $bank" else "Transfer Bank"
            type.isEmpty() -> "Midtrans"
            else -> data.paymentType?.replace("_", " ")?.uppercase() ?: "Midtrans"
        }
    }

    private fun formatRupiah(number: Int): String {
        val localeID = Locale("in", "ID")
        val format = NumberFormat.getCurrencyInstance(localeID)
        format.maximumFractionDigits = 0
        return format.format(number).replace("Rp", "Rp ")
    }
}