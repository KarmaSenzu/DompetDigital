import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Baca BASE_URL kustom dari Gradle property (-Pdompetku.baseUrl=...) atau mobile/local.properties
// agar build APK untuk HP fisik (domain Cloudflare) tidak perlu mengubah file tracked Git.
val localProps = Properties().apply {
    val fileProps = rootProject.file("local.properties")
    if (fileProps.exists()) {
        fileProps.inputStream().use { load(it) }
    }
}
val rawBaseUrl = (project.findProperty("dompetku.baseUrl") as? String)
    ?: localProps.getProperty("dompetku.baseUrl")
    ?: "http://10.0.2.2:8080/"
val baseUrlApi = if (rawBaseUrl.trim().endsWith("/")) rawBaseUrl.trim() else "${rawBaseUrl.trim()}/"

android {
    namespace = "com.udin.dompetdigital"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.udin.dompetdigital"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // Base URL backend (default 10.0.2.2 untuk emulator; override via mobile/local.properties untuk domain HP fisik)
        buildConfigField("String", "BASE_URL", "\"$baseUrlApi\"")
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

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.navigation:navigation-compose:2.8.5")

    // Networking: Retrofit + Gson (untuk BigDecimal & JSON ApiError) + OkHttp
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")

    // Penyimpanan token JWT terenkripsi berbasis Android Keystore
    implementation("androidx.security:security-crypto:1.1.0-alpha06")

    // Generator QR Code lokal untuk menampilkan QRIS iPaymu langsung di aplikasi
    implementation("com.google.zxing:core:3.5.3")

    testImplementation("junit:junit:4.13.2")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
