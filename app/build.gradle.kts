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

    val releaseSigningProps = Properties().apply {
        listOf(
            "keystore.properties",
            "signing.properties",
            "key.properties",
            "release.properties",
        ).map { file("${rootDir}/$it") }
            .firstOrNull { it.exists() && it.isFile }
            ?.inputStream()
            ?.use { load(it) }
    }

    fun resolveSigningValue(vararg keys: String): String? {
        for (key in keys) {
            val gradleProp = (project.findProperty(key) as? String)?.trim()
            if (!gradleProp.isNullOrEmpty()) return gradleProp
            val envVal = System.getenv(key)?.trim()
            if (!envVal.isNullOrEmpty()) return envVal
            val fileProp = releaseSigningProps.getProperty(key)?.trim()
            if (!fileProp.isNullOrEmpty()) return fileProp
        }
        return null
    }

    val resolvedReleaseStorePath = resolveSigningValue(
        "android.injected.signing.store.file",
        "RELEASE_STORE_FILE",
        "RELEASE_KEYSTORE_FILE",
        "RELEASE_KEYSTORE_PATH",
        "KEYSTORE_FILE",
        "KEYSTORE_PATH",
        "STORE_FILE",
        "STORE_PATH",
        "SIGNING_STORE_FILE",
        "SIGNING_KEYSTORE_FILE",
        "SIGNING_KEYSTORE_PATH",
        "ANDROID_KEYSTORE_PATH",
        "ANDROID_KEYSTORE_FILE",
        "ANDROID_STORE_FILE",
        "UPLOAD_STORE_FILE",
        "UPLOAD_KEYSTORE_FILE",
        "UPLOAD_KEYSTORE_PATH",
        "MYAPP_UPLOAD_STORE_FILE",
        "storeFile",
        "keystoreFile",
        "keystorePath",
        "releaseStoreFile",
        "releaseKeystoreFile",
        "releaseKeystorePath",
    )
    val resolvedReleaseStoreFile = resolvedReleaseStorePath
        ?.let { path ->
            listOf(file(path), rootProject.file(path)).firstOrNull { it.exists() && it.isFile }
        }
        ?: listOf("release.keystore", "upload.keystore", "release.jks", "keystore.jks")
            .map { file("${rootDir}/$it") }
            .firstOrNull { it.exists() && it.isFile }
    val resolvedReleaseStorePassword = resolveSigningValue(
        "android.injected.signing.store.password",
        "RELEASE_STORE_PASSWORD",
        "RELEASE_KEYSTORE_PASSWORD",
        "RELEASE_STORE_PASS",
        "RELEASE_KEYSTORE_PASS",
        "KEYSTORE_PASSWORD",
        "KEYSTORE_PASS",
        "STORE_PASSWORD",
        "STORE_PASS",
        "SIGNING_STORE_PASSWORD",
        "SIGNING_KEYSTORE_PASSWORD",
        "ANDROID_KEYSTORE_PASSWORD",
        "ANDROID_STORE_PASSWORD",
        "UPLOAD_STORE_PASSWORD",
        "UPLOAD_KEYSTORE_PASSWORD",
        "MYAPP_UPLOAD_STORE_PASSWORD",
        "storePassword",
        "keystorePassword",
        "releaseStorePassword",
        "releaseKeystorePassword",
    )
    val resolvedReleaseKeyAlias = resolveSigningValue(
        "android.injected.signing.key.alias",
        "RELEASE_KEY_ALIAS",
        "RELEASE_KEYSTORE_ALIAS",
        "RELEASE_ALIAS",
        "KEY_ALIAS",
        "KEYSTORE_ALIAS",
        "ALIAS",
        "SIGNING_KEY_ALIAS",
        "SIGNING_ALIAS",
        "ANDROID_KEY_ALIAS",
        "ANDROID_KEYSTORE_ALIAS",
        "UPLOAD_KEY_ALIAS",
        "UPLOAD_ALIAS",
        "MYAPP_UPLOAD_KEY_ALIAS",
        "keyAlias",
        "keystoreAlias",
        "releaseKeyAlias",
    )
    val resolvedReleaseKeyPassword = resolveSigningValue(
        "android.injected.signing.key.password",
        "RELEASE_KEY_PASSWORD",
        "RELEASE_KEYSTORE_KEY_PASSWORD",
        "RELEASE_KEY_PASS",
        "KEY_PASSWORD",
        "KEY_PASS",
        "KEYSTORE_KEY_PASSWORD",
        "SIGNING_KEY_PASSWORD",
        "ANDROID_KEY_PASSWORD",
        "UPLOAD_KEY_PASSWORD",
        "MYAPP_UPLOAD_KEY_PASSWORD",
        "keyPassword",
        "releaseKeyPassword",
    ) ?: resolvedReleaseStorePassword

    val hasCompleteReleaseSigning =
        resolvedReleaseStoreFile != null &&
            resolvedReleaseStoreFile.exists() &&
            !resolvedReleaseStorePassword.isNullOrBlank() &&
            !resolvedReleaseKeyAlias.isNullOrBlank() &&
            !resolvedReleaseKeyPassword.isNullOrBlank()

    signingConfigs {
        create("debugConfig") {
            storeFile = file("${rootDir}/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        create("release") {
            if (hasCompleteReleaseSigning) {
                storeFile = resolvedReleaseStoreFile
                storePassword = resolvedReleaseStorePassword
                keyAlias = resolvedReleaseKeyAlias
                keyPassword = resolvedReleaseKeyPassword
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
            if (hasCompleteReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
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
