import com.google.firebase.crashlytics.buildtools.gradle.CrashlyticsExtension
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
        androidResources.localeFilters += listOf("en", "de", "fr", "ar")
    }

    flavorDimensions += "distribution"
    productFlavors {
        create("foss") {
            dimension = "distribution"
            buildConfigField("boolean", "HAS_CRASH_REPORTING", "false")
            configure<CrashlyticsExtension> { mappingFileUploadEnabled = false }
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

    testOptions {
        unitTests.isIncludeAndroidResources = true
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
    missingGoogleServicesStrategy =
        com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy.IGNORE
}

dependencies {
    implementation(projects.shared)
    implementation(projects.core.domain)
    implementation(projects.core.platform)
    implementation(projects.core.designsystem)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.glance.appwidget)
    implementation(platform(libs.koin.bom))
    implementation(libs.koin.android)

    testImplementation(kotlin("test-junit"))
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)

    "playImplementation"(platform(libs.firebase.bom))
    "playImplementation"(libs.firebase.crashlytics)
}

// --- foss guarantees (CLAUDE.md rule 2, ADR-0004) -------------------------------------------

/** Fails if the merged manifest requests any of [forbiddenPermissions]. */
abstract class VerifyManifestPermissionsTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val mergedManifest: RegularFileProperty

    @get:Input
    abstract val forbiddenPermissions: ListProperty<String>

    @TaskAction
    fun verify() {
        val document =
            javax.xml.parsers.DocumentBuilderFactory
                .newInstance()
                .apply { isNamespaceAware = true }
                .newDocumentBuilder()
                .parse(mergedManifest.get().asFile)
        val androidNs = "http://schemas.android.com/apk/res/android"
        val requested =
            listOf("uses-permission", "uses-permission-sdk-23").flatMap { tag ->
                val nodes = document.getElementsByTagName(tag)
                (0 until nodes.length).map { (nodes.item(it) as org.w3c.dom.Element).getAttributeNS(androidNs, "name") }
            }
        val found = requested.filter { it in forbiddenPermissions.get() }
        if (found.isNotEmpty()) {
            throw GradleException(
                "foss must not request $found. Add <uses-permission tools:node=\"remove\"> in " +
                    "src/foss/AndroidManifest.xml or drop the library that adds it.",
            )
        }
    }
}

/** Fails if any resolved module belongs to a forbidden group prefix. */
abstract class VerifyNoForbiddenDependenciesTask : DefaultTask() {
    @get:Input
    abstract val resolvedModules: ListProperty<String>

    @get:Input
    abstract val forbiddenGroups: ListProperty<String>

    @TaskAction
    fun verify() {
        val found =
            resolvedModules.get().filter { module ->
                val group = module.substringBefore(':')
                forbiddenGroups.get().any { group == it || group.startsWith("$it.") }
            }
        if (found.isNotEmpty()) throw GradleException("foss must not depend on Google/Firebase: $found")
    }
}

androidComponents {
    onVariants(selector().withName("fossRelease")) { variant ->
        val manifest = variant.artifacts.get(com.android.build.api.artifact.SingleArtifact.MERGED_MANIFEST)
        tasks.register<VerifyManifestPermissionsTask>("verifyFossNoInternet") {
            group = "verification"
            description = "Checks that the fossRelease merged manifest has no network permission."
            mergedManifest.set(manifest)
            forbiddenPermissions.set(listOf("android.permission.INTERNET", "android.permission.ACCESS_NETWORK_STATE"))
        }
    }
}

tasks.register<VerifyNoForbiddenDependenciesTask>("verifyFossNoGoogle") {
    group = "verification"
    description = "Checks that fossReleaseRuntimeClasspath has no Firebase / Play Services module."
    forbiddenGroups.set(listOf("com.google.firebase", "com.google.android.gms"))
    resolvedModules.set(
        configurations
            .named("fossReleaseRuntimeClasspath")
            .flatMap { it.incoming.resolutionResult.rootComponent }
            .map { root ->
                val seen = mutableSetOf<ResolvedComponentResult>()
                val queue = ArrayDeque(listOf(root))
                while (queue.isNotEmpty()) {
                    val component = queue.removeFirst()
                    if (!seen.add(component)) continue
                    component.dependencies
                        .filterIsInstance<ResolvedDependencyResult>()
                        .forEach { queue.addLast(it.selected) }
                }
                seen
                    .mapNotNull { it.id as? ModuleComponentIdentifier }
                    .map { "${it.group}:${it.module}" }
                    .sorted()
            },
    )
}

tasks.named("check") {
    dependsOn("verifyFossNoInternet", "verifyFossNoGoogle")
}
