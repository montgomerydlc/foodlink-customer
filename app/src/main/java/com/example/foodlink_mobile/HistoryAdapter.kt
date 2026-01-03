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

    // Menggunakan ViewBinding
    inner class ViewHolder(val binding: ItemHistoryBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemHistoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val data = listTransaksi[position]
        val context = holder.itemView.context

        // 1. PERBAIKAN UTAMA DI SINI
        holder.binding.btnHistory.setOnClickListener {
            val intent = Intent(context, DetailTransaksiActivity::class.java)

            // SAYA UBAH KUNCI "KODE_TRX" MENJADI "KODE_TRANSAKSI"
            // Agar cocok dengan DetailTransaksiActivity
            intent.putExtra("KODE_TRANSAKSI", data.kodeTransaksi)

            context.startActivity(intent)
        }

        // 2. Set Data Teks
        holder.binding.tvNamaToko.text = data.namaToko ?: "FoodLink Merchant"
        holder.binding.tvTanggal.text = data.tanggal
        holder.binding.tvTotalHarga.text = formatRupiah(data.totalHarga)

        // Menangani detail singkat
        holder.binding.tvMenuSingkat.text = if (data.detailSingkat.isNullOrEmpty()) "Klik detail..." else data.detailSingkat

        // 3. LOGIKA STATUS
        val rawStatus = data.status.uppercase()

        var textDisplay = ""
        var colorText = 0
        var colorBg = 0

        when (rawStatus) {
            // KASUS 1: User Baru Pesan / Belum Bayar
            "PENDING", "UNPAID", "BELUM BAYAR" -> {
                textDisplay = "BELUM DIBAYAR"
                colorText = Color.parseColor("#F57C00") // Oranye Tua
                colorBg = Color.parseColor("#FFE0B2")   // Oranye Muda
            }

            // KASUS 2: User SUDAH BAYAR, tapi Mitra BELUM Setujui (Sesuai request Anda)
            // Biasanya Backend mengirim status "PAID" saat pembayaran masuk
            "PAID", "MENUNGGU" -> {
                textDisplay = "MENUNGGU KONFIRMASI" // <-- Ini perubahannya
                colorText = Color.parseColor("#FBC02D") // Kuning Gelap
                colorBg = Color.parseColor("#FFF9C4")   // Kuning Muda
            }

            // KASUS 3: Mitra sudah klik "Terima" / Sedang Masak
            "DIPROSES", "PROSES", "DIKEMAS", "ON_PROCESS" -> {
                textDisplay = "DIPROSES"
                colorText = Color.parseColor("#1976D2") // Biru
                colorBg = Color.parseColor("#BBDEFB")   // Biru Muda
            }

            // KASUS 4: Transaksi Benar-benar Selesai
            "SUKSES", "SELESAI", "FINISHED", "COMPLETED" -> {
                textDisplay = "LUNAS"
                colorText = Color.parseColor("#388E3C") // Hijau
                colorBg = Color.parseColor("#C8E6C9")   // Hijau Muda
            }

            // KASUS 5: Dibatalkan (Oleh Mitra atau User)
            "GAGAL", "BATAL", "CANCELED", "DIBATALKAN" -> {
                textDisplay = "DIBATALKAN"
                colorText = Color.parseColor("#D32F2F") // Merah
                colorBg = Color.parseColor("#FFCDD2")   // Merah Muda
            }

            else -> {
                textDisplay = rawStatus
                colorText = Color.DKGRAY
                colorBg = Color.LTGRAY
            }
        }

        holder.binding.tvStatusMain.text = textDisplay
        holder.binding.tvStatusMain.setTextColor(colorText)
        holder.binding.tvStatusMain.setBackgroundColor(colorBg)
    }

    override fun getItemCount() = listTransaksi.size

    private fun formatRupiah(number: Int): String {
        val localeID = Locale("in", "ID")
        val format = NumberFormat.getCurrencyInstance(localeID)
        return format.format(number).replace("Rp", "Rp ")
    }
}