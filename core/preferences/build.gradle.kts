plugins {
    alias(libs.plugins.gptinvestor.kmp.library)
    alias(libs.plugins.koin.compiler)
}

koinCompiler {
    compileSafety.set(false)
}

kotlin {
    android {
        namespace = "com.thejawnpaul.gptinvestor.core.preferences"
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:common"))
            implementation(project(":remote:remote"))
            api(libs.datastore.core)
            api(libs.datastore.preferences)
            implementation(libs.kotlinx.coroutines.core)
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.annotations)
        }
    }
}
