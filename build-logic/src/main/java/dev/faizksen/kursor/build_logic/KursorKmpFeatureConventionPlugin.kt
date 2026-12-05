package dev.faizksen.kursor.build_logic

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.getByType
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

class KursorKmpFeatureConventionPlugin: Plugin<Project> {
    override fun apply(target: Project) {
        target.pluginManager.apply("kursor.kmp.compose")
        target.pluginManager.apply("org.jetbrains.kotlin.plugin.serialization")

        val libs = target.extensions.getByType<VersionCatalogsExtension>().named("libs")

        target.extensions.configure<KotlinMultiplatformExtension> {
            sourceSets.getByName("commonMain").dependencies {
                implementation(target.dependencies.project(mapOf("path" to ":core:domain")))
                implementation(target.dependencies.project(mapOf("path" to ":core:ui")))
                implementation(target.dependencies.project(mapOf("path" to ":core:common")))
                implementation(target.dependencies.project(mapOf("path" to ":core:designsystem")))
                implementation(target.dependencies.project(mapOf("path" to ":core:format")))

                implementation(libs.findLibrary("compose-lifecycle-runtime-compose").get())
                implementation(libs.findLibrary("compose-lifecycle-viewmodel-compose").get())
                implementation(libs.findLibrary("compose-navigation").get())

                implementation(target.dependencies.platform(libs.findLibrary("koin-bom").get()))
                implementation(libs.findLibrary("koin-core").get())
                implementation(libs.findLibrary("koin-compose-viewmodel").get())

                implementation(libs.findLibrary("kotlinx-coroutines-core").get())
            }
            sourceSets.getByName("commonTest").dependencies {
                implementation(kotlin("test"))
                implementation(libs.findLibrary("kotlinx-coroutines-test").get())
                implementation(libs.findLibrary("turbine").get())
            }
            sourceSets.getByName("androidHostTest").dependencies {
                implementation(target.dependencies.project(mapOf("path" to ":core:testing")))
            }
        }
    }
}
