plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "id.bri.mitrapemberdaya"
    compileSdk = 36
    buildToolsVersion = "36.0.0"

    val pilotUrl = providers.gradleProperty("mitraApiUrl").orElse("").get()
    require(pilotUrl.isEmpty() || pilotUrl.startsWith("https://") || pilotUrl.startsWith("http://10.0.2.2:") || pilotUrl.startsWith("http://127.0.0.1:")) {
        "mitraApiUrl harus HTTPS, atau loopback untuk pengujian lokal."
    }
    require(!pilotUrl.contains('"') && !pilotUrl.contains('\\') && !pilotUrl.contains('\n'))
    defaultConfig {
        buildConfigField("String", "PILOT_API_URL", "\"$pilotUrl\"")
        applicationId = "com.tioantawibawa.mitrapemberdaya"
        minSdk = 26
        targetSdk = 36
        versionCode = 3
        versionName = "0.2.1-pilot"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables { useSupportLibrary = true }
    }

    // Supply the existing upload key through local environment or CI secrets only.
    val uploadStore = providers.environmentVariable("MITRA_UPLOAD_STORE_FILE").orNull
    val uploadStorePassword = providers.environmentVariable("MITRA_UPLOAD_STORE_PASSWORD").orNull
    val uploadAlias = providers.environmentVariable("MITRA_UPLOAD_KEY_ALIAS").orNull
    val uploadKeyPassword = providers.environmentVariable("MITRA_UPLOAD_KEY_PASSWORD").orNull
    val signingValues = listOf(uploadStore, uploadStorePassword, uploadAlias, uploadKeyPassword)
    require(signingValues.all { it.isNullOrBlank() } || signingValues.all { !it.isNullOrBlank() }) {
        "Lengkapi keempat MITRA_UPLOAD_* untuk penandatanganan rilis."
    }
    if (!uploadStore.isNullOrBlank()) {
        signingConfigs.create("upload") {
            storeFile = file(uploadStore)
            storePassword = uploadStorePassword
            keyAlias = uploadAlias
            keyPassword = uploadKeyPassword
        }
    }

    buildTypes {
        release {
            if (!uploadStore.isNullOrBlank()) signingConfig = signingConfigs.getByName("upload")
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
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

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

// Room schema export (berguna untuk migrasi ke depan).
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    // AndroidX & lifecycle
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    // Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)

    // Room
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // Coroutines
    implementation(libs.kotlinx.coroutines.android)

    // Network (disiapkan, belum dipakai di MVP — lihat docs/04-api-spec.md)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.retrofit)
    implementation(libs.retrofit.kotlinx.serialization)

    // Lokasi & DataStore
    implementation(libs.play.services.location)
    implementation(libs.androidx.datastore.preferences)

    // Unit test
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.androidx.room.testing)

    // Instrumented test
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))

    // Debug tooling
    debugImplementation(libs.androidx.ui.tooling)
}
