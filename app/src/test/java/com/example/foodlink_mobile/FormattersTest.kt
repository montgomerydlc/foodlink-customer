package com.example.foodlink_mobile

import com.example.foodlink_mobile.utils.Formatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FormattersTest {

    @Test
    fun uang() {
        assertEquals("Rp 0", Formatters.rupiah(0))
        assertEquals("Rp 15.000", Formatters.rupiah(15_000))
        assertEquals("-Rp 1.250.000", Formatters.rupiah(-1_250_000))
        assertEquals("972.790", Formatters.number(972_790))
    }

    @Test
    fun `potongan persen tanpa nol di belakang`() {
        assertEquals("10", Formatters.persen("10.00"))
        assertEquals("12,5", Formatters.persen("12.50"))
        assertEquals("100", Formatters.persen("100.00"))
        assertEquals("0", Formatters.persen(null))
    }

    @Test
    fun `rating dan sisa waktu`() {
        assertEquals("4,7", Formatters.rating(4.7))
        assertEquals("5,0", Formatters.rating(5.0))
        assertEquals("23:59:58", Formatters.sisaWaktu(86_398))
        assertEquals("00:00:00", Formatters.sisaWaktu(-3))
    }

    @Test
    fun `jarak dan jam buka`() {
        assertEquals("50 m", Formatters.jarak(3f))
        assertEquals("350 m", Formatters.jarak(361f))
        assertEquals("1,0 km", Formatters.jarak(960f))
        assertEquals("1,2 km", Formatters.jarak(1_240f))
        assertEquals("14 km", Formatters.jarak(14_200f))
        assertEquals("8.000 km", Formatters.jarak(8_000_000f))
        assertEquals("08.00 - 21.00", Formatters.jamBuka("08:00", "21:00:00"))
        assertNull(Formatters.jamBuka("08:00", null))
        assertEquals("1.200 terjual", Formatters.terjual(1_200))
    }

    @Test
    fun tanggal() {
        assertEquals("24 Des 2026, 03.15", Formatters.dateTime("2026-12-24 03:15:10", "d MMM yyyy, HH.mm"))
        assertEquals("24 Des 2026", Formatters.dateReadable("2026-12-24T03:15:10.000000Z"))
        assertEquals("-", Formatters.dateReadable(null))
    }

    @Test
    fun `waktu pengambilan`() {
        val pagi = "2026-12-24 08:00:00"
        assertEquals("24 Des, 08.00 - 21.00", Formatters.waktuAmbil(pagi, "2026-12-24 21:00:00"))
        assertEquals("24 Des 08.00 - 26 Des 21.00", Formatters.waktuAmbil(pagi, "2026-12-26 21:00:00"))
        assertEquals("Mulai 24 Des, 08.00", Formatters.waktuAmbil(pagi, null))
        assertEquals("Sampai 24 Des, 08.00", Formatters.waktuAmbil(null, pagi))
        assertNull(Formatters.waktuAmbil(null, null))
    }
}
