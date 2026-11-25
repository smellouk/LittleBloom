plugins {
    id("littlebloom.kmp.compose")
}

kotlin {
    explicitApi()
    sourceSets {
        commonMain.dependencies {
            api(projects.core.model)
            api(libs.compose.material.icons.extended)
        }
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "io.github.smellouk.littlebloom.core.designsystem.resources"
}
