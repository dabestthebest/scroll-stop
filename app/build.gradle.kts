import java.nio.file.Files
import java.util.Base64

plugins {
    id("com.android.application") version "8.7.3"
    id("org.jetbrains.kotlin.android") version "2.0.21"
}

val releaseKeyPath = providers.environmentVariable("SCROLLSTOP_KEYSTORE_PATH").orNull
val releaseKeyBase64 = providers.environmentVariable("SCROLLSTOP_KEYSTORE_B64").orNull
val releaseStorePassword = providers.environmentVariable("SCROLLSTOP_STORE_PASSWORD").orNull
val releaseKeyPassword = providers.environmentVariable("SCROLLSTOP_KEY_PASSWORD").orNull
val releaseKeyAlias = providers.environmentVariable("SCROLLSTOP_KEY_ALIAS").orNull
val hasReleaseSigning = (releaseKeyPath != null || releaseKeyBase64 != null) &&
    listOf(releaseStorePassword, releaseKeyPassword, releaseKeyAlias).all { !it.isNullOrBlank() }

android {
    namespace = "com.dabestthebest.scrollstop"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.dabestthebest.scrollstop"
        minSdk = 26
        targetSdk = 35
        versionCode = 2
        versionName = "1.1.0"
    }

    if (hasReleaseSigning) {
        signingConfigs.create("release") {
            storeFile = releaseKeyPath?.let { file(it) } ?: Files.createTempFile("scroll-stop-", ".p12").toFile().apply {
                deleteOnExit()
                writeBytes(Base64.getDecoder().decode(releaseKeyBase64))
            }
            storePassword = releaseStorePassword
            keyPassword = releaseKeyPassword
            keyAlias = releaseKeyAlias
        }
        buildTypes.getByName("release").signingConfig = signingConfigs.getByName("release")
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

tasks.configureEach {
    if (name == "packageRelease") {
        doFirst {
            check(hasReleaseSigning) { "Set the Scroll Stop release keystore and signing credentials before building a release APK." }
        }
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}
