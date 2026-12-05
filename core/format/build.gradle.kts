plugins {
    alias(libs.plugins.kursor.android.library)
}

android {
    namespace = "dev.faizksen.kursor.format"
}

dependencies {
    api(project(":core:model"))
    api(libs.kotlinx.datetime)
}
