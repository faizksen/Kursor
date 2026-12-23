plugins {
    alias(libs.plugins.kursor.kmp.compose)
    alias(libs.plugins.koin.compiler)
}

kotlin {
    android {
        namespace = "dev.faizksen.kursor.composeapp"
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":core:designsystem"))
            api(project(":core:domain"))
            api(project(":feature:watchlist"))
            api(project(":feature:pairdetail"))
            api(project(":feature:settings"))
            api(project(":feature:converter"))
            api(project(":feature:alerts"))

            implementation(libs.compose.lifecycle.viewmodel.compose)
            implementation(libs.compose.navigation)
            implementation(libs.compose.material3.adaptive)
            implementation(libs.compose.material3.adaptive.navigation.suite)

            implementation(project.dependencies.platform(libs.koin.bom))
            api(libs.koin.core)
            implementation(libs.koin.compose.viewmodel)
        }
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "dev.faizksen.kursor.resources"
}
