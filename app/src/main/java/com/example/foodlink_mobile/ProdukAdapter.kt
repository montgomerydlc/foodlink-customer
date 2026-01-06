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
import java.text.SimpleDateFormat
import java.util.Locale

class ProdukAdapter(
    private val listProduk: List<Produk>,
    private val onQtyChanged: (Produk, Int) -> Unit
) : RecyclerView.Adapter<ProdukAdapter.ViewHolder>() {

    private val BASE_IMAGE_URL = "https://laney-rebarbative-drake.ngrok-free.dev/storage/"
    private val quantities = mutableMapOf<Int, Int>()

    inner class ViewHolder(val binding: ItemProdukBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemProdukBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val data = listProduk[position]
        val stokTersedia = data.stok ?: 0

        holder.binding.apply {
            // 1. Data Utama
            tvNamaProduk.text = data.namaProduk
            tvDeskripsiProduk.text = data.deskripsi
            tvHargaProduk.text = formatRupiah(data.hargaDiskon)
            tvStok.text = "Stok: $stokTersedia"

            // 2. Format Waktu - Dibuat super pendek agar tidak memakan tempat di 2 kolom
            // Hasil: Exp: 24 Jan | 17.00
            tvWaktuKadaluarsa.text = "Exp: ${convertFormatWaktu(data.waktuKadaluarsa, "d MMM | HH.mm")}"

            // Gabungkan Mulai & Selesai agar hemat baris
            // Hasil: Ambil: 17.00 - 20.00
            val jamMulai = convertFormatWaktu(data.waktuAmbilMulai, "HH.mm")
            val jamSelesai = convertFormatWaktu(data.waktuAmbilSelesai, "HH.mm")
            tvWaktuAmbilMulai.text = "Ambil: $jamMulai - $jamSelesai"

            // Sembunyikan tvWaktuAmbilSelesai (karena sudah digabung di tvWaktuAmbilMulai)
            tvWaktuAmbilSelesai.visibility = View.GONE

            // 3. Logika Label Tipe Penawaran
            val labelPenawaran = when (data.tipePenawaran?.lowercase()) {
                "jual-cepat" -> "FLASHSALE"
                "donasi" -> "GRATIS"
                else -> data.tipePenawaran?.uppercase() ?: "PROMO"
            }
            tvTipePenawaran.text = labelPenawaran
            tvTipePenawaran.visibility = if (data.tipePenawaran.isNullOrEmpty()) View.GONE else View.VISIBLE

            // 4. Logika Gambar
            if (!data.fotoUrl.isNullOrEmpty()) {
                Glide.with(holder.itemView.context)
                    .load(BASE_IMAGE_URL + data.fotoUrl)
                    .placeholder(R.drawable.ic_launcher_foreground)
                    .error(R.drawable.ic_launcher_foreground)
                    .into(imgProduk)
            } else {
                imgProduk.setImageResource(R.drawable.ic_launcher_foreground)
            }

            // 5. Logika Counter (Tambah/Kurang)
            var currentQty = quantities[data.produkId] ?: 0

            fun updateButtonState() {
                tvQty.text = currentQty.toString()

                if (stokTersedia <= 0) {
                    btnTambah.isEnabled = false
                    btnTambah.text = "Habis"
                    btnTambah.alpha = 0.5f
                    layoutQty.visibility = View.GONE
                    return
                }

                if (currentQty > 0) {
                    btnTambah.visibility = View.GONE
                    layoutQty.visibility = View.VISIBLE
                } else {
                    btnTambah.visibility = View.VISIBLE
                    btnTambah.isEnabled = true
                    btnTambah.alpha = 1.0f
                    btnTambah.text = "+ Tambah"
                    layoutQty.visibility = View.GONE
                }
            }

            updateButtonState()

            btnTambah.setOnClickListener {
                if (stokTersedia > 0) {
                    currentQty = 1
                    quantities[data.produkId] = currentQty
                    updateButtonState()
                    onQtyChanged(data, currentQty)
                }
            }

            btnPlus.setOnClickListener {
                if (currentQty < stokTersedia) {
                    currentQty++
                    quantities[data.produkId] = currentQty
                    updateButtonState()
                    onQtyChanged(data, currentQty)
                } else {
                    Toast.makeText(holder.itemView.context, "Stok maksimal", Toast.LENGTH_SHORT).show()
                }
            }

            btnMinus.setOnClickListener {
                if (currentQty > 0) {
                    currentQty--
                    quantities[data.produkId] = currentQty
                    updateButtonState()
                    onQtyChanged(data, currentQty)
                }
            }
        }
    }

    override fun getItemCount() = listProduk.size

    /**
     * Helper Format Waktu: Menangani DATETIME MySQL secara akurat
     */
    private fun convertFormatWaktu(waktuRaw: String?, formatTarget: String): String {
        if (waktuRaw.isNullOrEmpty()) return "-"

        // Mendukung format DATETIME (YYYY-MM-DD HH:mm:ss)
        val inputFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        val outputFormat = SimpleDateFormat(formatTarget, Locale.getDefault())

        return try {
            val date = inputFormat.parse(waktuRaw)
            if (date != null) {
                outputFormat.format(date).replace(":", ".")
            } else {
                waktuRaw.take(16).replace(":", ".")
            }
        } catch (e: Exception) {
            // Jika parsing gagal, bersihkan string seadanya (biasanya format HH:mm:ss saja)
            waktuRaw.take(16).replace(":", ".")
        }
    }

    private fun formatRupiah(number: Int): String {
        val localeID = Locale("in", "ID")
        val format = NumberFormat.getCurrencyInstance(localeID)
        return format.format(number).replace("Rp", "Rp ")
    }
}