package com.example.foodlink_mobile.utils

/** Hasil sebuah permintaan ke server. */
sealed interface Resource<out T> {
    data class Success<out T>(val data: T) : Resource<T>

    /** @property code kode HTTP, atau null bila server tidak sempat menjawab */
    data class Error(val message: String, val code: Int? = null) : Resource<Nothing>
}
