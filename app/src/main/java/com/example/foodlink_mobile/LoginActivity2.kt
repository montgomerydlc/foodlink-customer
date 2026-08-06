package com.example.foodlink_mobile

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
import com.example.foodlink_mobile.utils.LoadingDialog
import com.example.foodlink_mobile.utils.SessionManager // Import SessionManager Anda
import org.json.JSONObject
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class LoginActivity2 : AppCompatActivity() {

    private lateinit var sessionManager: SessionManager
    private lateinit var loadingDialog: LoadingDialog

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_login2)

        // 1. Inisialisasi SessionManager & LoadingDialog
        sessionManager = SessionManager(this)
        loadingDialog = LoadingDialog(this)

        // Cek jika user sudah login sebelumnya, langsung ke Dashboard
        if (sessionManager.isLogin()) {
            startActivity(Intent(this, DashboardActivity::class.java))
            finish()
            return
        }

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val etEmail = findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.etEmailLogin)
        val etPassword = findViewById<com.google.android.material.textfield.TextInputEditText>(R.id.etPasswordLogin)
        val btnLogin = findViewById<com.google.android.material.button.MaterialButton>(R.id.btnLogin)
        val btnKeRegister = findViewById<TextView>(R.id.btnKeRegister)

        btnKeRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }

        btnLogin.setOnClickListener {
            val email = etEmail.text.toString().trim()
            val password = etPassword.text.toString().trim()

            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Email dan Password wajib diisi", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            loadingDialog.show("Sedang login...")

            ApiClient.instance.login(email, password).enqueue(object : Callback<ApiResponse> {
                override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                    loadingDialog.hide()
                    if (response.isSuccessful) {
                        val apiResponse = response.body()
                        if (apiResponse != null) {

                            // 2. SIMPAN SESSION DENGAN BENAR
                            // Gunakan "?:" untuk menangani data null dari API
                            sessionManager.saveSession(
                                token = apiResponse.token ?: "",
                                nama = apiResponse.user?.namaLengkap ?: "Pengguna",
                                email = apiResponse.user?.email ?: email,
                                poin = apiResponse.user?.poin ?: 0
                            )

                            Toast.makeText(this@LoginActivity2, "Selamat datang, ${apiResponse.user?.namaLengkap ?: "Pengguna"}!", Toast.LENGTH_SHORT).show()

                            val intent = Intent(this@LoginActivity2, DashboardActivity::class.java)
                            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                            startActivity(intent)
                            finish()
                        }
                    } else {
                        try {
                            val errorBody = response.errorBody()?.string()
                            val jsonObject = JSONObject(errorBody ?: "")
                            val message = jsonObject.optString("message", "Login Gagal")
                            Toast.makeText(this@LoginActivity2, message, Toast.LENGTH_LONG).show()
                        } catch (e: Exception) {
                            Toast.makeText(this@LoginActivity2, "Gagal Login: ${response.message()}", Toast.LENGTH_SHORT).show()
                        }
                    }
                }

                override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                    loadingDialog.hide()
                    Log.e("LoginFailure", "Network Error: ${t.message}")
                    Toast.makeText(this@LoginActivity2, "Gagal terhubung ke server.", Toast.LENGTH_LONG).show()
                }
            })
        }
    }
}