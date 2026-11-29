package com.example.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = "student", // "student", "faculty", "mentor"
    val background: String = "tech", // "tech", "non-tech", "foundations"
    val bio: String = "",
    val avatarUrl: String = "",
    val learningGoal: String = "Crack System Design & Placements",
    val collegeOrOrg: String = "Tech Institute",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class Doubt(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val studentEmail: String = "",
    val studentAvatar: String = "",
    val subject: String = "Computer Science",
    val topic: String = "",
    val questionText: String = "",
    val codeSnippet: String = "",
    val status: String = "open", // "open", "answered", "resolved"
    val backgroundTag: String = "Tech", // "Tech", "Non-Tech", "General"
    val aiAnswer: String = "",
    val facultyAnswer: String = "",
    val facultyName: String = "",
    val facultyRole: String = "",
    val upvotes: Long = 0L,
    val upvotedBy: List<String> = emptyList(),
    val bookmarkedBy: List<String> = emptyList(),
    val scheduledMeetUrl: String = "",
    val scheduledMeetTime: String = "",
    val scheduledCalendarUrl: String = "",
    val scheduledMentorName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class OnlineClass(
    @DocumentId val id: String = "",
    val title: String = "",
    val subject: String = "",
    val mentorName: String = "",
    val mentorId: String = "",
    val mentorEmail: String = "",
    val mentorTitle: String = "Senior Faculty",
    val meetUrl: String = "https://meet.google.com/new",
    val calendarUrl: String = "",
    val scheduledDate: String = "Today",
    val scheduledTime: String = "7:00 PM IST",
    val durationMinutes: Long = 30L,
    val category: String = "Doubt Clearing", // "Doubt Clearing", "Masterclass", "Live Coding", "Career Mentorship"
    val sessionMode: String = "MentorConnect 1:1", // "MentorConnect 1:1", "Quick Doubt Sprint", "Group Doubt Room"
    val isFree: Boolean = true,
    val priceInr: Long = 0L,
    val status: String = "scheduled", // "scheduled", "live", "completed"
    val linkedDoubtId: String = "",
    val attendeeEmails: List<String> = emptyList(),
    val agendaChecklist: List<String> = emptyList(),
    val registeredStudentIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class MentorBooking(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val mentorId: String = "",
    val mentorName: String = "",
    val mentorRole: String = "",
    val sessionTopic: String = "",
    val amountInr: Long = 499L,
    val paymentStatus: String = "paid", // "paid", "pending", "refunded"
    val razorpayPaymentId: String = "",
    val meetUrl: String = "",
    val sessionDate: String = "",
    val timeSlot: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class StudyRecommendation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subject: String = "",
    val level: String = "beginner", // "beginner", "intermediate", "advanced"
    val description: String = "",
    val targetTrack: String = "tech", // "tech", "non-tech", "all"
    val actionUrl: String = "",
    val estimatedMinutes: Long = 20L,
    val isCompleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@IgnoreExtraProperties
data class UserProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val doubtsAsked: Long = 0L,
    val doubtsResolved: Long = 0L,
    val sessionsAttended: Long = 0L,
    val studyStreakDays: Long = 1L,
    val techProficiencyPercent: Long = 45L,
    val conceptsMastered: Long = 12L,
    val lastActiveDate: String = "Today",
    @ServerTimestamp val lastUpdated: Timestamp? = null
)

// UI Domain models
data class MentorProfile(
    val id: String,
    val name: String,
    val email: String,
    val designation: String,
    val organization: String,
    val background: String, // "Tech" or "Non-Tech"
    val rating: Double,
    val reviewsCount: Int,
    val hourlyRateInr: Long,
    val subjects: List<String>,
    val bio: String,
    val meetLink: String
)

data class ChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val sender: MessageSender,
    val text: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val isLowLatency: Boolean = false
)

enum class MessageSender {
    USER,
    ASSISTANT,
    SYSTEM
}
