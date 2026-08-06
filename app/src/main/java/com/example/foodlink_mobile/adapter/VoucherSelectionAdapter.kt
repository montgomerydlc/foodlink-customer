package com.example.foodlink_mobile.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.foodlink_mobile.R
import com.example.foodlink_mobile.data.VoucherModel
import java.text.NumberFormat
import java.util.Locale

class VoucherSelectionAdapter(
    private val listVoucher: List<VoucherModel>,
    private val onSelect: (VoucherModel) -> Unit
) : RecyclerView.Adapter<VoucherSelectionAdapter.ViewHolder>() {

    inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvName: TextView = view.findViewById(R.id.tvVoucherName)
        val tvDesc: TextView = view.findViewById(R.id.tvVoucherDesc)
        val tvCode: TextView = view.findViewById(R.id.tvVoucherCode)
        val btnSelect: Button = view.findViewById(R.id.btnSelectVoucher)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_voucher_selectable, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val voucher = listVoucher[position]
        holder.tvName.text = voucher.namaVoucher
        
        val nilai = voucher.nilaiPotongan.toDoubleOrNull()?.toInt() ?: 0
        val potonganStr = if (voucher.tipePotongan == "persentase") {
            "$nilai%"
        } else {
            formatRupiah(nilai)
        }
        
        val kuotaStr = if (voucher.kuota == 0) "Tidak Terbatas" else voucher.kuota.toString()
        holder.tvDesc.text = "Diskon $potonganStr | Min. Belanja ${formatRupiah(voucher.minimalBelanja)}\nKuota: $kuotaStr"
        holder.tvCode.text = voucher.kodeVoucher

        holder.btnSelect.setOnClickListener { onSelect(voucher) }
    }

    override fun getItemCount() = listVoucher.size

    private fun formatRupiah(number: Int): String {
        val localeID = Locale("in", "ID")
        val format = NumberFormat.getCurrencyInstance(localeID)
        format.maximumFractionDigits = 0
        return format.format(number).replace("Rp", "Rp ")
    }
}