plugins {
    id("littlebloom.kmp.compose")
    id("littlebloom.screenshot")
}

kotlin {
    explicitApi()
    sourceSets {
        commonMain.dependencies {
            api(projects.core.model)
            implementation(libs.compose.material.icons.extended)
        }
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "io.github.smellouk.littlebloom.core.designsystem.resources"
}
