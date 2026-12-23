plugins {
    alias(libs.plugins.kursor.android.library)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.koin.compiler)
}

android {
    namespace = "dev.faizksen.kursor.widget"

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(project(":core:data"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:domain"))
    implementation(project(":core:format"))
    implementation(project(":core:model"))

    implementation(platform(libs.koin.bom))
    api(libs.koin.android)

    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)
    implementation(libs.androidx.core.ktx)

    testImplementation(libs.junit)
}
