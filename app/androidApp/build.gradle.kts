import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

/**
 * cloud ka pata `local.properties` se (git me nahi jaati):
 *   cloud.url.debug=http://10.0.2.2:8090      (emulator;  asli phone par `adb reverse tcp:8090 tcp:8090` ke saath http://localhost:8090)
 *   cloud.url.release=https://cloud.example.com
 * Release me https zaroori hai, warna build ruk jata hai.
 */
val localProps = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}
fun cloudUrl(key: String, fallback: String) = (localProps.getProperty(key) ?: System.getenv(key.uppercase().replace('.', '_')) ?: fallback).trim().trimEnd('/')
val debugCloudUrl = cloudUrl("cloud.url.debug", "http://10.0.2.2:8090")
val releaseCloudUrl = cloudUrl("cloud.url.release", "")

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}
dependencies {
    implementation(project(":app:shared"))

    implementation(libs.androidx.activity.compose)
    implementation(libs.compose.foundation)
    implementation(libs.androidx.media3.transformer)
    implementation(libs.androidx.media3.effect)
    implementation(libs.androidx.media3.common)
    implementation(libs.kotlinx.coroutinesCore)
    implementation(libs.kotlinx.serializationJson)
    implementation(libs.play.services.ads)
    implementation(libs.play.services.mlkit.text)   // tutorial ki screen ke shabd padhna; model Google Play se aata hai
    implementation(libs.onnxruntime.android)   // Cut out (background hatana)
    implementation(libs.user.messaging.platform)

    testImplementation(libs.kotlin.testJunit)

    implementation(libs.compose.uiToolingPreview)
    debugImplementation(libs.compose.uiTooling)
    debugImplementation(libs.leakcanary)   // memory leak: phone par "Leaks" icon aur `adb logcat -s LeakCanary`
}

android {
    namespace = "com.jugnuclip.app"
    compileSdk {
        version = release(libs.versions.android.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
        }
    }

    defaultConfig {
        applicationId = "com.jugnuclip.app"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0"
        // Whisper (native) sirf 64-bit ARM par: 4 GB+ wale sab phone yahi hain
        ndk { abiFilters += "arm64-v8a" }
    }
    // Release ki chaabi git me nahi: project ke root me `keystore.properties` (storeFile, storePassword, keyAlias, keyPassword)
    val keystore = rootProject.file("keystore.properties")
    if (keystore.isFile) signingConfigs.create("release") {
        val p = Properties().apply { keystore.inputStream().use { load(it) } }
        storeFile = rootProject.file(p.getProperty("storeFile"))
        storePassword = p.getProperty("storePassword")
        keyAlias = p.getProperty("keyAlias")
        keyPassword = p.getProperty("keyPassword")
    }
    // app ke sound effects (desktop server bhi yahi folder leta hai)
    sourceSets.getByName("main").assets.directories.add(rootProject.file("assets").path)
    ndkVersion = "29.0.14206865"          // jo SDK me laga hai (nahi to Gradle dusra download karne lagta hai)
    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
        // libffmpeg.so asal me chalne wala program hai: install par disk par nikalna zaroori
        jniLibs { useLegacyPackaging = true }
    }
    buildTypes {
        debug {
            buildConfigField("String", "CLOUD_URL", "\"$debugCloudUrl\"")
            // Google ki saarvajanik TEST IDs: testing me asli ad par click karne se AdMob khata band ho sakta hai
            manifestPlaceholders["admobAppId"] = "ca-app-pub-3940256099942544~3347511713"
            buildConfigField("String", "AD_BANNER", "\"ca-app-pub-3940256099942544/6300978111\"")
            buildConfigField("String", "AD_MEDIUM", "\"ca-app-pub-3940256099942544/6300978111\"")
        }
        release {
            signingConfigs.findByName("release")?.let { signingConfig = it }
            buildConfigField("String", "CLOUD_URL", "\"$releaseCloudUrl\"")
            manifestPlaceholders["admobAppId"] = "ca-app-pub-6961806150629393~9079607494"
            buildConfigField("String", "AD_BANNER", "\"ca-app-pub-6961806150629393/1723861652\"")
            buildConfigField("String", "AD_MEDIUM", "\"ca-app-pub-6961806150629393/7525843516\"")
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

// Release banane (assembleRelease / bundleRelease ...) se pehle: cloud pata diya ho aur https ho
if (gradle.startParameter.taskNames.any { it.contains("Release", ignoreCase = true) }) {
    require(releaseCloudUrl.startsWith("https://")) {
        "local.properties me cloud.url.release=https://... likho (abhi: '$releaseCloudUrl'). Release me sirf https chalta hai."
    }
}
