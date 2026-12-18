package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.RelationshipStructure

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RelationshipStructureSelectorCard(
    selectedStructureRaw: String,
    sharePublicly: Boolean,
    onSelectStructure: (String) -> Unit,
    onToggleSharePublicly: (Boolean) -> Unit
) {
    val selectedStructure = RelationshipStructure.fromRaw(selectedStructureRaw)

    WarmSectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Relationship Structure (Optional)",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Separate from your dating intention. Optional and private by default—you decide if & when to share it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (selectedStructure != null) {
                TextButton(
                    onClick = {
                        onSelectStructure("")
                        onToggleSharePublicly(false)
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("Clear")
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            RelationshipStructure.entries.forEach { structure ->
                val isSelected = selectedStructure == structure
                Surface(
                    onClick = { onSelectStructure(structure.name) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.secondaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("structure_${structure.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = structure.label,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = structure.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = "Share structure on Discover profile",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = if (sharePublicly) {
                                "Disclosed clearly before someone connects so expectations align."
                            } else {
                                "Private by default—only used internally to prevent incompatible matches."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = sharePublicly,
                    enabled = selectedStructure != null,
                    onCheckedChange = onToggleSharePublicly,
                    modifier = Modifier.testTag("share_structure_publicly_switch")
                )
            }
        }
    }
}
