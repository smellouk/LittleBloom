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
            listOf("en", "de", "fr", "ar").map {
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
            assertTrue(items.all { it.url.startsWith("https://") && it.language in listOf("en", "de", "fr", "ar") })
            assertTrue(items.all { it.title.isNotBlank() && it.summary.isNotBlank() && it.publisher.isNotBlank() })
        }
        val sourceLanguages = setOf("en", "de", "fr", "ar")
        for (type in listOf(LearnSectionType.ARTICLE, LearnSectionType.PARENT_STORY)) {
            val sections = contents.map { it.sections.single { section -> section.type == type } }
            sections.forEach { assertEquals(sourceLanguages, it.items.map { item -> item.language }.toSet()) }
            assertEquals(listOf("en", "de", "fr", "ar"), sections.map { it.items.first().language })
        }
        val catalogues =
            contents.map { content ->
                content.sections
                    .flatMap { it.items }
                    .map { it.url }
                    .toSet()
            }
        assertTrue(catalogues.all { it == catalogues.first() })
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
