package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PersonalityAssessmentBank
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ModuleProgressStrip(
    currentModule: Int,
    completedModules: List<String>,
    isSaving: Boolean,
    onSelectModule: (Int) -> Unit,
    onSaveAndContinueLater: () -> Unit
) {
    val totalModules = PersonalityAssessmentBank.testModuleTitles.size
    val completedCount = completedModules.distinct().size.coerceAtMost(totalModules)
    val fraction = ((completedCount.toFloat() / totalModules.toFloat()).coerceIn(0.08f, 1f))

    WarmSectionCard(containerColor = MaterialTheme.colorScheme.surface) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Self-Understanding Journey",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Module ${currentModule + 1} of $totalModules • $completedCount/$totalModules completed",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedButton(
                onClick = onSaveAndContinueLater,
                enabled = !isSaving,
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("save_continue_later_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bookmark,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isSaving) "Saving..." else "Save & Exit",
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }

        LinearProgressIndicator(
            progress = { fraction },
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            strokeCap = StrokeCap.Round,
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(PersonalityAssessmentBank.testModuleTitles) { index, title ->
                val isSelected = currentModule == index
                val isCompleted = completedModules.contains("module_$index")
                Surface(
                    onClick = { onSelectModule(index) },
                    shape = RoundedCornerShape(14.dp),
                    color = when {
                        isSelected -> MaterialTheme.colorScheme.primary
                        isCompleted -> MaterialTheme.colorScheme.secondaryContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("module_step_$index")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isCompleted && !isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Completed",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Text(
                            text = "${index + 1}. $title",
                            style = MaterialTheme.typography.labelLarge,
                            color = when {
                                isSelected -> MaterialTheme.colorScheme.onPrimary
                                isCompleted -> MaterialTheme.colorScheme.onSecondaryContainer
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BigFiveRadarChart(
    openness: Int,
    conscientiousness: Int,
    extraversion: Int,
    agreeableness: Int,
    stability: Int,
    modifier: Modifier = Modifier
) {
    val dimensions = listOf(
        "Openness" to openness.coerceIn(1, 5),
        "Structure" to conscientiousness.coerceIn(1, 5),
        "Social Energy" to extraversion.coerceIn(1, 5),
        "Warmth" to agreeableness.coerceIn(1, 5),
        "Steadiness" to stability.coerceIn(1, 5)
    )

    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.32f)
    val spokeColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    val fillColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
    val strokeColor = MaterialTheme.colorScheme.primary
    val dotColor = MaterialTheme.colorScheme.secondary

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(196.dp)) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxRadius = size.minDimension * 0.42f
                val count = dimensions.size
                val startAngle = -PI / 2.0

                // Concentric 1..5 rings
                for (ring in 1..5) {
                    val r = maxRadius * (ring / 5f)
                    val ringPath = Path()
                    for (i in 0 until count) {
                        val angle = startAngle + (2.0 * PI * i / count)
                        val pt = Offset(
                            x = center.x + (r * cos(angle)).toFloat(),
                            y = center.y + (r * sin(angle)).toFloat()
                        )
                        if (i == 0) ringPath.moveTo(pt.x, pt.y) else ringPath.lineTo(pt.x, pt.y)
                    }
                    ringPath.close()
                    drawPath(
                        path = ringPath,
                        color = gridColor,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                }

                // Spokes
                for (i in 0 until count) {
                    val angle = startAngle + (2.0 * PI * i / count)
                    val end = Offset(
                        x = center.x + (maxRadius * cos(angle)).toFloat(),
                        y = center.y + (maxRadius * sin(angle)).toFloat()
                    )
                    drawLine(
                        color = spokeColor,
                        start = center,
                        end = end,
                        strokeWidth = 1.dp.toPx()
                    )
                }

                // Data polygon
                val dataPath = Path()
                val vertices = mutableListOf<Offset>()
                dimensions.forEachIndexed { i, (_, score) ->
                    val r = maxRadius * (score / 5f)
                    val angle = startAngle + (2.0 * PI * i / count)
                    val pt = Offset(
                        x = center.x + (r * cos(angle)).toFloat(),
                        y = center.y + (r * sin(angle)).toFloat()
                    )
                    vertices.add(pt)
                    if (i == 0) dataPath.moveTo(pt.x, pt.y) else dataPath.lineTo(pt.x, pt.y)
                }
                dataPath.close()

                drawPath(path = dataPath, color = fillColor)
                drawPath(
                    path = dataPath,
                    color = strokeColor,
                    style = Stroke(width = 2.5.dp.toPx())
                )
                vertices.forEach { pt ->
                    drawCircle(color = dotColor, radius = 4.5.dp.toPx(), center = pt)
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            dimensions.forEach { (label, score) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.width(104.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    LinearProgressIndicator(
                        progress = { score / 5f },
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        strokeCap = StrokeCap.Round,
                        modifier = Modifier
                            .weight(1f)
                            .height(8.dp)
                    )
                    Text(
                        text = "$score/5",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
fun RankedValuesVisual(
    rankedValues: List<String>,
    customValues: List<String>,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (rankedValues.isEmpty()) {
            Text(
                text = "No top values ranked yet. Pick up to 5 in Module 3 to see your priority ladder.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            rankedValues.take(5).forEachIndexed { index, value ->
                val isCustom = customValues.any { it.equals(value, ignoreCase = true) }
                val barFraction = ((5 - index) / 5f).coerceIn(0.2f, 1f)
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${index + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                    }
                                }
                                Text(
                                    text = value,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (isCustom) {
                                SoftPillBadge(
                                    text = "Custom",
                                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                        LinearProgressIndicator(
                            progress = { barFraction },
                            color = if (index == 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                            trackColor = MaterialTheme.colorScheme.surface,
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                        )
                    }
                }
            }
        }
    }
}
