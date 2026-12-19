plugins {
    alias(libs.plugins.gptinvestor.kmp.feature)
}

kotlin {
    android {
        namespace = "com.thejawnpaul.gptinvestor.feature.guest.impl"
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":feature:authentication:api"))
            implementation(project(":feature:practice:api"))
            implementation(project(":core:preferences"))
            implementation(project(":core:session"))
            implementation(project(":remote:remote"))
            implementation(libs.kermit)
            implementation(libs.gitlive.firebase.installations)
        }
        androidMain.dependencies {
            implementation(project.dependencies.platform(libs.firebase.compose.bom))
        }
    }
}

compose.resources {
    packageOfResClass = "com.thejawnpaul.gptinvestor.guest"
}
