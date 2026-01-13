package com.example.foodlink_mobile.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.foodlink_mobile.R
import com.example.foodlink_mobile.data.Voucher

class VoucherAdapter(private val list: List<Voucher>) : RecyclerView.Adapter<VoucherAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val judul: TextView = view.findViewById(R.id.tvJudulVoucher)
        val diskon: TextView = view.findViewById(R.id.tvDiskon)
        val deskripsi: TextView = view.findViewById(R.id.tvDeskripsiVoucher)
        val masaBerlaku: TextView = view.findViewById(R.id.tvMasaBerlaku)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_voucher, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = list[position]
        holder.judul.text = item.judul
        holder.diskon.text = item.diskon
        holder.deskripsi.text = item.deskripsi
        holder.masaBerlaku.text = item.masaBerlaku
    }

    override fun getItemCount() = list.size
}