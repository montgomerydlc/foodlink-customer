package com.example.foodlink_mobile

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.data.ApiResponse
import com.example.foodlink_mobile.utils.LoadingDialog
import com.example.foodlink_mobile.utils.SessionManager
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.textfield.TextInputEditText
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class EditProfileActivity : AppCompatActivity() {

    private lateinit var sessionManager: SessionManager
    private lateinit var loadingDialog: LoadingDialog
    private lateinit var etFullName: TextInputEditText
    private lateinit var etEmail: TextInputEditText
    private lateinit var etPhone: TextInputEditText // Tambahkan ini
    private lateinit var etPassword: TextInputEditText
    private lateinit var actGender: AutoCompleteTextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_profile)

        sessionManager = SessionManager(this)
        loadingDialog = LoadingDialog(this)

        // 1. Inisialisasi View
        etFullName = findViewById(R.id.etFullName)
        etEmail = findViewById(R.id.etEmail)
        etPhone = findViewById(R.id.etPhone) // Inisialisasi ID baru
        etPassword = findViewById(R.id.etPassword)
        actGender = findViewById(R.id.actGender)
        val btnSave = findViewById<MaterialButton>(R.id.btnSave)
        val btnBack = findViewById<MaterialCardView>(R.id.btnBack)

        // 2. Setup Dropdown Gender
        val genders = arrayOf("Laki-laki", "Perempuan")
        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, genders)
        actGender.setAdapter(adapter)

        // 3. Tampilkan Data Saat Ini dari Session
        etFullName.setText(sessionManager.getNama())
        etEmail.setText(sessionManager.getEmail())
        etPhone.setText(sessionManager.getPhone()) // Ambil nomor telepon dari session
        actGender.setText(sessionManager.getGender(), false)

        // 4. Event Click
        btnBack.setOnClickListener { finish() }

        btnSave.setOnClickListener {
            performUpdate()
        }
    }

    private fun performUpdate() {
        val nama = etFullName.text.toString().trim()
        val email = etEmail.text.toString().trim()
        val phone = etPhone.text.toString().trim() // Ambil nilai phone
        val gender = actGender.text.toString().trim()
        val password = etPassword.text.toString().trim()

        // Validasi Dasar
        if (nama.isEmpty() || email.isEmpty() || gender.isEmpty() || phone.isEmpty()) {
            Toast.makeText(this, "Semua field kecuali password wajib diisi", Toast.LENGTH_SHORT).show()
            return
        }

        val token = "Bearer ${sessionManager.getToken()}"

        val passValue = if (password.isEmpty()) null else password
        val passConfirm = if (password.isEmpty()) null else password

        // Pastikan di ApiClient.updateProfile Anda sudah menambahkan parameter phone
        loadingDialog.show("Memperbarui profil...")
        ApiClient.instance.updateProfile(token, nama, gender, email, phone, passValue, passConfirm)
            .enqueue(object : Callback<ApiResponse> {
                override fun onResponse(call: Call<ApiResponse>, response: Response<ApiResponse>) {
                    loadingDialog.hide()
                    if (response.isSuccessful) {
                        val user = response.body()?.user
                        if (user != null) {
                            sessionManager.saveSession(
                                token = sessionManager.getToken() ?: "",
                                nama = user.namaLengkap,
                                email = user.email,
                                poin = sessionManager.getPoin(),
                                gender = user.jenisKelamin ?: "-",
                                phone = user.nomorTelepon ?: phone // Simpan nomor baru
                            )
                            Toast.makeText(this@EditProfileActivity, "Profil berhasil diperbarui", Toast.LENGTH_SHORT).show()
                            finish()
                        }
                    } else {
                        Toast.makeText(this@EditProfileActivity, "Update gagal", Toast.LENGTH_SHORT).show()
                    }
                }

                override fun onFailure(call: Call<ApiResponse>, t: Throwable) {
                    loadingDialog.hide()
                    Toast.makeText(this@EditProfileActivity, "Koneksi gagal: ${t.message}", Toast.LENGTH_SHORT).show()
                }
            })
    }
}