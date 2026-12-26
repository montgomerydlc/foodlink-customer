package com.example.foodlink_mobile.bantuan

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import androidx.work.testing.WorkManagerTestInitHelper
import com.example.foodlink_mobile.data.User
import com.example.foodlink_mobile.utils.SessionManager
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Dasar untuk tes yang membutuhkan Android, server, dan pengguna yang sudah masuk. */
@RunWith(RobolectricTestRunner::class)
abstract class TesDenganServer {

    @get:Rule
    val server = ServerPalsu()

    protected val app: Application = ApplicationProvider.getApplicationContext()
    protected val session = SessionManager(app)

    @Before
    fun masuk() {
        // Pengganti WorkManager yang asli. Pekerjaannya tidak berjalan sendiri selama tes.
        WorkManagerTestInitHelper.initializeTestWorkManager(app)
        session.mulai(
            "token-contoh",
            User(1, "Pembeli Contoh", "pembeli@contoh.test", null, "081200000001", null, poin = 100_000)
        )
    }
}
