package com.example.foodlink_mobile

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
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
        val btnPrivacyPolicy = view.findViewById<LinearLayout>(R.id.btnPrivacyPolicy)
        val btnSecurityAccount = view.findViewById<LinearLayout>(R.id.btnSecurityAccount)
        val btnCustomerService = view.findViewById<LinearLayout>(R.id.btnCustomerService)
        val btnRatingReview = view.findViewById<LinearLayout>(R.id.btnRatingReviews)
        val btnAccountSetting = view.findViewById<LinearLayout>(R.id.btnAccountSettings)

        btnAccountSetting.setOnClickListener {
            val intent = Intent(activity, AccountSettingsActivity::class.java)
            startActivity(intent)
        }

        btnRatingReview.setOnClickListener {
            val intent = Intent(activity, RatingReviewActivity::class.java)
            startActivity(intent)
        }

        btnCustomerService.setOnClickListener {
            val intent = Intent(activity, CustomerServiceActivity::class.java)
            startActivity(intent)
        }

        btnPrivacyPolicy.setOnClickListener {
            val intent = Intent(activity, PrivacyPolicyActivity::class.java)
            startActivity(intent)
        }

        btnSecurityAccount.setOnClickListener {
            val intent = Intent(activity, SecurityActivity::class.java)
            startActivity(intent)
        }

        // 3. SET DATA NAMA & EMAIL (Otomatis panggil dari Session)
        tvName.text = sessionManager.getNama()
        tvEmail.text = sessionManager.getEmail()

    }
}