plugins {
    alias(libs.plugins.kursor.kmp.feature)
    alias(libs.plugins.koin.compiler)
}

kotlin {
    android {
        namespace = "dev.faizksen.kursor.watchlist"
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.kotlinx.datetime)
            implementation(libs.compose.navigationevent)
            implementation(libs.compose.material3.adaptive)
            implementation(libs.reorderable)
        }
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "dev.faizksen.kursor.watchlist.resources"
}
