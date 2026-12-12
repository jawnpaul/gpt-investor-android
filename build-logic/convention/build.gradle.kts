plugins {
    `kotlin-dsl`
}

group = "com.thejawnpaul.gptinvestor.buildlogic"

fun Provider<PluginDependency>.marker() = map { "${it.pluginId}:${it.pluginId}.gradle.plugin:${it.version}" }

dependencies {
    compileOnly(libs.plugins.kotlin.multiplatform.marker())
    compileOnly(libs.plugins.android.kotlin.multiplatform.library.marker())
    compileOnly(libs.plugins.compose.multiplatform.marker())
    compileOnly(libs.plugins.compose.compiler.marker())
    compileOnly(libs.plugins.koin.compiler.marker())
    compileOnly(libs.plugins.kotlin.serialization.marker())
    compileOnly(libs.plugins.ktLint.marker())
}

gradlePlugin {
    plugins {
        register("kmpLibrary") {
            id = libs.plugins.gptinvestor.kmp.library.get().pluginId
            implementationClass = "KmpLibraryConventionPlugin"
        }
        register("kmpCompose") {
            id = libs.plugins.gptinvestor.kmp.compose.get().pluginId
            implementationClass = "KmpComposeConventionPlugin"
        }
        register("kmpFeature") {
            id = libs.plugins.gptinvestor.kmp.feature.get().pluginId
            implementationClass = "KmpFeatureConventionPlugin"
        }
    }
}
