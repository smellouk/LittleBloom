package io.github.smellouk.littlebloom.feature.learn

import io.github.smellouk.littlebloom.feature.legal.ScreenshotFixtures
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class LearnContentTest {
    @Test
    fun bundledCatalogues_parseAndMatch() {
        val contents =
            listOf("en", "de").map {
                LearnContent.parse(ScreenshotFixtures.sharedResource("files/resources/laryngomalacia/$it.json"))
            }
        assertEquals(
            "de",
            contents[1]
                .sections
                .first()
                .items
                .first()
                .language,
        )
        assertEquals(contents[0].version, contents[1].version)
        assertEquals(contents[0].checked, contents[1].checked)
        assertEquals(contents[0].sections.map { it.items.size }, contents[1].sections.map { it.items.size })
        contents.forEach { content ->
            assertEquals(LearnSectionType.entries, content.sections.map { it.type })
            val items = content.sections.flatMap { it.items }
            assertEquals(items.size, items.map { it.url }.distinct().size)
            assertTrue(items.all { it.url.startsWith("https://") && it.language in listOf("en", "de") })
            assertTrue(items.all { it.title.isNotBlank() && it.summary.isNotBlank() && it.publisher.isNotBlank() })
        }
        val catalogues =
            contents.map { content ->
                content.sections
                    .flatMap { it.items }
                    .map { it.url }
                    .toSet()
            }
        assertEquals(catalogues.first(), catalogues.last())
    }

    @Test
    fun parse_unsupportedVersionOrInsecureUrl_rejected() {
        val raw = ScreenshotFixtures.sharedResource("files/resources/laryngomalacia/en.json")
        assertFailsWith<IllegalArgumentException> {
            LearnContent.parse(
                raw.replace("\"version\": 1", "\"version\": 2"),
            )
        }
        assertFailsWith<IllegalArgumentException> { LearnContent.parse(raw.replaceFirst("https://", "http://")) }
    }
}
