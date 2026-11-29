package com.example.ui.doubts

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ai.AiTutorService
import com.example.data.model.Doubt
import com.example.data.model.OnlineClass
import com.example.data.model.UserProfile
import com.example.data.repository.AskFacultyRepository
import com.example.ui.components.InteractiveCard
import com.example.ui.components.MentorConnectDelivery
import com.example.ui.components.MentorConnectEngine
import com.example.ui.components.MentorConnectScheduleDialog
import com.example.ui.components.TagChip
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalExtraColors
import com.example.ui.theme.LocalResponsiveMetrics
import com.google.firebase.Timestamp
import kotlinx.coroutines.launch

private enum class SearchScope(val label: String) {
    ALL("Title & Student"),
    TITLE("Title"),
    STUDENT("Student")
}

@Composable
fun DoubtsScreen(
    repository: AskFacultyRepository,
    currentUserProfile: UserProfile?
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val metrics = LocalResponsiveMetrics.current
    val extraColors = LocalExtraColors.current

    val doubts by repository.observeDoubts().collectAsState(initial = emptyList())
    val existingClasses by repository.observeOnlineClasses().collectAsState(initial = emptyList())
    val mentors = remember { repository.getCuratedMentors() }

    var searchQuery by remember { mutableStateOf("") }
    var searchScope by remember { mutableStateOf(SearchScope.ALL) }
    var selectedFilter by remember { mutableStateOf("All") }
    var selectedStatus by remember { mutableStateOf("All") }
    var showAskDoubtDialog by remember { mutableStateOf(false) }
    var mentorConnectDoubt by remember { mutableStateOf<Doubt?>(null) }

    val currentUserId = currentUserProfile?.id.orEmpty()

    val filteredDoubts = remember(doubts, searchQuery, searchScope, selectedFilter, selectedStatus, currentUserId) {
        val q = searchQuery.trim()
        doubts.filter { doubt ->
            val matchesSearch = if (q.isBlank()) {
                true
            } else {
                when (searchScope) {
                    SearchScope.TITLE -> doubt.topic.contains(q, ignoreCase = true) ||
                        doubt.questionText.contains(q, ignoreCase = true)
                    SearchScope.STUDENT -> doubt.studentName.contains(q, ignoreCase = true)
                    SearchScope.ALL -> doubt.topic.contains(q, ignoreCase = true) ||
                        doubt.studentName.contains(q, ignoreCase = true) ||
                        doubt.questionText.contains(q, ignoreCase = true) ||
                        doubt.subject.contains(q, ignoreCase = true)
                }
            }

            val matchesFilter = selectedFilter == "All" ||
                doubt.subject.equals(selectedFilter, ignoreCase = true) ||
                doubt.backgroundTag.equals(selectedFilter, ignoreCase = true)

            val matchesStatus = when (selectedStatus) {
                "All" -> true
                "Saved" -> doubt.bookmarkedBy.contains(currentUserId)
                else -> doubt.status.equals(selectedStatus, ignoreCase = true)
            }

            matchesSearch && matchesFilter && matchesStatus
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = metrics.maxContentWidth)
                .padding(horizontal = metrics.horizontalPadding, vertical = 8.dp)
        ) {
            // Top Search Bar filtering Firestore questions by Title or Student Name
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search questions",
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.testTag("clear_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                placeholder = {
                    Text(
                        text = if (metrics.isUltraCompact) "Search title or student..."
                        else "Search by question title or student name...",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = extraColors.cardBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("doubts_search_input")
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Search Scope Pills + Live Firestore Match Counter
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SearchScope.entries.forEach { scope ->
                        val isSelected = searchScope == scope
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                            else extraColors.cardSurfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else extraColors.cardBorder
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { searchScope = scope }
                                .testTag("search_scope_${scope.name.lowercase()}")
                        ) {
                            Text(
                                text = scope.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = "${filteredDoubts.size}/${doubts.size}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("doubts_result_count")
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Category Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val filters = listOf("All", "Computer Science", "Algorithms", "Android", "UI/UX", "Tech", "Non-Tech")
                filters.forEach { tag ->
                    val isSelected = selectedFilter == tag
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedFilter = tag }
                    ) {
                        Text(
                            text = tag,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Status Filter Strip (scrollable on 4-inch screens so text never wraps/clips)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val statuses = listOf("All", "Open", "Answered", "Resolved", "Saved")
                statuses.forEach { st ->
                    val isSelected = selectedStatus == st
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) MaterialTheme.colorScheme.secondary else extraColors.cardBorder
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { selectedStatus = st }
                    ) {
                        Text(
                            text = st,
                            maxLines = 1,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Question Feed List / Responsive 2-Column Tablet Grid
            if (filteredDoubts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.QuestionAnswer,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (searchQuery.isNotBlank()) "No questions match \"$searchQuery\""
                            else "No student questions here yet",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (searchQuery.isNotBlank())
                                "Try searching by another title keyword or student name, or clear filters."
                            else "Post a post-class doubt to get instant AI clarity and MentorConnect Meet support.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        if (searchQuery.isNotBlank() || selectedFilter != "All" || selectedStatus != "All") {
                            OutlinedButton(
                                onClick = {
                                    searchQuery = ""
                                    selectedFilter = "All"
                                    selectedStatus = "All"
                                }
                            ) {
                                Text("Reset Search & Filters")
                            }
                        } else {
                            Button(onClick = { showAskDoubtDialog = true }) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Post Your First Question")
                            }
                        }
                    }
                }
            } else {
                val chunkedDoubts = remember(filteredDoubts, metrics.feedColumns) {
                    if (metrics.feedColumns == 2) filteredDoubts.chunked(2) else filteredDoubts.map { listOf(it) }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("question_feed_list"),
                    contentPadding = PaddingValues(bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(metrics.itemSpacing)
                ) {
                    items(
                        items = chunkedDoubts,
                        key = { row -> row.joinToString("_") { it.id } }
                    ) { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(metrics.itemSpacing)
                        ) {
                            rowItems.forEach { doubt ->
                                Box(modifier = Modifier.weight(1f)) {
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
                                                Toast.makeText(
                                                    context,
                                                    if (already) "Removed from saved" else "Saved to bookmarks",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        },
                                        onMentorConnectClick = { mentorConnectDoubt = doubt },
                                        onResolveClick = {
                                            coroutineScope.launch {
                                                repository.resolveDoubt(doubt.id)
                                                Toast.makeText(context, "Question marked as resolved!", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        onFacultyAnswerSubmit = { facultyText ->
                                            coroutineScope.launch {
                                                repository.answerDoubtByFaculty(
                                                    doubtId = doubt.id,
                                                    facultyAnswer = facultyText,
                                                    facultyName = currentUserProfile?.displayName ?: "Faculty Mentor",
                                                    facultyRole = currentUserProfile?.role ?: "Faculty"
                                                )
                                                Toast.makeText(context, "Faculty answer submitted!", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    )
                                }
                            }
                            if (metrics.feedColumns == 2 && rowItems.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Responsive Floating Action Button (icon-only pill on ultra-compact 4" screens, extended on standard+)
        FloatingActionButton(
            onClick = { showAskDoubtDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(if (metrics.isUltraCompact) 14.dp else 20.dp)
                .testTag("ask_doubt_fab")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = if (metrics.isUltraCompact) 12.dp else 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Ask Question")
                if (!metrics.isUltraCompact) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ask Doubt", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    // Ask Doubt Dialog
    if (showAskDoubtDialog) {
        AskDoubtDialog(
            userTrack = currentUserProfile?.background ?: "tech",
            onDismiss = { showAskDoubtDialog = false },
            onSubmitDoubt = { subject, topic, question, code, solveWithAi ->
                coroutineScope.launch {
                    var aiSolution = ""
                    if (solveWithAi) {
                        aiSolution = AiTutorService.solveDoubtInstantly(
                            subject = subject,
                            question = question,
                            background = currentUserProfile?.background ?: "tech"
                        )
                    }
                    repository.postDoubt(
                        subject = subject,
                        topic = topic,
                        questionText = question,
                        codeSnippet = code,
                        backgroundTag = if (currentUserProfile?.background == "non-tech") "Non-Tech" else "Tech",
                        aiSolution = aiSolution
                    )
                    showAskDoubtDialog = false
                    Toast.makeText(
                        context,
                        if (solveWithAi) "Doubt posted with instant AI solution!" else "Doubt posted to feed!",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }

    // MentorConnect Google Meet + Calendar + Gmail Dialog directly from any Question Card
    mentorConnectDoubt?.let { targetDoubt ->
        MentorConnectScheduleDialog(
            initialTopic = targetDoubt.topic.ifBlank { targetDoubt.subject },
            initialSubject = targetDoubt.subject,
            initialStudentEmail = targetDoubt.studentEmail,
            doubtSummary = targetDoubt.questionText,
            mentors = mentors,
            existingClasses = existingClasses,
            defaultHostName = currentUserProfile?.displayName ?: "Faculty Mentor",
            defaultHostEmail = currentUserProfile?.email.orEmpty(),
            onDismiss = { mentorConnectDoubt = null },
            onScheduled = { result ->
                coroutineScope.launch {
                    val newClass = OnlineClass(
                        title = result.title,
                        subject = result.subject,
                        mentorName = result.mentorName,
                        mentorEmail = result.mentorEmail,
                        mentorId = currentUserProfile?.id.orEmpty(),
                        mentorTitle = "MentorConnect Faculty",
                        meetUrl = result.meetUrl,
                        calendarUrl = result.calendarUrl,
                        scheduledDate = result.dateLabel,
                        scheduledTime = result.timeLabel,
                        durationMinutes = result.durationMinutes,
                        category = "Doubt Clearing",
                        sessionMode = result.sessionMode,
                        isFree = true,
                        priceInr = 0L,
                        status = "scheduled",
                        linkedDoubtId = targetDoubt.id,
                        attendeeEmails = result.attendeeEmails,
                        agendaChecklist = result.agendaChecklist
                    )
                    repository.scheduleClass(newClass)
                    mentorConnectDoubt = null
                    val feedback = when (result.deliveryAction) {
                        MentorConnectDelivery.GOOGLE_CALENDAR -> "Saved & opened Google Calendar Meet scheduler!"
                        MentorConnectDelivery.GMAIL_INVITE -> "Saved & prepared Gmail Meet invite!"
                        MentorConnectDelivery.SAVE_ONLY -> "MentorConnect Meet linked to this doubt!"
                    }
                    Toast.makeText(context, feedback, Toast.LENGTH_SHORT).show()
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DoubtItemCard(
    doubt: Doubt,
    currentUserProfile: UserProfile?,
    onUpvoteClick: () -> Unit = {},
    onBookmarkClick: () -> Unit = {},
    onMentorConnectClick: () -> Unit = {},
    onResolveClick: () -> Unit,
    onFacultyAnswerSubmit: (String) -> Unit
) {
    val context = LocalContext.current
    val extraColors = LocalExtraColors.current
    val metrics = LocalResponsiveMetrics.current
    val currentUserId = currentUserProfile?.id.orEmpty()

    var isExpanded by remember { mutableStateOf(false) }
    var showFacultyAnswerDialog by remember { mutableStateOf(false) }

    val isUpvoted = doubt.upvotedBy.contains(currentUserId)
    val isBookmarked = doubt.bookmarkedBy.contains(currentUserId)
    val relativeTime = remember(doubt.createdAt) { formatRelativeTime(doubt.createdAt) }

    InteractiveCard(
        modifier = Modifier
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            .testTag("doubt_card_${doubt.id}"),
        onClick = { isExpanded = !isExpanded }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(if (metrics.isUltraCompact) 7.dp else 10.dp)) {
            // Header: Student identity + Timestamp + Expand indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (metrics.isUltraCompact) 30.dp else 34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = doubt.studentName.ifBlank { "S" }.take(1).uppercase(),
                            fontWeight = FontWeight.Bold,
                            fontSize = if (metrics.isUltraCompact) 12.sp else 14.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = doubt.studentName.ifBlank { "Student" },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${doubt.subject} • $relativeTime",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 10.sp
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Icon(
                    imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse question" else "Expand question",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Tags Row (wraps cleanly on 4-inch screens)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                StatusBadge(status = doubt.status)
                TagChip(
                    text = doubt.backgroundTag,
                    containerColor = if (doubt.backgroundTag == "Tech")
                        MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = if (doubt.backgroundTag == "Tech")
                        MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSecondaryContainer,
                    isSmall = true
                )
                if (doubt.scheduledMeetUrl.isNotBlank()) {
                    TagChip(
                        text = "Meet Scheduled",
                        containerColor = extraColors.meetContainer,
                        contentColor = extraColors.meetAccent,
                        isSmall = true
                    )
                }
            }

            // Question Title & Body
            if (doubt.topic.isNotBlank()) {
                Text(
                    text = doubt.topic,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = if (metrics.isUltraCompact) 14.sp else 16.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Text(
                text = doubt.questionText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                maxLines = if (isExpanded) Int.MAX_VALUE else 3,
                overflow = TextOverflow.Ellipsis
            )

            // Scheduled MentorConnect Banner (if attached)
            if (doubt.scheduledMeetUrl.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = extraColors.meetContainer.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, extraColors.meetAccent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.VideoCall,
                                contentDescription = null,
                                tint = extraColors.meetAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "MentorConnect • ${doubt.scheduledMeetTime.ifBlank { "Scheduled" }}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = extraColors.meetAccent
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (doubt.scheduledMentorName.isNotBlank()) {
                            Text(
                                text = "Host: ${doubt.scheduledMentorName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = extraColors.meetAccent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        MentorConnectEngine.openUrlExternally(context, doubt.scheduledMeetUrl)
                                    }
                            ) {
                                Text(
                                    text = "Join Meet",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }

                            if (doubt.scheduledCalendarUrl.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, extraColors.calendarAccent.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            MentorConnectEngine.openUrlExternally(context, doubt.scheduledCalendarUrl)
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CalendarMonth,
                                            contentDescription = null,
                                            tint = extraColors.calendarAccent,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Calendar",
                                            color = extraColors.calendarAccent,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, extraColors.gmailAccent.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        val body = MentorConnectEngine.buildGmailInviteBody(
                                            title = doubt.topic.ifBlank { doubt.subject },
                                            mentorName = doubt.scheduledMentorName.ifBlank { "Faculty Mentor" },
                                            dateLabel = doubt.scheduledMeetTime.substringBefore(","),
                                            timeLabel = doubt.scheduledMeetTime.substringAfter(",", "Scheduled"),
                                            durationMinutes = 30L,
                                            meetUrl = doubt.scheduledMeetUrl,
                                            calendarUrl = doubt.scheduledCalendarUrl,
                                            agendaChecklist = emptyList()
                                        )
                                        MentorConnectEngine.sendGmailInvite(
                                            context = context,
                                            recipientEmails = listOfNotNull(doubt.studentEmail.takeIf { it.isNotBlank() }),
                                            subject = "MentorConnect Google Meet: ${doubt.topic.ifBlank { doubt.subject }}",
                                            body = body
                                        )
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Email,
                                        contentDescription = null,
                                        tint = extraColors.gmailAccent,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Gmail",
                                        color = extraColors.gmailAccent,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Code snippet (shown when expanded)
            AnimatedVisibility(visible = doubt.codeSnippet.isNotBlank() && isExpanded) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = extraColors.codeBackground,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Code,
                                contentDescription = null,
                                tint = extraColors.codeHeader,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                "Code / Notes Snippet",
                                color = extraColors.codeHeader,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = doubt.codeSnippet,
                            color = extraColors.codeText,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            // AI Answer Section
            if (doubt.aiAnswer.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = extraColors.cardSurfaceElevated,
                    border = BorderStroke(1.dp, extraColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(11.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "AI Instant Clarification",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = doubt.aiAnswer,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = if (isExpanded) Int.MAX_VALUE else 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Faculty Answer Section
            if (doubt.facultyAnswer.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (extraColors.isDark) 0.45f else 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(11.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.School,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "${doubt.facultyName} (${doubt.facultyRole})",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = doubt.facultyAnswer,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            HorizontalDivider(color = extraColors.cardBorder.copy(alpha = 0.6f))

            // Interactive Action Row (FlowRow adapts seamlessly to 4-inch phones)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Upvote Pill
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isUpvoted) MaterialTheme.colorScheme.primaryContainer else extraColors.cardSurfaceElevated,
                    border = BorderStroke(
                        1.dp,
                        if (isUpvoted) MaterialTheme.colorScheme.primary else extraColors.cardBorder
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onUpvoteClick)
                        .testTag("upvote_button_${doubt.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isUpvoted) Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                            contentDescription = "Upvote doubt",
                            tint = if (isUpvoted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "${doubt.upvotes.coerceAtLeast(0)}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = if (isUpvoted) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }

                // Bookmark Pill
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isBookmarked) MaterialTheme.colorScheme.tertiaryContainer else extraColors.cardSurfaceElevated,
                    border = BorderStroke(
                        1.dp,
                        if (isBookmarked) MaterialTheme.colorScheme.tertiary else extraColors.cardBorder
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onBookmarkClick)
                        .testTag("bookmark_button_${doubt.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = "Bookmark doubt",
                            tint = if (isBookmarked) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                // MentorConnect Schedule Button
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = extraColors.meetContainer,
                    border = BorderStroke(1.dp, extraColors.meetAccent.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onMentorConnectClick)
                        .testTag("mentor_connect_card_button_${doubt.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.VideoCall,
                            contentDescription = "Schedule MentorConnect Google Meet",
                            tint = extraColors.meetAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (metrics.isUltraCompact) "Meet" else "MentorConnect",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = extraColors.meetAccent
                            )
                        )
                    }
                }

                // Faculty answer CTA
                if (currentUserProfile?.role == "faculty" || currentUserProfile?.role == "mentor") {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showFacultyAnswerDialog = true }
                    ) {
                        Text(
                            text = "Answer",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                // Resolve CTA
                if (doubt.status != "resolved") {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = extraColors.successContainer,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onResolveClick)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Resolve doubt",
                                tint = extraColors.success,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Resolve",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = extraColors.success
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    if (showFacultyAnswerDialog) {
        var replyText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showFacultyAnswerDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Submit Faculty Answer", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = replyText,
                    onValueChange = { replyText = it },
                    label = { Text("Faculty explanation / solution") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (replyText.isNotBlank()) {
                        onFacultyAnswerSubmit(replyText)
                        showFacultyAnswerDialog = false
                    }
                }) {
                    Text("Submit Answer")
                }
            },
            dismissButton = {
                TextButton(onClick = { showFacultyAnswerDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun StatusBadge(status: String) {
    val extraColors = LocalExtraColors.current
    val (bgColor, textColor, label) = when (status.lowercase()) {
        "resolved" -> Triple(extraColors.successContainer, extraColors.success, "Resolved")
        "answered" -> Triple(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer, "Answered")
        else -> Triple(extraColors.warningContainer, extraColors.warning, "Open")
    }

    Surface(
        shape = RoundedCornerShape(7.dp),
        color = bgColor
    ) {
        Text(
            text = label,
            color = textColor,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            ),
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

private fun formatRelativeTime(timestamp: Timestamp?): String {
    if (timestamp == null) return "Just now"
    val diffSec = ((System.currentTimeMillis() - timestamp.toDate().time) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60 -> "Just now"
        diffSec < 3600 -> "${diffSec / 60}m ago"
        diffSec < 86400 -> "${diffSec / 3600}h ago"
        else -> "${diffSec / 86400}d ago"
    }
}

@Composable
fun AskDoubtDialog(
    userTrack: String,
    onDismiss: () -> Unit,
    onSubmitDoubt: (subject: String, topic: String, question: String, code: String, solveWithAi: Boolean) -> Unit
) {
    var subject by remember { mutableStateOf(if (userTrack == "non-tech") "UI/UX" else "Computer Science") }
    var topic by remember { mutableStateOf("") }
    var question by remember { mutableStateOf("") }
    var codeSnippet by remember { mutableStateOf("") }
    var solveWithAi by remember { mutableStateOf(true) }
    var isSubmitting by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.QuestionAnswer,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Post Post-Class Doubt", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Subject / Course") },
                    placeholder = { Text("e.g. Data Structures, UI Design, Marketing") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("doubt_subject_input")
                )

                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("Question Title") },
                    placeholder = { Text("e.g. Difference between BFS & DFS traversal") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("doubt_topic_input")
                )

                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it },
                    label = { Text("Your Doubt in Detail") },
                    placeholder = { Text("Explain what you understood in class and where you are stuck...") },
                    minLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("doubt_question_input")
                )

                OutlinedTextField(
                    value = codeSnippet,
                    onValueChange = { codeSnippet = it },
                    label = { Text("Code snippet or notes (Optional)") },
                    placeholder = { Text("Paste code block or equation here...") },
                    minLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    "Solve Instantly with AI",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            Text(
                                "Instant step-by-step explanation powered by AI",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Switch(
                            checked = solveWithAi,
                            onCheckedChange = { solveWithAi = it },
                            modifier = Modifier.testTag("solve_with_ai_switch")
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (topic.isNotBlank() && question.isNotBlank()) {
                        isSubmitting = true
                        onSubmitDoubt(subject, topic, question, codeSnippet, solveWithAi)
                    }
                },
                enabled = !isSubmitting && topic.isNotBlank() && question.isNotBlank(),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("submit_doubt_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = MaterialTheme.colorScheme.onPrimary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Analyzing...")
                } else {
                    Text("Post Question")
                }
            }
        },
        dismissButton = {
            if (!isSubmitting) {
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}
