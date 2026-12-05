plugins {
    alias(libs.plugins.kursor.kmp.library)
}

kotlin {
    android {
        namespace = "dev.faizksen.kursor.ui"
    }

    sourceSets {
        commonMain.dependencies {
            api(libs.compose.lifecycle.viewmodel)
            api(libs.kotlinx.coroutines.core)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
