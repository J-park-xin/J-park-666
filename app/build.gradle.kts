import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    // 注意：Kotlin 插件只在各 module 中应用一次，根工程仅 apply false
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.example.rssreader"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.rssreader"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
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
        // minSdk 24 使用 java.time 解析 RSS 日期，需要开启核心库脱糖
        isCoreLibraryDesugaringEnabled = true
    }

    buildFeatures {
        compose = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "/META-INF/LICENSE*"
            excludes += "/META-INF/NOTICE*"
            excludes += "/META-INF/DEPENDENCIES"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.kotlinx.coroutines.android)

    // Compose：BOM 统一管理 Compose 各库版本
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.navigation.compose)
    debugImplementation(libs.androidx.compose.ui.tooling)

    // Room：KSP 编译期生成数据库实现
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // 网络：Retrofit + SimpleXml
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.simplexml) {
        // simple-xml 会传递 stax / xpp3，与 Android 平台类冲突，必须排除
        exclude(group = "stax")
        exclude(group = "xpp3")
    }
    implementation(libs.okhttp.logging.interceptor)

    // HTML 解析：详情页抓取原文正文，去掉广告和侧边栏
    implementation(libs.jsoup)

    // 图片加载：列表封面与详情页配图
    implementation(libs.coil.compose)

    coreLibraryDesugaring(libs.desugar.jdk.libs)
}
