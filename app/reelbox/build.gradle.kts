import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

/** ReelBox: public Instagram post ki video Download folder me. JugnuClip se bilkul alag app (koi project dependency nahi). */
plugins {
    alias(libs.plugins.androidApplication)
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}

dependencies {
    implementation(libs.kotlinx.serializationJson)
    testImplementation(libs.kotlin.testJunit)
}

android {
    namespace = "com.droidhubworld.reelbox"
    compileSdk {
        version = release(libs.versions.android.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
        }
    }

    defaultConfig {
        applicationId = "com.droidhubworld.reelbox"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0"
    }
    // Release ki apni chaabi (JugnuClip wali nahi): app/reelbox/keystore.properties, git se bahar
    val keystore = file("keystore.properties")
    if (keystore.isFile) signingConfigs.create("release") {
        val p = Properties().apply { keystore.inputStream().use { load(it) } }
        storeFile = file(p.getProperty("storeFile"))
        storePassword = p.getProperty("storePassword")
        keyAlias = p.getProperty("keyAlias")
        keyPassword = p.getProperty("keyPassword")
    }
    buildTypes {
        release {
            signingConfigs.findByName("release")?.let { signingConfig = it }
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}
