package com.example.foodlink_mobile.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.foodlink_mobile.R
import com.example.foodlink_mobile.data.Mitra

class MitraAdapter(
    private var listMitra: List<Mitra>,
    // 1. TAMBAHAN PENTING: Callback fungsi saat item diklik
    private val onItemClick: (Mitra) -> Unit
) : RecyclerView.Adapter<MitraAdapter.MitraViewHolder>() {

    // Hati-hati: URL ngrok berubah setiap restart. Pastikan ini URL terbaru.
    private val BASE_IMAGE_URL = "https://laney-rebarbative-drake.ngrok-free.dev/storage/"

    class MitraViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvNama: TextView = view.findViewById(R.id.tvNamaToko)
        val tvAlamat: TextView = view.findViewById(R.id.tvAlamatToko)
        val tvRating: TextView = view.findViewById(R.id.tvRating)
        val ivFoto: ImageView = view.findViewById(R.id.ivToko)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MitraViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_mitra, parent, false)
        return MitraViewHolder(view)
    }

    override fun onBindViewHolder(holder: MitraViewHolder, position: Int) {
        val mitra = listMitra[position]

        holder.tvNama.text = mitra.nama
        holder.tvAlamat.text = mitra.alamat
        holder.tvRating.text = mitra.rating.toString()

        // Load Gambar
        if (!mitra.foto.isNullOrEmpty()) {
            val fullUrl = BASE_IMAGE_URL + mitra.foto

            Glide.with(holder.itemView.context)
                .load(fullUrl)
                .placeholder(R.drawable.ic_launcher_foreground) // Gambar loading
                .error(R.drawable.ic_launcher_background)       // Gambar jika error/url mati
                .into(holder.ivFoto)
        } else {
            holder.ivFoto.setImageResource(R.drawable.ic_launcher_foreground)
        }

        // 2. TAMBAHAN PENTING: Pasang Klik Listener pada Item
        holder.itemView.setOnClickListener {
            onItemClick(mitra) // Kirim data mitra ke Fragment/Activity
        }
    }

    override fun getItemCount(): Int = listMitra.size

    fun setData(newList: List<Mitra>) {
        listMitra = newList
        notifyDataSetChanged()
    }
}