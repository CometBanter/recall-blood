package com.example.data.forms

import com.example.data.model.AnswerStatus
import com.example.data.model.ExtractedFormJson
import com.example.data.model.ExtractedQuestionJson
import com.example.data.model.QuestionType
import com.example.data.model.QuizQuestionItem

object QuizEngine {

    fun isGradable(question: ExtractedQuestionJson): Boolean {
        return question.answers.any { it.isNotBlank() }
    }

    fun isMultiSelect(question: ExtractedQuestionJson): Boolean {
        return question.type == QuestionType.CHECKBOXES.jsonName ||
            question.type == QuestionType.CHECKBOX_GRID.jsonName ||
            (question.choices.isNotEmpty() && question.answers.size > 1)
    }

    fun isChoiceBased(question: ExtractedQuestionJson): Boolean {
        return question.choices.isNotEmpty() &&
            question.type != QuestionType.SHORT_ANSWER.jsonName &&
            question.type != QuestionType.PARAGRAPH.jsonName &&
            question.type != QuestionType.DATE.jsonName &&
            question.type != QuestionType.TIME.jsonName
    }

    fun buildQuizItems(
        form: ExtractedFormJson,
        shuffleQuestions: Boolean,
        shuffleChoices: Boolean,
        includeUngraded: Boolean,
        onlyIndices: Set<Int>? = null,
    ): List<QuizQuestionItem> {
        val base = form.questions.filter { q ->
            val matchesSubset = onlyIndices == null || q.index in onlyIndices
            val matchesGrade = includeUngraded || isGradable(q)
            matchesSubset && matchesGrade
        }
        val ordered = if (shuffleQuestions) base.shuffled() else base
        return ordered.map { q ->
            val canShuffleChoices = shuffleChoices &&
                q.choices.size > 1 &&
                q.type != QuestionType.LINEAR_SCALE.jsonName &&
                q.type != QuestionType.RATING.jsonName
            QuizQuestionItem(
                source = q,
                displayChoices = if (canShuffleChoices) q.choices.shuffled() else q.choices,
                isGradable = isGradable(q),
            )
        }
    }

    fun evaluateAnswer(item: QuizQuestionItem): Boolean? {
        if (!item.isGradable) return null
        val expected = item.source.answers
            .map { normalize(it) }
            .filter { it.isNotEmpty() }
            .toSet()
        if (expected.isEmpty()) return null

        return if (isChoiceBased(item.source)) {
            val picked = item.userSelections
                .map { normalize(it) }
                .filter { it.isNotEmpty() }
                .toSet()
            picked == expected
        } else {
            val typed = normalize(item.userTextAnswer)
            if (typed.isEmpty()) return false
            // Accept exact match against any listed valid short-answer key
            typed in expected
        }
    }

    fun hasUserProvidedInput(item: QuizQuestionItem): Boolean {
        return if (isChoiceBased(item.source)) {
            item.userSelections.isNotEmpty()
        } else {
            item.userTextAnswer.isNotBlank()
        }
    }

    fun applyManualAnswers(
        payload: ExtractedFormJson,
        questionIndex: Int,
        newAnswers: List<String>,
    ): ExtractedFormJson {
        val cleaned = newAnswers.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        val updatedQuestions = payload.questions.map { q ->
            if (q.index != questionIndex) {
                q
            } else if (cleaned.isNotEmpty()) {
                q.copy(
                    answers = cleaned,
                    answerStatus = AnswerStatus.FOUND.jsonName,
                    answerSource = "manual",
                )
            } else {
                q.copy(
                    answers = emptyList(),
                    answerStatus = AnswerStatus.NOT_RELEASED.jsonName,
                    answerSource = null,
                )
            }
        }
        val foundCount = updatedQuestions.count {
            it.answerStatus == AnswerStatus.FOUND.jsonName && it.answers.isNotEmpty()
        }
        val statusMsg = when {
            foundCount == updatedQuestions.size && updatedQuestions.isNotEmpty() ->
                "All $foundCount answers ready for offline practice."
            foundCount > 0 ->
                "$foundCount of ${updatedQuestions.size} questions have answers saved."
            else ->
                "No answers saved yet. Tap any question to add one manually."
        }
        return payload.copy(
            questions = updatedQuestions,
            answersFound = foundCount,
            totalQuestions = updatedQuestions.size,
            statusMessage = statusMsg,
        )
    }

    private fun normalize(value: String): String {
        return value
            .trim()
            .replace(Regex("""\s+"""), " ")
            .lowercase()
    }
}
