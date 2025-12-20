package com.example.foodlink_mobile

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.Toast
import androidx.fragment.app.Fragment

class HistoryFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Inflate layout fragment_history.xml yang baru dibuat
        return inflater.inflate(R.layout.fragment_history, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Contoh inisialisasi tombol (sesuai layout)
        val btnBack = view.findViewById<Button>(R.id.btnBack)
        val btnShare = view.findViewById<Button>(R.id.btnShare)

        btnBack.setOnClickListener {
            // Logika tombol kembali (Misal: kembali ke Home)
            // Karena ini di dalam navigasi tab, mungkin Anda ingin memindahkan tab ke Home
            // atau menutup aplikasi, tapi untuk contoh kita tampilkan Toast dulu.
            Toast.makeText(context, "Kembali ditekan", Toast.LENGTH_SHORT).show()
        }

        btnShare.setOnClickListener {
            Toast.makeText(context, "Bagikan ditekan", Toast.LENGTH_SHORT).show()
        }
    }
}