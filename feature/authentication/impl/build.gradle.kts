plugins {
    alias(libs.plugins.gptinvestor.kmp.feature)
}

kotlin {
    android {
        namespace = "com.thejawnpaul.gptinvestor.feature.authentication.impl"
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":feature:authentication:api"))
            implementation(project(":feature:notification:api"))
            implementation(project(":core:preferences"))
            implementation(project(":core:session"))
            implementation(project(":remote:remote"))
            implementation(libs.kermit)
            implementation(libs.gitlive.firebase.auth)
            implementation(libs.gitlive.firebase.installations)
        }
        androidMain.dependencies {
            implementation(project.dependencies.platform(libs.firebase.compose.bom))
            implementation(libs.androidx.credentials)
            implementation(libs.androidx.play.services.auth)
            implementation(libs.google.identity)
            implementation(libs.exoplayer)
        }
    }
}

compose.resources {
    packageOfResClass = "com.thejawnpaul.gptinvestor.authentication"
}
