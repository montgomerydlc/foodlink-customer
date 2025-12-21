package com.example.foodlink_mobile.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.foodlink_mobile.data.Produk
import com.example.foodlink_mobile.databinding.ItemCartSimpleBinding

class CartAdapter(private val listCart: List<Produk>) :
    RecyclerView.Adapter<CartAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemCartSimpleBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemCartSimpleBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = listCart[position]
        holder.binding.tvItemName.text = item.namaProduk
        holder.binding.tvItemPrice.text = "Rp ${item.hargaPoin}"
    }

    override fun getItemCount() = listCart.size
}