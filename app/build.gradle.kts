plugins {
    alias(libs.plugins.android.application)
}

android {
    compileSdk = 34
    namespace = "com.example.renwuguanliqi"

    defaultConfig {
        applicationId = "com.example.renwuguanliqi"
        minSdk = 21
        targetSdk = 34
        versionCode = 1
        versionName = "1.5"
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
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    // 基础依赖
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.appcompat:appcompat:1.6.1")

    // Material3 核心依赖（解决主题找不到问题）
    implementation("com.google.android.material:material:1.12.0")
}