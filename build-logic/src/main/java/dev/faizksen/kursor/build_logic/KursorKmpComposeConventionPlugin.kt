package dev.faizksen.kursor.build_logic

import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryTarget
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.gradle.kotlin.dsl.getByType
import org.gradle.api.plugins.ExtensionAware
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

class KursorKmpComposeConventionPlugin: Plugin<Project> {
    override fun apply(target: Project) {
        target.pluginManager.apply("kursor.kmp.library")
        target.pluginManager.apply("org.jetbrains.kotlin.plugin.compose")
        target.pluginManager.apply("org.jetbrains.compose")

        val libs = target.extensions.getByType<VersionCatalogsExtension>().named("libs")

        target.extensions.configure<KotlinMultiplatformExtension> {
            (this as ExtensionAware).extensions.configure<KotlinMultiplatformAndroidLibraryTarget>("android") {
                experimentalProperties["android.experimental.kmp.enableAndroidResources"] = true
            }

            sourceSets.getByName("commonMain").dependencies {
                implementation(libs.findLibrary("compose-runtime").get())
                implementation(libs.findLibrary("compose-foundation").get())
                implementation(libs.findLibrary("compose-ui").get())
                implementation(libs.findLibrary("compose-material3").get())
                implementation(libs.findLibrary("compose-ui-tooling-preview").get())
                implementation(libs.findLibrary("compose-resources").get())
                implementation(libs.findLibrary("compose-material-icons-core").get())
            }
        }

        target.dependencies {
            add("androidRuntimeClasspath", libs.findLibrary("compose-ui-tooling").get())
        }
    }
}
