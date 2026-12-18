package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.SampleCommunityData
import com.example.model.AfterDateReflectionDraft
import com.example.model.RelationshipJourneyCatalog
import com.example.model.SharedRelationship

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AfterDateReflectionSection(
    initialTitle: String,
    activeRelationship: SharedRelationship?,
    isSaving: Boolean,
    onSubmitAfterDate: (title: String, feelingTone: String, draft: AfterDateReflectionDraft) -> Unit
) {
    var title by remember { mutableStateOf(initialTitle.ifBlank { "After-Date Reflection" }) }
    var feelingTone by remember { mutableStateOf(SampleCommunityData.feelingTones.first()) }
    var draft by remember { mutableStateOf(AfterDateReflectionDraft()) }

    LaunchedEffect(initialTitle) {
        if (initialTitle.isNotBlank()) title = initialTitle
    }

    LaunchedEffect(activeRelationship) {
        if (activeRelationship == null) {
            draft = draft.copy(
                shareEnjoyedMost = false,
                shareSurprisedBy = false,
                shareMeetAgain = false,
                shareUnderstandBetter = false
            )
        }
    }

    WarmSectionCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.AutoStories, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text("After-Date Reflection (6 Questions)", style = MaterialTheme.typography.titleLarge)
        }

        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(
                    text = "Private by default. Private reflections are never automatically revealed—you independently choose below whether to share specific takeaways.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }

        OutlinedTextField(
            value = title,
            onValueChange = { if (it.length <= 100) title = it },
            label = { Text("Date reflection title") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("after_date_title_input")
        )

        Text("Overall feeling tone", style = MaterialTheme.typography.titleSmall)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SampleCommunityData.feelingTones.forEach { tone ->
                FilterChip(
                    selected = feelingTone == tone,
                    onClick = { feelingTone = tone },
                    label = { Text(tone) }
                )
            }
        }

        // Q1: Comfort
        Text("1. How comfortable did you feel?", style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (1..5).forEach { score ->
                FilterChip(
                    selected = draft.comfortRating == score,
                    onClick = { draft = draft.copy(comfortRating = score) },
                    label = { Text("$score / 5") },
                    modifier = Modifier.testTag("comfort_rating_$score")
                )
            }
        }
        OutlinedTextField(
            value = draft.comfortNote,
            onValueChange = { if (it.length <= 800) draft = draft.copy(comfortNote = it) },
            label = { Text("Optional thoughts on comfort (always private)") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )

        // Q2: Enjoyed most
        Text("2. What did you enjoy most?", style = MaterialTheme.typography.titleSmall)
        OutlinedTextField(
            value = draft.enjoyedMost,
            onValueChange = { if (it.length <= 800) draft = draft.copy(enjoyedMost = it) },
            label = { Text("Optional answer") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth().testTag("after_date_enjoyed_input")
        )
        if (activeRelationship != null) {
            ShareToggleCheckboxRow(
                checked = draft.shareEnjoyedMost,
                label = "Share Q2 takeaway in Active Relationship Space",
                onCheckedChange = { draft = draft.copy(shareEnjoyedMost = it) },
                testTag = "share_after_date_enjoyed_checkbox"
            )
        }

        // Q3: Surprised you
        Text("3. What surprised you about this person?", style = MaterialTheme.typography.titleSmall)
        OutlinedTextField(
            value = draft.surprisedBy,
            onValueChange = { if (it.length <= 800) draft = draft.copy(surprisedBy = it) },
            label = { Text("Optional answer") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )
        if (activeRelationship != null) {
            ShareToggleCheckboxRow(
                checked = draft.shareSurprisedBy,
                label = "Share Q3 reflection in Active Relationship Space",
                onCheckedChange = { draft = draft.copy(shareSurprisedBy = it) },
                testTag = "share_after_date_surprised_checkbox"
            )
        }

        // Q4: Respect (strictly private for psychological safety)
        Text("4. Did you feel respected?", style = MaterialTheme.typography.titleSmall)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            RelationshipJourneyCatalog.respectOptions.forEach { opt ->
                FilterChip(
                    selected = draft.feltRespected == opt,
                    onClick = { draft = draft.copy(feltRespected = opt) },
                    label = { Text(opt) }
                )
            }
        }
        OutlinedTextField(
            value = draft.respectedNote,
            onValueChange = { if (it.length <= 800) draft = draft.copy(respectedNote = it) },
            label = { Text("Optional note on boundaries or respect (always private)") },
            modifier = Modifier.fillMaxWidth()
        )

        // Q5: Meet again
        Text("5. Would you like to meet again?", style = MaterialTheme.typography.titleSmall)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            RelationshipJourneyCatalog.meetAgainOptions.forEach { opt ->
                FilterChip(
                    selected = draft.meetAgain == opt,
                    onClick = { draft = draft.copy(meetAgain = opt) },
                    label = { Text(opt) }
                )
            }
        }
        OutlinedTextField(
            value = draft.meetAgainNote,
            onValueChange = { if (it.length <= 800) draft = draft.copy(meetAgainNote = it) },
            label = { Text("Optional note (e.g., pacing or next idea)") },
            modifier = Modifier.fillMaxWidth()
        )
        if (activeRelationship != null) {
            ShareToggleCheckboxRow(
                checked = draft.shareMeetAgain,
                label = "Share Q5 preference in Active Relationship Space",
                onCheckedChange = { draft = draft.copy(shareMeetAgain = it) },
                testTag = "share_after_date_meet_checkbox"
            )
        }

        // Q6: Understand better
        Text("6. Is there anything you want to understand better?", style = MaterialTheme.typography.titleSmall)
        OutlinedTextField(
            value = draft.understandBetter,
            onValueChange = { if (it.length <= 800) draft = draft.copy(understandBetter = it) },
            label = { Text("Optional question or topic for next time") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )
        if (activeRelationship != null) {
            ShareToggleCheckboxRow(
                checked = draft.shareUnderstandBetter,
                label = "Share Q6 curiosity in Active Relationship Space",
                onCheckedChange = { draft = draft.copy(shareUnderstandBetter = it) },
                testTag = "share_after_date_understand_checkbox"
            )
        }

        Button(
            onClick = {
                onSubmitAfterDate(title, feelingTone, draft)
                draft = AfterDateReflectionDraft()
            },
            enabled = !isSaving,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_after_date_reflection_button")
        ) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(if (isSaving) "Saving..." else "Save After-Date Reflection")
        }
    }
}

@Composable
private fun ShareToggleCheckboxRow(
    checked: Boolean,
    label: String,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary
        )
    }
}
