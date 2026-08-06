package com.example.foodlink_mobile

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.GridLayoutManager
import com.example.foodlink_mobile.adapter.ProdukAdapter
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.data.Produk
import com.example.foodlink_mobile.databinding.ActivityShopDetailBinding
import com.example.foodlink_mobile.utils.LoadingDialog
import com.example.foodlink_mobile.utils.SessionManager
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.text.NumberFormat
import java.util.Locale

class ShopDetailActivity : AppCompatActivity() {

    // Setup ViewBinding
    private lateinit var binding: ActivityShopDetailBinding

    // --- PERUBAHAN 1: Ganti List biasa dengan Map untuk Logic Counter ---
    // cartMap menyimpan Objek Produk berdasarkan ID
    private val cartMap = mutableMapOf<Int, Produk>()
    // qtyMap menyimpan Jumlah Pesanan berdasarkan ID
    private val qtyMap = mutableMapOf<Int, Int>()

    private var mitraId: Int = 0
    private lateinit var sessionManager: SessionManager
    private lateinit var loadingDialog: LoadingDialog

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityShopDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Inisialisasi SessionManager & LoadingDialog
        sessionManager = SessionManager(this)
        loadingDialog = LoadingDialog(this)

        // Ambil Data Intent
        mitraId = intent.getIntExtra("MITRA_ID", 0)
        val mitraName = intent.getStringExtra("MITRA_NAME") ?: "Detail Toko"

        // Setup Header
        binding.tvNamaToko.text = mitraName
        binding.btnBack.setOnClickListener { finish() }

        // Setup RecyclerView
        binding.rvProduk.layoutManager = GridLayoutManager(this, 2) // Saran: Gunakan 1 kolom agar tombol +/- muat

        // Panggil API
        if (mitraId != 0) {
            loadProducts()
        } else {
            Toast.makeText(this, "ID Toko tidak valid", Toast.LENGTH_SHORT).show()
        }

        // --- PERUBAHAN 2: Klik Tombol Keranjang (Kirim Data Map ke Payment) ---
        binding.layoutCartBar.setOnClickListener {
            goToPayment()
        }
    }

    private fun loadProducts() {
        val token = sessionManager.getToken()

        if (token == null) {
            Toast.makeText(this, "Sesi habis, silakan login kembali", Toast.LENGTH_SHORT).show()
            return
        }

        // Tampilkan Loading
        loadingDialog.show("Memuat produk...")

        ApiClient.instance.getProdukByMitra("Bearer $token", mitraId).enqueue(object : Callback<List<Produk>> {
            override fun onResponse(call: Call<List<Produk>>, response: Response<List<Produk>>) {
                loadingDialog.hide()

                if (response.isSuccessful) {
                    val listProduk = response.body() ?: emptyList()

                    if (listProduk.isEmpty()) {
                        Toast.makeText(this@ShopDetailActivity, "Toko ini belum memiliki produk", Toast.LENGTH_SHORT).show()
                    }

                    // --- PERUBAHAN 3: Pasang Adapter dengan Logic Qty ---
                    // Callback menerima (produk, jumlahBaru)
                    val adapter = ProdukAdapter(listProduk) { produk, jumlahBaru ->
                        updateCart(produk, jumlahBaru)
                    }
                    binding.rvProduk.adapter = adapter
                } else {
                    Toast.makeText(this@ShopDetailActivity, "Gagal memuat: ${response.code()}", Toast.LENGTH_SHORT).show()
                }
            }

            override fun onFailure(call: Call<List<Produk>>, t: Throwable) {
                loadingDialog.hide()
                Toast.makeText(this@ShopDetailActivity, "Error koneksi: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    // --- PERUBAHAN 4: Logic Update Keranjang (Realtime) ---
    private fun updateCart(produk: Produk, jumlah: Int) {
        val id = produk.produkId // Pastikan ID berupa Int

        if (jumlah > 0) {
            // Jika jumlah > 0, simpan/update ke Map
            cartMap[id] = produk
            qtyMap[id] = jumlah
        } else {
            // Jika jumlah 0, hapus dari keranjang
            cartMap.remove(id)
            qtyMap.remove(id)
        }

        // Update Tampilan Bawah
        updateCartUI()
    }

    private fun updateCartUI() {
        if (cartMap.isNotEmpty()) {
            binding.layoutCartBar.visibility = View.VISIBLE

            // Hitung Total Item (Sum semua value di qtyMap)
            val totalItem = qtyMap.values.sum()
            binding.tvTotalItem.text = "$totalItem Item"

            // Hitung Total Harga
            var totalHarga = 0
            // Loop setiap item di keranjang
            cartMap.keys.forEach { id ->
                val harga = cartMap[id]?.hargaDiskon ?: 0
                val qty = qtyMap[id] ?: 0
                totalHarga += (harga * qty)
            }
            binding.tvTotalPrice.text = formatRupiah(totalHarga)

            // Update Text Detail (Nama Barang)
            val namaBarang = cartMap.values.joinToString(", ") { it.namaProduk }
            binding.tvDetailItem.text = if (namaBarang.length > 35) {
                namaBarang.take(35) + "..."
            } else {
                namaBarang
            }

        } else {
            // Sembunyikan jika kosong
            binding.layoutCartBar.visibility = View.GONE
        }
    }

    private fun goToPayment() {
        val intent = Intent(this, PaymentActivity::class.java)

        // PERBAIKAN: Cegah TransactionTooLargeException
        // Kita copy list produk tapi NULL-kan fotoUrl karena string Base64 sangat besar (>1MB)
        // yang menyebabkan crash saat pindah Activity.
        val produkListCleaned = ArrayList(cartMap.values.map { it.copy(fotoUrl = null) })

        // 2. List Quantity (Urutannya harus sama dengan produkListCleaned)
        val qtyList = ArrayList<Int>()
        for (produk in cartMap.values) {
            val q = qtyMap[produk.produkId] ?: 0
            qtyList.add(q)
        }

        // Hitung total harga final untuk dikirim
        var totalHarga = 0
        cartMap.keys.forEach { id ->
            val harga = cartMap[id]?.hargaDiskon ?: 0
            val qty = qtyMap[id] ?: 0
            totalHarga += (harga * qty)
        }

        intent.putParcelableArrayListExtra("LIST_PRODUK", produkListCleaned)
        intent.putIntegerArrayListExtra("LIST_QTY", qtyList)
        intent.putExtra("TOTAL_HARGA", totalHarga)

        startActivity(intent)
    }

    private fun formatRupiah(number: Int): String {
        val localeID = Locale("in", "ID")
        val formatRupiah = NumberFormat.getCurrencyInstance(localeID)
        return formatRupiah.format(number).replace("Rp", "Rp ")
    }
}