plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "io.github.chlorenzof.boxwod"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "io.github.chlorenzof.boxwod"
        minSdk = 24
        targetSdk = 37
        versionCode = 9 // Debe subir en cada APK publicado
        versionName = "0.9"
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
