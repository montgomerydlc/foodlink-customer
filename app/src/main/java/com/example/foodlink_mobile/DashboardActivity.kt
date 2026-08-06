package com.example.foodlink_mobile

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import com.google.android.material.floatingactionbutton.FloatingActionButton

class DashboardActivity : AppCompatActivity() {

    // Variabel warna (mengambil dari resource atau hex langsung)
    private val colorActive = Color.parseColor("#5CAB56") // Hijau
    private val colorInactive = Color.parseColor("#9E9E9E") // Abu-abu

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_dashboard)

        // --- 1. SETUP WINDOW INSETS (Agar tidak tertimpa navigasi HP) ---

        // A. Layout Utama (R.id.main) -> Hanya atur Padding ATAS (Status Bar)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            // Kiri, Atas, Kanan, Bawah=0 (Karena bawah diurus oleh bottomNav)
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0)
            insets
        }

        // B. Bottom Navigation -> Hanya atur Padding BAWAH
        val bottomNavContainer = findViewById<LinearLayout>(R.id.bottomNavigation)
        ViewCompat.setOnApplyWindowInsetsListener(bottomNavContainer) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            // Tambahkan padding di dalam container nav agar icon naik ke atas
            v.setPadding(0, 0, 0, systemBars.bottom)
            insets
        }

        // --- 2. INISIALISASI TOMBOL NAVIGASI ---
        val navHome = findViewById<LinearLayout>(R.id.navHome)
        val navHistory = findViewById<LinearLayout>(R.id.navHistory)
        val navProfile = findViewById<LinearLayout>(R.id.navProfile)

        // Load halaman pertama kali (Home)
        if (savedInstanceState == null) {
            loadFragment(HomeFragment())
            updateNavUI("home")
        }

        // --- 3. KLIK LISTENER ---

        navHome.setOnClickListener {
            loadFragment(HomeFragment())
            updateNavUI("home")
        }

        navHistory.setOnClickListener {
            // Pastikan Anda sudah membuat file HistoryFragment.kt
            // Jika belum, buat file kosong dulu agar tidak error
            loadFragment(HistoryFragment())
            updateNavUI("history")
        }

        navProfile.setOnClickListener {
            loadFragment(ProfileFragment())
            updateNavUI("profile")
        }

        // --- 4. AI CHAT FAB ---
        val fabAiChat = findViewById<FloatingActionButton>(R.id.fabAiChat)
        fabAiChat.setOnClickListener {
            val intent = Intent(this, AiChatActivity::class.java)
            startActivity(intent)
        }
    }

    // Fungsi ganti Fragment
    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }

    // Fungsi Ubah Warna Icon & Text
    private fun updateNavUI(selectedMenu: String) {
        val ivHome = findViewById<ImageView>(R.id.ivNavHome)
        val tvHome = findViewById<TextView>(R.id.tvNavHome)

        val ivHistory = findViewById<ImageView>(R.id.ivNavHistory)
        val tvHistory = findViewById<TextView>(R.id.tvNavHistory)

        val ivProfile = findViewById<ImageView>(R.id.ivNavProfile)
        val tvProfile = findViewById<TextView>(R.id.tvNavProfile)

        // Reset semua ke warna Inactive (Abu-abu)
        ivHome.setColorFilter(colorInactive)
        tvHome.setTextColor(colorInactive)

        ivHistory.setColorFilter(colorInactive)
        tvHistory.setTextColor(colorInactive)

        ivProfile.setColorFilter(colorInactive)
        tvProfile.setTextColor(colorInactive)

        // Set warna Active (Hijau) sesuai menu yang dipilih
        when (selectedMenu) {
            "home" -> {
                ivHome.setColorFilter(colorActive)
                tvHome.setTextColor(colorActive)
            }
            "history" -> {
                ivHistory.setColorFilter(colorActive)
                tvHistory.setTextColor(colorActive)
            }
            "profile" -> {
                ivProfile.setColorFilter(colorActive)
                tvProfile.setTextColor(colorActive)
            }
        }
    }
}