package com.example.foodlink_mobile

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.data.ApiResponse
import org.json.JSONObject
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import com.example.foodlink_mobile.utils.SessionManager

class LoginActivity2 : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_login2)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // --- Inisialisasi View ---
        val etEmail = findViewById<EditText>(R.id.etEmailLogin)
        val etPassword = findViewById<EditText>(R.id.etPasswordLogin)
        val btnLogin = findViewById<Button>(R.id.btnLogin)
        val btnKeRegister = findViewById<TextView>(R.id.btnKeRegister)

        // Pindah ke Register
        btnKeRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }

        // Proses Login
        btnLogin.setOnClickListener {
            val email = etEmail.text.toString().trim() // Trim spasi
            val password = etPassword.text.toString().trim()

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Email dan Password wajib diisi", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // Tampilkan Loading (Opsional: Bisa tambah ProgressDialog)
            Toast.makeText(this, "Sedang login...", Toast.LENGTH_SHORT).show()

            ApiClient.instance.login(email, password).enqueue(object : Callback<ApiResponse> {
                override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                    if (response.isSuccessful) {
                        val apiResponse = response.body()
                        if (apiResponse != null) {

                            // --- PERUBAHAN DISINI ---
                            // Kita gunakan SessionManager untuk simpan Token + Data User sekaligus
                            val sessionManager = SessionManager(this@LoginActivity2)
                            sessionManager.saveSession(
                                token = apiResponse.token ?: "",
                                nama = apiResponse.user.namaLengkap,
                                email = apiResponse.user.email,
                                poin = apiResponse.user.poin // Pastikan nama variabel di User.kt adalah 'poin' atau 'poinReward'
                            )
                            // ------------------------

                            Toast.makeText(this@LoginActivity2, "Selamat datang, ${apiResponse.user.namaLengkap}!", Toast.LENGTH_SHORT).show()

                            val intent = Intent(this@LoginActivity2, DashboardActivity::class.java)
                            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                            startActivity(intent)
                            finish()
                        }
                    } else {
                        // Login GAGAL (401, 403, 422, 500)
                        try {
                            // Coba baca pesan error dari JSON Laravel
                            val errorBody = response.errorBody()?.string()
                            val jsonObject = JSONObject(errorBody ?: "")
                            val message = jsonObject.optString("message", "Login Gagal")

                            if (response.code() == 403) {
                                // Akun Diblokir
                                showBlockedAlert(message)
                            } else {
                                // Password Salah atau Error Lain
                                Toast.makeText(this@LoginActivity2, message, Toast.LENGTH_LONG).show()
                            }
                        } catch (e: Exception) {
                            // Jika gagal parse JSON (misal HTML error 500), tampilkan generic error
                            Log.e("LoginError", "Gagal parse error: ${e.message}")
                            Toast.makeText(this@LoginActivity2, "Terjadi kesalahan server (${response.code()})", Toast.LENGTH_SHORT).show()
                        }
                    }
                }

                override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                    // Error Koneksi (Internet mati / Server mati)
                    Log.e("LoginFailure", "Network Error: ${t.message}")
                    Toast.makeText(this@LoginActivity2, "Gagal terhubung ke server. Cek koneksi internet.", Toast.LENGTH_LONG).show()
                }
            })
        }
    }

    private fun simpanToken(token: String?) {
        if (token == null) return
        val sharedPref = getSharedPreferences("foodlink_prefs", Context.MODE_PRIVATE)
        with (sharedPref.edit()) {
            putString("AUTH_TOKEN", token)
            apply()
        }
    }

    // Fungsi menampilkan Alert Dialog Blokir
    private fun showBlockedAlert(message: String) {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Akses Ditolak")
            .setMessage(message) // Pesan dari server (misal: "Akun diblokir karena...")
            .setPositiveButton("OK") { dialog, _ -> dialog.dismiss() }
            .show()
    }
}