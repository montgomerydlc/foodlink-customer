package com.example.foodlink_mobile

import com.example.foodlink_mobile.bantuan.contoh
import com.example.foodlink_mobile.ui.screens.chat.TeksBalasanAi
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TeksBalasanAiTest {

    @Test
    fun `grafik dan kalkulator menjadi tabel`() {
        val teks = TeksBalasanAi.rapikan(JSONObject(contoh("chat")).getString("reply"))

        assertFalse(teks, teks.contains("```") || teks.contains("\"labels\""))
        assertTrue(teks, teks.contains("| Bahan Baku | 5.000 |"))
        assertTrue(teks, teks.contains("| Harga jual, margin 40% | Rp 10.000 |"))
        assertTrue(teks, teks.contains("| Laba per porsi | Rp 4.000 |"))
        assertTrue("Tabel buatan AI tidak boleh berubah", teks.contains("| Ayam | 1 kg | Rp 35.000 | Rp 3.500 |"))
    }

    @Test
    fun `harga jual dibulatkan ke atas dan labanya mengikuti`() {
        val teks = TeksBalasanAi.rapikan("```calculator\n{\"hpp\":7000,\"defaultMargin\":40}\n```")
        assertTrue(teks, teks.contains("Rp 12.000") && teks.contains("| Laba per porsi | Rp 5.000 |"))
    }

    @Test
    fun `blok yang rusak dan blok kode biasa dibiarkan`() {
        listOf(
            "```chart\n{rusak\n```",
            "```calculator\n{\"hpp\":0}\n```",
            "```calculator\n{\"hpp\":5000,\"defaultMargin\":100}\n```",
            "```kotlin\nval a = 1\n```",
            "Halo **dunia**"
        ).forEach { assertEquals(it, TeksBalasanAi.rapikan(it)) }
    }
}
