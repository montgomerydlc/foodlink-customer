package com.example.foodlink_mobile

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.foodlink_mobile.adapter.HistoryAdapter
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.data.HistoryResponse
import com.example.foodlink_mobile.data.Transaksi
import com.example.foodlink_mobile.databinding.FragmentHistoryBinding
import com.example.foodlink_mobile.utils.SessionManager
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class HistoryFragment : Fragment() {

    private var _binding: FragmentHistoryBinding? = null
    private val binding get() = _binding!!
    private lateinit var sessionManager: SessionManager

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        sessionManager = SessionManager(requireContext())
        binding.rvHistory.layoutManager = LinearLayoutManager(context)

        loadHistory()
    }

    private fun loadHistory() {
        val token = sessionManager.getToken()
        if (token == null) return

        binding.progressBar.visibility = View.VISIBLE

        // Pastikan Anda membuat fungsi getHistory di ApiService
        ApiClient.instance.getHistory("Bearer $token").enqueue(object : Callback<HistoryResponse> {
            override fun onResponse(call: Call<HistoryResponse>, response: Response<HistoryResponse>) {
                if (!isAdded) return
                binding.progressBar.visibility = View.GONE

                if (response.isSuccessful) {
                    val list = response.body()?.data ?: emptyList()

                    if (list.isEmpty()) {
                        binding.tvEmpty.visibility = View.VISIBLE
                        binding.rvHistory.visibility = View.GONE
                    } else {
                        binding.tvEmpty.visibility = View.GONE
                        binding.rvHistory.visibility = View.VISIBLE

                        // Set Adapter
                        val adapter = HistoryAdapter(list)
                        binding.rvHistory.adapter = adapter
                    }
                } else {
                    val errorBody = response.errorBody()?.string() ?: "Unknown error"
                    val errorCode = response.code() // misal: 404, 500, 401

                    // Tampilkan detail error di Toast agar kita tahu masalahnya
                    Toast.makeText(context, "Gagal ($errorCode): $errorBody", Toast.LENGTH_LONG).show()

                    // Print ke Logcat juga (cek di tab Logcat Android Studio)
                    android.util.Log.e("HISTORY_ERROR", "Code: $errorCode | Body: $errorBody")
                }
            }

            override fun onFailure(call: Call<HistoryResponse>, t: Throwable) {
                if (!isAdded) return
                binding.progressBar.visibility = View.GONE
                Toast.makeText(context, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}