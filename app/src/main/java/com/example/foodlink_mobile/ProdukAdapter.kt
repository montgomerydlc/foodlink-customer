package com.example.foodlink_mobile.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.foodlink_mobile.R // Pastikan R di-import dari package Anda
import com.example.foodlink_mobile.data.Produk
import com.example.foodlink_mobile.databinding.ItemProdukBinding
import java.text.NumberFormat
import java.util.Locale

class ProdukAdapter(
    private val listProduk: List<Produk>,
    private val onAddClick: (Produk) -> Unit
) : RecyclerView.Adapter<ProdukAdapter.ViewHolder>() {

    // 1. TAMBAHKAN BASE URL GAMBAR
    // Ganti URL ini setiap kali ngrok di-restart.
    // Pastikan diakhiri dengan "/storage/" (jika pakai php artisan storage:link)
    private val BASE_IMAGE_URL = "https://laney-rebarbative-drake.ngrok-free.dev/storage/"

    inner class ViewHolder(val binding: ItemProdukBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemProdukBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val data = listProduk[position]

        // Set Text
        holder.binding.tvNamaProduk.text = data.namaProduk
        holder.binding.tvHargaProduk.text = formatRupiah(data.hargaPoin)

        // 2. PERBAIKAN LOAD GAMBAR
        // Cek nama variabel di Model Produk.kt Anda.
        // Jika namanya 'gambar', gunakan data.gambar. Jika 'fotoUrl', gunakan data.fotoUrl.
        // Di sini saya asumsikan namanya 'gambar' sesuai standar Laravel controller.
        val namaFileGambar = data.fotoUrl // <-- Sesuaikan ini dengan Model Produk.kt Anda!

        if (!namaFileGambar.isNullOrEmpty()) {
            // Gabungkan URL Server + Nama File
            val fullUrl = BASE_IMAGE_URL + namaFileGambar

            Glide.with(holder.itemView.context)
                .load(fullUrl)
                .placeholder(R.drawable.ic_launcher_foreground) // Ganti dengan gambar default project
                .error(R.drawable.ic_launcher_background)       // Ganti dengan gambar error project
                .into(holder.binding.imgProduk)
        } else {
            // Jika tidak ada gambar di database, pakai gambar default
            holder.binding.imgProduk.setImageResource(R.drawable.ic_launcher_foreground)
        }

        // Klik Tombol Tambah
        holder.binding.btnTambah.setOnClickListener {
            onAddClick(data)
        }
    }

    override fun getItemCount() = listProduk.size

    private fun formatRupiah(number: Int): String {
        val localeID = Locale("in", "ID")
        val format = NumberFormat.getCurrencyInstance(localeID)
        return format.format(number).replace("Rp", "Rp ")
    }
}