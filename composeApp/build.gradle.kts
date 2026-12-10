import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.multiplatform")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("org.jetbrains.compose")
}

kotlin {
    androidTarget { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } }
    // iPhone: derleme yalnız Mac'te (bulut Mac / GitHub Actions macOS) yapılır
    listOf(iosArm64(), iosSimulatorArm64()).forEach {
        it.binaries.framework { baseName = "ComposeApp"; isStatic = true }
    }
    sourceSets {
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.materialIconsExtended)
            implementation(compose.components.resources)
            implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.1")
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
            implementation("org.jetbrains.kotlinx:kotlinx-datetime:0.6.2")
        }
        androidMain.dependencies {
            implementation("androidx.activity:activity-compose:1.10.1")
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
            // 1.1'den itibaren tamamen reklamsız (AdMob kaldırıldı)
        }
    }
}

compose.resources { packageOfResClass = "com.celikgames.vakit.kaynak" }

// İmza anahtarı yalnız bu bilgisayarda (depoya girmez); yoksa yayın derlemesi imzasız kalır
val sifreDosya = rootProject.file("imza/imza_sifre.txt")
val sifre = if (sifreDosya.exists()) sifreDosya.readText().trim() else ""

android {
    namespace = "com.celikgames.vakit"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.celikgames.vakit"
        minSdk = 26
        targetSdk = 36
        versionCode = 3
        versionName = "1.2"
    }
    buildFeatures { buildConfig = true }
    signingConfigs {
        create("yayin") {
            storeFile = rootProject.file("imza/imza.jks")
            storePassword = sifre
            keyAlias = "vakit"
            keyPassword = sifre
        }
    }
    buildTypes {
        getByName("release") {
            if (sifre.isNotEmpty()) signingConfig = signingConfigs.getByName("yayin")
            // R8 küçültme: kullanılmayan kod/kaynak atılır (paket ~yarı boyut)
            isMinifyEnabled = true; isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            manifestPlaceholders["uygAd"] = "Vakit"
        }
        getByName("debug") {
            applicationIdSuffix = ".deneme"; versionNameSuffix = "-deneme"; manifestPlaceholders["uygAd"] = "Vakit K"
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    lint { abortOnError = false; checkReleaseBuilds = false }
}
