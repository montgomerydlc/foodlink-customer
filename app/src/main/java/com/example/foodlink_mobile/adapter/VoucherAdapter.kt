package com.example.foodlink_mobile.adapter

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.example.foodlink_mobile.R
import com.example.foodlink_mobile.data.VoucherModel
import java.text.NumberFormat
import java.util.Locale

class VoucherAdapter(
    private var listVoucher: List<VoucherModel>,
    private val onUseClick: (VoucherModel) -> Unit
) : RecyclerView.Adapter<VoucherAdapter.ViewHolder>() {

    fun setData(newList: List<VoucherModel>) {
        listVoucher = newList
        notifyDataSetChanged()
    }

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvNama: TextView = view.findViewById(R.id.tvJudulVoucher)
        val tvDiskon: TextView = view.findViewById(R.id.tvDiskon)
        val tvDeskripsi: TextView = view.findViewById(R.id.tvDeskripsiVoucher)
        val tvMitra: TextView = view.findViewById(R.id.tvMasaBerlaku) // Reused field for Mitra name
        val btnCopy: Button = view.findViewById(R.id.btnCopy) // Need to ensure these IDs exist or adapt
        val btnUse: Button = view.findViewById(R.id.btnUse)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        // Ideally use a new layout, but let's adapt item_voucher for now or assume a modern one
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_voucher_card, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val voucher = listVoucher[position]
        
        holder.tvNama.text = voucher.namaVoucher
        
        val potongan = if (voucher.tipePotongan == "persentase") {
            "${voucher.nilaiPotongan.replace(".00", "")}%"
        } else {
            formatRupiah(voucher.nilaiPotongan.replace(".00", "").toInt())
        }
        holder.tvDiskon.text = potongan
        
        val kuotaStr = if (voucher.kuota == 0) "Tidak Terbatas" else voucher.kuota.toString()
        holder.tvDeskripsi.text = "Min. Belanja ${formatRupiah(voucher.minimalBelanja)}\nKuota: $kuotaStr"
        holder.tvMitra.text = "Mitra: ${voucher.mitra?.nama ?: "-"}"

        holder.btnCopy.setOnClickListener {
            val clipboard = holder.itemView.context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newPlainText("Voucher Code", voucher.kodeVoucher)
            clipboard.setPrimaryClip(clip)
            Toast.makeText(holder.itemView.context, "Kode disalin!", Toast.LENGTH_SHORT).show()
        }

        holder.btnUse.setOnClickListener {
            onUseClick(voucher)
        }
    }

    override fun getItemCount() = listVoucher.size

    private fun formatRupiah(number: Int): String {
        val localeID = Locale("in", "ID")
        val format = NumberFormat.getCurrencyInstance(localeID)
        return format.format(number).replace("Rp", "Rp ")
    }
}
