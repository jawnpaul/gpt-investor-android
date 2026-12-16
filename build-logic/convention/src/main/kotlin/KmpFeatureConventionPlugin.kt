import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.koin.compiler.plugin.KoinGradleExtension

class KmpFeatureConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(KmpComposeConventionPlugin::class.java)
        pluginManager.apply(libs.pluginId("koin-compiler"))
        pluginManager.apply(libs.pluginId("kotlin-serialization"))

        extensions.configure<KoinGradleExtension> {
            compileSafety.set(false)
        }

        kotlinMultiplatform {
            sourceSets.getByName("commonMain").dependencies {
                implementation(project(":core:common"))
                implementation(project(":core:design-system"))
                implementation(project(":core:navigation"))
                implementation(project(":analytics"))
                implementation(libs.lib("compose-ui"))
                implementation(libs.lib("compose-foundation"))
                implementation(libs.lib("compose-material3"))
                implementation(project.dependencies.platform(libs.lib("koin-bom")))
                implementation(libs.lib("koin-core"))
                implementation(libs.lib("koin-compose"))
                implementation(libs.lib("koin-compose-viewmodel"))
                implementation(libs.lib("koin-annotations"))
                implementation(libs.lib("androidx-lifecycle-runtime-compose"))
                implementation(libs.lib("androidx-navigation-compose"))
                implementation(libs.lib("ktor-client-core"))
                implementation(libs.lib("kotlinx-serialization-json"))
            }
        }
    }
}
