plugins {
    alias(libs.plugins.gptinvestor.kmp.library)
}

kotlin {
    android {
        namespace = "com.thejawnpaul.gptinvestor.feature.practice.api"
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":core:common"))
            implementation(libs.kotlinx.coroutines.core)
        }
    }
}
