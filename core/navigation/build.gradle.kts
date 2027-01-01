plugins {
    alias(libs.plugins.gptinvestor.kmp.compose)
}

kotlin {
    android {
        namespace = "com.thejawnpaul.gptinvestor.core.navigation"
    }

    sourceSets {
        commonMain.dependencies {
            api(libs.androidx.navigation.compose)
            implementation(libs.ktor.http)
        }
    }
}
