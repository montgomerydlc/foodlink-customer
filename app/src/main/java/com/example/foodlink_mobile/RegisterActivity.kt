package com.example.foodlink_mobile

import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.data.ApiResponse
import com.example.foodlink_mobile.utils.LoadingDialog
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class RegisterActivity : AppCompatActivity() {

    private lateinit var loadingDialog: LoadingDialog

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_register)

        loadingDialog = LoadingDialog(this)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // 1. Sesuaikan Casting ke TextInputEditText dan MaterialButton
        val etNama = findViewById<TextInputEditText>(R.id.etNama)
        val etEmail = findViewById<TextInputEditText>(R.id.etEmail)
        val etPassword = findViewById<TextInputEditText>(R.id.etPassword)
        val etPasswordConfirm = findViewById<TextInputEditText>(R.id.etPasswordConfirm)
        val btnRegister = findViewById<MaterialButton>(R.id.btnRegister)

        btnRegister.setOnClickListener {
            val nama = etNama.text.toString().trim()
            val email = etEmail.text.toString().trim()
            val pass = etPassword.text.toString().trim()
            val passConfirm = etPasswordConfirm.text.toString().trim()

            // 2. Validasi Input Kosong
            if (nama.isEmpty() || email.isEmpty() || pass.isEmpty() || passConfirm.isEmpty()) {
                Toast.makeText(this, "Semua field wajib diisi", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // 3. Validasi Kecocokan Password
            if (pass != passConfirm) {
                etPasswordConfirm.error = "Password tidak cocok"
                etPasswordConfirm.requestFocus()
                return@setOnClickListener
            }

            // 4. Validasi Panjang Password (opsional tapi disarankan)
            if (pass.length < 8) {
                etPassword.error = "Minimal 8 karakter"
                etPassword.requestFocus()
                return@setOnClickListener
            }

            loadingDialog.show("Sedang mendaftar...")

            ApiClient.instance.register(nama, email, pass, passConfirm)
                .enqueue(object : Callback<ApiResponse> {
                    override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                        loadingDialog.hide()
                        if (response.isSuccessful) {
                            Toast.makeText(this@RegisterActivity, "Register Berhasil! Silakan login.", Toast.LENGTH_LONG).show()
                            finish()
                        } else {
                            // Menampilkan pesan error dari server jika ada
                            val errorMsg = response.errorBody()?.string() ?: "Gagal mendaftar"
                            Toast.makeText(this@RegisterActivity, "Register Gagal: $errorMsg", Toast.LENGTH_LONG).show()
                        }
                    }
                    override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                        loadingDialog.hide()
                        Toast.makeText(this@RegisterActivity, "Error Jaringan: ${t.message}", Toast.LENGTH_LONG).show()
                    }
                })
        }
    }
}