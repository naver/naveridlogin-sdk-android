import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    id("org.jetbrains.kotlin.plugin.compose") version libs.versions.kotlin.get()
}

android {
    compileSdk = Configurations.compileSdkVersion

    defaultConfig {
        applicationId = "com.navercorp.nid.oauth.sample"

        targetSdk = Configurations.targetSdkVersion
        minSdk = Configurations.minSdkVersion

        versionName = Configurations.moduleVersionName
        versionCode = Configurations.moduleVersionCode

        multiDexEnabled = true

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android.txt"))
        }
        getByName("debug") {}
    }
    compileOptions {
        sourceCompatibility(JavaVersion.VERSION_1_8)
        targetCompatibility(JavaVersion.VERSION_1_8)
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_1_8)
        }
    }

    lint.abortOnError = false
    lint.checkReleaseBuilds = false

    buildFeatures {
        // LegacyActivity 가 activity_legacy.xml 을 씀
        viewBinding = true
        compose = true
    }
    namespace = "com.navercorp.nid.oauth.sample"
}

dependencies {
    // 네아로 SDK from Project
    debugImplementation(project(":Nid-OAuth"))
    releaseImplementation("com.navercorp.nid:oauth:${Configurations.moduleVersionName}")

    implementation(libs.kotlin.stdlib)
    implementation(libs.kotlinx.coroutines.android)

    // leakCanary
    debugImplementation("com.squareup.leakcanary:leakcanary-android:2.9.1")

    implementation("androidx.multidex:multidex:2.0.1")

    implementation("androidx.core:core-ktx:1.3.1")
    implementation("androidx.appcompat:appcompat:1.2.0")
    implementation("com.google.android.material:material:1.2.1")
    implementation("androidx.constraintlayout:constraintlayout:2.0.1")

    // by viewModels()
    implementation("androidx.activity:activity-ktx:1.8.0")
    // viewModelScope
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.9.3")

    // JWKS 조회
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.gson)

    implementation(platform("androidx.compose:compose-bom:2024.02.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.8.0")
}
