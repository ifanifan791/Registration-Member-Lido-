plugins {
    id("com.android.application")
}

android {
    namespace = "com.example.lidoapps"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.example.lidoapps"
        minSdk = 31
        targetSdk = 34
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
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
}

dependencies {

    // ANDROIDX UTAMA
    implementation("androidx.appcompat:appcompat:1.7.1")
    implementation("com.google.android.material:material:1.13.0") // Menggunakan versi terbaru
    
    // RETROFIT DAN GSON
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.9.0")

    // GOOGLE MAPS DAN LOKASI
    implementation ("org.osmdroid:osmdroid-android:6.1.18")
    implementation ("com.google.android.gms:play-services-location:21.3.0")

    // ML Kit Text Recognition (On-device)
    implementation ("com.google.mlkit:text-recognition:16.0.0")

    // ML Kit Face Detection (On-device)
    implementation ("com.google.mlkit:face-detection:16.1.6")

    // PERMISSION HANDLING
    implementation("pub.devrel:easypermissions:3.0.0")

    // PENGUJIAN (TESTING)
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")

    implementation("androidx.camera:camera-core:1.3.1")
    implementation("androidx.camera:camera-camera2:1.3.1")
    implementation("androidx.camera:camera-lifecycle:1.3.1")
    implementation("androidx.camera:camera-view:1.3.1")
// Untuk PreviewView

    // implementation("com.google.android.material:material:1.6.1") // DIHAPUS
    // implementation("androidx.annotation:annotation:1.6.0") // DIHAPUS
}