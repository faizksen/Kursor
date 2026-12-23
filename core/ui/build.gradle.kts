plugins {
    alias(libs.plugins.kursor.kmp.compose)
}

kotlin {
    android {
        namespace = "dev.faizksen.kursor.ui"
    }

    sourceSets {
        commonMain.dependencies {
            api(libs.compose.lifecycle.viewmodel)
            api(libs.kotlinx.coroutines.core)
            api(project(":core:model"))
            api(project(":core:designsystem"))
            implementation(project(":core:format"))
            api(libs.compose.material3.adaptive)
            implementation(libs.kotlinx.datetime)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "dev.faizksen.kursor.ui.resources"
}
