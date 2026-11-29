package com.example.ui.progress

import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.StudyRecommendation
import com.example.data.model.UserProfile
import com.example.data.model.UserProgress
import com.example.data.repository.AskFacultyRepository
import com.example.ui.components.GoogleMeetActionButton
import com.example.ui.components.InteractiveCard
import com.example.ui.components.TagChip
import com.example.ui.theme.LocalExtraColors
import com.example.ui.theme.LocalResponsiveMetrics
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProgressScreen(
    repository: AskFacultyRepository,
    currentUserProfile: UserProfile?
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val metrics = LocalResponsiveMetrics.current
    val extraColors = LocalExtraColors.current
    val uid = currentUserProfile?.id.orEmpty()

    val progress by repository.observeProgress(uid).collectAsState(initial = null)
    val recommendations by repository.observeRecommendations(uid).collectAsState(initial = emptyList())

    var selectedFilter by remember { mutableStateOf("All") } // "All", "Pending", "Completed"

    val filteredRecommendations = recommendations.filter { rec ->
        when (selectedFilter) {
            "Pending" -> !rec.isCompleted
            "Completed" -> rec.isCompleted
            else -> true
        }
    }

    val displayProgress = progress ?: UserProgress(
        userId = uid,
        doubtsAsked = 3L,
        doubtsResolved = 2L,
        sessionsAttended = 1L,
        studyStreakDays = 4L,
        techProficiencyPercent = 65L,
        conceptsMastered = 8L
    )

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = metrics.maxContentWidth)
                .padding(horizontal = metrics.horizontalPadding),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(metrics.sectionSpacing)
        ) {
            // Welcome Header & Streak
            item {
                ProgressHeroCard(
                    userProfile = currentUserProfile,
                    progress = displayProgress
                )
            }

            // Metrics Grid: 2x2 on 4-inch / narrow screens (<380dp), 4-across on wider screens
            item {
                val cards = listOf(
                    MetricTileSpec(
                        title = "Doubts Asked",
                        value = "${displayProgress.doubtsAsked}",
                        icon = Icons.Default.Psychology,
                        color = MaterialTheme.colorScheme.primary
                    ),
                    MetricTileSpec(
                        title = "Resolved",
                        value = "${displayProgress.doubtsResolved}",
                        icon = Icons.Default.CheckCircle,
                        color = extraColors.success
                    ),
                    MetricTileSpec(
                        title = "Live Sessions",
                        value = "${displayProgress.sessionsAttended}",
                        icon = Icons.Default.VideoCall,
                        color = extraColors.meetAccent
                    ),
                    MetricTileSpec(
                        title = "Day Streak",
                        value = "${displayProgress.studyStreakDays}d",
                        icon = Icons.Default.LocalFireDepartment,
                        color = extraColors.warning
                    )
                )

                if (metrics.metricGridColumns == 2) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MetricMiniCard(spec = cards[0], modifier = Modifier.weight(1f))
                            MetricMiniCard(spec = cards[1], modifier = Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MetricMiniCard(spec = cards[2], modifier = Modifier.weight(1f))
                            MetricMiniCard(spec = cards[3], modifier = Modifier.weight(1f))
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        cards.forEach { spec ->
                            MetricMiniCard(spec = spec, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // Skill Mastery & Progress Bar
            item {
                InteractiveCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "Subject Proficiency",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }

                            Text(
                                "${displayProgress.techProficiencyPercent}% Mastered",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            )
                        }

                        val progressAnim by animateFloatAsState(
                            targetValue = (displayProgress.techProficiencyPercent.toFloat() / 100f).coerceIn(0f, 1f),
                            label = "proficiency_anim"
                        )

                        LinearProgressIndicator(
                            progress = { progressAnim },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                "Track: ${if (currentUserProfile?.background == "non-tech") "Non-Tech & Business" else "CS & Tech"}",
                                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                            )
                            Text(
                                "${displayProgress.conceptsMastered} core concepts certified",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = extraColors.success
                                )
                            )
                        }
                    }
                }
            }

            // Section Title: Personalized Study Recommendations
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "Personalized Recommendations",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                    Text(
                        "Tailored to your background and resolved doubts",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("All", "Pending", "Completed").forEach { filter ->
                            val isSelected = selectedFilter == filter
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { selectedFilter = filter }
                            ) {
                                Text(
                                    text = filter,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Recommendations List
            if (filteredRecommendations.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, extraColors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
                            Text(
                                "All recommended study modules completed! Great work.",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                }
            } else {
                items(filteredRecommendations, key = { it.id }) { rec ->
                    RecommendationItemCard(
                        recommendation = rec,
                        onToggleCompletion = { isChecked ->
                            coroutineScope.launch {
                                repository.toggleRecommendationCompleted(rec.id, isChecked)
                                Toast.makeText(
                                    context,
                                    if (isChecked) "Marked as completed! Proficiency increased." else "Marked as pending",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(60.dp))
            }
        }
    }
}

private data class MetricTileSpec(
    val title: String,
    val value: String,
    val icon: ImageVector,
    val color: Color
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProgressHeroCard(
    userProfile: UserProfile?,
    progress: UserProgress
) {
    val metrics = LocalResponsiveMetrics.current
    val extraColors = LocalExtraColors.current

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = extraColors.heroStart,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        listOf(
                            extraColors.heroStart,
                            extraColors.heroEnd
                        )
                    )
                )
                .padding(metrics.cardPadding)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "LEARNING DASHBOARD",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = Color.White.copy(alpha = 0.85f),
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    )

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White.copy(alpha = 0.2f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalFireDepartment,
                                contentDescription = null,
                                tint = Color(0xFFFDE047),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                "${progress.studyStreakDays} Day Streak",
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }

                Text(
                    text = "Keep it up, ${userProfile?.displayName ?: "Student"}!",
                    style = (if (metrics.isUltraCompact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge).copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                )

                Text(
                    text = "Goal: ${userProfile?.learningGoal ?: "Master core subjects & clear all doubts"}",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = Color.White.copy(alpha = 0.9f)
                    )
                )
            }
        }
    }
}

@Composable
private fun MetricMiniCard(
    spec: MetricTileSpec,
    modifier: Modifier = Modifier
) {
    val extraColors = LocalExtraColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extraColors.cardBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(spec.color.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = spec.icon,
                    contentDescription = null,
                    tint = spec.color,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = spec.value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = spec.title,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecommendationItemCard(
    recommendation: StudyRecommendation,
    onToggleCompletion: (Boolean) -> Unit
) {
    val extraColors = LocalExtraColors.current
    InteractiveCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Checkbox(
                checked = recommendation.isCompleted,
                onCheckedChange = onToggleCompletion,
                modifier = Modifier.testTag("rec_checkbox_${recommendation.id}")
            )

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val levelLower = recommendation.level.lowercase()
                    val (bgColor, fgColor) = when (levelLower) {
                        "advanced" -> MaterialTheme.colorScheme.error.copy(alpha = 0.14f) to MaterialTheme.colorScheme.error
                        "intermediate" -> extraColors.warningContainer to extraColors.warning
                        else -> extraColors.successContainer to extraColors.success
                    }
                    TagChip(
                        text = recommendation.level.uppercase(),
                        containerColor = bgColor,
                        contentColor = fgColor,
                        isSmall = true
                    )

                    Text(
                        "${recommendation.estimatedMinutes} mins",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                }

                Text(
                    text = recommendation.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = if (recommendation.isCompleted) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.onSurface
                    )
                )

                Text(
                    text = recommendation.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Subject: ${recommendation.subject}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.padding(top = 6.dp)
                    )

                    GoogleMeetActionButton(
                        meetUrl = recommendation.actionUrl.ifBlank { "https://meet.google.com/new" },
                        label = "Join Study Room"
                    )
                }
            }
        }
    }
}
