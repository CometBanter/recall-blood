package com.example.data.model

import com.squareup.moshi.JsonClass

enum class QuestionType(val jsonName: String, val displayLabel: String) {
    SHORT_ANSWER("short_answer", "Short Answer"),
    PARAGRAPH("paragraph", "Paragraph"),
    MULTIPLE_CHOICE("multiple_choice", "Multiple Choice"),
    DROPDOWN("dropdown", "Dropdown"),
    CHECKBOXES("checkboxes", "Checkboxes"),
    LINEAR_SCALE("linear_scale", "Linear Scale"),
    MULTIPLE_CHOICE_GRID("multiple_choice_grid", "Choice Grid"),
    CHECKBOX_GRID("checkbox_grid", "Checkbox Grid"),
    DATE("date", "Date"),
    TIME("time", "Time"),
    FILE_UPLOAD("file_upload", "File Upload"),
    RATING("rating", "Rating"),
    UNKNOWN("unknown", "Question");

    companion object {
        fun fromGoogleTypeId(typeId: Int): QuestionType = when (typeId) {
            0 -> SHORT_ANSWER
            1 -> PARAGRAPH
            2 -> MULTIPLE_CHOICE
            3 -> DROPDOWN
            4 -> CHECKBOXES
            5 -> LINEAR_SCALE
            7 -> MULTIPLE_CHOICE_GRID
            9 -> DATE
            10 -> TIME
            13 -> FILE_UPLOAD
            18 -> RATING
            else -> UNKNOWN
        }
    }
}

enum class AnswerStatus(val jsonName: String) {
    FOUND("found"),
    NOT_RELEASED("not_released"),
    UNGRADED("ungraded"),
}

data class GridRow(
    val entryId: Long,
    val label: String,
    val columns: List<String>,
)

data class ParsedField(
    val itemId: Long,
    val entryId: Long,
    val title: String,
    val description: String?,
    val type: QuestionType,
    val required: Boolean,
    val choices: List<String>,
    val hasOtherOption: Boolean = false,
    val gridRows: List<GridRow> = emptyList(),
    val validationHint: String? = null,
    val isEmailField: Boolean = false,
    val isNumberField: Boolean = false,
    val isUrlField: Boolean = false,
    val isCheckboxGrid: Boolean = false,
    val pageIndex: Int = 0,
    val maxScale: Int = 5,
    val submittedValues: List<String> = emptyList(),
)

data class HiddenFormMetadata(
    val formActionUrl: String?,
    val fbzx: String?,
    val fvv: String = "1",
    val draftResponse: String = "[]",
    val pageHistory: String = "0",
    val requiresEmailCollection: Boolean = false,
)

data class ParsedFormStructure(
    val title: String,
    val description: String?,
    val canonicalUrl: String,
    val metadata: HiddenFormMetadata,
    val fields: List<ParsedField>,
    val totalPages: Int,
)

data class QuestionScoreInfo(
    val questionTitle: String,
    val pointsEarned: Double? = null,
    val pointsPossible: Double? = null,
    val explicitCorrectAnswers: List<String> = emptyList(),
    val feedback: String? = null,
    val isMarkedCorrect: Boolean = false,
)

data class ResponsePageParseResult(
    val submittedSuccessfully: Boolean,
    val viewScoreUrl: String?,
    val confirmationMessage: String?,
    val errorReason: String?,
)

data class ScorePageParseResult(
    val scoreSummary: String?,
    val questionScores: List<QuestionScoreInfo>,
)

@JsonClass(generateAdapter = true)
data class ExtractedQuestionJson(
    val index: Int,
    val entryId: String,
    val question: String,
    val description: String? = null,
    val type: String,
    val required: Boolean,
    val choices: List<String>,
    val answers: List<String>,
    val answerStatus: String,
    val answerSource: String? = null,
    val feedback: String? = null,
    val gridRows: List<String>? = null,
)

@JsonClass(generateAdapter = true)
data class ExtractedFormJson(
    val title: String,
    val description: String? = null,
    val sourceUrl: String,
    val extractedAt: String,
    val junkAttemptSubmitted: Boolean,
    val answersReleased: Boolean,
    val scoreSummary: String? = null,
    val statusMessage: String,
    val totalQuestions: Int,
    val answersFound: Int,
    val questions: List<ExtractedQuestionJson>,
)

data class ExtractedFormResult(
    val payload: ExtractedFormJson,
    val formattedJson: String,
    val suggestedFileName: String,
    val extractedAtEpochMs: Long,
)

enum class ExtractionStage(val label: String) {
    FETCHING_FORM("Fetching form structure…"),
    SUBMITTING_ATTEMPT("Submitting junk attempt…"),
    READING_SCORE("Checking View score page…"),
    BUILDING_JSON("Generating JSON file…"),
}

sealed interface ExtractionOutcome {
    data class Success(val result: ExtractedFormResult) : ExtractionOutcome
    data class Failure(val title: String, val message: String) : ExtractionOutcome
}

enum class QuizPhase {
    SETUP,
    IN_PROGRESS,
    SUMMARY,
}

data class QuizQuestionItem(
    val source: ExtractedQuestionJson,
    val displayChoices: List<String>,
    val userSelections: List<String> = emptyList(),
    val userTextAnswer: String = "",
    val isChecked: Boolean = false,
    val isCorrect: Boolean? = null,
    val isGradable: Boolean = false,
)

data class QuizSessionState(
    val phase: QuizPhase = QuizPhase.SETUP,
    val quizTitle: String = "",
    val shuffleQuestions: Boolean = true,
    val shuffleChoices: Boolean = true,
    val includeUngraded: Boolean = true,
    val items: List<QuizQuestionItem> = emptyList(),
    val currentIndex: Int = 0,
    val startedAtMs: Long = 0L,
    val finishedAtMs: Long = 0L,
) {
    val currentItem: QuizQuestionItem?
        get() = items.getOrNull(currentIndex)

    val gradableCount: Int
        get() = items.count { it.isGradable }

    val correctCount: Int
        get() = items.count { it.isChecked && it.isCorrect == true }

    val wrongCount: Int
        get() = items.count { it.isChecked && it.isGradable && it.isCorrect == false }

    val elapsedSeconds: Int
        get() = if (finishedAtMs > startedAtMs) {
            ((finishedAtMs - startedAtMs) / 1000L).toInt().coerceAtLeast(1)
        } else {
            0
        }
}

