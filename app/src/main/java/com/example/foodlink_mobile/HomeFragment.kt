package com.example.foodlink_mobile

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.data.ApiResponse
import com.example.foodlink_mobile.utils.SessionManager
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class HomeFragment : Fragment() {

    private lateinit var sessionManager: SessionManager
    private lateinit var tvPoinValue: TextView
    private lateinit var swipeRefresh: SwipeRefreshLayout

    // Optional: Jika Anda punya TextView untuk Nama di Home
    // private lateinit var tvUserName: TextView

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
        // requireContext() aman dipanggil di sini
        sessionManager = SessionManager(requireContext())

        // 2. Hubungkan Komponen UI
        tvPoinValue = view.findViewById(R.id.tvPoinValue)
        swipeRefresh = view.findViewById(R.id.swipeRefreshLayout)

        // (Optional) Inisialisasi TextView Nama jika ada
        // tvUserName = view.findViewById(R.id.tvUserNameHome)

        // 3. Tampilkan Data Awal (Dari Cache HP / Session yang tersimpan saat Login)
        updateUI()

        // 4. Logika Swipe to Refresh
        swipeRefresh.setOnRefreshListener {
            ambilDataTerbaruDariServer()
        }
    }

    // --- FUNGSI UPDATE TAMPILAN ---
    private fun updateUI() {
        // Cek apakah fragment masih nempel (mencegah crash saat pindah tab cepat)
        if (!isAdded) return

        if (sessionManager.isLogin()) {
            val formattedPoin = sessionManager.getFormattedPoin()
            tvPoinValue.text = "$formattedPoin"

            // (Optional) Update nama
            // tvUserName.text = "Halo, ${sessionManager.getNama()}"
        } else {
            tvPoinValue.text = "0"
        }
    }

    // --- FUNGSI AMBIL DATA BARU (API) ---
    // --- FUNGSI AMBIL DATA BARU (API) ---
    private fun ambilDataTerbaruDariServer() {
        val currentToken = sessionManager.getToken()

        // Jika token null/kosong, jangan panggil API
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

                    // TAMBAHKAN BLOK TRY-CATCH UNTUK MENCEGAH FORCE CLOSE
                    try {
                        if (apiResponse != null) {

                            // 1. Cek apakah objek User ada?
                            // Kadang server kirim { "message": "success", "user": null }
                            if (apiResponse.user == null) {
                                Toast.makeText(context, "Data user kosong dari server", Toast.LENGTH_SHORT).show()
                                return
                            }

                            // 2. Logika Token Aman
                            // Jika apiResponse.token NULL, pakai currentToken.
                            // Jika currentToken juga NULL (mustahil sih), pakai string kosong "".
                            val tokenToSave = apiResponse.token ?: currentToken ?: ""

                            // 3. Simpan Session
                            // Pastikan tidak ada field user yang null
                            sessionManager.saveSession(
                                token = tokenToSave,
                                nama = apiResponse.user.namaLengkap ?: "Pengguna", // Cegah null pada nama
                                email = apiResponse.user.email ?: "-", // Cegah null pada email
                                poin = apiResponse.user.poin // Int tidak mungkin null jika primitif, tapi hati-hati jika Integer
                            )

                            updateUI()
                            Toast.makeText(context, "Saldo Poin Diperbarui!", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "Response Body Kosong", Toast.LENGTH_SHORT).show()
                        }
                    } catch (e: Exception) {
                        // JIKA MASIH ERROR, APLIKASI TIDAK AKAN KELUAR, TAPI MUNCUL PESAN INI:
                        e.printStackTrace()
                        Toast.makeText(context, "Gagal memproses data: ${e.message}", Toast.LENGTH_LONG).show()
                    }

                } else {
                    // Handle jika Token Expired (401)
                    if (response.code() == 401) {
                        sessionManager.logout()
                        Toast.makeText(context, "Sesi habis, silakan login ulang", Toast.LENGTH_SHORT).show()
                        // Opsional: Intent ke LoginActivity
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