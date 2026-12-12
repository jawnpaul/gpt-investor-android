import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jlleitschuh.gradle.ktlint.KtlintExtension

class KmpLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        pluginManager.apply(libs.pluginId("kotlin-multiplatform"))
        pluginManager.apply(libs.pluginId("android-kotlin-multiplatform-library"))
        pluginManager.apply(libs.pluginId("ktLint"))

        kotlinMultiplatform {
            androidLibrary {
                compileSdk = libs.version("android-compileSdk").toInt()
                minSdk = libs.version("android-minSdk").toInt()

                compilations.all {
                    compileTaskProvider.configure {
                        compilerOptions.jvmTarget.set(JvmTarget.JVM_21)
                    }
                }

                withHostTest {}
            }

            iosArm64()
            iosSimulatorArm64()

            sourceSets.getByName("commonTest").dependencies {
                implementation(libs.lib("kotlin-test"))
                implementation(libs.lib("coroutine-test"))
                implementation(project(":remote:remotetest"))
                implementation(libs.lib("cashapp-turbine"))
            }
            sourceSets.getByName("androidHostTest").dependencies {
                implementation(libs.lib("mockk"))
                implementation(libs.lib("google-truth"))
                implementation(libs.lib("junit"))
            }
        }

        extensions.configure<KtlintExtension> {
            android.set(true)
            ignoreFailures.set(false)
            filter {
                exclude("**/build/**")
                exclude("**/generated/**")
                exclude { element -> element.file.path.startsWith(layout.buildDirectory.get().asFile.path) }
            }
            additionalEditorconfig.set(
                mapOf(
                    "ktlint_code_style" to "android_studio",
                    "ktlint_function_naming_ignore_when_annotated_with" to "Composable",
                    "max_line_length" to "120"
                )
            )
        }

        dependencies {
            "ktlintRuleset"(libs.lib("ktlint-compose-rules"))
        }
    }
}
