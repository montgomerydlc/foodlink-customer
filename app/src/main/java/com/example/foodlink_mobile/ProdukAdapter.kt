package com.example.foodlink_mobile.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.foodlink_mobile.R
import com.example.foodlink_mobile.data.Produk
import com.example.foodlink_mobile.databinding.ItemProdukBinding
import java.text.NumberFormat
import java.util.Locale

class ProdukAdapter(
    private val listProduk: List<Produk>,
    // Callback sekarang mengirim (Produk, JumlahBaru)
    private val onQtyChanged: (Produk, Int) -> Unit
) : RecyclerView.Adapter<ProdukAdapter.ViewHolder>() {

    private val BASE_IMAGE_URL = "https://laney-rebarbative-drake.ngrok-free.dev/storage/" // Sesuaikan URL Anda

    // PENTING: Menyimpan state jumlah pesanan per ID Produk
    private val quantities = mutableMapOf<Int, Int>()

    inner class ViewHolder(val binding: ItemProdukBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemProdukBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val data = listProduk[position]

        // Asumsi di Model Produk ada field 'stok: Int'
        // Jika belum ada, tambahkan di data class Produk
        val stokTersedia = data.stok ?: 0

        holder.binding.tvNamaProduk.text = data.namaProduk
        holder.binding.tvDeskripsiProduk.text = data.deskripsi
        holder.binding.tvHargaProduk.text = formatRupiah(data.hargaDiskon)
        holder.binding.tvStok.text = "Stok: $stokTersedia"

        // Gambar
        if (!data.fotoUrl.isNullOrEmpty()) {
            Glide.with(holder.itemView.context)
                .load(BASE_IMAGE_URL + data.fotoUrl)
                .into(holder.binding.imgProduk)
        } else {
            holder.binding.imgProduk.setImageResource(R.drawable.ic_launcher_foreground)
        }

        // --- LOGIKA COUNTER ---

        // Ambil jumlah saat ini dari map, default 0
        var currentQty = quantities[data.produkId] ?: 0

        // Fungsi update UI tombol
        fun updateButtonState() {
            holder.binding.tvQty.text = currentQty.toString()
            if (currentQty > 0) {
                holder.binding.btnTambah.visibility = View.GONE
                holder.binding.layoutQty.visibility = View.VISIBLE
            } else {
                holder.binding.btnTambah.visibility = View.VISIBLE
                holder.binding.layoutQty.visibility = View.GONE
            }
        }

        // Update UI awal
        updateButtonState()

        // 1. Klik Tombol "Tambah" (Pertama kali)
        holder.binding.btnTambah.setOnClickListener {
            if (stokTersedia > 0) {
                currentQty = 1
                quantities[data.produkId.toInt()] = currentQty
                updateButtonState()
                onQtyChanged(data, currentQty)
            } else {
                Toast.makeText(holder.itemView.context, "Stok Habis!", Toast.LENGTH_SHORT).show()
            }
        }

        // 2. Klik Plus (+)
        holder.binding.btnPlus.setOnClickListener {
            if (currentQty < stokTersedia) {
                currentQty++
                quantities[data.produkId] = currentQty
                updateButtonState()
                onQtyChanged(data, currentQty)
            } else {
                Toast.makeText(holder.itemView.context, "Stok maksimal tercapai", Toast.LENGTH_SHORT).show()
            }
        }

        // 3. Klik Minus (-)
        holder.binding.btnMinus.setOnClickListener {
            if (currentQty > 0) {
                currentQty--
                quantities[data.produkId] = currentQty
                updateButtonState()
                onQtyChanged(data, currentQty)
            }
        }
    }

    override fun getItemCount() = listProduk.size

    private fun formatRupiah(number: Int): String {
        val localeID = Locale("in", "ID")
        val format = NumberFormat.getCurrencyInstance(localeID)
        return format.format(number).replace("Rp", "Rp ")
    }
}