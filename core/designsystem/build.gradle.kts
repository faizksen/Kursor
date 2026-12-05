plugins {
    alias(libs.plugins.kursor.kmp.compose)
}

kotlin {
    android {
        namespace = "dev.faizksen.kursor.designsystem"
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "dev.faizksen.kursor.designsystem.resources"
}
