package com.example.foodlink_mobile.utils

import android.content.Context
import android.util.Base64
import android.widget.ImageView
import com.bumptech.glide.Glide
import com.example.foodlink_mobile.R
import com.example.foodlink_mobile.api.ApiClient

object ImageHelper {
    fun loadImage(context: Context, imageString: String?, imageView: ImageView) {
        if (imageString.isNullOrEmpty()) {
            Glide.with(context)
                .load(R.drawable.ic_launcher_foreground)
                .into(imageView)
            return
        }

        if (imageString.startsWith("data:image")) {
            try {
                val base64Image = imageString.substringAfter(",")
                val imageBytes = Base64.decode(base64Image, Base64.DEFAULT)
                Glide.with(context)
                    .load(imageBytes)
                    .placeholder(R.drawable.ic_launcher_foreground)
                    .into(imageView)
            } catch (e: Exception) {
                Glide.with(context)
                    .load(R.drawable.ic_launcher_foreground)
                    .into(imageView)
            }
        } else {
            val fullUrl = if (imageString.startsWith("http")) {
                imageString
            } else {
                "${ApiClient.BASE_URL}storage/$imageString"
            }
            
            Glide.with(context)
                .load(fullUrl)
                .placeholder(R.drawable.ic_launcher_foreground)
                .error(R.drawable.ic_launcher_foreground)
                .into(imageView)
        }
    }
}