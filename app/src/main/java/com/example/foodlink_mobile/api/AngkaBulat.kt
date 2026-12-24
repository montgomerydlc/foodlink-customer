package com.example.foodlink_mobile.api

import com.google.gson.JsonSyntaxException
import com.google.gson.TypeAdapter
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import com.google.gson.stream.JsonWriter
import java.math.RoundingMode

/**
 * Kolom uang di database bertipe decimal, jadi angkanya bisa datang sebagai 12500, 12500.5,
 * atau "12500.00". Pembaca bawaan Gson menolak dua yang terakhir dan seluruh daftar gagal tampil.
 */
internal object AngkaBulat : TypeAdapter<Int>() {

    override fun read(reader: JsonReader): Int? {
        if (reader.peek() == JsonToken.NULL) {
            reader.nextNull()
            return null
        }
        val teks = reader.nextString()
        return teks.toBigDecimalOrNull()?.setScale(0, RoundingMode.HALF_UP)?.toInt()
            ?: throw JsonSyntaxException("Bukan angka: $teks")
    }

    override fun write(writer: JsonWriter, nilai: Int?) {
        writer.value(nilai)
    }
}
