plugins {
    id("littlebloom.kmp.compose")
    id("littlebloom.screenshot")
    alias(libs.plugins.aboutlibraries)
    alias(libs.plugins.kotlin.serialization)
}

kotlin {
    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "Shared"
            isStatic = true
            export(projects.core.model)
            export(projects.core.domain)
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(projects.core.model)
            api(projects.core.domain)
            implementation(projects.core.data)
            implementation(projects.core.platform)
            implementation(projects.core.designsystem)

            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.androidx.lifecycle.viewmodel)
            implementation(libs.androidx.lifecycle.viewmodel.compose)
            implementation(libs.androidx.lifecycle.runtime.compose)
            implementation(libs.androidx.navigation.compose)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.compose.material.icons.extended)
            implementation(libs.kermit)
            implementation(libs.markdown.renderer.m3)
            implementation(libs.aboutlibraries.core)
            implementation(libs.aboutlibraries.compose.m3)
            implementation(libs.filekit.dialogs.compose)
            implementation(libs.coil.compose)
        }
        androidMain.dependencies {
            // Runtime permission request (microphone) for symptom recordings.
            implementation(libs.androidx.activity.compose)
        }
        commonTest.dependencies {
            implementation(projects.core.testing)
        }
        getByName("androidHostTest").dependencies {
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.android)
            implementation(libs.sqldelight.sqlite.driver)
            implementation(libs.androidx.compose.ui.test.junit4)
            implementation(libs.androidx.compose.ui.test.manifest)
            implementation(libs.konsist)
            implementation(libs.junit)
        }
    }
}

compose.resources {
    publicResClass = false
    packageOfResClass = "io.github.smellouk.littlebloom.resources"
}

// Legal texts: docs/legal is the single source of truth (CLAUDE.md rule 7). Copy them into the
// Compose resources before resources are processed. The copies are git-ignored.
val syncLegalTexts by tasks.registering(Sync::class) {
    from(rootProject.layout.projectDirectory.dir("docs/legal")) {
        include("en/*.md", "de/*.md", "fr/*.md", "ar/*.md")
    }
    into(layout.projectDirectory.dir("src/commonMain/composeResources/files/legal"))
}
tasks
    .matching {
        it.name.contains("ComposeResources", ignoreCase = true) ||
            it.name.startsWith("copyNonXmlValueResources")
    }.configureEach { dependsOn(syncLegalTexts) }

// Build-time constants from bundled content: legal text versions (front matter) and the version
// codes that have What's new entries. Fails the build if EN and DE legal versions differ.
val generateBundledContentInfo by tasks.registering {
    val legalDir = rootProject.layout.projectDirectory.dir("docs/legal")
    val whatsNewDir = layout.projectDirectory.dir("src/commonMain/composeResources/files/whatsnew")
    val outDir = layout.buildDirectory.dir("generated/bundled/commonMain/kotlin")
    inputs.dir(legalDir)
    inputs.dir(whatsNewDir)
    outputs.dir(outDir)
    doLast {
        val versionRegex = Regex("""(?m)^version:\s*(\d+)\s*$""")
        val changesRegex = Regex("""(?m)^changes:(.*)$""")
        val docs = listOf("disclaimer" to "DISCLAIMER", "terms" to "TERMS", "privacy" to "PRIVACY")
        val legal =
            docs.map { (file, enumName) ->
                val versions =
                    listOf("en", "de", "fr", "ar").map { lang ->
                        val text = legalDir.file("$lang/$file.md").asFile.readText()
                        // The re-acceptance screen shows `changes:` for every updated document.
                        val updated =
                            versionRegex
                                .find(text)
                                ?.groupValues
                                ?.get(1)
                                ?.toIntOrNull()
                                ?.let { it > 1 } == true
                        check(
                            !updated ||
                                changesRegex
                                    .find(text)
                                    ?.groupValues
                                    ?.get(1)
                                    ?.isNotBlank() == true,
                        ) {
                            "docs/legal/$lang/$file.md: a version above 1 needs 'changes:' front matter"
                        }
                        versionRegex
                            .find(text)
                            ?.groupValues
                            ?.get(1)
                            ?.toInt()
                            ?: error("docs/legal/$lang/$file.md has no 'version:' front matter")
                    }
                check(versions.distinct().size == 1) { "docs/legal/*/$file.md: localized versions differ: $versions" }
                enumName to versions.first()
            }
        val codeRegex = Regex(""""versionCode"\s*:\s*(\d+)""")
        val codes =
            listOf("en", "de", "fr", "ar").map { lang ->
                codeRegex
                    .findAll(
                        whatsNewDir.file("$lang.json").asFile.readText(),
                    ).map { it.groupValues[1].toInt() }
                    .toSortedSet()
            }
        check(codes.distinct().size == 1) { "Localized release notes have different versionCodes: $codes" }
        val out = outDir.get().file("io/github/smellouk/littlebloom/generated/BundledContentInfo.kt").asFile
        out.parentFile.mkdirs()
        out.writeText(
            """
            |package io.github.smellouk.littlebloom.generated
            |
            |import io.github.smellouk.littlebloom.core.model.LegalDocument
            |
            |/** Generated by :shared:generateBundledContentInfo — do not edit. */
            |internal object BundledContentInfo {
            |    val legalVersions: Map<LegalDocument, Int> = mapOf(
            |${legal.joinToString("\n") { (name, v) -> "|        LegalDocument.$name to $v," }.trimMargin()}
            |    )
            |    val whatsNewVersionCodes: Set<Int> = setOf(${codes[0].joinToString(", ")})
            |}
            |
            """.trimMargin(),
        )
    }
}
kotlin.sourceSets.commonMain {
    kotlin.srcDir(generateBundledContentInfo)
}

// Open-source licences (SCREENS.md §16): AboutLibraries collects every dependency offline and
// exports one JSON into the Compose resources, read by the licences screen on Android and iOS.
// Fonts and icons are listed manually in feature.about.BundledAsset.
aboutLibraries {
    offlineMode = true
    collect {
        fetchRemoteLicense = false
        fetchRemoteFunding = false
        // Licence texts for offline mode (aboutlibraries/licenses/<spdx>.json).
        configPath = file("aboutlibraries")
    }
    export {
        outputFile = file("src/commonMain/composeResources/files/aboutlibraries.json")
        prettyPrint = true
        excludeFields.addAll("generated", "funding")
    }
    library {
        duplicationMode = com.mikepenz.aboutlibraries.plugin.DuplicateMode.MERGE
    }
}
// Regenerate the licence JSON before Compose resources are processed (it is committed as well, so
// IDE and Xcode builds have it).
tasks
    .matching {
        it.name.contains("ComposeResources", ignoreCase = true) ||
            it.name.startsWith("copyNonXmlValueResources")
    }.configureEach { dependsOn("exportLibraryDefinitions") }
