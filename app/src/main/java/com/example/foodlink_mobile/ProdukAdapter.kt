package com.example.foodlink_mobile

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.foodlink_mobile.api.ApiClient
import com.example.foodlink_mobile.data.Produk

class ProdukAdapter(private val onBeliClick: (Produk) -> Unit) : RecyclerView.Adapter<ProdukAdapter.ProdukViewHolder>() {

    private var listProduk = listOf<Produk>()

    fun setProduk(produk: List<Produk>) {
        this.listProduk = produk
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProdukViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_produk, parent, false)
        return ProdukViewHolder(view)
    }

    override fun getItemCount() = listProduk.size

    override fun onBindViewHolder(holder: ProdukViewHolder, position: Int) {
        val produk = listProduk[position]
        holder.bind(produk, onBeliClick)
    }

    class ProdukViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val imgProduk: ImageView = itemView.findViewById(R.id.imgProduk)
        private val tvNama: TextView = itemView.findViewById(R.id.tvNamaProduk)
        private val tvHarga: TextView = itemView.findViewById(R.id.tvHargaPoin)
        private val tvStok: TextView = itemView.findViewById(R.id.tvStok)
        private val btnBeli: Button = itemView.findViewById(R.id.btnBeli)

        fun bind(produk: Produk, onBeliClick: (Produk) -> Unit) {
            tvNama.text = produk.namaProduk
            tvHarga.text = "Harga: ${produk.hargaPoin} Poin"
            tvStok.text = "Stok: ${produk.stok}"

            val imageUrl = if (produk.fotoUrl != null) {
                val cleanFotoUrl = produk.fotoUrl.removePrefix("/storage/")
                if (cleanFotoUrl.startsWith("http")) {
                    cleanFotoUrl
                } else {
                    "${ApiClient.BASE_URL}storage/${cleanFotoUrl}"
                }
            } else null

            Glide.with(itemView.context)
                .load(imageUrl)
                .placeholder(R.mipmap.ic_launcher)
                .error(R.mipmap.ic_launcher_round)
                .into(imgProduk)

            btnBeli.setOnClickListener {
                onBeliClick(produk)
            }
        }
    }
}