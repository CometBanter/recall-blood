package com.example.data.forms

import com.example.data.model.AnswerStatus
import com.example.data.model.ExtractedFormJson
import com.example.data.model.ExtractedQuestionJson
import com.example.data.model.QuestionType
import com.example.core.BloodCore

data class ParsedBlockIssue(
    val questionNumber: Int,
    val message: String,
)

data class QuestionBlockParseResult(
    val validQuestions: List<ExtractedQuestionJson>,
    val issues: List<ParsedBlockIssue>,
)

/**
 * Parses Recall's fast plain-text Q / A / X / W quiz format:
 *   Q: Question text
 *   A: Correct answer
 *   X: Wrong choice
 *   W: Optional explanation (why)
 */
object QuestionBlockParser {

    const val AI_PROMPT_TEMPLATE = """Convert these exam questions into Recall's plain-text quiz format.
For every question, output strictly these lines (no markdown, no bullets, no numbering):

Q: <question text>
A: <correct answer>
X: <wrong choice 1>
X: <wrong choice 2>
X: <wrong choice 3>
W: <short one-sentence explanation>

Rules:
- For True/False questions, put A: True or A: False and one X: with the opposite.
- Keep the exact original language of every question (including Arabic RTL if present).
- Separate questions with a blank line."""

    fun parse(raw: String): QuestionBlockParseResult {
        parseWithBlood(raw)?.let { return it }
        val lines = raw.lines()
        val valid = mutableListOf<ExtractedQuestionJson>()
        val issues = mutableListOf<ParsedBlockIssue>()

        var currentQ: String? = null
        val answers = mutableListOf<String>()
        val wrongs = mutableListOf<String>()
        var why: String? = null
        var seenCount = 0

        fun flushCurrent() {
            val qText = currentQ?.trim()?.takeIf { it.isNotEmpty() } ?: return
            seenCount++
            val cleanA = answers.map { it.trim() }.filter { it.isNotEmpty() }
            val cleanX = wrongs.map { it.trim() }.filter { it.isNotEmpty() }
            if (cleanA.isEmpty()) {
                issues.add(
                    ParsedBlockIssue(
                        questionNumber = seenCount,
                        message = "Question $seenCount has no A: line. Add the right answer, or delete the question.",
                    ),
                )
            } else if (cleanX.isEmpty()) {
                issues.add(
                    ParsedBlockIssue(
                        questionNumber = seenCount,
                        message = "Question $seenCount needs at least one X: wrong choice.",
                    ),
                )
            } else {
                val allChoices = (cleanA + cleanX).distinct()
                val isTrueFalse = allChoices.size == 2 &&
                    allChoices.any { it.equals("true", ignoreCase = true) || it == "صح" } &&
                    allChoices.any { it.equals("false", ignoreCase = true) || it == "خطأ" }
                valid.add(
                    ExtractedQuestionJson(
                        index = valid.size + 1,
                        entryId = "entry.manual_${System.currentTimeMillis()}_${valid.size + 1}",
                        question = qText,
                        type = if (isTrueFalse) QuestionType.MULTIPLE_CHOICE.jsonName else QuestionType.MULTIPLE_CHOICE.jsonName,
                        required = true,
                        choices = if (isTrueFalse) allChoices else allChoices,
                        answers = cleanA,
                        answerStatus = AnswerStatus.FOUND.jsonName,
                        answerSource = "manual",
                        feedback = why?.trim()?.takeIf { it.isNotEmpty() },
                    ),
                )
            }
            currentQ = null
            answers.clear()
            wrongs.clear()
            why = null
        }

        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue
            when {
                line.startsWith("Q:", ignoreCase = true) -> {
                    flushCurrent()
                    currentQ = line.substring(2).trim()
                }
                line.startsWith("A:", ignoreCase = true) -> {
                    answers.add(line.substring(2).trim())
                }
                line.startsWith("X:", ignoreCase = true) -> {
                    wrongs.add(line.substring(2).trim())
                }
                line.startsWith("W:", ignoreCase = true) -> {
                    val text = line.substring(2).trim()
                    why = if (why.isNullOrEmpty()) text else "$why $text"
                }
                currentQ != null && answers.isEmpty() && wrongs.isEmpty() -> {
                    currentQ = "$currentQ $line"
                }
            }
        }
        flushCurrent()

        return QuestionBlockParseResult(
            validQuestions = valid,
            issues = issues,
        )
    }

    /**
     * Parses the same Q/A/X/W format with the Blood core compiled into the APK.
     * Returns null when the native library is missing or misbehaves, so the
     * Kotlin path below stays the safety net.
     */
    private fun parseWithBlood(raw: String): QuestionBlockParseResult? {
        val json = BloodCore.parseBlocks(raw) ?: return null
        return try {
            val root = org.json.JSONObject(json)
            val questionsJson = root.getJSONArray("questions")
            val issuesJson = root.getJSONArray("issues")
            val valid = ArrayList<ExtractedQuestionJson>(questionsJson.length())
            for (i in 0 until questionsJson.length()) {
                val o = questionsJson.getJSONObject(i)
                val answers = o.getJSONArray("answers").toStringList()
                val wrong = o.getJSONArray("wrong").toStringList()
                val choices = (answers + wrong).distinct()
                valid.add(
                    ExtractedQuestionJson(
                        index = valid.size + 1,
                        entryId = "entry.manual_${System.currentTimeMillis()}_${valid.size + 1}",
                        question = o.getString("question"),
                        type = QuestionType.MULTIPLE_CHOICE.jsonName,
                        required = true,
                        choices = choices,
                        answers = answers,
                        answerStatus = AnswerStatus.FOUND.jsonName,
                        answerSource = "manual",
                        feedback = o.optString("why").takeIf { it.isNotEmpty() },
                    ),
                )
            }
            val issues = ArrayList<ParsedBlockIssue>(issuesJson.length())
            for (i in 0 until issuesJson.length()) {
                val o = issuesJson.getJSONObject(i)
                issues.add(ParsedBlockIssue(o.optInt("number", i + 1), o.getString("message")))
            }
            QuestionBlockParseResult(validQuestions = valid, issues = issues)
        } catch (t: Throwable) {
            null
        }
    }

    private fun org.json.JSONArray.toStringList(): List<String> {
        val out = ArrayList<String>(length())
        for (i in 0 until length()) {
            val v = optString(i, "")
            if (v.isNotEmpty()) out.add(v)
        }
        return out
    }

    fun buildExamFromQuestions(
        title: String,
        questions: List<ExtractedQuestionJson>,
        sourceLabel: String = "manual",
    ): ExtractedFormJson {
        val nowIso = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }.format(java.util.Date())
        val indexed = questions.mapIndexed { idx, q -> q.copy(index = idx + 1) }
        val found = indexed.count { it.answers.isNotEmpty() }
        return ExtractedFormJson(
            title = title.trim().ifEmpty { "Custom Exam" },
            description = "Created in Recall",
            sourceUrl = sourceLabel,
            extractedAt = nowIso,
            junkAttemptSubmitted = false,
            answersReleased = found > 0,
            scoreSummary = null,
            statusMessage = "$found of ${indexed.size} questions have answers saved.",
            totalQuestions = indexed.size,
            answersFound = found,
            questions = indexed,
        )
    }
}
