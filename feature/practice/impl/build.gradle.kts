plugins {
    alias(libs.plugins.gptinvestor.kmp.feature)
}

kotlin {
    android {
        namespace = "com.thejawnpaul.gptinvestor.feature.practice.impl"
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":feature:practice:api"))
            implementation(project(":core:preferences"))
            implementation(project(":remote:remote"))
            implementation(libs.androidx.paging.common)
            implementation(libs.androidx.paging.compose)
            implementation(libs.kotlinx.datetime)
        }
        androidHostTest.dependencies {
            implementation(libs.androidx.paging.testing)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.client.mock)
            implementation(libs.ktor.serialization.kotlinx.json)
        }
    }
}

compose.resources {
    packageOfResClass = "com.thejawnpaul.gptinvestor.practice"
}
