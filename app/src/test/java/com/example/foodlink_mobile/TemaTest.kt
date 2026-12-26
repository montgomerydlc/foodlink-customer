package com.example.foodlink_mobile

import android.app.UiModeManager
import androidx.appcompat.app.AppCompatDelegate
import com.example.foodlink_mobile.bantuan.TesDenganServer
import com.example.foodlink_mobile.utils.ModeTema
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

class TemaTest : TesDenganServer() {

    @After
    fun kembalikan() = ModeTema.pilih(app, ModeTema.IkutiPonsel)

    @Test
    fun `pilihan tema tersimpan walau keluar dari akun`() {
        assertEquals(ModeTema.IkutiPonsel, ModeTema.tersimpan(app))
        ModeTema.pilih(app, ModeTema.Gelap)
        session.logout()
        assertEquals(ModeTema.Gelap, ModeTema.tersimpan(app))
        assertEquals(
            UiModeManager.MODE_NIGHT_YES,
            shadowOf(app.getSystemService(UiModeManager::class.java)).applicationNightMode
        )
    }

    @Test
    @Config(sdk = [28])
    fun `Android lama memakai AppCompat`() {
        ModeTema.pilih(app, ModeTema.Terang)
        assertEquals(AppCompatDelegate.MODE_NIGHT_NO, AppCompatDelegate.getDefaultNightMode())
    }
}
