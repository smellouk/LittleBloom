plugins {
    id("littlebloom.kmp.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.core.domain)
            api(libs.kotlinx.coroutines.test)
        }
    }
}
