import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    alias(libs.plugins.google.services)
    alias(libs.plugins.firebase.crashlytics)
}

val appVersionName = providers.gradleProperty("littlebloom.versionName").get()
val appVersionCode = providers.gradleProperty("littlebloom.versionCode").get().toInt()

android {
    namespace = "io.github.smellouk.littlebloom.android"
    compileSdk = 37

    defaultConfig {
        applicationId = "io.github.smellouk.littlebloom"
        minSdk = 26
        targetSdk = 36
        versionCode = appVersionCode
        versionName = appVersionName
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    flavorDimensions += "distribution"
    productFlavors {
        create("foss") {
            dimension = "distribution"
            buildConfigField("boolean", "HAS_CRASH_REPORTING", "false")
        }
        create("play") {
            dimension = "distribution"
            buildConfigField("boolean", "HAS_CRASH_REPORTING", "true")
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            val keystoreFile = rootProject.file("keystore.properties")
            if (keystoreFile.exists()) {
                val props = Properties().apply { keystoreFile.inputStream().use(::load) }
                signingConfig =
                    signingConfigs.create("release") {
                        storeFile = rootProject.file(props.getProperty("storeFile"))
                        storePassword = props.getProperty("storePassword")
                        keyAlias = props.getProperty("keyAlias")
                        keyPassword = props.getProperty("keyPassword")
                    }
            }
        }
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // Reproducible builds for F-Droid.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

// The google-services plugin needs a config for the play flavor. Real configs are injected by CI
// (never committed); local/PR builds get a placeholder so the project always builds.
val placeholderGoogleServices = file("src/play/google-services.json")
if (!placeholderGoogleServices.exists()) {
    placeholderGoogleServices.parentFile.mkdirs()
    placeholderGoogleServices.writeText(
        """
        {
          "project_info": { "project_number": "000000000000", "project_id": "littlebloom-placeholder", "storage_bucket": "littlebloom-placeholder.appspot.com" },
          "client": [
            ${listOf("io.github.smellouk.littlebloom", "io.github.smellouk.littlebloom.debug").joinToString(",") { id ->
            """{ "client_info": { "mobilesdk_app_id": "1:000000000000:android:0000000000000000", "android_client_info": { "package_name": "$id" } }, "api_key": [ { "current_key": "placeholder" } ] }"""
        }}
          ],
          "configuration_version": "1"
        }
        """.trimIndent(),
    )
}

// Only the play flavor talks to Google services.
googleServices {
    missingGoogleServicesStrategy = com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy.IGNORE
}

dependencies {
    implementation(projects.shared)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)

    "playImplementation"(platform(libs.firebase.bom))
    "playImplementation"(libs.firebase.crashlytics)
}
