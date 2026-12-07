package io.github.smellouk.littlebloom.feature.learn

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.designsystem.component.DesignArt
import io.github.smellouk.littlebloom.core.designsystem.component.DesignMasthead
import io.github.smellouk.littlebloom.core.designsystem.component.LbChipOption
import io.github.smellouk.littlebloom.core.designsystem.component.LbChipSet
import io.github.smellouk.littlebloom.core.designsystem.component.LbIconBubble
import io.github.smellouk.littlebloom.core.designsystem.component.keepMastheadAttached
import io.github.smellouk.littlebloom.core.designsystem.icon.LbIcons
import io.github.smellouk.littlebloom.core.designsystem.theme.LittleBloomTheme
import io.github.smellouk.littlebloom.navigation.EmergencyTopBarAction
import io.github.smellouk.littlebloom.navigation.MainScreenScaffold
import io.github.smellouk.littlebloom.resources.Res
import io.github.smellouk.littlebloom.resources.common_cancel
import io.github.smellouk.littlebloom.resources.learn_all
import io.github.smellouk.littlebloom.resources.learn_arabic
import io.github.smellouk.littlebloom.resources.learn_articles
import io.github.smellouk.littlebloom.resources.learn_clinicians
import io.github.smellouk.littlebloom.resources.learn_communities
import io.github.smellouk.littlebloom.resources.learn_confirm
import io.github.smellouk.littlebloom.resources.learn_duration
import io.github.smellouk.littlebloom.resources.learn_english
import io.github.smellouk.littlebloom.resources.learn_failed
import io.github.smellouk.littlebloom.resources.learn_french
import io.github.smellouk.littlebloom.resources.learn_german
import io.github.smellouk.littlebloom.resources.learn_intro
import io.github.smellouk.littlebloom.resources.learn_loading
import io.github.smellouk.littlebloom.resources.learn_open
import io.github.smellouk.littlebloom.resources.learn_opens_browser
import io.github.smellouk.littlebloom.resources.learn_parents
import io.github.smellouk.littlebloom.resources.learn_retry
import io.github.smellouk.littlebloom.resources.learn_title
import io.github.smellouk.littlebloom.resources.safety_learn_note
import io.github.smellouk.littlebloom.resources.studio_library
import io.github.smellouk.littlebloom.testTagsAsResourceIds
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LearnScreen(
    state: LearnUiState,
    onAction: (LearnAction) -> Unit,
    onBack: () -> Unit,
    onEmergency: () -> Unit,
) {
    var sourceLanguage by rememberSaveable { mutableStateOf("all") }
    val scrollState = rememberLazyListState()
    MainScreenScaffold(
        title = null,
        artwork = DesignArt.Library,
        artworkScrollState = scrollState,
        onBack = onBack,
        onEmergency = onEmergency,
        modifier = Modifier.testTag("learn_screen").testTagsAsResourceIds(),
    ) { padding ->
        LazyColumn(
            state = scrollState,
            modifier = Modifier.padding(padding).keepMastheadAttached(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                DesignMasthead(
                    stringResource(Res.string.studio_library),
                    DesignArt.Library,
                )
            }
            item {
                Text(
                    stringResource(Res.string.learn_title),
                    Modifier.padding(horizontal = 16.dp).semantics { heading() },
                    style = MaterialTheme.typography.headlineSmall,
                )
            }
            if (state.content != null) {
                item {
                    LbChipSet(
                        options =
                            listOf("all", "de", "en", "fr", "ar").map { tag ->
                                LbChipOption(tag, stringResource(languageLabel(tag)))
                            },
                        selected = setOf(sourceLanguage),
                        onToggle = { sourceLanguage = it },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            }
            item { Text(stringResource(Res.string.learn_intro), Modifier.padding(horizontal = 16.dp)) }
            item {
                Text(
                    stringResource(Res.string.safety_learn_note),
                    Modifier.padding(horizontal = 16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (state.failed) {
                item {
                    Column(Modifier.padding(16.dp)) {
                        Text(stringResource(Res.string.learn_failed))
                        TextButton(
                            onClick = { onAction(LearnAction.Retry) },
                        ) { Text(stringResource(Res.string.learn_retry)) }
                    }
                }
            } else if (state.content == null) {
                item { Text(stringResource(Res.string.learn_loading), Modifier.padding(16.dp)) }
            }
            var index = 0
            state.content?.sections?.forEach { section ->
                val resources =
                    if (sourceLanguage ==
                        "all"
                    ) {
                        section.items
                    } else {
                        section.items.filter { it.language == sourceLanguage }
                    }
                if (resources.isEmpty()) return@forEach
                item(key = section.type) {
                    Text(
                        stringResource(section.type.title()),
                        Modifier.padding(horizontal = 16.dp, vertical = 8.dp).semantics { heading() },
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                resources.forEach { resource ->
                    val number = index++
                    item(
                        key = resource.url,
                    ) { LearnResourceRow(resource, number, section.type) { onAction(LearnAction.Select(resource)) } }
                }
            }
            item {
                Spacer(Modifier.heightIn(min = 24.dp))
            }
        }
    }
    state.pending?.let { pending ->
        ModalBottomSheet(onDismissRequest = { onAction(LearnAction.Cancel) }) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .testTag("learn_open_confirm")
                    .testTagsAsResourceIds()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                EmergencyTopBarAction(onClick = {
                    onAction(LearnAction.Cancel)
                    onEmergency()
                })
                Column(
                    Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        stringResource(Res.string.learn_confirm, pending.publisher),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.semantics { heading() },
                    )
                    TextButton(onClick = { onAction(LearnAction.Confirm) }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(Res.string.learn_open))
                    }
                    TextButton(
                        onClick = { onAction(LearnAction.Cancel) },
                        modifier = Modifier.fillMaxWidth().testTag("learn_open_cancel"),
                    ) { Text(stringResource(Res.string.common_cancel)) }
                }
            }
        }
    }
}

@Composable
internal fun LearnResourceRow(
    item: LearnItem,
    index: Int,
    type: LearnSectionType = LearnSectionType.ARTICLE,
    onClick: () -> Unit,
) {
    val opens = stringResource(Res.string.learn_opens_browser)
    val language = stringResource(languageLabel(item.language))
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .shadow(LittleBloomTheme.cardElevation, MaterialTheme.shapes.medium)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .heightIn(min = 48.dp)
            .testTag("learn_item_$index")
            .clickable(role = Role.Button, onClickLabel = opens, onClick = onClick)
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LbIconBubble(
            when (type) {
                LearnSectionType.ARTICLE -> LbIcons.Library
                LearnSectionType.PARENT_STORY -> LbIcons.Photo
                LearnSectionType.CLINICIAN_VIDEO -> LbIcons.Resume
                LearnSectionType.COMMUNITY -> LbIcons.Info
            },
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.primary,
            size = 40.dp,
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(item.title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(
                "${item.publisher} · ($language)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            item.durationMinutes?.let {
                Text(stringResource(Res.string.learn_duration, it), style = MaterialTheme.typography.bodySmall)
            }
            Text(item.summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        }
        Icon(
            Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = opens,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun LearnSectionType.title() =
    when (this) {
        LearnSectionType.ARTICLE -> Res.string.learn_articles
        LearnSectionType.PARENT_STORY -> Res.string.learn_parents
        LearnSectionType.CLINICIAN_VIDEO -> Res.string.learn_clinicians
        LearnSectionType.COMMUNITY -> Res.string.learn_communities
    }

private fun languageLabel(tag: String) =
    when (tag) {
        "de" -> Res.string.learn_german
        "en" -> Res.string.learn_english
        "fr" -> Res.string.learn_french
        "ar" -> Res.string.learn_arabic
        else -> Res.string.learn_all
    }
