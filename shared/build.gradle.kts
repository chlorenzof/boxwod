import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

kotlin {
    android {
        namespace = "com.example.programaprueba.shared"
        compileSdk = 37
        minSdk = 24
        androidResources { enable = true }
        withHostTest {}
    }

    // Versión web: es la que se ve en el enlace de GitHub Pages.
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        outputModuleName = "timer"
        browser {
            commonWebpackConfig { outputFileName = "timer.js" }
        }
        binaries.executable()
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.compose.material3)
            implementation(libs.compose.resources)
        }
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.core.ktx)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
    }
}

compose.resources {
    packageOfResClass = "com.example.programaprueba.resources"
}
