plugins {
    alias(libs.plugins.gptinvestor.kmp.compose)
    alias(libs.plugins.koin.compiler)
}

koinCompiler {
    compileSafety.set(false)
}

kotlin {
    android {
        namespace = "com.thejawnpaul.gptinvestor.feature.notification.api"
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":core:common"))
            implementation(project(":core:design-system"))
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kermit)
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.annotations)
        }
    }
}

compose.resources {
    packageOfResClass = "com.thejawnpaul.gptinvestor.notification.api"
}
