package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.SampleCommunityData
import com.example.model.RelationshipJourneyCatalog
import com.example.model.SharedRelationship

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeeklyCheckInDialog(
    activeRelationship: SharedRelationship?,
    onDismiss: () -> Unit,
    onSubmitCheckIn: (
        title: String,
        feelingTone: String,
        appreciation: String,
        favoriteMoment: String,
        feltDifficult: String,
        emotionalNeeds: String,
        practicalImprovement: String,
        sharedGoal: String,
        skippedSections: List<String>,
        turnOrderNote: String,
        shareSummary: Boolean
    ) -> Unit
) {
    var title by remember { mutableStateOf("Weekly Check-In Ritual") }
    var feelingTone by remember { mutableStateOf(SampleCommunityData.feelingTones.first()) }
    var turnOrderNote by remember { mutableStateOf("Partner A shares calmly (5–8 min), Partner B listens & reflects back, then switch.") }
    var appreciation by remember { mutableStateOf("") }
    var favoriteMoment by remember { mutableStateOf("") }
    var feltDifficult by remember { mutableStateOf("") }
    var emotionalNeeds by remember { mutableStateOf("") }
    var practicalImprovement by remember { mutableStateOf("") }
    var sharedGoal by remember { mutableStateOf("") }
    var skippedSections by remember { mutableStateOf(emptySet<String>()) }
    var shareSummary by remember { mutableStateOf(false) }
    var pauseMode by remember { mutableStateOf(false) }

    // Constructive "I feel ... when ... I would appreciate ..." helper chips
    var iFeelWord by remember { mutableStateOf("calm") }
    var iNeedPhrase by remember { mutableStateOf(RelationshipJourneyCatalog.needOptions.first()) }

    fun toggleSkip(sectionKey: String) {
        skippedSections = if (sectionKey in skippedSections) skippedSections - sectionKey else skippedSections + sectionKey
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Spa, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Text("Weekly Check-In (10–20 min)")
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (pauseMode) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Taking a Calm 10-Minute Break", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Step away for water or a short walk if feelings run high. There is no rush and no winner in a check-in—return only when both of you feel settled.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Button(onClick = { pauseMode = false }) {
                                Text("Resume Check-In")
                            }
                        }
                    }
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Outlined.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("Speaker & Listener Turn Guide", style = MaterialTheme.typography.titleSmall)
                            }
                            Text(
                                text = turnOrderNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Skip any question freely. Never blame or keep score—this is a gentle reflection habit, not therapy.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { pauseMode = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("checkin_pause_break_button")
                    ) {
                        Icon(Icons.Outlined.PauseCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Feels Overwhelming? Take a 10-Min Break")
                    }

                    OutlinedTextField(
                        value = title,
                        onValueChange = { if (it.length <= 100) title = it },
                        label = { Text("Check-in title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SampleCommunityData.feelingTones.forEach { tone ->
                            FilterChip(
                                selected = feelingTone == tone,
                                onClick = { feelingTone = tone },
                                label = { Text(tone) }
                            )
                        }
                    }

                    // 1. Appreciation
                    CheckInSectionBlock(
                        numberAndTitle = "1. Appreciation",
                        skipped = "Appreciation" in skippedSections,
                        onToggleSkip = { toggleSkip("Appreciation") },
                        value = appreciation,
                        onValueChange = { if (it.length <= 500) appreciation = it },
                        placeholder = "One specific kindness or effort you appreciated this week"
                    )

                    // 2. Favorite moment
                    CheckInSectionBlock(
                        numberAndTitle = "2. Favorite moment this week",
                        skipped = "Favorite moment" in skippedSections,
                        onToggleSkip = { toggleSkip("Favorite moment") },
                        value = favoriteMoment,
                        onValueChange = { if (it.length <= 800) favoriteMoment = it },
                        placeholder = "A calm conversation, laugh, or quiet walk you enjoyed"
                    )

                    // 3. Something that felt difficult (never forced + constructive builder)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "3. Something that felt difficult (optional)",
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = "Difficult topic" in skippedSections,
                                onClick = { toggleSkip("Difficult topic") },
                                label = { Text("Skip Question") },
                                modifier = Modifier.testTag("skip_difficult_question_chip")
                            )
                        }
                        if ("Difficult topic" !in skippedSections) {
                            Text(
                                text = "Use constructive \"I\" language instead of blame:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                RelationshipJourneyCatalog.feelOptions.forEach { w ->
                                    FilterChip(
                                        selected = iFeelWord == w,
                                        onClick = { iFeelWord = w },
                                        label = { Text("I feel $w") }
                                    )
                                }
                            }
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                RelationshipJourneyCatalog.needOptions.forEach { n ->
                                    FilterChip(
                                        selected = iNeedPhrase == n,
                                        onClick = { iNeedPhrase = n },
                                        label = { Text(n) }
                                    )
                                }
                            }
                            TextButton(
                                onClick = {
                                    feltDifficult = "I feel $iFeelWord when plans feel rushed. I would appreciate $iNeedPhrase."
                                }
                            ) {
                                Text("Insert \"I feel... when... I would appreciate...\" starter")
                            }
                            OutlinedTextField(
                                value = feltDifficult,
                                onValueChange = { if (it.length <= 800) feltDifficult = it },
                                label = { Text("Share gently (or click Skip above if nothing felt hard)") },
                                minLines = 2,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    // 4. Emotional needs
                    CheckInSectionBlock(
                        numberAndTitle = "4. Emotional needs",
                        skipped = "Emotional needs" in skippedSections,
                        onToggleSkip = { toggleSkip("Emotional needs") },
                        value = emotionalNeeds,
                        onValueChange = { if (it.length <= 800) emotionalNeeds = it },
                        placeholder = "e.g., Quiet presence, reassurance, or solo recharge time"
                    )

                    // 5. One practical improvement
                    CheckInSectionBlock(
                        numberAndTitle = "5. One practical improvement",
                        skipped = "Practical improvement" in skippedSections,
                        onToggleSkip = { toggleSkip("Practical improvement") },
                        value = practicalImprovement,
                        onValueChange = { if (it.length <= 800) practicalImprovement = it },
                        placeholder = "e.g., Setting phones aside during dinner"
                    )

                    // 6. Shared goal for next week
                    CheckInSectionBlock(
                        numberAndTitle = "6. Shared goal for next week",
                        skipped = "Shared goal" in skippedSections,
                        onToggleSkip = { toggleSkip("Shared goal") },
                        value = sharedGoal,
                        onValueChange = { if (it.length <= 300) sharedGoal = it },
                        placeholder = "e.g., Try a Saturday morning walk together"
                    )

                    if (activeRelationship != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Also share constructive highlights in Active Relationship Space",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            Switch(checked = shareSummary, onCheckedChange = { shareSummary = it })
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (!pauseMode) {
                Button(
                    onClick = {
                        onSubmitCheckIn(
                            title,
                            feelingTone,
                            if ("Appreciation" in skippedSections) "" else appreciation,
                            if ("Favorite moment" in skippedSections) "" else favoriteMoment,
                            if ("Difficult topic" in skippedSections) "" else feltDifficult,
                            if ("Emotional needs" in skippedSections) "" else emotionalNeeds,
                            if ("Practical improvement" in skippedSections) "" else practicalImprovement,
                            if ("Shared goal" in skippedSections) "" else sharedGoal,
                            skippedSections.toList(),
                            turnOrderNote,
                            shareSummary
                        )
                    },
                    modifier = Modifier.testTag("submit_weekly_checkin_button")
                ) {
                    Text("Save Check-In")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun CheckInSectionBlock(
    numberAndTitle: String,
    skipped: Boolean,
    onToggleSkip: () -> Unit,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(numberAndTitle, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            FilterChip(
                selected = skipped,
                onClick = onToggleSkip,
                label = { Text("Skip") }
            )
        }
        if (!skipped) {
            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                placeholder = { Text(placeholder) },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
