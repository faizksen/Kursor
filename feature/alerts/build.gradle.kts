plugins {
    alias(libs.plugins.kursor.kmp.feature)
    alias(libs.plugins.koin.compiler)
}

kotlin {
    android {
        namespace = "dev.faizksen.kursor.alerts"
    }

    sourceSets {
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.core.ktx)
        }
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "dev.faizksen.kursor.alerts.resources"
}
