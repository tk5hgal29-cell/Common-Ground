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
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.RelationshipMode
import com.example.model.SharedRelationship
import com.example.model.UserRelationshipProfile

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GraduationFlowCard(
    profile: UserRelationshipProfile,
    currentUserId: String,
    activeRelationship: SharedRelationship?,
    isSaving: Boolean,
    onChangeMode: (RelationshipMode) -> Unit,
    onConfirmExclusiveGraduation: (SharedRelationship) -> Unit,
    onApplyGraduationChoice: (
        pauseDiscovery: Boolean,
        hideDatingProfile: Boolean,
        targetMode: RelationshipMode,
        feedbackMessage: String
    ) -> Unit,
    onEndRelationship: (relationshipId: String) -> Unit,
    onOpenExportData: () -> Unit,
    onDeleteDatingAccount: () -> Unit
) {
    val currentMode = RelationshipMode.fromRaw(profile.mode)
    val userConfirmedExclusivity = activeRelationship?.graduationConfirmedUids?.contains(currentUserId) == true
    val mutuallyGraduated = activeRelationship?.isMutuallyGraduated == true

    var showDeleteAccountConfirm by remember { mutableStateOf(false) }
    var showUnlinkConfirm by remember { mutableStateOf(false) }

    WarmSectionCard(
        containerColor = if (mutuallyGraduated || currentMode == RelationshipMode.GRADUATED) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surface
        }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            Text("Relationship Graduation & Mode", style = MaterialTheme.typography.titleLarge)
        }
        Text(
            text = "Common Ground measures success when you leave dating—not when we keep you swiping. When two partners independently confirm exclusivity, graduation tools unlock with zero paywalls.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (activeRelationship != null) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = when {
                            mutuallyGraduated -> "Mutual Exclusivity Confirmed (${activeRelationship.graduatedAtLabel.ifBlank { "Active" }})"
                            userConfirmedExclusivity -> "1 of 2 Confirmed — Waiting for Partner's Independent Confirmation"
                            else -> "Ready When You Both Are (${activeRelationship.graduationConfirmedUids.size}/2 confirmed)"
                        },
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = if (mutuallyGraduated) {
                            "Both partners independently confirmed an exclusive relationship. Choose how you'd like to transition—all relationship tools remain completely free."
                        } else {
                            "Each partner confirms independently so no one is moved into exclusive graduation without mutual agreement."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!userConfirmedExclusivity && !mutuallyGraduated) {
                        Button(
                            onClick = { onConfirmExclusiveGraduation(activeRelationship) },
                            enabled = !isSaving,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("confirm_exclusivity_button")
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Confirm Exclusive Relationship")
                        }
                    }
                }
            }
        }

        if (mutuallyGraduated || currentMode != RelationshipMode.DATING) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            Text("Graduation & Transition Choices", style = MaterialTheme.typography.titleSmall)
            SoftPillBadge(text = "Check-ins, agreements, milestones & date plans stay 100% free")

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        onApplyGraduationChoice(
                            true,
                            profile.publishToDiscover.not(),
                            currentMode,
                            "Dating discovery paused. Your relationship tools remain active."
                        )
                    },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("grad_pause_discovery_button")
                ) {
                    Icon(Icons.Rounded.PauseCircleOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (profile.accountPaused) "Discovery Paused ✓" else "Pause Dating Discovery")
                }

                OutlinedButton(
                    onClick = {
                        onApplyGraduationChoice(
                            profile.accountPaused,
                            true,
                            currentMode,
                            "Public dating profile hidden from Discover."
                        )
                    },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("grad_hide_profile_button")
                ) {
                    Icon(Icons.Outlined.VisibilityOff, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (!profile.publishToDiscover) "Dating Profile Hidden ✓" else "Hide Public Dating Profile")
                }

                Button(
                    onClick = {
                        onApplyGraduationChoice(
                            true,
                            true,
                            RelationshipMode.GRADUATED,
                            "Congratulations! Graduated from dating with all Couple tools kept active."
                        )
                    },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("grad_complete_button")
                ) {
                    Icon(Icons.Rounded.Favorite, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Graduate & Keep Couple Tools Free")
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onOpenExportData,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).testTag("grad_export_data_button")
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Export JSON")
                    }
                    OutlinedButton(
                        onClick = { showDeleteAccountConfirm = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).testTag("grad_delete_account_button")
                    ) {
                        Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Delete Account", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
        Text("Current App Mode", style = MaterialTheme.typography.labelLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RelationshipMode.entries.forEach { mode ->
                FilterChip(
                    selected = currentMode == mode,
                    onClick = { onChangeMode(mode) },
                    label = { Text(mode.label) },
                    modifier = Modifier.testTag("mode_chip_${mode.name.lowercase()}")
                )
            }
        }

        if (activeRelationship != null) {
            TextButton(
                onClick = { showUnlinkConfirm = true },
                modifier = Modifier.align(Alignment.End).testTag("unlink_relationship_button")
            ) {
                Icon(Icons.Rounded.LinkOff, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Leave / Unlink Shared Space Independently", color = MaterialTheme.colorScheme.error)
            }
        }
    }

    if (showUnlinkConfirm && activeRelationship != null) {
        AlertDialog(
            onDismissRequest = { showUnlinkConfirm = false },
            title = { Text("Leave & Unlink Shared Space?") },
            text = {
                Text("Either partner can unlink at any time independently. Your private reflections and account stay strictly yours.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showUnlinkConfirm = false
                        onEndRelationship(activeRelationship.relationshipId)
                    }
                ) {
                    Text("Unlink Space", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showUnlinkConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showDeleteAccountConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountConfirm = false },
            title = { Text("Delete dating account permanently?") },
            text = {
                Text("You can pause discovery instead to keep free access to Couple tools, or permanently erase your account and export your JSON data first.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteAccountConfirm = false
                        onDeleteDatingAccount()
                    }
                ) {
                    Text("Delete Account", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAccountConfirm = false }) { Text("Keep Account") }
            }
        )
    }
}
