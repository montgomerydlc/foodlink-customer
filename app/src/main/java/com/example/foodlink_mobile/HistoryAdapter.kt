package com.example.foodlink_mobile.adapter

import android.content.Intent
import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.foodlink_mobile.DetailTransaksiActivity
import com.example.foodlink_mobile.data.Transaksi
import com.example.foodlink_mobile.databinding.ItemHistoryBinding
import java.text.NumberFormat
import java.util.Locale

class HistoryAdapter(
    private val listTransaksi: List<Transaksi>
) : RecyclerView.Adapter<HistoryAdapter.ViewHolder>() {

    // ViewHolder menggunakan ViewBinding
    inner class ViewHolder(val binding: ItemHistoryBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemHistoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val data = listTransaksi[position]

        // 1. Ambil Context dari itemView agar bisa pindah Activity
        val context = holder.itemView.context

        // 2. Akses tombol melalui 'holder.binding' (bukan holder.btnDetail)
        // Pastikan ID di XML item_history.xml adalah @+id/btnDetail
        holder.binding.btnHistory.setOnClickListener {
            val intent = Intent(context, DetailTransaksiActivity::class.java)
            // Kirim Kode Unik (misal: TRX-A1B2)
            intent.putExtra("KODE_TRX", data.kodeTransaksi)
            context.startActivity(intent)
        }

        // Binding Data Tampilan
        holder.binding.tvNamaToko.text = data.namaToko ?: "Toko FoodLink"
        holder.binding.tvTanggal.text = data.tanggal
        holder.binding.tvTotalHarga.text = formatRupiah(data.totalHarga)
        holder.binding.tvMenuSingkat.text = data.detailSingkat ?: "Detail pesanan..."

        // Logika Status & Warna
        val statusUpper = data.status.uppercase()
        holder.binding.tvStatus.text = statusUpper

        when (statusUpper) {
            "SUKSES", "PAID", "SELESAI", "SIAP DIAMBIL" -> {
                holder.binding.tvStatus.setTextColor(Color.parseColor("#4CAF50")) // Hijau
                holder.binding.tvStatus.setBackgroundColor(Color.parseColor("#E8F5E9"))
            }
            "GAGAL", "BATAL" -> {
                holder.binding.tvStatus.setTextColor(Color.parseColor("#F44336")) // Merah
                holder.binding.tvStatus.setBackgroundColor(Color.parseColor("#FFEBEE"))
            }
            else -> { // PENDING
                holder.binding.tvStatus.setTextColor(Color.parseColor("#FF9800")) // Orange
                holder.binding.tvStatus.setBackgroundColor(Color.parseColor("#FFF3E0"))
            }
        }
    }

    override fun getItemCount() = listTransaksi.size

    private fun formatRupiah(number: Int): String {
        val localeID = Locale("in", "ID")
        val format = NumberFormat.getCurrencyInstance(localeID)
        // Menghapus spasi ganda jika ada dan memastikan format rapi
        return format.format(number).replace("Rp", "Rp ")
    }
}