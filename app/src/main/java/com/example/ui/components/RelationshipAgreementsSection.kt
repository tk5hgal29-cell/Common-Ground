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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.AgreementCategory
import com.example.model.AgreementStatus
import com.example.model.RelationshipAgreement
import com.example.model.SharedRelationship

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RelationshipAgreementsSection(
    currentUserId: String,
    isUserAdultConfirmed: Boolean,
    activeRelationship: SharedRelationship?,
    agreements: List<RelationshipAgreement>,
    isSaving: Boolean,
    onProposeAgreement: (
        relationship: SharedRelationship,
        category: AgreementCategory,
        title: String,
        terms: String,
        adultBoundaryOptIn: Boolean
    ) -> Unit,
    onConsentAgreement: (RelationshipAgreement) -> Unit,
    onReviseAgreement: (
        agreement: RelationshipAgreement,
        category: AgreementCategory,
        title: String,
        terms: String,
        adultBoundaryOptIn: Boolean
    ) -> Unit,
    onRevokeAgreement: (agreementId: String) -> Unit
) {
    var showEditorDialog by remember { mutableStateOf(false) }
    var editingAgreement by remember { mutableStateOf<RelationshipAgreement?>(null) }

    val activeAgreements = remember(agreements, activeRelationship) {
        if (activeRelationship == null) emptyList()
        else agreements.filter { it.relationshipId == activeRelationship.relationshipId }
    }
    val approvedList = activeAgreements.filter { it.parsedStatus == AgreementStatus.APPROVED }
    val pendingList = activeAgreements.filter { it.parsedStatus == AgreementStatus.PROPOSED }
    val revokedList = activeAgreements.filter { it.parsedStatus == AgreementStatus.REVOKED }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        WarmSectionCard(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.42f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Outlined.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Text("Shared Relationship Agreements", style = MaterialTheme.typography.titleLarge)
            }
            Text(
                text = "Create clear, mutual understandings across exclusivity, personal space, time together, communication, money, privacy, and future expectations. Every affected partner must review and give dated consent—one person's approval never approves for everyone.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )

            if (activeRelationship == null) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Link an Active Mutual-Consent Partner Space in the Space & Graduation tab first before proposing shared agreements.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SoftPillBadge(text = "${approvedList.size} Approved")
                    SoftPillBadge(
                        text = "${pendingList.size} Awaiting Consent",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    SoftPillBadge(text = "Partner: ${activeRelationship.partnerLabel.ifBlank { "Connected Partner" }}")
                }

                Button(
                    onClick = {
                        editingAgreement = null
                        showEditorDialog = true
                    },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("propose_agreement_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Propose New Agreement")
                }
            }
        }

        if (activeRelationship != null && activeAgreements.isEmpty()) {
            WarmSectionCard {
                Text("No shared agreements yet", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Start with an everyday expectation—such as communication cadence during busy study weeks, personal recharge space, or weekend time together.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        pendingList.forEach { item ->
            AgreementCard(
                agreement = item,
                currentUserId = currentUserId,
                partnerLabel = activeRelationship?.partnerLabel.orEmpty().ifBlank { "Partner" },
                isSaving = isSaving,
                onConsent = { onConsentAgreement(item) },
                onEdit = {
                    editingAgreement = item
                    showEditorDialog = true
                },
                onRevoke = { onRevokeAgreement(item.agreementId) }
            )
        }

        approvedList.forEach { item ->
            AgreementCard(
                agreement = item,
                currentUserId = currentUserId,
                partnerLabel = activeRelationship?.partnerLabel.orEmpty().ifBlank { "Partner" },
                isSaving = isSaving,
                onConsent = {},
                onEdit = {
                    editingAgreement = item
                    showEditorDialog = true
                },
                onRevoke = { onRevokeAgreement(item.agreementId) }
            )
        }

        if (revokedList.isNotEmpty()) {
            WarmSectionCard {
                Text("Revoked Agreements (${revokedList.size})", style = MaterialTheme.typography.titleMedium)
                revokedList.forEach { revoked ->
                    Text(
                        text = "• ${revoked.title} (${revoked.parsedCategory.label}) — Revoked ${revoked.revokedAtLabel.ifBlank { "earlier" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showEditorDialog && activeRelationship != null) {
        AgreementEditorDialog(
            existing = editingAgreement,
            isUserAdultConfirmed = isUserAdultConfirmed,
            onDismiss = { showEditorDialog = false },
            onSubmit = { category, title, terms, adultOptIn ->
                showEditorDialog = false
                val target = editingAgreement
                if (target == null) {
                    onProposeAgreement(activeRelationship, category, title, terms, adultOptIn)
                } else {
                    onReviseAgreement(target, category, title, terms, adultOptIn)
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AgreementCard(
    agreement: RelationshipAgreement,
    currentUserId: String,
    partnerLabel: String,
    isSaving: Boolean,
    onConsent: () -> Unit,
    onEdit: () -> Unit,
    onRevoke: () -> Unit
) {
    val status = agreement.parsedStatus
    val userHasConsented = agreement.hasConsented(currentUserId)
    val myConsentDate = agreement.consentDates[currentUserId].orEmpty()
    val partnerId = agreement.affectedPartnerIds.firstOrNull { it != currentUserId }
    val partnerConsentDate = partnerId?.let { agreement.consentDates[it] }.orEmpty()

    WarmSectionCard(modifier = Modifier.testTag("agreement_card_${agreement.agreementId}")) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SoftPillBadge(text = agreement.parsedCategory.label)
            SoftPillBadge(
                text = "${status.label} • v${agreement.version}",
                containerColor = when (status) {
                    AgreementStatus.APPROVED -> MaterialTheme.colorScheme.secondaryContainer
                    AgreementStatus.PROPOSED -> MaterialTheme.colorScheme.primaryContainer
                    AgreementStatus.REVOKED -> MaterialTheme.colorScheme.surfaceVariant
                },
                contentColor = when (status) {
                    AgreementStatus.APPROVED -> MaterialTheme.colorScheme.onSecondaryContainer
                    AgreementStatus.PROPOSED -> MaterialTheme.colorScheme.onPrimaryContainer
                    AgreementStatus.REVOKED -> MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            if (agreement.parsedCategory.requiresExplicitAdultOptIn && agreement.adultBoundaryOptIn) {
                SoftPillBadge(text = "18+ Voluntary Opt-In")
            }
        }

        Text(agreement.title, style = MaterialTheme.typography.titleMedium)
        Text(
            text = agreement.terms,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Consent & Date Log", style = MaterialTheme.typography.labelLarge)
                Text(
                    text = if (userHasConsented) {
                        "You: Consented (${myConsentDate.ifBlank { "recorded" }})"
                    } else {
                        "You: Pending your review & consent"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (userHasConsented) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (partnerConsentDate.isNotBlank() || (partnerId != null && agreement.hasConsented(partnerId))) {
                        "$partnerLabel: Consented (${partnerConsentDate.ifBlank { "recorded" }})"
                    } else {
                        "$partnerLabel: Awaiting independent review & consent"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (status != AgreementStatus.REVOKED) {
            if (!userHasConsented) {
                Button(
                    onClick = onConsent,
                    enabled = !isSaving,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("consent_agreement_${agreement.agreementId}")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Review & Record My Dated Consent")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    enabled = !isSaving,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("edit_agreement_${agreement.agreementId}")
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Edit Terms")
                }
                OutlinedButton(
                    onClick = onRevoke,
                    enabled = !isSaving,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("revoke_agreement_${agreement.agreementId}")
                ) {
                    Icon(Icons.Rounded.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Revoke")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AgreementEditorDialog(
    existing: RelationshipAgreement?,
    isUserAdultConfirmed: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (AgreementCategory, String, String, Boolean) -> Unit
) {
    var category by remember(existing) {
        mutableStateOf(existing?.parsedCategory ?: AgreementCategory.COMMUNICATION)
    }
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var terms by remember(existing) { mutableStateOf(existing?.terms.orEmpty()) }
    var adultOptIn by remember(existing) { mutableStateOf(existing?.adultBoundaryOptIn ?: false) }

    val canSubmit = title.isNotBlank() &&
        terms.isNotBlank() &&
        (!category.requiresExplicitAdultOptIn || (isUserAdultConfirmed && adultOptIn))

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (existing == null) "Propose Shared Agreement"
                else "Revise Agreement (v${existing.version + 1})"
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (existing != null) {
                    Text(
                        text = "Editing resets consent for every partner so nothing changes silently without fresh approval.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Text("Category", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AgreementCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = {
                                category = cat
                                if (!cat.requiresExplicitAdultOptIn) {
                                    adultOptIn = false
                                }
                            },
                            label = { Text(cat.label) },
                            modifier = Modifier.testTag("agreement_cat_${cat.name.lowercase()}")
                        )
                    }
                }

                Text(
                    text = category.promptHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (category.requiresExplicitAdultOptIn) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Checkbox(
                                checked = adultOptIn,
                                onCheckedChange = { adultOptIn = it },
                                enabled = isUserAdultConfirmed,
                                modifier = Modifier.testTag("adult_sexual_boundary_optin")
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("Voluntary 18+ Adult Disclosure", style = MaterialTheme.typography.labelLarge)
                                }
                                Text(
                                    text = if (isUserAdultConfirmed) {
                                        "Optional: I am an adult (18+) voluntarily opting in to discuss intimacy boundaries together."
                                    } else {
                                        "18+ age confirmation is required before creating sexual boundary agreements."
                                    },
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 120) title = it },
                    label = { Text("Agreement title") },
                    placeholder = { Text("e.g., Quiet study blocks & evening check-ins") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("agreement_title_input")
                )

                OutlinedTextField(
                    value = terms,
                    onValueChange = { if (it.length <= 1000) terms = it },
                    label = { Text("Shared understanding & terms") },
                    placeholder = { Text("Write clear, respectful expectations both partners can review and revisit...") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("agreement_terms_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSubmit(category, title, terms, adultOptIn) },
                enabled = canSubmit,
                modifier = Modifier.testTag("submit_agreement_button")
            ) {
                Text(if (existing == null) "Propose" else "Propose Revision")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
