import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

val props = Properties().apply {
    // 可选：可放置 local.properties 覆盖（如 sdk.dir）
}

android {
    namespace = "com.example.headphonestats"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.headphonestats"
        minSdk = 26          // 兼容澎湃 OS 常见机型；若需更旧设备可降到 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
    }

    signingConfigs {
        create("release") {
            // 由 CI（GitHub Actions）生成并提供；本地默认跳过
            val ksFile = rootProject.file("release.jks")
            if (ksFile.exists() && !System.getenv("KEYSTORE_PASS").isNullOrEmpty()) {
                storeFile = ksFile
                storePassword = System.getenv("KEYSTORE_PASS")
                keyAlias = "release"
                keyPassword = System.getenv("KEYSTORE_PASS")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("release")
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
    }
    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.03")
    implementation(composeBom)

    // Compose
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // 生命周期 / ViewModel
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")

    // 前台服务（用于持续统计 + 后台保活）
    implementation("androidx.core:core-ktx:1.13.1")

    // 本地数据库 Room
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    // DataStore（偏好）
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    // 桌面小组件 RemoteViews 相关
    implementation("androidx.glance:glance-appwidget:1.1.0")

    // 图表绘制（纯 Compose，轻量）
    implementation("co.yml:ycharts:2.1.0")
}
