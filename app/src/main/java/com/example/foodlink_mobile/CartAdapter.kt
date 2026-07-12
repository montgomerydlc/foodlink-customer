package com.example.foodlink_mobile.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.foodlink_mobile.R
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.data.Produk
import com.example.foodlink_mobile.databinding.ItemCartSimpleBinding
import java.text.NumberFormat
import java.util.Locale

// PERBAIKAN: Tambahkan parameter 'listQty: List<Int>' di constructor
class CartAdapter(
    private val listCart: List<Produk>,
    private val listQty: List<Int>
) : RecyclerView.Adapter<CartAdapter.ViewHolder>() {

    // Ganti URL ini dengan URL API aktif (akhiri dengan /storage/)
    private val BASE_IMAGE_URL = "${ApiClient.BASE_URL}storage/"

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
        val imageUrl = when {
            item.fotoUrl.isNullOrEmpty() -> null
            item.fotoUrl.startsWith("data:image") -> item.fotoUrl // Handle Base64
            item.fotoUrl.startsWith("http") -> item.fotoUrl // Handle Full URL
            else -> BASE_IMAGE_URL + item.fotoUrl // Handle Relative Path
        }

        if (imageUrl != null) {
            Glide.with(holder.itemView.context)
                .load(imageUrl)
                .placeholder(R.drawable.ic_launcher_foreground)
                .error(R.drawable.ic_launcher_foreground)
                .into(holder.binding.imgItem)
        } else {
            holder.binding.imgItem.setImageResource(R.drawable.ic_launcher_foreground)
        }
    }

    override fun getItemCount() = listCart.size

    private fun formatRupiah(number: Int): String {
        val localeID = Locale("in", "ID")
        val format = NumberFormat.getCurrencyInstance(localeID)
        return format.format(number).replace("Rp", "Rp ")
    }
}