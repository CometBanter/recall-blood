package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "form_exports")
data class FormExportEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val sourceUrl: String,
    val suggestedFileName: String,
    val totalQuestions: Int,
    val answersFound: Int,
    val junkAttemptSubmitted: Boolean,
    val answersReleased: Boolean,
    val scoreSummary: String?,
    val statusMessage: String,
    val formattedJson: String,
    val extractedAtEpochMs: Long,
    val bestScorePct: Int? = null,
    val attemptCount: Int = 0,
    val lastAttemptEpochMs: Long? = null,
    val lastResumeIndex: Int = 0,
    val missedIndicesCsv: String = "",
)

@Entity(tableName = "quiz_attempts")
data class QuizAttemptEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val examId: Long,
    val examTitle: String,
    val scorePct: Int,
    val correctCount: Int,
    val totalGradable: Int,
    val wrongCount: Int,
    val elapsedSeconds: Int,
    val timestampEpochMs: Long,
)

@Entity(tableName = "hosted_devices")
data class HostedDeviceEntity(
    @PrimaryKey
    val deviceKey: String, // "${examId}_${deviceId}"
    val deviceId: String,
    val examId: Long,
    val examTitle: String,
    val displayName: String,
    val isRenamedByHost: Boolean = false,
    val deviceInfo: String,
    val ipAddress: String,
    val currentQuestion: Int,
    val totalQuestions: Int,
    val answeredCount: Int,
    val correctCount: Int,
    val wrongCount: Int,
    val totalGradable: Int,
    val scorePct: Int,
    val isFinished: Boolean,
    val startedAtEpochMs: Long,
    val lastSeenEpochMs: Long,
)

