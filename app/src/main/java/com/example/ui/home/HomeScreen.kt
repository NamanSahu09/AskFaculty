package com.example.ui.home

import android.widget.Toast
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
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.data.model.UserProfile
import com.example.data.repository.AskFacultyRepository
import com.example.ui.classes.OnlineClassCard
import com.example.ui.components.InteractiveCard
import com.example.ui.doubts.DoubtItemCard
import com.example.ui.theme.LocalExtraColors
import com.example.ui.theme.LocalResponsiveMetrics
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    repository: AskFacultyRepository,
    currentUserProfile: UserProfile?,
    onNavigateToDoubts: () -> Unit,
    onNavigateToClasses: () -> Unit,
    onNavigateToMentors: () -> Unit,
    onNavigateToChatbot: () -> Unit,
    onNavigateToProgress: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val metrics = LocalResponsiveMetrics.current
    val extraColors = LocalExtraColors.current

    val doubts by repository.observeDoubts().collectAsState(initial = emptyList())
    val classes by repository.observeOnlineClasses().collectAsState(initial = emptyList())

    val liveClasses = classes.filter { it.status == "live" || it.scheduledDate == "Today" }.take(2)
    val recentDoubts = doubts.take(3)
    val currentUserId = currentUserProfile?.id.orEmpty()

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
            // Hero Card (Responsive typography & FlowRow CTAs for 4-inch screens)
            item {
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
                            .padding(if (metrics.isUltraCompact) 14.dp else 20.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "AskFaculty Learning Hub",
                                    color = Color.White.copy(alpha = 0.85f),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )

                                Spacer(modifier = Modifier.width(6.dp))

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.White.copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        text = if (currentUserProfile?.background == "non-tech") "Non-Tech" else "Tech Track",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Text(
                                text = "Welcome back, ${currentUserProfile?.displayName ?: "Student"}!",
                                style = if (metrics.isUltraCompact)
                                    MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, color = Color.White)
                                else
                                    MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold, color = Color.White)
                            )

                            Text(
                                text = "Browse the live question feed, schedule MentorConnect Google Meet sessions with Gmail invites, and track mastery.",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            )

                            Spacer(modifier = Modifier.height(2.dp))

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onNavigateToDoubts,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White,
                                        contentColor = extraColors.heroStart
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("hero_post_doubt_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.QuestionAnswer,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Question Feed", fontWeight = FontWeight.Bold)
                                }

                                Button(
                                    onClick = onNavigateToChatbot,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White.copy(alpha = 0.2f),
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("hero_ai_tutor_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Ask AI Tutor")
                                }
                            }
                        }
                    }
                }
            }

            // Responsive Quick Feature Tiles (2x2 on 4-inch / narrow phones <380dp, 4-across on modern phones/tablets)
            item {
                val quickActions = listOf(
                    QuickActionData("Live Meet", "MentorConnect", Icons.Default.VideoCall, extraColors.meetAccent, onNavigateToClasses),
                    QuickActionData("Faculty", "Book 1-on-1", Icons.Default.School, MaterialTheme.colorScheme.primary, onNavigateToMentors),
                    QuickActionData("AI Tutor", "Instant help", Icons.Default.AutoAwesome, extraColors.warning, onNavigateToChatbot),
                    QuickActionData("Progress", "Dashboard", Icons.AutoMirrored.Filled.TrendingUp, MaterialTheme.colorScheme.secondary, onNavigateToProgress)
                )

                if (metrics.metricGridColumns == 2) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        quickActions.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { action ->
                                    QuickActionCard(
                                        title = action.title,
                                        subtitle = action.subtitle,
                                        icon = action.icon,
                                        color = action.color,
                                        modifier = Modifier.weight(1f),
                                        onClick = action.onClick
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        quickActions.forEach { action ->
                            QuickActionCard(
                                title = action.title,
                                subtitle = action.subtitle,
                                icon = action.icon,
                                color = action.color,
                                modifier = Modifier.weight(1f),
                                onClick = action.onClick
                            )
                        }
                    }
                }
            }

            // Live / Today's Google Meet Sessions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LiveTv,
                            contentDescription = null,
                            tint = extraColors.meetAccent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "Live & Upcoming Meet Classes",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    TextButton(onClick = onNavigateToClasses) {
                        Text("View All")
                        Icon(imageVector = Icons.Default.ChevronRight, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }

            if (liveClasses.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = extraColors.cardSurfaceElevated,
                        border = BorderStroke(1.dp, extraColors.cardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.padding(16.dp), contentAlignment = Alignment.Center) {
                            Text(
                                "No classes scheduled for today. Open Classes to schedule a MentorConnect session.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(liveClasses, key = { it.id }) { item ->
                    OnlineClassCard(
                        onlineClass = item,
                        currentUserId = currentUserId,
                        onRegisterClick = onNavigateToClasses
                    )
                }
            }

            // Recent Doubts Section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.QuestionAnswer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "Recent Question Feed",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    TextButton(onClick = onNavigateToDoubts) {
                        Text("View All")
                        Icon(imageVector = Icons.Default.ChevronRight, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }

            if (recentDoubts.isEmpty()) {
                item {
                    InteractiveCard(onClick = onNavigateToDoubts) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("No doubts posted yet", fontWeight = FontWeight.Bold)
                            Text(
                                "Be the first to ask a post-class question!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(recentDoubts, key = { it.id }) { doubt ->
                    DoubtItemCard(
                        doubt = doubt,
                        currentUserProfile = currentUserProfile,
                        onUpvoteClick = {
                            val already = doubt.upvotedBy.contains(currentUserId)
                            coroutineScope.launch {
                                runCatching { repository.toggleDoubtUpvote(doubt.id, already) }
                            }
                        },
                        onBookmarkClick = {
                            val already = doubt.bookmarkedBy.contains(currentUserId)
                            coroutineScope.launch {
                                runCatching { repository.toggleDoubtBookmark(doubt.id, already) }
                            }
                        },
                        onMentorConnectClick = onNavigateToDoubts,
                        onResolveClick = {
                            coroutineScope.launch {
                                repository.resolveDoubt(doubt.id)
                                Toast.makeText(context, "Question resolved!", Toast.LENGTH_SHORT).show()
                            }
                        },
                        onFacultyAnswerSubmit = { answer ->
                            coroutineScope.launch {
                                repository.answerDoubtByFaculty(
                                    doubtId = doubt.id,
                                    facultyAnswer = answer,
                                    facultyName = currentUserProfile?.displayName ?: "Faculty",
                                    facultyRole = currentUserProfile?.role ?: "Faculty"
                                )
                            }
                        }
                    )
                }
            }

            // Daily Study Insight
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = if (extraColors.isDark) 0.45f else 0.65f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lightbulb,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                "Faculty Study Tip of the Day",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                if (currentUserProfile?.background == "non-tech") {
                                    "When studying user flows or business models, sketch them on paper before touching software tools. Clear visual thinking precedes great execution."
                                } else {
                                    "The Feynman Technique: After every lecture, explain the hardest concept in plain words without jargon. Wherever you pause is your exact post-class doubt!"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(48.dp)) }
        }
    }
}

private data class QuickActionData(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val color: Color,
    val onClick: () -> Unit
)

@Composable
fun QuickActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val extraColors = LocalExtraColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extraColors.cardBorder),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                title,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                subtitle,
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
