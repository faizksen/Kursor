plugins {
    alias(libs.plugins.kursor.kmp.library)
}

kotlin {
    android {
        namespace = "dev.faizksen.kursor.datastore"
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:common"))
            api(project(":core:model"))

            implementation(project.dependencies.platform(libs.koin.bom))
            api(libs.koin.core)

            api(libs.datastore.preferences.core)
            implementation(libs.okio)
            implementation(libs.kotlinx.coroutines.core)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
