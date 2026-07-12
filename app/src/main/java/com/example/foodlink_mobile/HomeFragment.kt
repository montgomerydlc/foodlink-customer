package com.example.foodlink_mobile

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.cardview.widget.CardView
import androidx.fragment.app.Fragment
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import androidx.viewpager2.widget.ViewPager2
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.data.ApiResponse
import com.example.foodlink_mobile.utils.SessionManager
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import kotlin.jvm.java
import com.example.foodlink_mobile.adapter.CarouselAdapter
import com.example.foodlink_mobile.ui.flashsale.FlashSaleActivity

class HomeFragment : Fragment() {

    // Variabel untuk Logic Data/API
    private lateinit var sessionManager: SessionManager
    private lateinit var tvPoinValue: TextView
    private lateinit var swipeRefresh: SwipeRefreshLayout

    // Variabel untuk Carousel (Slider)
    private lateinit var viewPager: ViewPager2
    private lateinit var dot1: CardView
    private lateinit var dot2: CardView
    private lateinit var dot3: CardView

    private lateinit var btnMenuToko: LinearLayout

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Pastikan layout xml Anda bernama fragment_home
        return inflater.inflate(R.layout.fragment_home, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)



        // 1. Inisialisasi Session Manager
        sessionManager = SessionManager(requireContext())

        // 2. Hubungkan Komponen UI (API & Layout Utama)
        tvPoinValue = view.findViewById(R.id.tvPoinValue)
        swipeRefresh = view.findViewById(R.id.swipeRefreshLayout)

        // 3. Hubungkan Komponen UI (Carousel & Indikator)
        viewPager = view.findViewById(R.id.carouselViewPager)
        dot1 = view.findViewById(R.id.dot1)
        dot2 = view.findViewById(R.id.dot2)
        dot3 = view.findViewById(R.id.dot3)

        val images = listOf(
            R.drawable.banner,
            R.drawable.banner2,
            R.drawable.banner3
        )

        val adapter = CarouselAdapter(images)
        viewPager.adapter = adapter

        // Logic agar titik indikator berubah warna saat digeser
        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                updateIndicators(position)
            }
        })

        btnMenuToko = view.findViewById(R.id.btnMenuToko)

        btnMenuToko.setOnClickListener {
            val intent = Intent(requireContext(), ShopListActivity::class.java)
            startActivity(intent)
        }

        val btnFlashsale = view.findViewById<LinearLayout>(R.id.btnMenuFlashsale)

        btnFlashsale.setOnClickListener {
            val intent = Intent(activity, FlashSaleActivity::class.java)
            startActivity(intent)
        }

        val btnDonate = view.findViewById<LinearLayout>(R.id.btnMenuGratis)

        btnDonate.setOnClickListener {
            val intent = Intent(activity, DonationProductActivity::class.java)
            startActivity(intent)
        }

        val btnVoucher = view.findViewById<LinearLayout>(R.id.btnVoucher)

        btnVoucher.setOnClickListener {
            val intent = Intent(activity, VoucherActivity::class.java)
            startActivity(intent)
        }

        updateUI()

        swipeRefresh.setOnRefreshListener {
            ambilDataTerbaruDariServer()
        }
    }

    // --- FUNGSI UPDATE INDIKATOR CAROUSEL ---
    private fun updateIndicators(position: Int) {
        // Warna Aktif (Hijau) dan Tidak Aktif (Abu-abu)
        val activeColor = Color.parseColor("#5CAB56")
        val inactiveColor = Color.parseColor("#DDDDDD")

        // Ubah warna background CardView (titik) sesuai posisi
        dot1.setCardBackgroundColor(if (position == 0) activeColor else inactiveColor)
        dot2.setCardBackgroundColor(if (position == 1) activeColor else inactiveColor)
        dot3.setCardBackgroundColor(if (position == 2) activeColor else inactiveColor)
    }

    // --- FUNGSI UPDATE TAMPILAN POIN ---
    private fun updateUI() {
        if (!isAdded) return // Cegah crash

        if (sessionManager.isLogin()) {
            val formattedPoin = sessionManager.getFormattedPoin()
            tvPoinValue.text = formattedPoin
        } else {
            tvPoinValue.text = "0"
        }
    }

    // --- FUNGSI AMBIL DATA BARU (API) ---
    private fun ambilDataTerbaruDariServer() {
        val currentToken = sessionManager.getToken()

        if (currentToken.isNullOrEmpty()) {
            swipeRefresh.isRefreshing = false
            return
        }

        ApiClient.instance.getProfile("Bearer $currentToken").enqueue(object : Callback<ApiResponse> {

            override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                if (!isAdded) return
                swipeRefresh.isRefreshing = false

                if (response.isSuccessful) {
                    val apiResponse = response.body()

                    try {
                        if (apiResponse != null) {
                            if (apiResponse.user == null) {
                                Toast.makeText(context, "Data user kosong dari server", Toast.LENGTH_SHORT).show()
                                return
                            }

                            // Logika simpan token (gunakan token lama jika baru null)
                            val tokenToSave = apiResponse.token ?: currentToken ?: ""

                            // Simpan ke Session
                            sessionManager.saveSession(
                                token = tokenToSave,
                                nama = apiResponse.user.namaLengkap ?: "Pengguna",
                                email = apiResponse.user.email ?: "-",
                                poin = apiResponse.user.poin,
                                gender = apiResponse.user.jenisKelamin ?: "-",
                                phone = apiResponse.user.nomorTelepon ?: "-"
                            )

                            updateUI()
                            Toast.makeText(context, "Saldo Poin Diperbarui!", Toast.LENGTH_SHORT).show()
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                        Toast.makeText(context, "Gagal memproses data: ${e.message}", Toast.LENGTH_LONG).show()
                    }

                } else {
                    if (response.code() == 401) {
                        sessionManager.logout()
                        Toast.makeText(context, "Sesi habis, silakan login ulang", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(context, "Gagal memuat: ${response.code()}", Toast.LENGTH_SHORT).show()
                    }
                }
            }

            override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                if (!isAdded) return
                swipeRefresh.isRefreshing = false
                Toast.makeText(context, "Koneksi Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }
}