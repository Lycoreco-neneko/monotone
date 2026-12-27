import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
}

android {
    namespace = "io.github.lycoreco_neneko.monotone"
    compileSdk = 37

    defaultConfig {
        applicationId = "io.github.lycoreco_neneko.monotone"
        minSdk = 28
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
    }

    val releaseKeystore = System.getenv("MONOTONE_KEYSTORE_PATH")
    val releaseStorePassword = System.getenv("MONOTONE_KEYSTORE_PASSWORD")
    val releaseKeyAlias = System.getenv("MONOTONE_KEY_ALIAS")
    val releaseKeyPassword = System.getenv("MONOTONE_KEY_PASSWORD")
    val providedSigningVariables = listOf(
        releaseKeystore,
        releaseStorePassword,
        releaseKeyAlias,
        releaseKeyPassword,
    ).count { !it.isNullOrBlank() }
    require(providedSigningVariables == 0 || providedSigningVariables == 4) {
        "发布签名需要同时提供 MONOTONE_KEYSTORE_PATH、MONOTONE_KEYSTORE_PASSWORD、" +
            "MONOTONE_KEY_ALIAS、MONOTONE_KEY_PASSWORD 四个环境变量。"
    }
    val hasReleaseSigning = providedSigningVariables == 4

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = file(releaseKeystore!!)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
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

    buildFeatures {
        viewBinding = true
        buildConfig = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
    }
}

dependencies {
    // Media3 ExoPlayer 自带 FLAC 提取器，解码使用 Android 平台的 FLAC 解码器。
    implementation("androidx.media3:media3-exoplayer:1.9.5")
    implementation("androidx.media3:media3-session:1.9.5")
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.recyclerview:recyclerview:1.4.0")

    testImplementation("junit:junit:4.13.2")
}
