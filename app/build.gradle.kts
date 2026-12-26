plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.example.programaprueba"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.programaprueba"
        minSdk = 24
        targetSdk = 37
        versionCode = 8 // Debe subir en cada APK publicado
        versionName = "0.8"
    }

    buildTypes {
        release {
            // Clave de pruebas de este PC: vale para repartir el APK, no para Google Play.
            signingConfig = signingConfigs.getByName("debug")
            optimization {
                enable = true
                packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(project(":shared"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.compose.runtime)
}
