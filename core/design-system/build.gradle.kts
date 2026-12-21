plugins {
    alias(libs.plugins.gptinvestor.kmp.compose)
}

kotlin {
    android {
        namespace = "com.thejawnpaul.gptinvestor.theme"
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:common"))
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(project.dependencies.platform(libs.coil.bom))
            implementation(libs.coil.compose)
        }
        androidMain.dependencies {
            implementation(libs.androidx.core.ktx)
        }
    }
}

compose.resources {
    packageOfResClass = "com.thejawnpaul.gptinvestor.theme"
    publicResClass = true
}

ktlint {
    // Only the v4 files for now; the pre-v4 theme files predate ktlint in this module.
    filter {
        exclude { element -> !element.isDirectory && !element.file.name.startsWith("Gi") }
    }
    additionalEditorconfig.put("compose_allowed_composition_locals", "LocalGiColors,LocalGiType")
}
