import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.neuraldeck.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.aistudio.neuraldeck.kx7m2p"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"

        vectorDrawables {
            useSupportLibrary = true
        }
    }

    signingConfigs {
        create("debugConfig") {
            storeFile = file("${rootDir}/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        create("release") {
            val props = Properties()
            listOf(
                rootProject.file("keystore.properties"),
                rootProject.file("signing.properties"),
                file("keystore.properties"),
            ).firstOrNull { it.exists() }?.inputStream()?.use { props.load(it) }

            fun resolveConfig(vararg keys: String): String? {
                for (key in keys) {
                    val value = (project.findProperty(key) as? String)
                        ?: System.getenv(key)
                        ?: props.getProperty(key)
                    if (!value.isNullOrBlank()) return value
                }
                return null
            }

            val configuredPath = resolveConfig(
                "RELEASE_STORE_FILE",
                "RELEASE_KEYSTORE_FILE",
                "RELEASE_KEYSTORE_PATH",
                "RELEASE_KEY_STORE_FILE",
                "KEYSTORE_FILE",
                "KEYSTORE_PATH",
                "KEY_STORE_FILE",
                "KEY_STORE_PATH",
                "ANDROID_KEYSTORE_FILE",
                "ANDROID_KEYSTORE_PATH",
                "UPLOAD_KEYSTORE_FILE",
                "UPLOAD_KEYSTORE_PATH",
                "SIGNING_KEYSTORE_FILE",
                "SIGNING_KEYSTORE_PATH",
                "SIGNING_KEY_STORE_PATH",
                "SIGNING_STORE_FILE",
                "STORE_FILE",
                "releaseStoreFile",
                "keystoreFile",
                "keystorePath",
                "storeFile",
                "signing.storeFile",
            )

            val candidateFiles = buildList {
                if (configuredPath != null) {
                    add(file(configuredPath))
                    add(rootProject.file(configuredPath))
                }
                add(rootProject.file("release.keystore"))
                add(rootProject.file("upload.keystore"))
                add(rootProject.file("release.jks"))
                add(rootProject.file("keystore.jks"))
                add(file("release.keystore"))
                add(file("upload.keystore"))
                add(file("release.jks"))
                add(file("keystore.jks"))
            }

            val keystoreFile = candidateFiles.firstOrNull { it.exists() }
            if (keystoreFile != null) {
                storeFile = keystoreFile
                val resolvedStorePassword = resolveConfig(
                    "RELEASE_STORE_PASSWORD",
                    "RELEASE_KEYSTORE_PASSWORD",
                    "RELEASE_KEY_STORE_PASSWORD",
                    "KEYSTORE_PASSWORD",
                    "KEY_STORE_PASSWORD",
                    "ANDROID_KEYSTORE_PASSWORD",
                    "UPLOAD_KEYSTORE_PASSWORD",
                    "SIGNING_KEYSTORE_PASSWORD",
                    "SIGNING_STORE_PASSWORD",
                    "STORE_PASSWORD",
                    "releaseStorePassword",
                    "keystorePassword",
                    "storePassword",
                    "signing.storePassword",
                )
                val resolvedKeyAlias = resolveConfig(
                    "RELEASE_KEY_ALIAS",
                    "RELEASE_KEYSTORE_ALIAS",
                    "KEY_ALIAS",
                    "KEYSTORE_ALIAS",
                    "ANDROID_KEY_ALIAS",
                    "ANDROID_KEYSTORE_ALIAS",
                    "UPLOAD_KEY_ALIAS",
                    "UPLOAD_KEYSTORE_ALIAS",
                    "SIGNING_KEY_ALIAS",
                    "SIGNING_KEYSTORE_ALIAS",
                    "releaseKeyAlias",
                    "keyAlias",
                    "keystoreAlias",
                    "signing.keyAlias",
                )
                val resolvedKeyPassword = resolveConfig(
                    "RELEASE_KEY_PASSWORD",
                    "KEY_PASSWORD",
                    "ANDROID_KEY_PASSWORD",
                    "UPLOAD_KEY_PASSWORD",
                    "SIGNING_KEY_PASSWORD",
                    "releaseKeyPassword",
                    "keyPassword",
                    "signing.keyPassword",
                ) ?: resolvedStorePassword

                if (resolvedStorePassword != null) storePassword = resolvedStorePassword
                if (resolvedKeyAlias != null) keyAlias = resolvedKeyAlias
                if (resolvedKeyPassword != null) keyPassword = resolvedKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debugConfig")
        }
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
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

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.okhttp)
    debugImplementation(libs.androidx.ui.tooling)
}
