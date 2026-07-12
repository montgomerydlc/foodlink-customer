package com.example.foodlink_mobile.ui.donation

import android.content.Context
import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.foodlink_mobile.R
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.data.Produk
import java.text.NumberFormat
import java.util.Locale

class DonationProductAdapter(
    private val context: Context,
    private var listProduk: List<Produk>,
    // 1. TAMBAHKAN INI: Listener untuk menangani klik
    private val onItemClick: (Produk) -> Unit) : RecyclerView.Adapter<DonationProductAdapter.ViewHolder>() {

    fun updateData(newList: List<Produk>) {
        this.listProduk = newList
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_donation, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val produk = listProduk[position]

        holder.tvNama.text = produk.namaProduk
        holder.tvToko.text = produk.namaToko ?: "Mitra Foodlink"

        val localeID = Locale("in", "ID")
        val formatRupiah = NumberFormat.getCurrencyInstance(localeID)

        // Pastikan konversi Double aman
        holder.tvHargaDiskon.text = formatRupiah.format(produk.hargaDiskon ?: 0.0)
        holder.tvHargaNormal.text = formatRupiah.format(produk.hargaNormal ?: 0.0)

        holder.tvHargaNormal.paintFlags = holder.tvHargaNormal.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG

        val imageUrl = when {
            produk.fotoUrl.isNullOrEmpty() -> null
            produk.fotoUrl.startsWith("data:image") -> produk.fotoUrl // Base64
            produk.fotoUrl.startsWith("http") -> produk.fotoUrl // Full URL
            else -> "${ApiClient.BASE_URL}storage/${produk.fotoUrl}" // Relative path
        }

        Glide.with(context)
            .load(imageUrl)
            .placeholder(R.drawable.ic_launcher_background)
            .error(R.drawable.ic_launcher_foreground)
            .centerCrop()
            .into(holder.ivGambar)

        // 2. TAMBAHKAN INI: Pasang listener klik pada item
        holder.itemView.setOnClickListener {
            onItemClick(produk)
        }
    }

    override fun getItemCount(): Int = listProduk.size

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val ivGambar: ImageView = itemView.findViewById(R.id.ivProduk)
        val tvNama: TextView = itemView.findViewById(R.id.tvNamaProduk)
        val tvToko: TextView = itemView.findViewById(R.id.tvNamaToko)
        val tvHargaNormal: TextView = itemView.findViewById(R.id.tvHargaNormal)
        val tvHargaDiskon: TextView = itemView.findViewById(R.id.tvHargaDiskon)
    }
}