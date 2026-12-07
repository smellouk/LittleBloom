package io.github.smellouk.littlebloom.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.smellouk.littlebloom.core.designsystem.resources.Res
import io.github.smellouk.littlebloom.core.designsystem.resources.studio_title
import io.github.smellouk.littlebloom.core.designsystem.theme.LocalVisualDesign
import io.github.smellouk.littlebloom.core.model.VisualDesign
import org.jetbrains.compose.resources.stringResource

@Composable
public fun IllustrationChoices(onSelect: (VisualDesign) -> Unit) {
    val selected = LocalVisualDesign.current
    Text(
        stringResource(Res.string.studio_title),
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(vertical = 8.dp).semantics { heading() },
    )
    Column(Modifier.selectableGroup()) {
        VisualDesign.entries.forEach { design ->
            val source = rememberRevealSource()
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 64.dp)
                    .selectable(selected == design, role = Role.RadioButton) {
                        source.switchTo(RevealTarget.Design(design)) { onSelect(design) }
                    }.testTag("design_${design.name.lowercase()}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DesignImage(DesignArt.Family, source.modifier.size(48.dp), design)
                Text(stringResource(design.label()), Modifier.weight(1f))
                RadioButton(selected == design, onClick = null)
            }
        }
    }
}
