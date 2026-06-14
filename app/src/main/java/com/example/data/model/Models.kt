package com.example.data.model

import java.util.UUID

data class Student(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val chessRating: Int,
    val chessLevel: String, // Beginner, Intermediate, Advanced, Grandmaster Prep
    val platformId: String, // e.g. "chess_star_2026"
    val isDeleted: Boolean = false
)

data class Schedule(
    val id: String = UUID.randomUUID().toString(),
    val batchName: String,
    val coachName: String,
    val startTime: String,
    val endTime: String,
    val status: String // "LIVE", "UPCOMING", "COMPLETED", "CANCELLED"
)

data class Assignment(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String,
    val dueDate: String,
    val status: String = "PENDING", // "PENDING", "SUBMITTED"
    val submissionLink: String = "",
    val submissionTimestamp: Long = 0L
)

data class Message(
    val id: String = UUID.randomUUID().toString(),
    val senderName: String,
    val senderRole: String, // "STUDENT", "COACH", "PARENT"
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val status: String = "SENT" // "SENDING", "SENT", "READ"
)

data class ChatTypingIndicator(
    val userName: String,
    val isTyping: Boolean
)

data class Poll(
    val id: String = UUID.randomUUID().toString(),
    val question: String,
    val options: List<String>,
    val votes: Map<Int, Int> = emptyMap(), // optionIndex -> voteCount
    val userVotedIndex: Int? = null,
    val totalVotes: Int = votes.values.sum()
)

data class AttendanceRecord(
    val studentId: String,
    val date: String, // YYYY-MM-DD
    val status: String // "PRESENT", "ABSENT", "LATE"
)

data class PaymentPlan(
    val type: String, // "Monthly", "Quarterly", "Annual"
    val amount: Double,
    val durationMonths: Int,
    val description: String
)

data class PaymentHistory(
    val id: String = UUID.randomUUID().toString(),
    val studentId: String,
    val studentName: String,
    val planType: String,
    val amount: Double,
    val paymentDate: String,
    val status: String // "SUCCESS", "PENDING"
)

data class TrialBooking(
    val id: String = UUID.randomUUID().toString(),
    val parentName: String,
    val studentName: String,
    val contactNumber: String,
    val preferredDate: String,
    val notes: String
)

data class Tournament(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val date: String,
    val ratingCategory: String,
    val prizePool: String,
    val platform: String // "Lichess", "Chess.com", "ICA Arena"
)

data class RatingHistoryPoint(
    val label: String, // e.g. "Jan", "Feb" or "T1", "T2"
    val rating: Int
)

data class StudentPerformanceAnalytics(
    val studentId: String,
    val puzzlesSolved: Int,
    val winRate: Float, // e.g. 0.68f (68%)
    val gamesPlayed: Int,
    val accuracy: Float, // e.g. 78.5%
    val tacticalStrength: String, // e.g. "Sicilian Defense, King's Indian"
    val areasOfImprovement: String, // e.g. "Rook endgames, time pressure management"
    val attendanceRate: Float // e.g. 0.92f (92%)
)

data class ScheduleAlertNotification(
    val scheduleId: String,
    val batchName: String,
    val coachName: String,
    val startTime: String,
    val alertTime: String
)

