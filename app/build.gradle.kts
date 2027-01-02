import java.util.Base64

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val bluvaKeystoreBase64 = System.getenv("BLUVA_KEYSTORE_BASE64")
val hasPersistentSigning = !bluvaKeystoreBase64.isNullOrBlank()
val bluvaVersionName = System.getenv("BLUVA_VERSION_NAME") ?: "0.1.1"
val bluvaVersionCode = System.getenv("BLUVA_VERSION_CODE")?.toIntOrNull() ?: 10
val bluvaKeystoreFile = layout.buildDirectory.file("signing/bluva-signing.jks").get().asFile

if (hasPersistentSigning) {
    bluvaKeystoreFile.parentFile.mkdirs()
    bluvaKeystoreFile.writeBytes(Base64.getDecoder().decode(bluvaKeystoreBase64))
}

android {
    namespace = "com.eslainter.bluva"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.eslainter.bluva"
        minSdk = 23
        targetSdk = 35
        versionCode = bluvaVersionCode
        versionName = bluvaVersionName
    }

    signingConfigs {
        if (hasPersistentSigning) {
            create("persistent") {
                storeFile = bluvaKeystoreFile
                storePassword = System.getenv("BLUVA_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("BLUVA_KEY_ALIAS")
                keyPassword = System.getenv("BLUVA_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            if (hasPersistentSigning) {
                signingConfig = signingConfigs.getByName("persistent")
            }
        }
        release {
            isMinifyEnabled = false
            if (hasPersistentSigning) {
                signingConfig = signingConfigs.getByName("persistent")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation(platform("androidx.compose:compose-bom:2025.02.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-text-google-fonts")
    implementation("com.caverock:androidsvg-aar:1.4")
    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
}
