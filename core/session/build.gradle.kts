plugins {
    alias(libs.plugins.gptinvestor.kmp.compose)
    alias(libs.plugins.koin.compiler)
    alias(libs.plugins.kotlin.serialization)
}

koinCompiler {
    compileSafety.set(false)
}

kotlin {
    android {
        namespace = "com.thejawnpaul.gptinvestor.core.session"
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:common"))
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.annotations)
        }
    }
}

compose.resources {
    packageOfResClass = "com.thejawnpaul.gptinvestor.session"
}
