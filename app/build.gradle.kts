import java.io.File
import java.util.Base64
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
                rootProject.file("key.properties"),
                rootProject.file("signing.properties"),
                rootProject.file("release.properties"),
                rootProject.file("upload.properties"),
                rootProject.file("local.properties"),
                file("keystore.properties"),
                file("key.properties"),
                file("signing.properties"),
            ).filter { it.exists() && it.isFile }.forEach { propFile ->
                propFile.inputStream().use { props.load(it) }
            }

            val allEntries = linkedMapOf<String, String>()
            project.properties.forEach { (k, v) ->
                if (v is String && v.isNotBlank()) allEntries[k] = v
            }
            System.getProperties().stringPropertyNames().forEach { k ->
                val v = System.getProperty(k)
                if (!v.isNullOrBlank() && k !in allEntries) allEntries[k] = v
            }
            System.getenv().forEach { (k, v) ->
                if (v.isNotBlank() && k !in allEntries) allEntries[k] = v
            }
            props.stringPropertyNames().forEach { k ->
                val v = props.getProperty(k)
                if (!v.isNullOrBlank() && k !in allEntries) allEntries[k] = v
            }

            fun resolveConfig(vararg keys: String): String? {
                for (key in keys) {
                    val value = allEntries[key]
                    if (!value.isNullOrBlank()) return value
                }
                return null
            }

            fun resolveExistingFile(rawPath: String): File? {
                val trimmed = rawPath.trim()
                if (trimmed.isEmpty()) return null
                return listOf(
                    File(trimmed),
                    file(trimmed),
                    rootProject.file(trimmed),
                ).firstOrNull { it.exists() && it.isFile }
            }

            fun isNonDebugSigningKey(key: String): Boolean {
                val u = key.uppercase()
                return !u.contains("DEBUG") &&
                    !u.contains("TRUST") &&
                    !u.contains("JAVA") &&
                    !u.contains("SSL") &&
                    !u.contains("HTTP") &&
                    !u.contains("PROXY") &&
                    !u.contains("API_KEY")
            }

            fun decodeBase64Keystore(raw: String): File? {
                val bytes = runCatching {
                    Base64.getMimeDecoder().decode(raw.trim())
                }.getOrNull() ?: return null
                if (bytes.size < 32) return null
                val isJks = bytes[0] == 0xFE.toByte() &&
                    bytes[1] == 0xED.toByte() &&
                    bytes[2] == 0xFE.toByte() &&
                    bytes[3] == 0xED.toByte()
                val isPkcs12 = bytes[0] == 0x30.toByte()
                if (!isJks && !isPkcs12) return null
                val outFile = layout.buildDirectory.file("tmp/release-signing.keystore").get().asFile
                outFile.parentFile?.mkdirs()
                outFile.writeBytes(bytes)
                return outFile
            }

            val explicitPath = resolveConfig(
                "RELEASE_STORE_FILE",
                "RELEASE_STORE_PATH",
                "RELEASE_KEYSTORE_FILE",
                "RELEASE_KEYSTORE_PATH",
                "RELEASE_KEY_STORE_FILE",
                "RELEASE_KEYSTORE",
                "KEYSTORE_FILE",
                "KEYSTORE_PATH",
                "KEY_STORE_FILE",
                "KEY_STORE_PATH",
                "KEYSTORE",
                "ANDROID_KEYSTORE_FILE",
                "ANDROID_KEYSTORE_PATH",
                "ANDROID_RELEASE_KEYSTORE_FILE",
                "ANDROID_RELEASE_KEYSTORE_PATH",
                "ANDROID_KEYSTORE",
                "UPLOAD_KEYSTORE_FILE",
                "UPLOAD_KEYSTORE_PATH",
                "UPLOAD_STORE_FILE",
                "UPLOAD_KEYSTORE",
                "SIGNING_KEYSTORE_FILE",
                "SIGNING_KEYSTORE_PATH",
                "SIGNING_KEY_STORE_PATH",
                "SIGNING_STORE_FILE",
                "SIGNING_KEYSTORE",
                "PLAY_KEYSTORE_FILE",
                "PLAY_KEYSTORE_PATH",
                "PLAY_KEYSTORE",
                "STORE_FILE",
                "STORE_PATH",
                "releaseStoreFile",
                "releaseKeystorePath",
                "keystoreFile",
                "keystorePath",
                "storeFile",
                "signing.storeFile",
                "keystore.file",
                "keystore.path",
            )

            var keystoreFile: File? = explicitPath?.let { resolveExistingFile(it) }

            if (keystoreFile == null) {
                keystoreFile = allEntries.entries.firstNotNullOfOrNull { (k, v) ->
                    val u = k.uppercase()
                    val vLower = v.trim().lowercase()
                    val matchesKey = isNonDebugSigningKey(k) &&
                        !u.contains("PASS") &&
                        !u.contains("ALIAS") &&
                        !u.contains("BASE64") &&
                        (u.contains("KEYSTORE") || u.contains("STORE_FILE") || u.contains("STORE_PATH") || u.contains("SIGNING_FILE") || u.contains("JKS"))
                    val matchesExt = !vLower.contains("debug") &&
                        !vLower.contains("cacerts") &&
                        !vLower.contains("trust") &&
                        (vLower.endsWith(".keystore") || vLower.endsWith(".jks") || vLower.endsWith(".p12") || vLower.endsWith(".pfx"))
                    if (matchesKey || matchesExt) resolveExistingFile(v) else null
                }
            }

            if (keystoreFile == null) {
                keystoreFile = allEntries.entries.firstNotNullOfOrNull { (k, v) ->
                    val u = k.uppercase()
                    if (isNonDebugSigningKey(k) &&
                        (u.contains("KEYSTORE") || u.contains("SIGNING") || u.contains("JKS")) &&
                        (u.contains("BASE64") || u.contains("B64") || u.contains("DATA") || u.contains("CONTENT"))
                    ) {
                        decodeBase64Keystore(v)
                    } else {
                        null
                    }
                }
            }

            if (keystoreFile == null) {
                val localDirs = listOf(rootDir, projectDir)
                keystoreFile = localDirs.asSequence()
                    .flatMap { dir -> dir.listFiles()?.asSequence() ?: emptySequence() }
                    .filter { it.isFile }
                    .firstNotNullOfOrNull { candidate ->
                        val lower = candidate.name.lowercase()
                        when {
                            lower.contains("debug") -> null
                            lower.endsWith(".keystore") || lower.endsWith(".jks") || lower.endsWith(".p12") || lower.endsWith(".pfx") -> candidate
                            lower.endsWith(".keystore.base64") || lower.endsWith(".jks.base64") -> decodeBase64Keystore(candidate.readText())
                            else -> null
                        }
                    }
            }

            if (keystoreFile != null) {
                storeFile = keystoreFile

                val resolvedStorePassword = resolveConfig(
                    "RELEASE_STORE_PASSWORD",
                    "RELEASE_STORE_PASS",
                    "RELEASE_KEYSTORE_PASSWORD",
                    "RELEASE_KEYSTORE_PASS",
                    "RELEASE_KEY_STORE_PASSWORD",
                    "KEYSTORE_PASSWORD",
                    "KEYSTORE_PASS",
                    "KEY_STORE_PASSWORD",
                    "ANDROID_KEYSTORE_PASSWORD",
                    "ANDROID_RELEASE_KEYSTORE_PASSWORD",
                    "UPLOAD_KEYSTORE_PASSWORD",
                    "UPLOAD_STORE_PASSWORD",
                    "SIGNING_KEYSTORE_PASSWORD",
                    "SIGNING_STORE_PASSWORD",
                    "PLAY_KEYSTORE_PASSWORD",
                    "STORE_PASSWORD",
                    "STORE_PASS",
                    "releaseStorePassword",
                    "keystorePassword",
                    "storePassword",
                    "signing.storePassword",
                    "keystore.password",
                ) ?: allEntries.entries.firstOrNull { (k, _) ->
                    val u = k.uppercase()
                    isNonDebugSigningKey(k) && (u.contains("STORE") || u.contains("KEYSTORE")) && u.contains("PASS")
                }?.value

                val resolvedKeyAlias = resolveConfig(
                    "RELEASE_KEY_ALIAS",
                    "RELEASE_KEYSTORE_ALIAS",
                    "RELEASE_ALIAS",
                    "KEY_ALIAS",
                    "KEYSTORE_ALIAS",
                    "ANDROID_KEY_ALIAS",
                    "ANDROID_KEYSTORE_ALIAS",
                    "ANDROID_RELEASE_KEY_ALIAS",
                    "UPLOAD_KEY_ALIAS",
                    "UPLOAD_KEYSTORE_ALIAS",
                    "SIGNING_KEY_ALIAS",
                    "SIGNING_KEYSTORE_ALIAS",
                    "PLAY_KEY_ALIAS",
                    "ALIAS",
                    "releaseKeyAlias",
                    "keyAlias",
                    "keystoreAlias",
                    "signing.keyAlias",
                    "key.alias",
                ) ?: allEntries.entries.firstOrNull { (k, _) ->
                    val u = k.uppercase()
                    isNonDebugSigningKey(k) && u.contains("ALIAS")
                }?.value

                val resolvedKeyPassword = resolveConfig(
                    "RELEASE_KEY_PASSWORD",
                    "RELEASE_KEY_PASS",
                    "KEY_PASSWORD",
                    "KEY_PASS",
                    "ANDROID_KEY_PASSWORD",
                    "ANDROID_RELEASE_KEY_PASSWORD",
                    "UPLOAD_KEY_PASSWORD",
                    "SIGNING_KEY_PASSWORD",
                    "PLAY_KEY_PASSWORD",
                    "releaseKeyPassword",
                    "keyPassword",
                    "signing.keyPassword",
                    "key.password",
                ) ?: allEntries.entries.firstOrNull { (k, _) ->
                    val u = k.uppercase()
                    isNonDebugSigningKey(k) && u.contains("KEY") && !u.contains("STORE") && u.contains("PASS")
                }?.value ?: resolvedStorePassword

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

androidComponents {
    finalizeDsl { extension ->
        val releaseConfig = extension.signingConfigs.findByName("release")
        val hasCompleteReleaseSigning = releaseConfig != null &&
            releaseConfig.storeFile?.exists() == true &&
            !releaseConfig.storePassword.isNullOrEmpty() &&
            !releaseConfig.keyAlias.isNullOrEmpty() &&
            !releaseConfig.keyPassword.isNullOrEmpty()
        if (hasCompleteReleaseSigning) {
            extension.buildTypes.getByName("release").signingConfig = releaseConfig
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
