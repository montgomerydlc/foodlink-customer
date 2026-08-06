package com.example.foodlink_mobile

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.RelativeLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.data.ApiResponse
import com.example.foodlink_mobile.utils.LoadingDialog
import com.example.foodlink_mobile.utils.SessionManager
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class AccountSettingsActivity : AppCompatActivity() {

    private lateinit var sessionManager: SessionManager
    private lateinit var loadingDialog: LoadingDialog

    private lateinit var tvName: TextView
    private lateinit var tvEmail: TextView
    // tvPoin dihapus dari sini
    private lateinit var tvPhone: TextView
    private lateinit var tvGender: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_account_settings)

        sessionManager = SessionManager(this)
        loadingDialog = LoadingDialog(this)

        // 1. Hubhubung View (tvPoin dihapus dari daftar ini)
        val btnBack = findViewById<MaterialCardView>(R.id.btnBack)
        tvName = findViewById(R.id.tvUserName)
        tvEmail = findViewById(R.id.tvUserEmail)
        tvPhone = findViewById(R.id.tvUserPhone)
        tvGender = findViewById(R.id.tvUserGender)

        val menuEditProfile = findViewById<RelativeLayout>(R.id.menuEditProfile)
        val menuLanguage = findViewById<RelativeLayout>(R.id.menuLanguage)
        val btnLogout = findViewById<MaterialButton>(R.id.btnLogout)

        // 2. Setup Padding System Bars
        val mainView = findViewById<androidx.coordinatorlayout.widget.CoordinatorLayout>(R.id.main)
        ViewCompat.setOnApplyWindowInsetsListener(mainView) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // 3. Jalankan logika data
        displayDataFromSession()
        fetchLatestUserData()

        // 4. Event Click
        btnBack.setOnClickListener { finish() }

        menuEditProfile.setOnClickListener {
            val intent = Intent(this, EditProfileActivity::class.java)
            startActivity(intent)
        }

        menuLanguage.setOnClickListener {
            Toast.makeText(this, "Pilihan bahasa segera tersedia", Toast.LENGTH_SHORT).show()
        }

        btnLogout.setOnClickListener {
            showLogoutDialog()
        }
    }

    private fun displayDataFromSession() {
        tvName.text = sessionManager.getNama()
        tvEmail.text = sessionManager.getEmail()

        val phone = sessionManager.getPhone()
        val gender = sessionManager.getGender()

        // Logika tampilan untuk phone dan gender
        tvPhone.text = if (phone == "-" || phone.isNullOrEmpty()) "Belum diatur" else phone
        tvGender.text = if (gender == "-" || gender.isNullOrEmpty()) "Belum diatur" else gender
    }

    private fun fetchLatestUserData() {
        val token = sessionManager.getToken() ?: return
        loadingDialog.show("Sinkronisasi data...")

        ApiClient.instance.getProfile("Bearer $token").enqueue(object : Callback<ApiResponse> {
            override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                loadingDialog.hide()
                if (response.isSuccessful) {
                    val user = response.body()?.user
                    if (user != null) {
                        // Simpan ke session (poin tetap dikirim ke sessionManager agar tidak error di class lain)
                        sessionManager.saveSession(
                            token = sessionManager.getToken() ?: "",
                            nama = user.namaLengkap,
                            email = user.email,
                            poin = user.poin,
                            gender = user.jenisKelamin ?: "-",
                            phone = user.nomorTelepon ?: "-"
                        )

                        // Update UI (Tanpa memanggil tvPoin)
                        tvName.text = user.namaLengkap
                        tvEmail.text = user.email
                        tvPhone.text = user.nomorTelepon ?: "Belum diatur"
                        tvGender.text = user.jenisKelamin ?: "Belum diatur"
                    }
                } else {
                    Log.e("API_ERROR", "Gagal load data server")
                }
            }

            override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                loadingDialog.hide()
                Log.e("API_FAILURE", "Koneksi terputus: ${t.message}")
            }
        })
    }

    private fun showLogoutDialog() {
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Keluar?")
        builder.setMessage("Apakah Anda yakin ingin keluar?")
        builder.setPositiveButton("Keluar") { _, _ ->
            sessionManager.logout()
            val intent = Intent(this, LoginActivity2::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
        builder.setNegativeButton("Batal", null)

        val dialog = builder.create()
        dialog.show()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(
            androidx.core.content.ContextCompat.getColor(this, android.R.color.holo_red_dark)
        )
    }
}