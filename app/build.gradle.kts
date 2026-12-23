plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.localtouch.eventdnd"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.localtouch.eventdnd"
        minSdk = 35 // the DND rule API used here arrived in Android 15
        targetSdk = 36
        versionCode = 2 // raise by 1 for every release
        versionName = "1.1"
    }
    val keyFile = System.getenv("SIGNING_KEY_FILE")
    if (keyFile != null) {
        signingConfigs.create("release") {
            storeFile = file(keyFile)
            storePassword = System.getenv("SIGNING_KEY_PASSWORD")
            keyAlias = "eventdnd"
            keyPassword = System.getenv("SIGNING_KEY_PASSWORD")
        }
        buildTypes.getByName("release").signingConfig = signingConfigs.getByName("release")
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions.unitTests.isIncludeAndroidResources = true
}

kotlin.compilerOptions.jvmTarget = org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17

dependencies {
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.16")
}
