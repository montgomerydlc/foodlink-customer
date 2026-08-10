plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose) // Wajib sejak Kotlin 2.0: compiler Compose jadi plugin terpisah
    id("kotlin-parcelize") // <--- TAMBAHAN PENTING (Agar @Parcelize bisa jalan)
}

android {
    namespace = "com.example.foodlink_mobile"
    compileSdk = 35
    // Catatan: Jika nanti error saat sync karena versi 36 belum stabil,
    // ubah compileSdk dan targetSdk ke 34.

    defaultConfig {
        applicationId = "com.example.foodlink_mobile"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    buildFeatures {
        // viewBinding dimatikan: res/layout sudah kosong, seluruh layar memakai Compose.
        compose = true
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

    // Midtrans SDK
    implementation(libs.midtrans.uikit)
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.2")

    // Markwon (Markdown)
    implementation(libs.markwon.core)
    implementation(libs.markwon.ext.tables)
    implementation(libs.markwon.ext.strikethrough)
}