package io.github.smellouk.littlebloom.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.ext.list.withNameEndingWith
import com.lemonappdev.konsist.api.verify.assertFalse
import com.lemonappdev.konsist.api.verify.assertTrue
import org.junit.Test

/** Layer rules from docs/ARCHITECTURE.md §2, enforced on the whole repository. */
class ArchitectureTest {
    private val production =
        Konsist.scopeFromProduction().files.filterNot { it.path.contains("/build/") }

    @Test
    fun viewModels_dependOnlyOnDomain() {
        Konsist.scopeFromProduction().classes().withNameEndingWith("ViewModel").assertFalse { cls ->
            cls.containingFile.imports.any {
                it.name.startsWith("io.github.smellouk.littlebloom.core.data") ||
                    it.name.startsWith("io.github.smellouk.littlebloom.core.platform")
            }
        }
    }

    @Test
    fun viewModels_liveInFeaturePackages() {
        Konsist.scopeFromProduction().classes().withNameEndingWith("ViewModel").assertTrue {
            it.resideInPackage("io.github.smellouk.littlebloom.feature..")
        }
    }

    @Test
    fun systemTimeAndDispatchers_onlyInDi() {
        val forbidden = listOf("Clock.System", "TimeZone.currentSystemDefault()", "Dispatchers.")
        val offenders =
            production
                .filter { it.path.contains("/commonMain/") }
                .filterNot { it.packagee?.name?.endsWith(".di") == true }
                .filter { file -> forbidden.any { codeOnly(file.text).contains(it) } }
                .map { it.path }
        assert(offenders.isEmpty()) { "System time/dispatchers used outside DI: $offenders" }
    }

    private fun codeOnly(text: String): String =
        text
            .lines()
            .filterNot {
                val line = it.trimStart()
                line.startsWith("*") || line.startsWith("/*") || line.startsWith("//")
            }.joinToString("\n")

    @Test
    fun screens_doNotTakeViewModels() {
        Konsist
            .scopeFromProduction()
            .functions()
            .filter { it.name.endsWith("Screen") && it.hasAnnotationWithName("Composable") }
            .assertFalse { fn -> fn.parameters.any { it.type.name.endsWith("ViewModel") } }
    }
}
