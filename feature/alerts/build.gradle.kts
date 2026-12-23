plugins {
    alias(libs.plugins.kursor.kmp.feature)
    alias(libs.plugins.koin.compiler)
}

kotlin {
    android {
        namespace = "dev.faizksen.kursor.alerts"
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "dev.faizksen.kursor.alerts.resources"
}
