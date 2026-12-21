plugins {
    alias(libs.plugins.gptinvestor.kmp.compose)
}

kotlin {
    android {
        namespace = "com.thejawnpaul.gptinvestor.feature.practice.api"
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":core:common"))
            implementation(project(":core:design-system"))
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.compose.material3)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.datetime)
        }
    }
}

compose.resources {
    packageOfResClass = "com.thejawnpaul.gptinvestor.practice.api"
}
