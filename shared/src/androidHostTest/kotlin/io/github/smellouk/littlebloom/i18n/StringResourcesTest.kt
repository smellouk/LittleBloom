package io.github.smellouk.littlebloom.i18n

import org.junit.Test
import java.io.File
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Unlike Android's own resources, Compose resources show a backslash before an apostrophe as text. */
class StringResourcesTest {
    @Test
    fun strings_everyLanguage_haveNoEscapedQuotes() {
        val files =
            File("src/commonMain/composeResources")
                .walk()
                .filter { it.extension == "xml" && it.path.contains("/values") }
                .toList()
        assertTrue(files.isNotEmpty())

        val escaped = files.filter { file -> Regex("""\\['"]""").containsMatchIn(file.readText()) }

        assertEquals(emptyList(), escaped)
    }
}
