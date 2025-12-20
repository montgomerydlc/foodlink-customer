package com.example.foodlink_mobile

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.example.foodlink_mobile.utils.SessionManager // Import SessionManager

class ProfileFragment : Fragment() {

    private lateinit var sessionManager: SessionManager

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_profile, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 1. Inisialisasi SessionManager
        sessionManager = SessionManager(requireContext())

        // 2. Hubungkan dengan ID di XML (fragment_profile.xml)
        val tvName = view.findViewById<TextView>(R.id.tvUserName)
        val tvEmail = view.findViewById<TextView>(R.id.tvUserPhone) // Kita pakai ID tvUserPhone untuk menampilkan Email
        val btnLogout = view.findViewById<Button>(R.id.btnLogout)

        // 3. SET DATA NAMA & EMAIL (Otomatis panggil dari Session)
        tvName.text = sessionManager.getNama()
        tvEmail.text = sessionManager.getEmail()

        // 4. Logika Tombol Logout
        btnLogout.setOnClickListener {
            sessionManager.logout() // Hapus semua data sesi
            Toast.makeText(context, "Berhasil Logout", Toast.LENGTH_SHORT).show()

            // Kembali ke LoginActivity2
            val intent = Intent(activity, LoginActivity2::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            requireActivity().finish()
        }
    }
}