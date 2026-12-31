package com.example

import com.example.data.forms.GoogleFormsJsonBuilder
import com.example.data.forms.QuizEngine
import com.example.data.model.ExtractedFormJson
import com.example.data.model.ExtractedQuestionJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuizAndImportTest {

    private fun sampleForm(): ExtractedFormJson = ExtractedFormJson(
        title = "History Practice",
        description = "Offline quiz",
        sourceUrl = "https://docs.google.com/forms/d/e/sample/viewform",
        extractedAt = "2026-12-28T16:45:00Z",
        junkAttemptSubmitted = true,
        answersReleased = true,
        scoreSummary = "0 / 3",
        statusMessage = "OK",
        totalQuestions = 4,
        answersFound = 3,
        questions = listOf(
            ExtractedQuestionJson(
                index = 1,
                entryId = "entry.1",
                question = "Capital of France?",
                type = "multiple_choice",
                required = true,
                choices = listOf("Berlin", "Paris", "Rome"),
                answers = listOf("Paris"),
                answerStatus = "found",
            ),
            ExtractedQuestionJson(
                index = 2,
                entryId = "entry.2",
                question = "Pick prime numbers",
                type = "checkboxes",
                required = true,
                choices = listOf("2", "3", "4"),
                answers = listOf("2", "3"),
                answerStatus = "found",
            ),
            ExtractedQuestionJson(
                index = 3,
                entryId = "entry.3",
                question = "Water chemical formula?",
                type = "short_answer",
                required = true,
                choices = emptyList(),
                answers = listOf("H2O"),
                answerStatus = "found",
            ),
            ExtractedQuestionJson(
                index = 4,
                entryId = "entry.4",
                question = "Missing answer question",
                type = "multiple_choice",
                required = false,
                choices = listOf("Alpha", "Beta"),
                answers = emptyList(),
                answerStatus = "not_released",
            ),
        ),
    )

    @Test
    fun `json export and import round-trip preserves all fields`() {
        val original = sampleForm()
        val json = GoogleFormsJsonBuilder.toPrettyJson(original)
        val imported = GoogleFormsJsonBuilder.fromJson(json)
        assertTrue(imported.isSuccess)
        val loaded = imported.getOrThrow()
        assertEquals("History Practice", loaded.title)
        assertEquals(4, loaded.totalQuestions)
        assertEquals(3, loaded.answersFound)
        assertEquals(listOf("2", "3"), loaded.questions[1].answers)
    }

    @Test
    fun `json importer rejects malformed or empty json`() {
        assertTrue(GoogleFormsJsonBuilder.fromJson("").isFailure)
        assertTrue(GoogleFormsJsonBuilder.fromJson("{not valid json").isFailure)
        assertTrue(GoogleFormsJsonBuilder.fromJson("""{"title":"Empty","questions":[]}""").isFailure)
    }

    @Test
    fun `manual answers update payload counts and status`() {
        val form = sampleForm()
        val updated = QuizEngine.applyManualAnswers(
            payload = form,
            questionIndex = 4,
            newAnswers = listOf("Beta"),
        )
        assertEquals(4, updated.answersFound)
        assertEquals("found", updated.questions[3].answerStatus)
        assertEquals("manual", updated.questions[3].answerSource)
        assertEquals(listOf("Beta"), updated.questions[3].answers)

        val cleared = QuizEngine.applyManualAnswers(updated, questionIndex = 4, newAnswers = emptyList())
        assertEquals(3, cleared.answersFound)
        assertEquals("not_released", cleared.questions[3].answerStatus)
    }

    @Test
    fun `quiz engine grades mcq, checkboxes, short answer, and ungraded accurately`() {
        val items = QuizEngine.buildQuizItems(
            form = sampleForm(),
            shuffleQuestions = false,
            shuffleChoices = false,
            includeUngraded = true,
        )
        assertEquals(4, items.size)

        // MCQ
        assertTrue(QuizEngine.evaluateAnswer(items[0].copy(userSelections = listOf("Paris"))) == true)
        assertFalse(QuizEngine.evaluateAnswer(items[0].copy(userSelections = listOf("Berlin"))) == true)

        // Multi-select checkboxes (order-independent)
        assertTrue(QuizEngine.evaluateAnswer(items[1].copy(userSelections = listOf("3", "2"))) == true)
        assertFalse(QuizEngine.evaluateAnswer(items[1].copy(userSelections = listOf("2"))) == true)

        // Short answer (case & whitespace tolerant)
        assertTrue(QuizEngine.evaluateAnswer(items[2].copy(userTextAnswer = "  h2o ")) == true)
        assertFalse(QuizEngine.evaluateAnswer(items[2].copy(userTextAnswer = "CO2")) == true)

        // Ungraded item returns null
        assertNull(QuizEngine.evaluateAnswer(items[3]))
    }

    @Test
    fun `quiz engine respects includeUngraded false`() {
        val items = QuizEngine.buildQuizItems(
            form = sampleForm(),
            shuffleQuestions = false,
            shuffleChoices = false,
            includeUngraded = false,
        )
        assertEquals(3, items.size)
        assertTrue(items.all { it.isGradable })
    }
}
