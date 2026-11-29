package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VideoCall
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.MentorProfile
import com.example.data.model.OnlineClass
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalExtraColors
import com.example.ui.theme.LocalResponsiveMetrics
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class SmartTimeSlot(
    val id: String,
    val label: String,
    val dateLabel: String,
    val timeLabel: String,
    val startMillis: Long,
    val hasConflict: Boolean
)

data class MentorConnectScheduleResult(
    val title: String,
    val subject: String,
    val mentorName: String,
    val mentorEmail: String,
    val attendeeEmails: List<String>,
    val meetUrl: String,
    val calendarUrl: String,
    val dateLabel: String,
    val timeLabel: String,
    val durationMinutes: Long,
    val sessionMode: String,
    val agendaChecklist: List<String>,
    val deliveryAction: MentorConnectDelivery
)

enum class MentorConnectDelivery {
    SAVE_ONLY,
    GOOGLE_CALENDAR,
    GMAIL_INVITE
}

object MentorConnectEngine {

    fun matchBestMentor(
        subject: String,
        topic: String,
        mentors: List<MentorProfile>
    ): MentorProfile? {
        if (mentors.isEmpty()) return null
        val haystack = "$subject $topic".lowercase(Locale.ROOT)
        return mentors.maxByOrNull { mentor ->
            var score = mentor.rating * 2.0
            mentor.subjects.forEach { skill ->
                val token = skill.lowercase(Locale.ROOT)
                if (haystack.contains(token) || token.split(" ").any { it.length > 2 && haystack.contains(it) }) {
                    score += 10.0
                }
            }
            if (haystack.contains("design") || haystack.contains("ux") || haystack.contains("ui") || haystack.contains("figma")) {
                if (mentor.background.equals("Non-Tech", ignoreCase = true)) score += 6.0
            }
            if (haystack.contains("android") || haystack.contains("kotlin") || haystack.contains("compose")) {
                if (mentor.subjects.any { it.contains("Android", ignoreCase = true) }) score += 12.0
            }
            score
        }
    }

    fun generateSmartSlots(existingClasses: List<OnlineClass>): List<SmartTimeSlot> {
        val now = Calendar.getInstance()
        val timeFmt = SimpleDateFormat("h:mm a", Locale.getDefault())
        val dateFmt = SimpleDateFormat("EEE, MMM d", Locale.getDefault())

        fun isBusy(dateLabel: String, timeLabel: String): Boolean {
            return existingClasses.any { cls ->
                cls.scheduledDate.equals(dateLabel, ignoreCase = true) &&
                    cls.scheduledTime.contains(timeLabel.substringBefore(" "), ignoreCase = true)
            }
        }

        val slot1 = (now.clone() as Calendar).apply { add(Calendar.MINUTE, 15) }
        val slot2 = (now.clone() as Calendar).apply {
            add(Calendar.HOUR_OF_DAY, 1)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }
        val slot3 = (now.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, 19)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            if (timeInMillis <= now.timeInMillis) add(Calendar.DAY_OF_YEAR, 1)
        }
        val slot4 = (now.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }
        val slot5 = (now.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 17)
            set(Calendar.MINUTE, 30)
            set(Calendar.SECOND, 0)
        }

        val candidates = listOf(
            Triple("sprint", "In 15 min • Sprint", slot1),
            Triple("next_hr", "Next Hour", slot2),
            Triple("evening", "Evening Slot", slot3),
            Triple("tmrw_am", "Tomorrow AM", slot4),
            Triple("tmrw_pm", "Tomorrow PM", slot5)
        )

        return candidates.map { (id, shortLabel, cal) ->
            val isToday = cal.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR)
            val isTomorrow = cal.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR) + 1
            val dateLbl = when {
                isToday -> "Today"
                isTomorrow -> "Tomorrow"
                else -> dateFmt.format(cal.time)
            }
            val timeLbl = timeFmt.format(cal.time)
            SmartTimeSlot(
                id = id,
                label = shortLabel,
                dateLabel = dateLbl,
                timeLabel = timeLbl,
                startMillis = cal.timeInMillis,
                hasConflict = isBusy(dateLbl, timeLbl)
            )
        }
    }

    fun generateSmartAgenda(
        subject: String,
        topic: String,
        durationMinutes: Long
    ): List<String> {
        val cleanTopic = topic.ifBlank { "$subject post-class doubt" }
        val step1 = (durationMinutes * 0.25).toInt().coerceAtLeast(3)
        val step2 = (durationMinutes * 0.55).toInt().coerceAtLeast(8)
        val step3 = (durationMinutes - step1 - step2).toInt().coerceAtLeast(4)
        return listOf(
            "0-${step1}m: Pinpoint exact blocker in \"$cleanTopic\"",
            "${step1}-${step1 + step2}m: Live walkthrough, visual intuition & edge-case check",
            "${step1 + step2}-${durationMinutes}m: Quick verification quiz & follow-up study links"
        )
    }

    fun buildGoogleCalendarMeetUrl(
        title: String,
        startMillis: Long,
        durationMinutes: Long,
        meetUrl: String,
        attendeeEmails: List<String>,
        agendaChecklist: List<String>,
        mentorName: String,
        doubtSummary: String = ""
    ): String {
        val utcFormat = SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val startStr = utcFormat.format(Date(startMillis))
        val endStr = utcFormat.format(Date(startMillis + durationMinutes * 60_000L))

        val detailsBuilder = StringBuilder().apply {
            append("AskFaculty MentorConnect Live Doubt Session\n")
            append("Mentor: $mentorName\n")
            append("Google Meet Link: $meetUrl\n")
            if (doubtSummary.isNotBlank()) {
                append("\nDoubt Context:\n$doubtSummary\n")
            }
            if (agendaChecklist.isNotEmpty()) {
                append("\nSmart Session Agenda:\n")
                agendaChecklist.forEach { append("• $it\n") }
            }
            append("\nTip: Click 'Add Google Meet video conferencing' in Google Calendar to auto-sync the room to all attendees.")
        }

        val builder = Uri.parse("https://calendar.google.com/calendar/render").buildUpon()
            .appendQueryParameter("action", "TEMPLATE")
            .appendQueryParameter("text", "MentorConnect: $title")
            .appendQueryParameter("dates", "$startStr/$endStr")
            .appendQueryParameter("details", detailsBuilder.toString())
            .appendQueryParameter("location", meetUrl)
            .appendQueryParameter("trp", "false")

        val validEmails = attendeeEmails.map { it.trim() }.filter { it.contains("@") }
        if (validEmails.isNotEmpty()) {
            builder.appendQueryParameter("add", validEmails.joinToString(","))
        }

        return builder.build().toString()
    }

    fun buildGmailInviteBody(
        title: String,
        mentorName: String,
        dateLabel: String,
        timeLabel: String,
        durationMinutes: Long,
        meetUrl: String,
        calendarUrl: String,
        agendaChecklist: List<String>
    ): String {
        return buildString {
            appendLine("Hi there,")
            appendLine()
            appendLine("You're invited to an AskFaculty MentorConnect live doubt-clearing session!")
            appendLine()
            appendLine("Topic: $title")
            appendLine("Mentor / Host: $mentorName")
            appendLine("When: $dateLabel at $timeLabel ($durationMinutes mins)")
            appendLine()
            appendLine("Join Google Meet directly:")
            appendLine(meetUrl)
            appendLine()
            appendLine("Schedule & Add to Google Calendar:")
            appendLine(calendarUrl)
            if (agendaChecklist.isNotEmpty()) {
                appendLine()
                appendLine("Smart Session Agenda:")
                agendaChecklist.forEach { appendLine("- $it") }
            }
            appendLine()
            appendLine("Sent via AskFaculty • MentorConnect")
        }
    }

    fun openUrlExternally(context: Context, url: String, fallbackError: String = "Unable to open link") {
        val safeUrl = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://meet.google.com/new"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl))
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(context, "$fallbackError: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }

    fun sendGmailInvite(
        context: Context,
        recipientEmails: List<String>,
        subject: String,
        body: String
    ) {
        val cleanRecipients = recipientEmails.map { it.trim() }.filter { it.contains("@") }
        val mailtoUri = Uri.parse(
            "mailto:${Uri.encode(cleanRecipients.joinToString(","))}" +
                "?subject=${Uri.encode(subject)}" +
                "&body=${Uri.encode(body)}"
        )

        val gmailIntent = Intent(Intent.ACTION_SENDTO, mailtoUri).apply {
            setPackage("com.google.android.gm")
        }

        try {
            context.startActivity(gmailIntent)
        } catch (_: Exception) {
            // Fallback to default email client chooser on devices without Gmail app
            val fallbackIntent = Intent(Intent.ACTION_SENDTO, mailtoUri)
            try {
                context.startActivity(Intent.createChooser(fallbackIntent, "Send MentorConnect Invite via Email"))
            } catch (e: Exception) {
                Toast.makeText(context, "No email app found on device", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MentorConnectScheduleDialog(
    initialTopic: String = "",
    initialSubject: String = "Computer Science",
    initialStudentEmail: String = "",
    doubtSummary: String = "",
    mentors: List<MentorProfile>,
    existingClasses: List<OnlineClass>,
    defaultHostName: String,
    defaultHostEmail: String,
    onDismiss: () -> Unit,
    onScheduled: (MentorConnectScheduleResult) -> Unit
) {
    val context = LocalContext.current
    val extraColors = LocalExtraColors.current
    val metrics = LocalResponsiveMetrics.current

    val smartMatchMentor = remember(initialSubject, initialTopic, mentors) {
        MentorConnectEngine.matchBestMentor(initialSubject, initialTopic, mentors)
    }
    val smartSlots = remember(existingClasses) {
        MentorConnectEngine.generateSmartSlots(existingClasses)
    }

    var topic by remember { mutableStateOf(initialTopic) }
    var subject by remember { mutableStateOf(initialSubject) }
    var selectedMentor by remember { mutableStateOf(smartMatchMentor) }
    var selectedSlot by remember {
        mutableStateOf(smartSlots.firstOrNull { !it.hasConflict } ?: smartSlots.first())
    }
    var durationMinutes by remember { mutableLongStateOf(30L) }
    var sessionMode by remember { mutableStateOf("MentorConnect 1:1") }
    var meetUrl by remember { mutableStateOf("https://meet.google.com/new") }
    var inviteeEmailsText by remember {
        val initialEmails = listOfNotNull(
            smartMatchMentor?.email?.takeIf { it.isNotBlank() },
            initialStudentEmail.takeIf { it.isNotBlank() && it != defaultHostEmail }
        ).distinct().joinToString(", ")
        mutableStateOf(initialEmails)
    }

    val agenda = remember(subject, topic, durationMinutes) {
        MentorConnectEngine.generateSmartAgenda(subject, topic, durationMinutes)
    }

    fun buildResult(delivery: MentorConnectDelivery): MentorConnectScheduleResult {
        val mentorName = selectedMentor?.name ?: defaultHostName
        val mentorEmail = selectedMentor?.email ?: defaultHostEmail
        val parsedAttendees = inviteeEmailsText
            .split(",", ";", " ")
            .map { it.trim() }
            .filter { it.contains("@") }
            .distinct()
        val finalTopic = topic.ifBlank { "$subject Live Doubt Clearing" }
        val finalMeetUrl = meetUrl.trim().ifBlank { "https://meet.google.com/new" }
        val calendarUrl = MentorConnectEngine.buildGoogleCalendarMeetUrl(
            title = finalTopic,
            startMillis = selectedSlot.startMillis,
            durationMinutes = durationMinutes,
            meetUrl = finalMeetUrl,
            attendeeEmails = parsedAttendees,
            agendaChecklist = agenda,
            mentorName = mentorName,
            doubtSummary = doubtSummary
        )
        return MentorConnectScheduleResult(
            title = finalTopic,
            subject = subject.ifBlank { "General" },
            mentorName = mentorName,
            mentorEmail = mentorEmail,
            attendeeEmails = parsedAttendees,
            meetUrl = finalMeetUrl,
            calendarUrl = calendarUrl,
            dateLabel = selectedSlot.dateLabel,
            timeLabel = selectedSlot.timeLabel,
            durationMinutes = durationMinutes,
            sessionMode = sessionMode,
            agendaChecklist = agenda,
            deliveryAction = delivery
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(if (metrics.isUltraCompact) 0.96f else 0.92f)
                .widthIn(max = 540.dp)
                .heightIn(max = (metrics.heightDp * 0.90f))
                .border(1.dp, extraColors.cardBorder, RoundedCornerShape(22.dp))
                .testTag("mentor_connect_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (metrics.isUltraCompact) 14.dp else 20.dp)
            ) {
                // Header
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
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(extraColors.meetContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.VideoCall,
                                contentDescription = null,
                                tint = extraColors.meetAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "MentorConnect Scheduler",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Google Meet • Calendar • Gmail Invite",
                                style = MaterialTheme.typography.labelSmall,
                                color = extraColors.meetAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close MentorConnect",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = extraColors.cardBorder)
                Spacer(modifier = Modifier.height(12.dp))

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Topic & Subject
                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it },
                        label = { Text("Doubt / Session Title") },
                        placeholder = { Text("e.g. Recursion & Backtracking Walkthrough") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("meet_topic_input")
                    )

                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = { Text("Subject / Track") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Smart Mentor Auto-Match Selector
                    if (mentors.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    "Smart-Matched Mentor",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                mentors.forEach { mentor ->
                                    val isSelected = selectedMentor?.id == mentor.id
                                    val isBest = smartMatchMentor?.id == mentor.id
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                        else extraColors.cardSurfaceElevated,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .border(
                                                width = if (isSelected) 1.5.dp else 1.dp,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else extraColors.cardBorder,
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .clickable {
                                                selectedMentor = mentor
                                                val currentEmails = inviteeEmailsText
                                                    .split(",")
                                                    .map { it.trim() }
                                                    .filter { it.contains("@") && mentors.none { m -> m.email == it } }
                                                inviteeEmailsText = (listOf(mentor.email) + currentEmails)
                                                    .distinct()
                                                    .joinToString(", ")
                                            }
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = mentor.name,
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                                        else MaterialTheme.colorScheme.onSurface
                                                    )
                                                )
                                                if (isBest) {
                                                    Spacer(modifier = Modifier.width(5.dp))
                                                    Surface(
                                                        shape = RoundedCornerShape(4.dp),
                                                        color = extraColors.successContainer
                                                    ) {
                                                        Text(
                                                            "BEST MATCH",
                                                            color = extraColors.success,
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontSize = 8.sp,
                                                                fontWeight = FontWeight.ExtraBold
                                                            ),
                                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = mentor.subjects.take(2).joinToString(" • "),
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Smart Time Slots with Conflict Detection
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                "Smart Slots (Auto Conflict Check)",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            smartSlots.forEach { slot ->
                                val isSelected = selectedSlot.id == slot.id
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = when {
                                        isSelected -> MaterialTheme.colorScheme.primary
                                        slot.hasConflict -> extraColors.warningContainer
                                        else -> extraColors.cardSurfaceElevated
                                    },
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(
                                            1.dp,
                                            if (isSelected) MaterialTheme.colorScheme.primary else extraColors.cardBorder,
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable { selectedSlot = slot }
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "${slot.dateLabel} • ${slot.timeLabel}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                                    else MaterialTheme.colorScheme.onSurface
                                                )
                                            )
                                            if (slot.hasConflict) {
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Icon(
                                                    imageVector = Icons.Default.Warning,
                                                    contentDescription = "Conflict",
                                                    tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else extraColors.warning,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = if (slot.hasConflict) "Overlap detected" else slot.label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                            else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Duration & Format Chips
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            15L to "15m Sprint",
                            30L to "30m 1:1",
                            45L to "45m Deep Dive",
                            60L to "60m Group"
                        ).forEach { (mins, lbl) ->
                            val isSelected = durationMinutes == mins
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else extraColors.cardSurfaceElevated,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        durationMinutes = mins
                                        sessionMode = when (mins) {
                                            15L -> "Quick Doubt Sprint"
                                            60L -> "Group Doubt Room"
                                            else -> "MentorConnect 1:1"
                                        }
                                    }
                            ) {
                                Text(
                                    text = lbl,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    // Invitee Gmail Addresses
                    OutlinedTextField(
                        value = inviteeEmailsText,
                        onValueChange = { inviteeEmailsText = it },
                        label = { Text("Gmail Invitees (comma separated)") },
                        placeholder = { Text("mentor@gmail.com, student@gmail.com") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Email,
                                contentDescription = null,
                                tint = extraColors.gmailAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mentor_connect_emails_input")
                    )

                    // Direct Google Meet Room Link Card
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = extraColors.meetContainer.copy(alpha = 0.65f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, extraColors.meetAccent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Google Meet Room Link",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = extraColors.meetAccent
                                    )
                                )
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = extraColors.meetAccent,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            MentorConnectEngine.openUrlExternally(
                                                context,
                                                "https://meet.google.com/new",
                                                "Could not launch Google Meet"
                                            )
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            "Create Live Room",
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = meetUrl,
                                onValueChange = { meetUrl = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily
                                ),
                                trailingIcon = {
                                    IconButton(onClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        clipboard.setPrimaryClip(ClipData.newPlainText("Google Meet Link", meetUrl))
                                        Toast.makeText(context, "Meet link copied!", Toast.LENGTH_SHORT).show()
                                    }) {
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = "Copy Meet URL",
                                            tint = extraColors.meetAccent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    // Innovative Smart Agenda Preview
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = extraColors.cardSurfaceElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, extraColors.cardBorder, RoundedCornerShape(12.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                "Auto-Generated Smart Agenda (Included in Gmail & Calendar)",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            )
                            agenda.forEach { bullet ->
                                Row(verticalAlignment = Alignment.Top) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = extraColors.success,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = bullet,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = extraColors.cardBorder)
                Spacer(modifier = Modifier.height(12.dp))

                // Action Buttons (Responsive stacking on 4-inch phones)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (metrics.isUltraCompact) {
                        Button(
                            onClick = {
                                val res = buildResult(MentorConnectDelivery.GOOGLE_CALENDAR)
                                onScheduled(res)
                                MentorConnectEngine.openUrlExternally(context, res.calendarUrl, "Could not open Google Calendar")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = extraColors.calendarAccent),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("schedule_google_calendar_button")
                        ) {
                            Icon(Icons.Default.EventAvailable, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Schedule on Google Calendar", fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = {
                                val res = buildResult(MentorConnectDelivery.GMAIL_INVITE)
                                onScheduled(res)
                                val body = MentorConnectEngine.buildGmailInviteBody(
                                    title = res.title,
                                    mentorName = res.mentorName,
                                    dateLabel = res.dateLabel,
                                    timeLabel = res.timeLabel,
                                    durationMinutes = res.durationMinutes,
                                    meetUrl = res.meetUrl,
                                    calendarUrl = res.calendarUrl,
                                    agendaChecklist = res.agendaChecklist
                                )
                                MentorConnectEngine.sendGmailInvite(
                                    context = context,
                                    recipientEmails = res.attendeeEmails,
                                    subject = "MentorConnect Google Meet: ${res.title}",
                                    body = body
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = extraColors.meetAccent),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("send_gmail_invite_button")
                        ) {
                            Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Send Invite via Gmail", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    val res = buildResult(MentorConnectDelivery.GOOGLE_CALENDAR)
                                    onScheduled(res)
                                    MentorConnectEngine.openUrlExternally(context, res.calendarUrl, "Could not open Google Calendar")
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = extraColors.calendarAccent),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("schedule_google_calendar_button")
                            ) {
                                Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Google Calendar", maxLines = 1, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }

                            Button(
                                onClick = {
                                    val res = buildResult(MentorConnectDelivery.GMAIL_INVITE)
                                    onScheduled(res)
                                    val body = MentorConnectEngine.buildGmailInviteBody(
                                        title = res.title,
                                        mentorName = res.mentorName,
                                        dateLabel = res.dateLabel,
                                        timeLabel = res.timeLabel,
                                        durationMinutes = res.durationMinutes,
                                        meetUrl = res.meetUrl,
                                        calendarUrl = res.calendarUrl,
                                        agendaChecklist = res.agendaChecklist
                                    )
                                    MentorConnectEngine.sendGmailInvite(
                                        context = context,
                                        recipientEmails = res.attendeeEmails,
                                        subject = "MentorConnect Google Meet: ${res.title}",
                                        body = body
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = extraColors.meetAccent),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("send_gmail_invite_button")
                            ) {
                                Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Send via Gmail", maxLines = 1, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            val res = buildResult(MentorConnectDelivery.SAVE_ONLY)
                            onScheduled(res)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("confirm_create_meet_button")
                    ) {
                        Text("Save & Publish Session to AskFaculty", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
