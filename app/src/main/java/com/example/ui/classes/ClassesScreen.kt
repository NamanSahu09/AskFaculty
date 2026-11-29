package com.example.ui.classes

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.OnlineClass
import com.example.data.model.UserProfile
import com.example.data.repository.AskFacultyRepository
import com.example.ui.components.GoogleMeetActionButton
import com.example.ui.components.InteractiveCard
import com.example.ui.components.MentorConnectDelivery
import com.example.ui.components.MentorConnectEngine
import com.example.ui.components.MentorConnectScheduleDialog
import com.example.ui.components.RazorpayCheckoutDialog
import com.example.ui.components.TagChip
import com.example.ui.theme.LocalExtraColors
import com.example.ui.theme.LocalResponsiveMetrics
import kotlinx.coroutines.launch

@Composable
fun ClassesScreen(
    repository: AskFacultyRepository,
    currentUserProfile: UserProfile?
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val metrics = LocalResponsiveMetrics.current
    val extraColors = LocalExtraColors.current

    val classes by repository.observeOnlineClasses().collectAsState(initial = emptyList())
    val mentors = remember { repository.getCuratedMentors() }

    var selectedCategory by remember { mutableStateOf("All") }
    var showMentorConnectDialog by remember { mutableStateOf(false) }
    var payingClass by remember { mutableStateOf<OnlineClass?>(null) }

    val filteredClasses = remember(classes, selectedCategory) {
        classes.filter { item ->
            selectedCategory == "All" ||
                item.category.equals(selectedCategory, ignoreCase = true) ||
                item.sessionMode.contains(selectedCategory, ignoreCase = true)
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
            // Responsive MentorConnect Hero Banner (stacks cleanly on 4-inch phones)
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = extraColors.meetContainer.copy(alpha = if (extraColors.isDark) 0.7f else 0.85f),
                border = BorderStroke(1.dp, extraColors.meetAccent.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (metrics.isUltraCompact) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.VideoCall,
                                contentDescription = null,
                                tint = extraColors.meetAccent,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "MentorConnect & Live Meet",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = extraColors.meetAccent
                                )
                            )
                        }
                        Text(
                            "Schedule Google Meet doubt rooms, auto-create Google Calendar events, and send invites via Gmail.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = { showMentorConnectDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = extraColors.meetAccent),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("host_meet_button")
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Schedule MentorConnect", fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.VideoCall,
                                    contentDescription = null,
                                    tint = extraColors.meetAccent,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    "MentorConnect & Live Classes",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = extraColors.meetAccent
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Create Google Meet schedules directly on Google Calendar, send Gmail invites, and run doubt sprints.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Button(
                            onClick = { showMentorConnectDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = extraColors.meetAccent),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("host_meet_button")
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Schedule Meet", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Categories
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val categories = listOf("All", "Doubt Clearing", "MentorConnect", "Masterclass", "Career Mentorship")
                categories.forEach { cat ->
                    val isSelected = selectedCategory == cat
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedCategory = cat }
                    ) {
                        Text(
                            text = cat,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Classes List / Tablet Grid
            if (filteredClasses.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.LiveTv,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                            modifier = Modifier.size(52.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("No sessions in this category", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Tap 'Schedule Meet' to launch MentorConnect with Calendar & Gmail.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                val chunkedClasses = remember(filteredClasses, metrics.feedColumns) {
                    if (metrics.feedColumns == 2) filteredClasses.chunked(2) else filteredClasses.map { listOf(it) }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 84.dp),
                    verticalArrangement = Arrangement.spacedBy(metrics.itemSpacing)
                ) {
                    items(
                        items = chunkedClasses,
                        key = { row -> row.joinToString("_") { it.id } }
                    ) { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(metrics.itemSpacing)
                        ) {
                            rowItems.forEach { item ->
                                Box(modifier = Modifier.weight(1f)) {
                                    OnlineClassCard(
                                        onlineClass = item,
                                        currentUserId = currentUserProfile?.id.orEmpty(),
                                        onRegisterClick = {
                                            if (item.isFree || item.priceInr == 0L) {
                                                coroutineScope.launch {
                                                    repository.registerForClass(item.id)
                                                    Toast.makeText(context, "Registered! Meet & Calendar links unlocked.", Toast.LENGTH_SHORT).show()
                                                }
                                            } else {
                                                payingClass = item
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
    }

    // MentorConnect Google Meet + Calendar + Gmail Scheduler Dialog
    if (showMentorConnectDialog) {
        MentorConnectScheduleDialog(
            mentors = mentors,
            existingClasses = classes,
            defaultHostName = currentUserProfile?.displayName ?: "Faculty Mentor",
            defaultHostEmail = currentUserProfile?.email.orEmpty(),
            onDismiss = { showMentorConnectDialog = false },
            onScheduled = { res ->
                coroutineScope.launch {
                    val newClass = OnlineClass(
                        title = res.title,
                        subject = res.subject,
                        mentorName = res.mentorName,
                        mentorEmail = res.mentorEmail,
                        mentorId = currentUserProfile?.id.orEmpty(),
                        mentorTitle = currentUserProfile?.role?.replaceFirstChar { it.uppercase() } ?: "Faculty",
                        meetUrl = res.meetUrl,
                        calendarUrl = res.calendarUrl,
                        scheduledDate = res.dateLabel,
                        scheduledTime = res.timeLabel,
                        durationMinutes = res.durationMinutes,
                        category = "Doubt Clearing",
                        sessionMode = res.sessionMode,
                        isFree = true,
                        priceInr = 0L,
                        status = "scheduled",
                        attendeeEmails = res.attendeeEmails,
                        agendaChecklist = res.agendaChecklist
                    )
                    repository.scheduleClass(newClass)
                    showMentorConnectDialog = false
                    val msg = when (res.deliveryAction) {
                        MentorConnectDelivery.GOOGLE_CALENDAR -> "Scheduled & opened Google Calendar!"
                        MentorConnectDelivery.GMAIL_INVITE -> "Scheduled & opened Gmail invite!"
                        MentorConnectDelivery.SAVE_ONLY -> "MentorConnect session published!"
                    }
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    // Razorpay checkout for paid masterclasses
    payingClass?.let { pClass ->
        RazorpayCheckoutDialog(
            mentorName = pClass.mentorName,
            sessionTopic = pClass.title,
            amountInr = pClass.priceInr,
            onDismiss = { payingClass = null },
            onPaymentSuccess = { _, _ ->
                coroutineScope.launch {
                    repository.registerForClass(pClass.id)
                    payingClass = null
                    Toast.makeText(context, "Enrolled! Access granted to Google Meet.", Toast.LENGTH_LONG).show()
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnlineClassCard(
    onlineClass: OnlineClass,
    currentUserId: String,
    onRegisterClick: () -> Unit
) {
    val context = LocalContext.current
    val extraColors = LocalExtraColors.current
    val metrics = LocalResponsiveMetrics.current
    val isRegistered = onlineClass.registeredStudentIds.contains(currentUserId)

    InteractiveCard {
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            // Top badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (onlineClass.status == "live") {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFFDC2626)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    "LIVE",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    } else {
                        TagChip(
                            text = onlineClass.sessionMode.ifBlank { onlineClass.category },
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            isSmall = true
                        )
                    }

                    TagChip(
                        text = onlineClass.subject,
                        isSmall = true
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = if (onlineClass.isFree) extraColors.successContainer else MaterialTheme.colorScheme.tertiaryContainer
                ) {
                    Text(
                        text = if (onlineClass.isFree) "FREE" else "₹${onlineClass.priceInr}",
                        color = if (onlineClass.isFree) extraColors.success else MaterialTheme.colorScheme.onTertiaryContainer,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            // Title
            Text(
                text = onlineClass.title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = if (metrics.isUltraCompact) 14.sp else 16.sp
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            // Mentor & Schedule info
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.School,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${onlineClass.mentorName} • ${onlineClass.mentorTitle}",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${onlineClass.scheduledDate} at ${onlineClass.scheduledTime} (${onlineClass.durationMinutes} min)",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Smart Agenda Preview (if scheduled via MentorConnect)
            if (onlineClass.agendaChecklist.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = extraColors.cardSurfaceElevated,
                    border = BorderStroke(1.dp, extraColors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            "Session Agenda",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        )
                        onlineClass.agendaChecklist.take(3).forEach { step ->
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = extraColors.success,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = step,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = extraColors.cardBorder.copy(alpha = 0.6f))

            // Responsive Action Strip: Copy, Gmail Invite, Google Calendar, and Join Meet / Register
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Copy Link chip
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = extraColors.cardSurfaceElevated,
                    border = BorderStroke(1.dp, extraColors.cardBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .clickable {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("Meet Link", onlineClass.meetUrl))
                            Toast.makeText(context, "Google Meet link copied!", Toast.LENGTH_SHORT).show()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copy Meet Link",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            "Copy",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }

                // Gmail Invite chip
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = extraColors.cardSurfaceElevated,
                    border = BorderStroke(1.dp, extraColors.gmailAccent.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .clickable {
                            val calUrl = onlineClass.calendarUrl.ifBlank {
                                MentorConnectEngine.buildGoogleCalendarMeetUrl(
                                    title = onlineClass.title,
                                    startMillis = System.currentTimeMillis() + 15 * 60_000L,
                                    durationMinutes = onlineClass.durationMinutes,
                                    meetUrl = onlineClass.meetUrl,
                                    attendeeEmails = onlineClass.attendeeEmails,
                                    agendaChecklist = onlineClass.agendaChecklist,
                                    mentorName = onlineClass.mentorName
                                )
                            }
                            val body = MentorConnectEngine.buildGmailInviteBody(
                                title = onlineClass.title,
                                mentorName = onlineClass.mentorName,
                                dateLabel = onlineClass.scheduledDate,
                                timeLabel = onlineClass.scheduledTime,
                                durationMinutes = onlineClass.durationMinutes,
                                meetUrl = onlineClass.meetUrl,
                                calendarUrl = calUrl,
                                agendaChecklist = onlineClass.agendaChecklist
                            )
                            MentorConnectEngine.sendGmailInvite(
                                context = context,
                                recipientEmails = onlineClass.attendeeEmails.ifEmpty {
                                    listOfNotNull(onlineClass.mentorEmail.takeIf { it.isNotBlank() })
                                },
                                subject = "MentorConnect Google Meet: ${onlineClass.title}",
                                body = body
                            )
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Email,
                            contentDescription = "Send Gmail Invite",
                            tint = extraColors.gmailAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            "Gmail",
                            color = extraColors.gmailAccent,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }

                // Google Calendar direct link chip
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = extraColors.cardSurfaceElevated,
                    border = BorderStroke(1.dp, extraColors.calendarAccent.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .clickable {
                            val calUrl = onlineClass.calendarUrl.ifBlank {
                                MentorConnectEngine.buildGoogleCalendarMeetUrl(
                                    title = onlineClass.title,
                                    startMillis = System.currentTimeMillis() + 15 * 60_000L,
                                    durationMinutes = onlineClass.durationMinutes,
                                    meetUrl = onlineClass.meetUrl,
                                    attendeeEmails = onlineClass.attendeeEmails,
                                    agendaChecklist = onlineClass.agendaChecklist,
                                    mentorName = onlineClass.mentorName
                                )
                            }
                            MentorConnectEngine.openUrlExternally(context, calUrl, "Could not open Google Calendar")
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.EventAvailable,
                            contentDescription = "Schedule on Google Calendar",
                            tint = extraColors.calendarAccent,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            "Calendar",
                            color = extraColors.calendarAccent,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }

                if (isRegistered || onlineClass.status == "live") {
                    GoogleMeetActionButton(
                        meetUrl = onlineClass.meetUrl,
                        label = if (onlineClass.status == "live") "Join Live" else "Join Meet"
                    )
                } else {
                    Button(
                        onClick = onRegisterClick,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                        modifier = Modifier.testTag("register_class_button")
                    ) {
                        Text(
                            text = if (onlineClass.isFree) "Register" else "Enroll ₹${onlineClass.priceInr}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}
