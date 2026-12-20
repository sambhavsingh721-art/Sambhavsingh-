package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

// --- Founder Corner ---
@Keep
@IgnoreExtraProperties
data class FirestoreFounderProfile(
    @DocumentId val id: String = "",
    val name: String = "",
    val designation: String = "Co-Founder",
    val instagramHandle: String = "",
    val instagramUrl: String = "",
    val bio: String = "",
    val photoUrl: String? = null,
    val displayOrder: Int = 0,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class FounderProfileUi(
    val id: String,
    val name: String,
    val designation: String,
    val instagramHandle: String,
    val instagramUrl: String,
    val bio: String,
    val photoUrl: String? = null,
    val displayOrder: Int = 0
)

object DefaultFounders {
    val list = listOf(
        FounderProfileUi(
            id = "founder_1",
            name = "Co-Founder 1",
            designation = "Co-Founder, EduLift Verse",
            instagramHandle = "@thakur_sambhav_singh",
            instagramUrl = "https://www.instagram.com/thakur_sambhav_singh/",
            bio = "",
            photoUrl = null,
            displayOrder = 1
        ),
        FounderProfileUi(
            id = "founder_2",
            name = "Co-Founder 2",
            designation = "Co-Founder, EduLift Verse",
            instagramHandle = "@thakursuraj_5",
            instagramUrl = "https://www.instagram.com/thakursuraj_5/",
            bio = "",
            photoUrl = null,
            displayOrder = 2
        )
    )
}

// --- Official Announcements ---
enum class AnnouncementCategory(val label: String) {
    ANNOUNCEMENT("Announcement"),
    UPDATE("Educational Update"),
    FEATURE("New Feature")
}

@Keep
@IgnoreExtraProperties
data class FirestoreAnnouncement(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = AnnouncementCategory.ANNOUNCEMENT.name,
    val authorName: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

// --- Student Community ---
enum class CommunityCategory(val label: String) {
    DISCUSSION("Discussion"),
    CHAPTER("Chapter Talk"),
    DOUBT("Ask Doubt"),
    TIP("Study Tip"),
    ACHIEVEMENT("Achievement"),
    CHALLENGE("Weekly Challenge")
}

@Keep
@IgnoreExtraProperties
data class FirestoreCommunityPost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val authorRole: String = "STUDENT",
    val category: String = CommunityCategory.DISCUSSION.name,
    val subject: String = "",
    val chapter: String = "",
    val title: String = "",
    val body: String = "",
    val resourceUrl: String? = null,
    val replyCount: Int = 0,
    val reportedCount: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreCommunityReport(
    @DocumentId val id: String = "",
    val postId: String = "",
    val postTitle: String = "",
    val reporterUid: String = "",
    val reason: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null
)

// --- Daily Quiz Challenge ---
@Keep
@IgnoreExtraProperties
data class FirestoreDailyQuizEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val dateKey: String = "",
    val score: Int = 0,
    val totalQuestions: Int = 10,
    val scorePercent: Int = 0,
    val timeTakenSeconds: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null
)
