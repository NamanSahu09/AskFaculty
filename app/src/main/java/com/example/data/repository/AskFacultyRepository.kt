package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.model.Doubt
import com.example.data.model.MentorBooking
import com.example.data.model.MentorProfile
import com.example.data.model.OnlineClass
import com.example.data.model.StudyRecommendation
import com.example.data.model.UserProfile
import com.example.data.model.UserProgress
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class AskFacultyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    // Convenience constructor reading custom database ID
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    companion object {
        private const val TAG = "AskFacultyRepo"
    }

    private fun requireUserId(): String {
        return auth.currentUser?.uid ?: error("User must be authenticated to perform Firestore operations")
    }

    // --- User Profile ---

    suspend fun getUserProfile(userId: String): UserProfile? {
        return try {
            val doc = db.collection("users").document(userId).get().await()
            doc.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching profile for $userId", e)
            null
        }
    }

    suspend fun saveUserProfile(profile: UserProfile) {
        val uid = requireUserId()
        val data = mapOf(
            "email" to profile.email,
            "displayName" to profile.displayName,
            "role" to profile.role,
            "background" to profile.background,
            "bio" to profile.bio,
            "avatarUrl" to profile.avatarUrl,
            "learningGoal" to profile.learningGoal,
            "collegeOrOrg" to profile.collegeOrOrg,
            "createdAt" to FieldValue.serverTimestamp()
        )
        db.collection("users").document(uid).set(data).await()
    }

    // --- Doubts Flow & Interactive Actions ---

    fun observeDoubts(): Flow<List<Doubt>> = callbackFlow {
        val listener = db.collection("doubts")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Listen failed on doubts", error)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val list = snapshot.toObjects(
                        Doubt::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    trySend(list)
                }
            }
        awaitClose { listener.remove() }
    }

    suspend fun postDoubt(
        subject: String,
        topic: String,
        questionText: String,
        codeSnippet: String,
        backgroundTag: String,
        aiSolution: String = ""
    ): String {
        val uid = requireUserId()
        val user = auth.currentUser
        val doubtData = mapOf(
            "studentId" to uid,
            "studentName" to (user?.displayName ?: "Student"),
            "studentEmail" to (user?.email ?: ""),
            "studentAvatar" to (user?.photoUrl?.toString() ?: ""),
            "subject" to subject,
            "topic" to topic,
            "questionText" to questionText,
            "codeSnippet" to codeSnippet,
            "status" to if (aiSolution.isNotBlank()) "answered" else "open",
            "backgroundTag" to backgroundTag,
            "aiAnswer" to aiSolution,
            "facultyAnswer" to "",
            "facultyName" to "",
            "facultyRole" to "",
            "upvotes" to 0L,
            "upvotedBy" to emptyList<String>(),
            "bookmarkedBy" to emptyList<String>(),
            "scheduledMeetUrl" to "",
            "scheduledMeetTime" to "",
            "scheduledCalendarUrl" to "",
            "scheduledMentorName" to "",
            "createdAt" to FieldValue.serverTimestamp()
        )

        val docRef = db.collection("doubts").add(doubtData).await()
        incrementUserDoubtsAsked(uid)
        return docRef.id
    }

    suspend fun toggleDoubtUpvote(doubtId: String, currentlyUpvoted: Boolean) {
        val uid = requireUserId()
        if (doubtId.isBlank()) return
        val updates = if (currentlyUpvoted) {
            mapOf(
                "upvotes" to FieldValue.increment(-1),
                "upvotedBy" to FieldValue.arrayRemove(uid)
            )
        } else {
            mapOf(
                "upvotes" to FieldValue.increment(1),
                "upvotedBy" to FieldValue.arrayUnion(uid)
            )
        }
        db.collection("doubts").document(doubtId).update(updates).await()
    }

    suspend fun toggleDoubtBookmark(doubtId: String, currentlyBookmarked: Boolean) {
        val uid = requireUserId()
        if (doubtId.isBlank()) return
        val op = if (currentlyBookmarked) FieldValue.arrayRemove(uid) else FieldValue.arrayUnion(uid)
        db.collection("doubts").document(doubtId).update("bookmarkedBy", op).await()
    }

    suspend fun attachMentorConnectSessionToDoubt(
        doubtId: String,
        meetUrl: String,
        meetTime: String,
        calendarUrl: String,
        mentorName: String
    ) {
        requireUserId()
        if (doubtId.isBlank()) return
        db.collection("doubts").document(doubtId).update(
            mapOf(
                "scheduledMeetUrl" to meetUrl,
                "scheduledMeetTime" to meetTime,
                "scheduledCalendarUrl" to calendarUrl,
                "scheduledMentorName" to mentorName
            )
        ).await()
    }

    suspend fun answerDoubtByFaculty(
        doubtId: String,
        facultyAnswer: String,
        facultyName: String,
        facultyRole: String
    ) {
        requireUserId()
        db.collection("doubts").document(doubtId).update(
            mapOf(
                "facultyAnswer" to facultyAnswer,
                "facultyName" to facultyName,
                "facultyRole" to facultyRole,
                "status" to "answered"
            )
        ).await()
    }

    suspend fun resolveDoubt(doubtId: String) {
        val uid = requireUserId()
        db.collection("doubts").document(doubtId).update("status", "resolved").await()
        incrementUserDoubtsResolved(uid)
    }

    // --- Online Classes & MentorConnect Google Meet Sessions ---

    fun observeOnlineClasses(): Flow<List<OnlineClass>> = callbackFlow {
        val listener = db.collection("classes")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Listen failed on classes", error)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val list = snapshot.toObjects(
                        OnlineClass::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    trySend(list)
                }
            }
        awaitClose { listener.remove() }
    }

    suspend fun scheduleClass(onlineClass: OnlineClass): String {
        val uid = requireUserId()
        val classData = mapOf(
            "title" to onlineClass.title,
            "subject" to onlineClass.subject,
            "mentorName" to onlineClass.mentorName,
            "mentorId" to uid,
            "mentorEmail" to onlineClass.mentorEmail,
            "mentorTitle" to onlineClass.mentorTitle,
            "meetUrl" to onlineClass.meetUrl,
            "calendarUrl" to onlineClass.calendarUrl,
            "scheduledDate" to onlineClass.scheduledDate,
            "scheduledTime" to onlineClass.scheduledTime,
            "durationMinutes" to onlineClass.durationMinutes,
            "category" to onlineClass.category,
            "sessionMode" to onlineClass.sessionMode,
            "isFree" to onlineClass.isFree,
            "priceInr" to onlineClass.priceInr,
            "status" to onlineClass.status,
            "linkedDoubtId" to onlineClass.linkedDoubtId,
            "attendeeEmails" to onlineClass.attendeeEmails,
            "agendaChecklist" to onlineClass.agendaChecklist,
            "registeredStudentIds" to listOf(uid),
            "createdAt" to FieldValue.serverTimestamp()
        )
        val doc = db.collection("classes").add(classData).await()
        if (onlineClass.linkedDoubtId.isNotBlank()) {
            attachMentorConnectSessionToDoubt(
                doubtId = onlineClass.linkedDoubtId,
                meetUrl = onlineClass.meetUrl,
                meetTime = "${onlineClass.scheduledDate}, ${onlineClass.scheduledTime}",
                calendarUrl = onlineClass.calendarUrl,
                mentorName = onlineClass.mentorName
            )
        }
        return doc.id
    }

    suspend fun registerForClass(classId: String) {
        val uid = requireUserId()
        db.collection("classes").document(classId).update(
            "registeredStudentIds", FieldValue.arrayUnion(uid)
        ).await()
        incrementUserSessionsAttended(uid)
    }

    // --- Bookings & Razorpay Payments ---

    fun observeBookings(): Flow<List<MentorBooking>> = callbackFlow {
        val listener = db.collection("bookings")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Listen failed on bookings", error)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val list = snapshot.toObjects(
                        MentorBooking::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    trySend(list)
                }
            }
        awaitClose { listener.remove() }
    }

    suspend fun createMentorBooking(booking: MentorBooking): String {
        val uid = requireUserId()
        val user = auth.currentUser
        val bookingData = mapOf(
            "studentId" to uid,
            "studentName" to (user?.displayName ?: "Student"),
            "mentorId" to booking.mentorId,
            "mentorName" to booking.mentorName,
            "mentorRole" to booking.mentorRole,
            "sessionTopic" to booking.sessionTopic,
            "amountInr" to booking.amountInr,
            "paymentStatus" to "paid",
            "razorpayPaymentId" to booking.razorpayPaymentId,
            "meetUrl" to booking.meetUrl,
            "sessionDate" to booking.sessionDate,
            "timeSlot" to booking.timeSlot,
            "createdAt" to FieldValue.serverTimestamp()
        )
        val doc = db.collection("bookings").add(bookingData).await()
        incrementUserSessionsAttended(uid)
        return doc.id
    }

    // --- Study Recommendations ---

    fun observeRecommendations(userId: String): Flow<List<StudyRecommendation>> = callbackFlow {
        val listener = db.collection("recommendations")
            .whereEqualTo("userId", userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Listen failed on recommendations", error)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val list = snapshot.toObjects(
                        StudyRecommendation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    trySend(list)
                }
            }
        awaitClose { listener.remove() }
    }

    suspend fun toggleRecommendationCompleted(recId: String, completed: Boolean) {
        requireUserId()
        db.collection("recommendations").document(recId).update("isCompleted", completed).await()
    }

    suspend fun seedInitialRecommendationsIfEmpty(userId: String, isTech: Boolean) {
        try {
            val existing = db.collection("recommendations")
                .whereEqualTo("userId", userId)
                .limit(1)
                .get()
                .await()

            if (existing.isEmpty) {
                val defaultItems = if (isTech) listOf(
                    Triple("Mastering Graph Algorithms (BFS/DFS)", "Computer Science", "beginner"),
                    Triple("Kotlin Coroutines & Flow in Android", "App Development", "intermediate"),
                    Triple("System Design: Designing URL Shortener", "System Architecture", "advanced"),
                    Triple("SQL Query Optimization & Indexing", "Database Systems", "intermediate")
                ) else listOf(
                    Triple("Business Analytics & Excel Pivot Models", "Management", "beginner"),
                    Triple("Figma Design Systems & Accessibility", "UI/UX Design", "beginner"),
                    Triple("Project Management with Agile & Scrum", "Business", "intermediate"),
                    Triple("Data Storytelling & Executive Pitching", "Communication", "intermediate")
                )

                for ((title, subject, level) in defaultItems) {
                    val data = mapOf(
                        "userId" to userId,
                        "title" to title,
                        "subject" to subject,
                        "level" to level,
                        "description" to "Recommended based on your academic path and recent post-class queries.",
                        "targetTrack" to if (isTech) "tech" else "non-tech",
                        "actionUrl" to "https://meet.google.com/new",
                        "estimatedMinutes" to 30L,
                        "isCompleted" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                    db.collection("recommendations").add(data).await()
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed seeding recommendations", e)
        }
    }

    // --- Progress Records ---

    fun observeProgress(userId: String): Flow<UserProgress?> = callbackFlow {
        val listener = db.collection("progress").document(userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Listen failed on progress", error)
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    val progress = snapshot.toObject(
                        UserProgress::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    trySend(progress)
                } else {
                    trySend(null)
                }
            }
        awaitClose { listener.remove() }
    }

    suspend fun getOrCreateProgress(userId: String): UserProgress {
        val doc = db.collection("progress").document(userId).get().await()
        if (doc.exists()) {
            return doc.toObject(UserProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: UserProgress(userId = userId)
        }
        val initial = UserProgress(
            userId = userId,
            doubtsAsked = 3L,
            doubtsResolved = 2L,
            sessionsAttended = 1L,
            studyStreakDays = 4L,
            techProficiencyPercent = 65L,
            conceptsMastered = 8L
        )
        val data = mapOf(
            "userId" to userId,
            "doubtsAsked" to initial.doubtsAsked,
            "doubtsResolved" to initial.doubtsResolved,
            "sessionsAttended" to initial.sessionsAttended,
            "studyStreakDays" to initial.studyStreakDays,
            "techProficiencyPercent" to initial.techProficiencyPercent,
            "conceptsMastered" to initial.conceptsMastered,
            "lastActiveDate" to "Today",
            "lastUpdated" to FieldValue.serverTimestamp()
        )
        db.collection("progress").document(userId).set(data).await()
        return initial
    }

    private suspend fun incrementUserDoubtsAsked(userId: String) {
        try {
            db.collection("progress").document(userId).update(
                "doubtsAsked", FieldValue.increment(1),
                "lastUpdated", FieldValue.serverTimestamp()
            ).await()
        } catch (e: Exception) {
            getOrCreateProgress(userId)
        }
    }

    private suspend fun incrementUserDoubtsResolved(userId: String) {
        try {
            db.collection("progress").document(userId).update(
                "doubtsResolved", FieldValue.increment(1),
                "techProficiencyPercent", FieldValue.increment(3),
                "lastUpdated", FieldValue.serverTimestamp()
            ).await()
        } catch (e: Exception) {
            getOrCreateProgress(userId)
        }
    }

    private suspend fun incrementUserSessionsAttended(userId: String) {
        try {
            db.collection("progress").document(userId).update(
                "sessionsAttended", FieldValue.increment(1),
                "techProficiencyPercent", FieldValue.increment(5),
                "lastUpdated", FieldValue.serverTimestamp()
            ).await()
        } catch (e: Exception) {
            getOrCreateProgress(userId)
        }
    }

    // --- Curated Mentors Directory ---

    fun getCuratedMentors(): List<MentorProfile> {
        return listOf(
            MentorProfile(
                id = "mentor_1",
                name = "Dr. Ananya Roy",
                email = "ananya.roy.faculty@gmail.com",
                designation = "Associate Professor & AI Lead",
                organization = "Dept. of Computer Science",
                background = "Tech",
                rating = 4.9,
                reviewsCount = 142,
                hourlyRateInr = 499L,
                subjects = listOf("Algorithms", "Computer Science", "Machine Learning", "System Design"),
                bio = "12+ years teaching university students. Passionate about breaking down difficult algorithmic proofs into simple mental models.",
                meetLink = "https://meet.google.com/new"
            ),
            MentorProfile(
                id = "mentor_2",
                name = "Prof. Rajesh Sharma",
                email = "rajesh.sharma.mentor@gmail.com",
                designation = "Senior Lecturer & Architect",
                organization = "School of Software Engineering",
                background = "Tech",
                rating = 4.8,
                reviewsCount = 98,
                hourlyRateInr = 599L,
                subjects = listOf("Android", "Kotlin", "Jetpack Compose", "Cloud Architecture"),
                bio = "Google Developer Expert in Android. Loves helping students transition from junior to confident software engineers.",
                meetLink = "https://meet.google.com/new"
            ),
            MentorProfile(
                id = "mentor_3",
                name = "Priya Nambiar",
                email = "priya.nambiar.design@gmail.com",
                designation = "Lead Product Designer & Mentor",
                organization = "Human-Computer Interaction Lab",
                background = "Non-Tech",
                rating = 4.9,
                reviewsCount = 115,
                hourlyRateInr = 449L,
                subjects = listOf("UI/UX", "Design Thinking", "Figma Prototyping", "Product Design"),
                bio = "Dedicated to mentoring non-tech students in creating intuitive user experiences and design portfolios.",
                meetLink = "https://meet.google.com/new"
            ),
            MentorProfile(
                id = "mentor_4",
                name = "Vikram Sen",
                email = "vikram.sen.analytics@gmail.com",
                designation = "Head of Business Analytics",
                organization = "Center for Management Studies",
                background = "Non-Tech",
                rating = 4.7,
                reviewsCount = 84,
                hourlyRateInr = 399L,
                subjects = listOf("Business", "Data Storytelling", "Product Strategy", "Financial Modeling"),
                bio = "Specializes in helping engineering & commerce students grasp data-driven decision making without math fear.",
                meetLink = "https://meet.google.com/new"
            )
        )
    }

    suspend fun seedInitialClassesIfEmpty() {
        try {
            val existing = db.collection("classes").limit(1).get().await()
            if (existing.isEmpty) {
                val sampleClasses = listOf(
                    OnlineClass(
                        title = "Post-Class Doubt Room: Dynamic Programming & Recursion",
                        subject = "Algorithms",
                        mentorName = "Dr. Ananya Roy",
                        mentorEmail = "ananya.roy.faculty@gmail.com",
                        mentorTitle = "Associate Professor",
                        meetUrl = "https://meet.google.com/new",
                        scheduledDate = "Today",
                        scheduledTime = "6:30 PM IST",
                        durationMinutes = 45L,
                        category = "Doubt Clearing",
                        sessionMode = "Group Doubt Room",
                        isFree = true,
                        priceInr = 0L,
                        status = "live"
                    ),
                    OnlineClass(
                        title = "Masterclass: State Hoisting & Jetpack Compose Architecture",
                        subject = "Android",
                        mentorName = "Prof. Rajesh Sharma",
                        mentorEmail = "rajesh.sharma.mentor@gmail.com",
                        mentorTitle = "Senior Lecturer",
                        meetUrl = "https://meet.google.com/new",
                        scheduledDate = "Tomorrow",
                        scheduledTime = "5:00 PM IST",
                        durationMinutes = 60L,
                        category = "Masterclass",
                        sessionMode = "Live Coding",
                        isFree = false,
                        priceInr = 199L,
                        status = "scheduled"
                    ),
                    OnlineClass(
                        title = "Design Critique & Portfolio Review for Beginners",
                        subject = "UI/UX",
                        mentorName = "Priya Nambiar",
                        mentorEmail = "priya.nambiar.design@gmail.com",
                        mentorTitle = "Lead Designer",
                        meetUrl = "https://meet.google.com/new",
                        scheduledDate = "Saturday",
                        scheduledTime = "4:00 PM IST",
                        durationMinutes = 60L,
                        category = "Career Mentorship",
                        sessionMode = "MentorConnect 1:1",
                        isFree = true,
                        priceInr = 0L,
                        status = "scheduled"
                    )
                )

                for (item in sampleClasses) {
                    val data = mapOf(
                        "title" to item.title,
                        "subject" to item.subject,
                        "mentorName" to item.mentorName,
                        "mentorEmail" to item.mentorEmail,
                        "mentorTitle" to item.mentorTitle,
                        "mentorId" to "seed_mentor",
                        "meetUrl" to item.meetUrl,
                        "calendarUrl" to "",
                        "scheduledDate" to item.scheduledDate,
                        "scheduledTime" to item.scheduledTime,
                        "durationMinutes" to item.durationMinutes,
                        "category" to item.category,
                        "sessionMode" to item.sessionMode,
                        "isFree" to item.isFree,
                        "priceInr" to item.priceInr,
                        "status" to item.status,
                        "linkedDoubtId" to "",
                        "attendeeEmails" to listOf(item.mentorEmail),
                        "agendaChecklist" to emptyList<String>(),
                        "registeredStudentIds" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                    db.collection("classes").add(data).await()
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Error seeding classes", e)
        }
    }
}
