package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.CoupleQuestItem
import com.example.model.RelationshipMilestoneItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RelationshipMilestonesSection(
    milestones: List<RelationshipMilestoneItem>,
    isSharedSpace: Boolean,
    isSaving: Boolean,
    onUpdateMilestones: (List<RelationshipMilestoneItem>, String) -> Unit
) {
    var editingMilestone by remember { mutableStateOf<RelationshipMilestoneItem?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    val activeMilestones = remember(milestones) { milestones.filterNot { it.skipped } }
    val skippedMilestones = remember(milestones) { milestones.filter { it.skipped } }
    val reachedCount = remember(activeMilestones) { activeMilestones.count { it.completed } }

    WarmSectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Outlined.Timeline, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text("Relationship Milestones", style = MaterialTheme.typography.titleLarge)
            }
            SoftPillBadge(
                text = "$reachedCount / ${activeMilestones.size}",
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )
        }

        Text(
            text = if (isSharedSpace) {
                "Shared visual journey — every relationship grows at its own pace. Rename, skip, or customize freely; there is no required speed."
            } else {
                "Personal visual journey — every connection moves at its own pace. Customize, skip, or add milestones anytime."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        activeMilestones.forEachIndexed { index, item ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.width(28.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(
                                if (item.completed) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.surfaceVariant
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (item.completed) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Reached",
                                tint = MaterialTheme.colorScheme.onSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                        } else {
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (index < activeMilestones.lastIndex) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .height(38.dp)
                                .background(MaterialTheme.colorScheme.outlineVariant)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    color = if (item.completed) {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).padding(bottom = 8.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleSmall)
                                if (item.dateLabel.isNotBlank()) {
                                    Text(
                                        text = item.dateLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                            IconButton(
                                onClick = { editingMilestone = item },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Customize milestone", modifier = Modifier.size(18.dp))
                            }
                        }
                        if (item.memoryNote.isNotBlank()) {
                            Text(
                                text = item.memoryNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(
                                enabled = !isSaving,
                                onClick = {
                                    val today = SimpleDateFormat("MMM d", Locale.getDefault()).format(Date())
                                    val updated = milestones.map {
                                        if (it.id == item.id) {
                                            it.copy(
                                                completed = !it.completed,
                                                dateLabel = if (!it.completed) it.dateLabel.ifBlank { today } else it.dateLabel
                                            )
                                        } else it
                                    }
                                    onUpdateMilestones(updated, if (!item.completed) "Milestone marked reached." else "Milestone unmarked.")
                                },
                                modifier = Modifier.testTag("toggle_milestone_${item.id}")
                            ) {
                                Text(if (item.completed) "Completed" else "Mark Reached")
                            }
                            TextButton(
                                enabled = !isSaving,
                                onClick = {
                                    val updated = milestones.map {
                                        if (it.id == item.id) it.copy(skipped = true, completed = false) else it
                                    }
                                    onUpdateMilestones(updated, "Milestone skipped — restore anytime.")
                                }
                            ) {
                                Text("Skip")
                            }
                        }
                    }
                }
            }
        }

        if (skippedMilestones.isNotEmpty()) {
            Text(
                text = "Skipped (${skippedMilestones.size}) — tap to restore:",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                skippedMilestones.forEach { skipped ->
                    OutlinedButton(
                        enabled = !isSaving,
                        onClick = {
                            val updated = milestones.map {
                                if (it.id == skipped.id) it.copy(skipped = false) else it
                            }
                            onUpdateMilestones(updated, "Restored \"${skipped.title}\".")
                        },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("+ ${skipped.title}", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        OutlinedButton(
            onClick = { showAddDialog = true },
            enabled = !isSaving && milestones.size < 20,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("add_custom_milestone_button")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Add Custom Milestone")
        }
    }

    editingMilestone?.let { target ->
        EditMilestoneDialog(
            milestone = target,
            onDismiss = { editingMilestone = null },
            onSave = { newTitle, newNote ->
                editingMilestone = null
                val updated = milestones.map {
                    if (it.id == target.id) it.copy(title = newTitle.trim(), memoryNote = newNote.trim()) else it
                }
                onUpdateMilestones(updated, "Milestone customized.")
            }
        )
    }

    if (showAddDialog) {
        AddCustomMilestoneDialog(
            onDismiss = { showAddDialog = false },
            onAdd = { newTitle ->
                showAddDialog = false
                val item = RelationshipMilestoneItem(
                    id = "ms_custom_${System.currentTimeMillis()}",
                    title = newTitle.trim(),
                    isCustom = true
                )
                onUpdateMilestones((milestones + item).take(20), "Custom milestone added.")
            }
        )
    }
}

@Composable
fun CoupleQuestsSection(
    quests: List<CoupleQuestItem>,
    isSharedSpace: Boolean,
    isSaving: Boolean,
    onUpdateQuests: (List<CoupleQuestItem>, String) -> Unit
) {
    var activeQuestDialog by remember { mutableStateOf<CoupleQuestItem?>(null) }
    var showAddQuestDialog by remember { mutableStateOf(false) }

    val completedCount = remember(quests) { quests.count { it.completed } }
    val progress = if (quests.isEmpty()) 0f else completedCount.toFloat() / quests.size.toFloat()

    WarmSectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Outlined.Explore, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Text("Couple Quests", style = MaterialTheme.typography.titleLarge)
            }
            SoftPillBadge(
                text = "$completedCount of ${quests.size}",
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }

        Text(
            text = if (isSharedSpace) {
                "Cooperative shared experiences you can explore together at a calm pace—never competitive, never scored."
            } else {
                "Shared-experience prompts to try solo or with someone special—cooperative progress, zero competition."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
            color = MaterialTheme.colorScheme.secondary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )

        quests.forEach { quest ->
            Surface(
                color = if (quest.completed) {
                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = quest.title,
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f)
                        )
                        if (quest.completed) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Completed",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (quest.prompt.isNotBlank()) {
                        Text(
                            text = quest.prompt,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (quest.sharedMemoryNote.isNotBlank()) {
                        Text(
                            text = "Shared memory (${quest.completedDateLabel}): ${quest.sharedMemoryNote}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    OutlinedButton(
                        onClick = { activeQuestDialog = quest },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("quest_log_button_${quest.id}")
                    ) {
                        Text(if (quest.completed) "Edit Shared Memory" else "Log Shared Experience")
                    }
                }
            }
        }

        OutlinedButton(
            onClick = { showAddQuestDialog = true },
            enabled = !isSaving && quests.size < 20,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Create Custom Couple Quest")
        }

        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                Text(
                    text = "Supportive reminder: Milestones, check-ins, and quests are gentle reflection tools—not professional relationship therapy or counseling.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    activeQuestDialog?.let { quest ->
        LogQuestMemoryDialog(
            quest = quest,
            onDismiss = { activeQuestDialog = null },
            onSave = { memoryNote, completed ->
                activeQuestDialog = null
                val today = SimpleDateFormat("MMM d", Locale.getDefault()).format(Date())
                val updated = quests.map {
                    if (it.id == quest.id) {
                        it.copy(
                            completed = completed,
                            sharedMemoryNote = memoryNote.trim(),
                            completedDateLabel = if (completed) today else ""
                        )
                    } else it
                }
                onUpdateQuests(updated, if (completed) "Shared experience logged together!" else "Quest updated.")
            }
        )
    }

    if (showAddQuestDialog) {
        AddCustomQuestDialog(
            onDismiss = { showAddQuestDialog = false },
            onAdd = { title, prompt ->
                showAddQuestDialog = false
                val newQuest = CoupleQuestItem(
                    id = "quest_custom_${System.currentTimeMillis()}",
                    title = title.trim(),
                    prompt = prompt.trim(),
                    isCustom = true
                )
                onUpdateQuests((quests + newQuest).take(20), "Custom quest added.")
            }
        )
    }
}

@Composable
private fun EditMilestoneDialog(
    milestone: RelationshipMilestoneItem,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var title by remember { mutableStateOf(milestone.title) }
    var note by remember { mutableStateOf(milestone.memoryNote) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Customize Milestone") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 100) title = it },
                    label = { Text("Milestone title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 240) note = it },
                    label = { Text("Memory or personal meaning (optional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(title, note) }, enabled = title.isNotBlank()) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AddCustomMilestoneDialog(onDismiss: () -> Unit, onAdd: (String) -> Unit) {
    var title by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Custom Milestone") },
        text = {
            OutlinedTextField(
                value = title,
                onValueChange = { if (it.length <= 100) title = it },
                label = { Text("Milestone name") },
                placeholder = { Text("e.g., First shared weekend trip") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(onClick = { onAdd(title) }, enabled = title.isNotBlank()) { Text("Add") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun LogQuestMemoryDialog(
    quest: CoupleQuestItem,
    onDismiss: () -> Unit,
    onSave: (memoryNote: String, completed: Boolean) -> Unit
) {
    var memoryNote by remember { mutableStateOf(quest.sharedMemoryNote) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(quest.title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (quest.prompt.isNotBlank()) {
                    Text(quest.prompt, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                OutlinedTextField(
                    value = memoryNote,
                    onValueChange = { if (it.length <= 300) memoryNote = it },
                    label = { Text("What stood out when you did this together?") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(memoryNote, true) }) { Text("Complete Together") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AddCustomQuestDialog(onDismiss: () -> Unit, onAdd: (String, String) -> Unit) {
    var title by remember { mutableStateOf("") }
    var prompt by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Custom Quest") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 100) title = it },
                    label = { Text("Quest title") },
                    placeholder = { Text("e.g., Visit a local pottery studio") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { if (it.length <= 240) prompt = it },
                    label = { Text("Calm intention (optional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onAdd(title, prompt) }, enabled = title.isNotBlank()) { Text("Add Quest") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
