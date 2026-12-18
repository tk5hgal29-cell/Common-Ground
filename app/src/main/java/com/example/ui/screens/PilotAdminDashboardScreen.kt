package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CommunityStatsFormatter
import com.example.data.SampleCommunityData
import com.example.model.HostRole
import com.example.model.PilotCohortMetrics
import com.example.model.PilotDataSourceMode
import com.example.model.PilotEvaluationReportGenerator
import com.example.model.PilotIntentionFilter
import com.example.model.PilotSummaryMetrics
import com.example.model.PilotTimeframeFilter
import com.example.model.SafetyReport
import com.example.model.SuppressedDemographicSlice
import com.example.model.VenueCommunityStats
import com.example.ui.components.SectionHeader
import com.example.ui.components.SoftPillBadge
import com.example.ui.components.WarmSectionCard
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PilotAdminDashboardScreen(
    hostRole: HostRole,
    summary: PilotSummaryMetrics,
    selectedRegionId: String,
    selectedTimeframe: PilotTimeframeFilter,
    selectedIntention: PilotIntentionFilter,
    dataSourceMode: PilotDataSourceMode,
    venueStats: List<VenueCommunityStats>,
    safetyReports: List<SafetyReport>,
    isSaving: Boolean,
    onSelectRegionFilter: (String) -> Unit,
    onSelectTimeframeFilter: (PilotTimeframeFilter) -> Unit,
    onSelectIntentionFilter: (PilotIntentionFilter) -> Unit,
    onSelectDataSourceMode: (PilotDataSourceMode) -> Unit,
    onInitializePilotMetrics: () -> Unit,
    onResolveSafetyReport: (SafetyReport, String) -> Unit
) {
    if (hostRole != HostRole.PLATFORM_ADMIN) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(20.dp)
        ) {
            item {
                WarmSectionCard {
                    Text("Admin Access Only", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "This aggregated pilot evaluation dashboard is restricted to verified platform administrators to protect community privacy.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        return
    }

    val context = LocalContext.current
    var evaluatorNotes by remember { mutableStateOf("") }
    var generatedReportMarkdown by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("pilot_admin_dashboard"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            SectionHeader(
                eyebrow = "BANDAR SUNWAY PILOT • ADMIN",
                title = "Pilot Evaluation Dashboard",
                subtitle = "Measures real-world depth, safety, and healthy relationship progression—never daily screen time, streaks, or swipe volume.",
                icon = Icons.Outlined.Assessment
            )
        }

        // Central Pilot Question Hero Card
        item {
            WarmSectionCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SoftPillBadge(
                        text = summary.centralPilotVerdict,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                    if (summary.includesIllustrativeData) {
                        SoftPillBadge(
                            text = "Includes W1–W4 Demo Benchmark",
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    } else {
                        SoftPillBadge(text = "Live Firestore Aggregates")
                    }
                }
                Text(
                    text = "\"Are people actually forming better connections through Common Ground?\"",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = summary.centralPilotExplanation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        // Interactive Filters Card
        item {
            WarmSectionCard(modifier = Modifier.testTag("pilot_filters_card")) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.FilterList, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Cohort Filters & Telemetry Source", style = MaterialTheme.typography.titleMedium)
                }

                Text("Community Scope", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val regionOptions = listOf("sunway_bandar_sunway" to "Bandar Sunway Pilot", "ALL" to "All Regions") +
                        SampleCommunityData.supportedRegions
                            .filter { it.regionId != "sunway_bandar_sunway" }
                            .map { it.regionId to it.name }
                    regionOptions.forEach { (id, label) ->
                        FilterChip(
                            selected = selectedRegionId == id,
                            onClick = { onSelectRegionFilter(id) },
                            label = { Text(label) }
                        )
                    }
                }

                Text("Pilot Timeframe", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PilotTimeframeFilter.entries.forEach { tf ->
                        FilterChip(
                            selected = selectedTimeframe == tf,
                            onClick = { onSelectTimeframeFilter(tf) },
                            label = { Text(tf.label) },
                            modifier = Modifier.testTag("pilot_filter_${tf.name.lowercase()}")
                        )
                    }
                }

                Text("Intention Cohort", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PilotIntentionFilter.entries.forEach { intent ->
                        FilterChip(
                            selected = selectedIntention == intent,
                            onClick = { onSelectIntentionFilter(intent) },
                            label = { Text(intent.label) }
                        )
                    }
                }

                Text("Data View", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PilotDataSourceMode.entries.forEach { mode ->
                        FilterChip(
                            selected = dataSourceMode == mode,
                            onClick = { onSelectDataSourceMode(mode) },
                            label = { Text(mode.label) },
                            modifier = Modifier.testTag("pilot_source_${mode.name.lowercase()}")
                        )
                    }
                }

                OutlinedButton(
                    onClick = onInitializePilotMetrics,
                    enabled = !isSaving,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("seed_pilot_metrics_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Initialize Live Telemetry & Sync Sunway W1–W4")
                }
            }
        }

        // Chart 1: Outcome Conversion Funnel
        item {
            OutcomeFunnelChartCard(summary = summary)
        }

        // Chart 2: 4-Week Outcome Trajectory Line Chart
        item {
            WeeklyTrajectoryChartCard(weeklySeries = summary.weeklySeries)
        }

        // Chart 3: Community Safety & Participation Health Chart
        item {
            CommunityHealthChartCard(summary = summary, venueStats = venueStats)
        }

        // 5 Pilot Objectives Scorecard
        item {
            WarmSectionCard {
                Text("Five Pilot Objectives Scorecard", style = MaterialTheme.typography.titleLarge)
                summary.objectiveAssessments.forEach { obj ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${obj.objectiveNumber}. ${obj.objectiveTitle}",
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                )
                                SoftPillBadge(
                                    text = obj.signalLabel,
                                    containerColor = if (obj.signalLabel == "Strong Signal") {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.tertiaryContainer
                                    }
                                )
                            }
                            Text(
                                text = obj.keyMetricText,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = obj.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Structured 6 Metric Categories
        item {
            MetricCategoryCard(
                title = "1. Onboarding Metrics",
                rows = listOf(
                    "Registration completion" to "${summary.registrationsCompleted}/${summary.registrationsStarted} (${summary.registrationCompletionRate}%)",
                    "Personality test completion (5 modules)" to "${summary.personalityTestCompleted} (${summary.personalityTestCompletionRate}%)",
                    "Relationship profile completion" to "${summary.relationshipProfileCompleted} (${summary.relationshipProfileCompletionRate}%)"
                )
            )
        }

        item {
            MetricCategoryCard(
                title = "2. Matching Metrics",
                rows = listOf(
                    "Profiles viewed" to "${summary.profilesViewed}",
                    "Mutual interest" to "${summary.mutualInterests} (${summary.mutualInterestRate}% of views)",
                    "Meaningful connections" to "${summary.meaningfulConnections}",
                    "User-reported relevance" to "${summary.relevanceRate}% (${summary.relevancePositiveFeedback}/${summary.relevanceTotalFeedback})"
                )
            )
        }

        item {
            MetricCategoryCard(
                title = "3. Community Metrics",
                rows = listOf(
                    "Event views" to "${summary.eventViews}",
                    "Registrations" to "${summary.eventRegistrations}",
                    "Attendance rate" to "${summary.eventAttendance} (${summary.eventAttendanceRate}%)",
                    "Cancellation rate" to "${summary.eventCancellations} (${summary.eventCancellationRate}%)",
                    "User satisfaction (opt-in)" to "${String.format(Locale.US, "%.1f", summary.eventSatisfactionAvg)} / 5.0 (n=${summary.eventSatisfactionCount})",
                    "Interest in meeting again" to "${summary.eventMeetAgainRate}%"
                )
            )
        }

        item {
            MetricCategoryCard(
                title = "4. Dating Metrics",
                rows = listOf(
                    "Date plans created" to "${summary.datePlansCreated}",
                    "Dates mutually confirmed" to "${summary.datesMutuallyConfirmed} (${summary.dateConfirmationRate}%)",
                    "Dates completed by both users" to "${summary.datesCompletedByBoth} (${summary.dateCompletionRate}%)",
                    "Second-date intentions" to "${summary.secondDateIntentions} (${summary.secondDateRate}%)"
                )
            )
        }

        item {
            MetricCategoryCard(
                title = "5. Relationship Metrics",
                rows = listOf(
                    "Weekly reflection participation" to "${summary.weeklyReflectionParticipants}",
                    "Couple Mode activation" to "${summary.coupleModeActivations}",
                    "Relationship Graduation" to "${summary.relationshipGraduations}"
                )
            )
        }

        // 6. Safety & Live Moderation Queue
        item {
            val slaLabel = summary.averageModerationResponseHours?.let {
                String.format(Locale.US, "%.1f hrs avg", it)
            } ?: "No closed reports yet"

            WarmSectionCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Text("6. Safety & Moderation SLA", style = MaterialTheme.typography.titleLarge)
                }

                MetricRowItem("Safety reports total", "${summary.safetyReportsCount} (${summary.unresolvedReportsCount} open)")
                MetricRowItem("Member blocks", "${summary.safetyBlocksCount}")
                MetricRowItem("Event safety incidents", "${summary.eventIncidentsCount}")
                MetricRowItem("Moderation response time", slaLabel)

                if (safetyReports.isNotEmpty()) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text("Live Safety Moderation Queue (${safetyReports.size})", style = MaterialTheme.typography.titleSmall)
                    safetyReports.take(6).forEach { report ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${report.targetType}: ${report.targetLabel}", style = MaterialTheme.typography.labelLarge)
                                    SoftPillBadge(text = report.status)
                                }
                                Text("Reason: ${report.reason}", style = MaterialTheme.typography.bodySmall)
                                if (report.details.isNotBlank()) {
                                    Text(report.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (report.status == "SUBMITTED") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { onResolveSafetyReport(report, "REVIEWED") },
                                            enabled = !isSaving,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Mark Reviewed")
                                        }
                                        Button(
                                            onClick = { onResolveSafetyReport(report, "RESOLVED") },
                                            enabled = !isSaving,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Resolve & Log SLA")
                                        }
                                    }
                                } else if (report.moderationResponseHours != null) {
                                    Text(
                                        text = "Response logged: ${String.format(Locale.US, "%.2f hrs", report.moderationResponseHours)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Privacy-Preserving Optional Demographic Cohorts (K-Anonymity >= 5)
        item {
            DemographicPrivacySection(
                ageSlices = summary.ageBandSlices,
                campusSlices = summary.campusRoleSlices
            )
        }

        // Pilot Evaluation Report Template Generator
        item {
            WarmSectionCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Pilot Evaluation Report Template", style = MaterialTheme.typography.titleLarge)
                }
                Text(
                    text = "Generates a structured Markdown evaluation report pre-filled with aggregated metrics, suppressed demographic buckets, and qualitative decision prompts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = evaluatorNotes,
                    onValueChange = { if (it.length <= 600) evaluatorNotes = it },
                    label = { Text("Coordinator qualitative observations (optional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        generatedReportMarkdown = PilotEvaluationReportGenerator.buildReportMarkdown(
                            summary = summary,
                            evaluatorNotes = evaluatorNotes
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("generate_pilot_report_button")
                ) {
                    Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Generate Pilot Evaluation Report")
                }
            }
        }

        item { Spacer(modifier = Modifier.height(20.dp)) }
    }

    if (generatedReportMarkdown != null) {
        val reportText = generatedReportMarkdown!!
        AlertDialog(
            onDismissRequest = { generatedReportMarkdown = null },
            title = { Text("Bandar Sunway Pilot Report") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(360.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = reportText,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Common Ground — Bandar Sunway Pilot Evaluation Report")
                            putExtra(Intent.EXTRA_TEXT, reportText)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share Pilot Evaluation Report"))
                    },
                    modifier = Modifier.testTag("share_pilot_report_button")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share / Export")
                }
            },
            dismissButton = {
                TextButton(onClick = { generatedReportMarkdown = null }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun OutcomeFunnelChartCard(summary: PilotSummaryMetrics) {
    val stages = listOf(
        "Registered 18+" to summary.registrationsCompleted,
        "Profile Done" to summary.relationshipProfileCompleted,
        "Mutual Interest" to summary.mutualInterests,
        "Date Confirmed" to summary.datesMutuallyConfirmed,
        "Both Completed Date" to summary.datesCompletedByBoth,
        "Couple / Graduated" to (summary.coupleModeActivations + summary.relationshipGraduations)
    )
    val maxVal = stages.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
    val barColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    WarmSectionCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.AutoGraph, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text("Connection Journey Funnel", style = MaterialTheme.typography.titleLarge)
        }
        Text(
            text = "Tracks intentional progression from self-reflection into real-world dates and meaningful partnerships.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        stages.forEach { (label, count) ->
            val ratio = (count.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(label, style = MaterialTheme.typography.labelMedium)
                    Text("$count", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                ) {
                    drawRoundRect(
                        color = trackColor,
                        size = size,
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                    if (ratio > 0f) {
                        drawRoundRect(
                            color = barColor,
                            size = Size(width = (size.width * ratio).coerceAtLeast(16f), height = size.height),
                            cornerRadius = CornerRadius(12f, 12f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklyTrajectoryChartCard(weeklySeries: List<PilotCohortMetrics>) {
    val lineConnectionsColor = MaterialTheme.colorScheme.primary
    val lineDatesColor = MaterialTheme.colorScheme.secondary
    val lineGrowthColor = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)

    val maxY = weeklySeries.maxOfOrNull {
        maxOf(
            it.meaningfulConnections,
            it.datesCompletedByBoth,
            it.weeklyReflectionParticipants + it.relationshipGraduations
        )
    }?.coerceAtLeast(5) ?: 5

    WarmSectionCard {
        Text("4-Week Cohort Trajectory (Sunway Pilot)", style = MaterialTheme.typography.titleLarge)
        Text(
            text = "Tracks weekly outcomes rather than daily app-open spikes.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .padding(vertical = 6.dp)
        ) {
            val leftPad = 16f
            val rightPad = 16f
            val topPad = 14f
            val bottomPad = 14f
            val w = (size.width - leftPad - rightPad).coerceAtLeast(1f)
            val h = (size.height - topPad - bottomPad).coerceAtLeast(1f)

            for (i in 0..3) {
                val y = topPad + (h * i / 3f)
                drawLine(
                    color = gridColor,
                    start = Offset(leftPad, y),
                    end = Offset(leftPad + w, y),
                    strokeWidth = 1.5f
                )
            }

            if (weeklySeries.size >= 2) {
                fun plotLine(values: List<Int>, color: Color) {
                    val path = Path()
                    values.forEachIndexed { idx, value ->
                        val x = leftPad + (w * idx / (values.size - 1).coerceAtLeast(1))
                        val y = topPad + h - (h * (value.toFloat() / maxY.toFloat()).coerceIn(0f, 1f))
                        if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        drawCircle(color = color, radius = 7f, center = Offset(x, y))
                    }
                    drawPath(
                        path = path,
                        color = color,
                        style = Stroke(width = 5f, cap = StrokeCap.Round)
                    )
                }
                plotLine(weeklySeries.map { it.meaningfulConnections }, lineConnectionsColor)
                plotLine(weeklySeries.map { it.datesCompletedByBoth }, lineDatesColor)
                plotLine(weeklySeries.map { it.weeklyReflectionParticipants }, lineGrowthColor)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            weeklySeries.forEach { pt ->
                Text(pt.timeframeLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LegendDot("Connections", lineConnectionsColor)
            LegendDot("Dates Completed", lineDatesColor)
            LegendDot("Weekly Reflections", lineGrowthColor)
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Canvas(modifier = Modifier.size(10.dp)) {
            drawCircle(color = color)
        }
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun CommunityHealthChartCard(
    summary: PilotSummaryMetrics,
    venueStats: List<VenueCommunityStats>
) {
    WarmSectionCard {
        Text("Community Activity Health & Venue Safety", style = MaterialTheme.typography.titleLarge)
        ChartRateRow("Attendance vs. Registrations", summary.eventAttendanceRate, MaterialTheme.colorScheme.secondary)
        ChartRateRow("Interest in Meeting Again", summary.eventMeetAgainRate, MaterialTheme.colorScheme.primary)
        ChartRateRow("Opt-in Recommendation Relevance", summary.relevanceRate, MaterialTheme.colorScheme.tertiary)
        ChartRateRow("Cancellation Rate (Lower is Better)", summary.eventCancellationRate, MaterialTheme.colorScheme.error)

        if (venueStats.isNotEmpty()) {
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Text("Live Venue Aggregates (Threshold >= 5 enforced)", style = MaterialTheme.typography.titleSmall)
            venueStats.take(5).forEach { v ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(v.venueName, style = MaterialTheme.typography.labelLarge)
                    Text(
                        text = CommunityStatsFormatter.summarizeStats(v),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ChartRateRow(label: String, percent: Int, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text("$percent%", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
        }
        LinearProgressIndicator(
            progress = { (percent / 100f).coerceIn(0f, 1f) },
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth().height(8.dp)
        )
    }
}

@Composable
private fun MetricCategoryCard(
    title: String,
    rows: List<Pair<String, String>>
) {
    WarmSectionCard {
        Text(title, style = MaterialTheme.typography.titleLarge)
        rows.forEach { (label, value) ->
            MetricRowItem(label, value)
        }
    }
}

@Composable
private fun MetricRowItem(label: String, value: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun DemographicPrivacySection(
    ageSlices: List<SuppressedDemographicSlice>,
    campusSlices: List<SuppressedDemographicSlice>
) {
    WarmSectionCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            Text("Optional Demographic Cohorts (K-Anonymity >= 5)", style = MaterialTheme.typography.titleLarge)
        }
        Text(
            text = "Only strictly optional, self-declared cohorts appear here. Gender and relationship status are never inferred. Any group under 5 members is automatically suppressed.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        val combined = ageSlices + campusSlices
        if (combined.isEmpty()) {
            Text(
                text = "No optional demographic counts accumulated in this cohort slice yet.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            combined.forEach { slice ->
                Surface(
                    color = if (slice.isSuppressed) {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text("${slice.dimension}: ${slice.bucketLabel}", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = slice.displayValue,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (slice.isSuppressed) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                }
                            )
                        }
                        Icon(
                            imageVector = if (slice.isSuppressed) Icons.Outlined.Lock else Icons.Rounded.CheckCircle,
                            contentDescription = if (slice.isSuppressed) "Suppressed cohort" else "Disclosed aggregate",
                            tint = if (slice.isSuppressed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
