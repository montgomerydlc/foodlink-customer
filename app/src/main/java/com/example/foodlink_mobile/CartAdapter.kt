package com.example.foodlink_mobile.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.foodlink_mobile.R
import com.example.foodlink_mobile.data.Produk
import com.example.foodlink_mobile.databinding.ItemCartSimpleBinding
import java.text.NumberFormat
import java.util.Locale

// PERBAIKAN: Tambahkan parameter 'listQty: List<Int>' di constructor
class CartAdapter(
    private val listCart: List<Produk>,
    private val listQty: List<Int>
) : RecyclerView.Adapter<CartAdapter.ViewHolder>() {

    // Ganti URL ini dengan URL ngrok aktif Anda (akhiri dengan /)
    private val BASE_IMAGE_URL = "https://laney-rebarbative-drake.ngrok-free.dev/storage/"

    inner class ViewHolder(val binding: ItemCartSimpleBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemCartSimpleBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = listCart[position]
        val qty = listQty[position] // Ambil jumlah barang sesuai posisi

        // Hitung Subtotal per item
        val subtotal = item.hargaDiskon * qty

        // 1. Set Nama
        holder.binding.tvItemName.text = item.namaProduk

        // 2. Set Harga & Jumlah (Contoh: "Rp 15.000 x 2")
        holder.binding.tvItemPrice.text = "${formatRupiah(item.hargaDiskon)} x $qty"

        // 3. (Opsional) Jika di XML ada TextView untuk subtotal, aktifkan baris ini:
        // holder.binding.tvSubtotal.text = formatRupiah(subtotal)

        // 4. Load Gambar (Jika XML mendukung ImageView)
        // Pastikan id ImageView di XML adalah 'imgItem' (atau sesuaikan)
        if (!item.fotoUrl.isNullOrEmpty()) {
            // Cek dulu apakah di layout XML ada view dengan id imgItem
            // Jika error merah, sesuaikan nama ID-nya dengan XML Anda
            Glide.with(holder.itemView.context)
                .load(BASE_IMAGE_URL + item.fotoUrl)
                .placeholder(R.drawable.ic_launcher_foreground)
                .into(holder.binding.imgItem)
        }
    }

    override fun getItemCount() = listCart.size

    private fun formatRupiah(number: Int): String {
        val localeID = Locale("in", "ID")
        val format = NumberFormat.getCurrencyInstance(localeID)
        return format.format(number).replace("Rp", "Rp ")
    }
}