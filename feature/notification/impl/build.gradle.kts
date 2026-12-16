plugins {
    alias(libs.plugins.gptinvestor.kmp.feature)
}

kotlin {
    android {
        namespace = "com.thejawnpaul.gptinvestor.feature.notification.impl"
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":feature:notification:api"))
            implementation(project(":core:preferences"))
            implementation(project(":remote:remote"))
            implementation(libs.kotlinx.datetime)
            implementation(libs.kermit)
            implementation(libs.gitlive.firebase.messaging)
            implementation(project.dependencies.platform(libs.coil.bom))
            implementation(libs.coil.compose)
        }
        androidMain.dependencies {
            implementation(project.dependencies.platform(libs.firebase.compose.bom))
        }
    }
}

compose.resources {
    packageOfResClass = "com.thejawnpaul.gptinvestor.notification"
}
