# Gson mengisi model JSON lewat refleksi berdasarkan nama aslinya.
-keep class com.example.foodlink_mobile.data.** { *; }

# Supaya laporan crash di Play Console masih menyebut nama berkas dan baris yang benar.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
