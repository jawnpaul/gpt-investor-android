plugins {
    alias(libs.plugins.gptinvestor.kmp.library)
    alias(libs.plugins.koin.compiler)
    alias(libs.plugins.kotlin.serialization)
}

koinCompiler {
    compileSafety.set(false)
}

kotlin {
    android {
        namespace = "com.thejawnpaul.gptinvestor.core.common"
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.annotations)
        }
    }
}
