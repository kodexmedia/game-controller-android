import java.util.Base64

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

val stableKeystoreBase64 = System.getenv("ANDROID_KEYSTORE_BASE64")
val stableKeystorePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")
val stableKeyAlias = System.getenv("ANDROID_KEY_ALIAS")
val stableKeyPassword = System.getenv("ANDROID_KEY_PASSWORD")

val stableKeystoreFile = if (
    !stableKeystoreBase64.isNullOrBlank() &&
    !stableKeystorePassword.isNullOrBlank() &&
    !stableKeyAlias.isNullOrBlank() &&
    !stableKeyPassword.isNullOrBlank()
) {
    layout.buildDirectory.file("signing/game-controller-release.jks").get().asFile.apply {
        parentFile.mkdirs()
        writeBytes(Base64.getDecoder().decode(stableKeystoreBase64))
    }
} else null

android {
    namespace = "com.gamecontroller.receiver"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.gamecontroller.receiver"
        minSdk = 26
        targetSdk = 28
        versionCode = 4
        versionName = "0.4.0"
    }

    if (stableKeystoreFile != null) {
        signingConfigs {
            create("stable") {
                storeFile = stableKeystoreFile
                storePassword = stableKeystorePassword
                keyAlias = stableKeyAlias
                keyPassword = stableKeyPassword
            }
        }
        buildTypes {
            getByName("debug") {
                signingConfig = signingConfigs.getByName("stable")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("org.java-websocket:Java-WebSocket:1.5.6")
}
