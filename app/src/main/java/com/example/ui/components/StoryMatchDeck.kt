package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.MatchRecommendation
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.FlameRose
import com.example.ui.theme.VividGradients
import kotlinx.coroutines.launch
import kotlin.math.abs

const val DAILY_DECK_LIMIT = 5

@Immutable
data class DailyDeckCandidate(
    val recommendation: MatchRecommendation,
    val age: Int?,
    val contextLabel: String,
    val bioSnippet: String,
    val avatarInitials: String,
    val avatarToneIndex: Int,
    val isLiveMember: Boolean,
    val buddyModeFriendly: Boolean
)

@DrawableRes
fun matchStoryDrawable(candidateId: String, toneIndex: Int): Int = when (candidateId) {
    "sample_maya" -> R.drawable.img_story_botanical_1796777817644
    "sample_devon" -> R.drawable.img_story_bookstore_1796777816822
    "sample_elena" -> R.drawable.img_story_campus_sunset_1796777818403
    "sample_noah" -> R.drawable.img_hero_welcome
    "sample_sam" -> R.drawable.img_stage_growth
    "sample_leila" -> R.drawable.img_story_bookstore_1796777816822
    else -> {
        val pool = listOf(
            R.drawable.img_story_botanical_1796777817644,
            R.drawable.img_story_bookstore_1796777816822,
            R.drawable.img_story_campus_sunset_1796777818403,
            R.drawable.img_hero_welcome,
            R.drawable.img_stage_growth
        )
        val idx = abs(candidateId.hashCode() + toneIndex) % pool.size
        pool[idx]
    }
}

@Composable
fun DailyStoryHighlightsStrip(
    userInitial: String,
    userIntentionLabel: String,
    deckCandidates: List<DailyDeckCandidate>,
    selectedCandidateId: String?,
    expressedInterestIds: List<String>,
    onSelectCandidate: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .testTag("discover_stories_strip"),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp)
    ) {
        item(key = "user_own_story") {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.width(68.dp)
            ) {
                StoryRingAvatar(
                    initials = userInitial,
                    size = 62.dp,
                    isActiveStory = false,
                    contentDescription = "Your active intention: $userIntentionLabel"
                )
                Text(
                    text = "You",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        itemsIndexed(deckCandidates, key = { _, item -> "story_${item.recommendation.candidateId}" }) { index, item ->
            val rec = item.recommendation
            val isSelected = selectedCandidateId == rec.candidateId
            val isLiked = expressedInterestIds.contains(rec.candidateId)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .width(68.dp)
                    .clickable { onSelectCandidate(index) }
                    .testTag("story_avatar_${rec.candidateId}")
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    StoryRingAvatar(
                        initials = item.avatarInitials,
                        imageResId = matchStoryDrawable(rec.candidateId, item.avatarToneIndex),
                        size = 62.dp,
                        isActiveStory = true,
                        isSelected = isSelected,
                        contentDescription = "View story for ${rec.candidateName}",
                        onClick = { onSelectCandidate(index) }
                    )
                    if (isLiked) {
                        Surface(
                            shape = CircleShape,
                            color = EmeraldMint,
                            border = BorderStroke(1.5.dp, Color.White),
                            modifier = Modifier.size(20.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Interest sent",
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }
                Text(
                    text = rec.candidateName,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IntentionalSwipeDeckSection(
    deckCandidates: List<DailyDeckCandidate>,
    remainingIndices: List<Int>,
    expressedInterestIds: List<String>,
    lastMatchedCandidate: DailyDeckCandidate?,
    canUndo: Boolean,
    onLikeCandidate: (DailyDeckCandidate) -> Unit,
    onPassCandidate: (DailyDeckCandidate) -> Unit,
    onUndoPass: () -> Unit,
    onRestartDeck: () -> Unit,
    onSwitchToList: () -> Unit,
    onInspectDetails: (DailyDeckCandidate) -> Unit,
    onPlanDate: (DailyDeckCandidate, String) -> Unit,
    onDismissMatchBanner: () -> Unit
) {
    val activeIdx = remainingIndices.firstOrNull()
    val currentCandidate = activeIdx?.let { deckCandidates.getOrNull(it) }
    val nextCandidate = remainingIndices.getOrNull(1)?.let { deckCandidates.getOrNull(it) }

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_swipe_deck_section")
    ) {
        // Celebratory Spark Banner when Expressing Interest
        AnimatedVisibility(visible = lastMatchedCandidate != null) {
            val liked = lastMatchedCandidate ?: return@AnimatedVisibility
            val rec = liked.recommendation
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.5.dp, FlameRose.copy(alpha = 0.45f)),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("connection_spark_banner")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = FlameRose
                            )
                            Text(
                                text = "Interest Sent to ${rec.candidateName}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        IconButton(
                            onClick = onDismissMatchBanner,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Dismiss connection banner"
                            )
                        }
                    }
                    if (rec.sharedValues.isNotEmpty()) {
                        Text(
                            text = "Shared values: ${rec.sharedValues.take(3).joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    val icebreaker = rec.topicsWorthDiscussing.firstOrNull()
                        ?: "Ask about their favorite weekend activity around Sunway."
                    Text(
                        text = "Conversation starter: \"$icebreaker\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    GradientPillButton(
                        text = "Plan a First Date with ${rec.candidateName}",
                        icon = Icons.Rounded.CalendarMonth,
                        onClick = {
                            onPlanDate(
                                liked,
                                rec.suggestedFirstDateIdeas.firstOrNull()
                                    ?: "Coffee or botanical walk together"
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("spark_plan_date_button")
                    )
                }
            }
        }

        if (currentCandidate == null) {
            WarmSectionCard(
                modifier = Modifier.testTag("deck_completed_card"),
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (deckCandidates.isEmpty()) {
                            "No profiles fit your current filters"
                        } else {
                            "Today's ${deckCandidates.size} thoughtful intros complete"
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Text(
                    text = if (deckCandidates.isEmpty()) {
                        "Try loosening your Mandatory matching controls or clearing Exact Intention Match."
                    } else {
                        "Common Ground caps the daily swipe deck at $DAILY_DECK_LIMIT people so every connection gets real reflection instead of swipe fatigue."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (deckCandidates.isNotEmpty()) {
                        Button(
                            onClick = onRestartDeck,
                            shape = RoundedCornerShape(50.dp),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("restart_daily_deck_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Review Again")
                        }
                    }
                    OutlinedButton(
                        onClick = onSwitchToList,
                        shape = RoundedCornerShape(50.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                    ) {
                        Text("Open Full List")
                    }
                }
            }
            return
        }

        // Deck Counter + Undo Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val reviewedNumber = (deckCandidates.size - remainingIndices.size + 1).coerceAtLeast(1)
            Text(
                text = "Daily Deck • $reviewedNumber of ${deckCandidates.size}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (canUndo) {
                OutlinedButton(
                    onClick = onUndoPass,
                    shape = RoundedCornerShape(50.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("deck_undo_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Undo", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        // Card Stack Container
        val scope = rememberCoroutineScope()
        val dragX = remember(currentCandidate.recommendation.candidateId) { Animatable(0f) }
        var activeSlide by remember(currentCandidate.recommendation.candidateId) { mutableIntStateOf(0) }

        LaunchedEffect(currentCandidate.recommendation.candidateId) {
            dragX.snapTo(0f)
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.82f)
                .heightIn(min = 380.dp, max = 500.dp),
            contentAlignment = Alignment.Center
        ) {
            // Subtle Next Card Peeking Behind
            if (nextCandidate != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = 0.95f
                            scaleY = 0.95f
                            translationY = 16f
                        }
                        .alpha(0.75f)
                ) {
                    StoryProfileFrame(
                        candidate = nextCandidate,
                        slideIndex = 0,
                        isInterestSent = expressedInterestIds.contains(nextCandidate.recommendation.candidateId),
                        dragProgress = 0f,
                        onSelectSlide = {}
                    )
                }
            }

            // Active Top Swipe Card
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        translationX = dragX.value
                        rotationZ = (dragX.value / 32f).coerceIn(-14f, 14f)
                    }
                    .pointerInput(currentCandidate.recommendation.candidateId) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                scope.launch {
                                    when {
                                        dragX.value > 180f -> {
                                            dragX.animateTo(950f, tween(180))
                                            onLikeCandidate(currentCandidate)
                                        }
                                        dragX.value < -180f -> {
                                            dragX.animateTo(-950f, tween(180))
                                            onPassCandidate(currentCandidate)
                                        }
                                        else -> {
                                            dragX.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                                        }
                                    }
                                }
                            },
                            onDragCancel = {
                                scope.launch { dragX.animateTo(0f, spring()) }
                            },
                            onHorizontalDrag = { _, dragAmount ->
                                scope.launch {
                                    dragX.snapTo(dragX.value + dragAmount)
                                }
                            }
                        )
                    }
                    .testTag("swipe_card_${currentCandidate.recommendation.candidateId}")
            ) {
                StoryProfileFrame(
                    candidate = currentCandidate,
                    slideIndex = activeSlide,
                    isInterestSent = expressedInterestIds.contains(currentCandidate.recommendation.candidateId),
                    dragProgress = (dragX.value / 200f).coerceIn(-1f, 1f),
                    onSelectSlide = { activeSlide = it }
                )
            }
        }

        // Tinder-Style Floating Action Buttons Row (48dp+ touch targets)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 4.dp,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
                modifier = Modifier.size(58.dp)
            ) {
                IconButton(
                    onClick = {
                        scope.launch {
                            dragX.animateTo(-700f, tween(160))
                            onPassCandidate(currentCandidate)
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .minimumInteractiveComponentSize()
                        .testTag("deck_pass_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Skip ${currentCandidate.recommendation.candidateName} for today",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            OutlinedButton(
                onClick = { onInspectDetails(currentCandidate) },
                shape = RoundedCornerShape(50.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier
                    .height(50.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("deck_details_button")
            ) {
                Icon(Icons.Rounded.Info, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Full 8D Match")
            }

            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(VividGradients.flameButtonBrush)
                    .clickable {
                        scope.launch {
                            dragX.animateTo(700f, tween(160))
                            onLikeCandidate(currentCandidate)
                        }
                    }
                    .testTag("deck_like_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = "Express interest in ${currentCandidate.recommendation.candidateName}",
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StoryProfileFrame(
    candidate: DailyDeckCandidate,
    slideIndex: Int,
    isInterestSent: Boolean,
    dragProgress: Float,
    onSelectSlide: (Int) -> Unit
) {
    val rec = candidate.recommendation
    val drawableId = matchStoryDrawable(rec.candidateId, candidate.avatarToneIndex)
    val slideLabels = listOf("Vibe", "Values", "Discuss")

    Card(
        shape = RoundedCornerShape(28.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = drawableId),
                contentDescription = "${rec.candidateName} profile lifestyle artwork",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Deeper scrim on Values/Discuss slides so copy stays crystal clear
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (slideIndex == 0) VividGradients.cardPhotoScrim
                        else androidx.compose.ui.graphics.Brush.verticalGradient(
                            colors = listOf(Color(0xB80E1019), Color(0xD60E1019), Color(0xF50E1019))
                        )
                    )
            )

            // Drag Right / Left Visual Stamp
            if (dragProgress > 0.15f) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldMint.copy(alpha = 0.9f),
                    border = BorderStroke(2.dp, Color.White),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = 56.dp, start = 20.dp)
                        .alpha((dragProgress * 1.4f).coerceIn(0f, 1f))
                ) {
                    Text(
                        text = "INTEREST",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            } else if (dragProgress < -0.15f) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = FlameRose.copy(alpha = 0.9f),
                    border = BorderStroke(2.dp, Color.White),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 56.dp, end = 20.dp)
                        .alpha(((-dragProgress) * 1.4f).coerceIn(0f, 1f))
                ) {
                    Text(
                        text = "NEXT",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }

            // Top Story Progress Bars + Tap Slide Switcher
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    slideLabels.forEachIndexed { idx, _ ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(3.5.dp)
                                .clip(RoundedCornerShape(50.dp))
                                .background(
                                    if (idx <= slideIndex) Color.White
                                    else Color.White.copy(alpha = 0.36f)
                                )
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = if (candidate.isLiveMember) EmeraldMint.copy(alpha = 0.92f) else Color.Black.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Text(
                            text = if (candidate.isLiveMember) "Live Sunway Member" else "Demo Sample",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        slideLabels.forEachIndexed { idx, label ->
                            val selected = idx == slideIndex
                            Surface(
                                color = if (selected) Color.White else Color.Black.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(50.dp),
                                modifier = Modifier
                                    .clickable { onSelectSlide(idx) }
                                    .testTag("story_slide_tab_$idx")
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) Color(0xFF171928) else Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Story Content Overlay anchored cleanly at bottom
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomStart)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (candidate.age != null) "${rec.candidateName}, ${candidate.age}" else rec.candidateName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    if (isInterestSent) {
                        Surface(
                            color = EmeraldMint,
                            shape = RoundedCornerShape(50.dp)
                        ) {
                            Text(
                                text = "Liked",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Text(
                    text = candidate.contextLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.88f)
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = FlameRose.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(50.dp)
                    ) {
                        Text(
                            text = rec.intentionLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    if (rec.structureLabel.isNotBlank()) {
                        Surface(
                            color = Color.White.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(50.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = rec.structureLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                when (slideIndex) {
                    0 -> {
                        Text(
                            text = candidate.bioSnippet,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                        val leadReason = rec.recommendationReasons.firstOrNull()
                        if (leadReason != null) {
                            Surface(
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Why you align: $leadReason",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                    1 -> {
                        if (rec.sharedValues.isNotEmpty()) {
                            Text(
                                text = "Shared Values",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF6EE7B7),
                                fontWeight = FontWeight.Bold
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rec.sharedValues.take(4).forEach { value ->
                                    Surface(
                                        color = EmeraldMint.copy(alpha = 0.28f),
                                        shape = RoundedCornerShape(50.dp),
                                        border = BorderStroke(1.dp, Color(0xFF6EE7B7).copy(alpha = 0.5f))
                                    ) {
                                        Text(
                                            text = value,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                        if (rec.sharedActivities.isNotEmpty()) {
                            Text(
                                text = "Shared Activities: ${rec.sharedActivities.take(3).joinToString(" • ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.92f)
                            )
                        }
                        val comm = rec.similarCommunication.firstOrNull()
                        if (comm != null) {
                            Text(
                                text = comm,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                    else -> {
                        val diff = rec.potentialDifferences.firstOrNull()
                        if (diff != null) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Handshake,
                                    contentDescription = null,
                                    tint = Color(0xFFFCD34D),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${diff.dimension}: ${diff.explanation}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.95f),
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        val topic = rec.topicsWorthDiscussing.firstOrNull()
                        if (topic != null) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ChatBubbleOutline,
                                    contentDescription = null,
                                    tint = Color(0xFFFDA4AF),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Ask about: $topic",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        val dateIdea = rec.suggestedFirstDateIdeas.firstOrNull()
                        if (dateIdea != null) {
                            Surface(
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "First date idea: $dateIdea",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
