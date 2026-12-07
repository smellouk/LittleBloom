package io.github.smellouk.littlebloom.feature.learn

import io.github.smellouk.littlebloom.feature.legal.AppLanguage
import io.github.smellouk.littlebloom.feature.legal.BundledContent
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class LearnContent(val version: Int, val checked: String, val sections: List<LearnSection>) {
    companion object {
        fun parse(text: String): LearnContent =
            Json.decodeFromString<LearnContent>(text).also { content ->
                require(content.version == 1)
                require(content.sections.map { it.type } == LearnSectionType.entries)
                require(content.sections.flatMap { it.items }.all { it.url.startsWith("https://") })
            }
    }
}

@Serializable
enum class LearnSectionType {
    @kotlinx.serialization.SerialName("Article")
    ARTICLE,

    @kotlinx.serialization.SerialName("Parent story")
    PARENT_STORY,

    @kotlinx.serialization.SerialName("Clinician video")
    CLINICIAN_VIDEO,

    @kotlinx.serialization.SerialName("Community")
    COMMUNITY,
}

@Serializable
data class LearnSection(val type: LearnSectionType, val items: List<LearnItem>)

@Serializable
data class LearnItem(
    val title: String,
    val summary: String,
    val url: String,
    val publisher: String,
    val language: String,
    val durationMinutes: Int? = null,
)

class LearnContentLoader(private val bundledContent: BundledContent) {
    suspend fun load(language: AppLanguage): LearnContent =
        LearnContent.parse(
            requireNotNull(
                bundledContent.read("files/resources/laryngomalacia/${language.tag}.json")
                    ?: bundledContent.read("files/resources/laryngomalacia/en.json"),
            ),
        )
}
