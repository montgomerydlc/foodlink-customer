import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose) // Wajib sejak Kotlin 2.0: compiler Compose jadi plugin terpisah
    id("kotlin-parcelize") // <--- TAMBAHAN PENTING (Agar @Parcelize bisa jalan)
}

// Push Firebase menyala begitu app/google-services.json ditaruh. Tanpa berkas itu aplikasinya tetap
// bisa dibuat, dan notifikasinya diambil lewat pemeriksaan berkala (notifikasi/Notifikasi.kt).
if (file("google-services.json").exists()) apply(plugin = "com.google.gms.google-services")

// Build release selalu memakai server asli. Build debug bisa diarahkan ke server lain,
// misalnya laptop sendiri, dengan menulis baris ini di local.properties:
//   foodlink.baseUrl=http://10.0.2.2:8000/
val serverAsli = "https://www.foodlinkmeal.xyz/"
val serverDebug = providers.gradleProperty("foodlink.baseUrl").orNull
    ?: Properties().apply {
        rootProject.file("local.properties").takeIf { it.exists() }?.reader()?.use { load(it) }
    }.getProperty("foodlink.baseUrl")
    ?: serverAsli

android {
    namespace = "com.example.foodlink_mobile"
    compileSdk = 36

    defaultConfig {
        // Play Store menolak ID berawalan com.example. Setelah terbit, ID ini tidak bisa diganti lagi.
        applicationId = "xyz.foodlinkmeal.customer"
        minSdk = 24
        // Sejak 31 Agustus 2026 Play Store menolak versi baru dengan target di bawah 36.
        targetSdk = 36
        versionCode = 3
        versionName = "1.2"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        debug {
            buildConfigField("String", "BASE_URL", "\"$serverDebug\"")
            // Harus sesuai dengan SDK Midtrans di debugImplementation.
            buildConfigField("boolean", "MIDTRANS_PRODUKSI", "false")
        }
        release {
            buildConfigField("String", "BASE_URL", "\"$serverAsli\"")
            buildConfigField("boolean", "MIDTRANS_PRODUKSI", "true")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    buildFeatures {
        // viewBinding dimatikan: res/layout sudah kosong, seluruh layar memakai Compose.
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true // Dibutuhkan Robolectric
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        isCoreLibraryDesugaringEnabled = true
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.constraintlayout)
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.androidx.test.core)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.androidx.work.testing)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)

    // ============================================================
    // JETPACK COMPOSE (UI Revamp)
    // BOM menyamakan versi semua artefak Compose -> tidak ada konflik versi.
    // ============================================================
    val composeBom = platform(libs.androidx.compose.bom)
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)

    // Coil: image loader dengan crossfade bawaan (menggantikan Glide secara bertahap)
    implementation(libs.coil.compose)

    // Notifikasi: pemeriksaan berkala, dan push bila Firebase sudah disiapkan
    implementation(libs.androidx.work.runtime)
    implementation(libs.firebase.messaging)

    // Lottie: slot animasi JSON. Aktif begitu file .json ditaruh di res/raw
    implementation(libs.lottie.compose)

    // RecyclerView sudah dihapus dari daftar ini: setelah AiChat pindah ke Compose,
    // tidak ada satu pun file yang meng-import androidx.recyclerview. Midtrans UIKit
    // masih memakainya secara internal dan membawanya sendiri secara transitif.

    // Retrofit & GSON
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")

    // HttpLoggingInterceptor
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")

    // Lifecycle & Activity
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.3")
    implementation("androidx.lifecycle:lifecycle-livedata-ktx:2.8.3")
    implementation("androidx.activity:activity-ktx:1.9.0")

    // Midtrans SDK. Bila server memakai mode yang berbeda dengan SDK-nya, aplikasi membuka
    // halaman bayar Midtrans di browser (lihat utils/PembukaMidtrans.kt).
    debugImplementation(libs.midtrans.uikit.sandbox)
    releaseImplementation(libs.midtrans.uikit)
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.2")

    // Markwon (Markdown)
    implementation(libs.markwon.core)
    implementation(libs.markwon.ext.tables)
    implementation(libs.markwon.ext.strikethrough)
}