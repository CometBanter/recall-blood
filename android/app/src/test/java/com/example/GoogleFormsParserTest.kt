package com.example

import com.example.data.forms.FormHtmlParseResult
import com.example.data.forms.GoogleFormsHtmlParser
import com.example.data.forms.GoogleFormsJsonBuilder
import com.example.data.forms.GoogleFormsScoreParser
import com.example.data.forms.GoogleFormsUrlValidator
import com.example.data.model.ExtractedFormJson
import com.example.data.model.ExtractedQuestionJson
import com.example.data.model.QuestionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GoogleFormsParserTest {

    @Test
    fun `validates google forms and forms gle links`() {
        assertTrue(GoogleFormsUrlValidator.isValidGoogleFormUrl("https://docs.google.com/forms/d/e/1FAIpQLScTest/viewform"))
        assertTrue(GoogleFormsUrlValidator.isValidGoogleFormUrl("forms.gle/abc123XYZ"))
        assertFalse(GoogleFormsUrlValidator.isValidGoogleFormUrl("https://example.com/quiz"))
        assertFalse(GoogleFormsUrlValidator.isValidGoogleFormUrl("https://docs.google.com/spreadsheets/d/123"))
        assertEquals(
            "https://docs.google.com/forms/d/e/1FAIpQLScTest/formResponse",
            GoogleFormsUrlValidator.toFormResponseUrl("https://docs.google.com/forms/d/e/1FAIpQLScTest/viewform?usp=sf_link"),
        )
    }

    @Test
    fun `parses FB_PUBLIC_LOAD_DATA_ with nested brackets and choices`() {
        val sampleHtml = """
            <html>
              <head><title>Sample Quiz</title></head>
              <body>
                <form action="https://docs.google.com/forms/d/e/1FAIpQLScTest/formResponse">
                  <input type="hidden" name="fbzx" value="987654321">
                  <input type="hidden" name="fvv" value="1">
                  <input type="hidden" name="pageHistory" value="0">
                </form>
                <script>
                  var FB_PUBLIC_LOAD_DATA_ = [null,["Quiz description with [brackets]",[[101,"What is the capital of France?","Hint: Europe",2,[[55501,[["Berlin",null,null,null,0],["Paris",null,null,null,0],["Rome",null,null,null,0]],1,null,null,null,null,null,0]]],[102,"Select prime numbers",null,4,[[55502,[["2",null,null,null,0],["3",null,null,null,0],["4",null,null,null,0]],0]]],[103,"Short answer question",null,0,[[55503,null,1]]]],null,null,null,null,null,null,"Geography Quiz",null,[0,0,0,0,0,0,0]]];
                </script>
              </body>
            </html>
        """.trimIndent()

        val result = GoogleFormsHtmlParser.parseViewForm(
            html = sampleHtml,
            finalUrl = "https://docs.google.com/forms/d/e/1FAIpQLScTest/viewform",
        )

        assertTrue(result is FormHtmlParseResult.Success)
        val form = (result as FormHtmlParseResult.Success).form
        assertEquals("Geography Quiz", form.title)
        assertEquals("Quiz description with [brackets]", form.description)
        assertEquals("987654321", form.metadata.fbzx)
        assertEquals(3, form.fields.size)

        val q1 = form.fields[0]
        assertEquals(QuestionType.MULTIPLE_CHOICE, q1.type)
        assertEquals(55501L, q1.entryId)
        assertTrue(q1.required)
        assertEquals(listOf("Berlin", "Paris", "Rome"), q1.choices)

        val q2 = form.fields[1]
        assertEquals(QuestionType.CHECKBOXES, q2.type)
        assertFalse(q2.required)
        assertEquals(listOf("2", "3", "4"), q2.choices)

        val q3 = form.fields[2]
        assertEquals(QuestionType.SHORT_ANSWER, q3.type)
        assertTrue(q3.required)
    }

    @Test
    fun `detects sign-in redirect and closed form`() {
        val loginRes = GoogleFormsHtmlParser.parseViewForm(
            html = "<html><body>Sign in</body></html>",
            finalUrl = "https://accounts.google.com/v3/signin/identifier",
        )
        assertTrue(loginRes is FormHtmlParseResult.Failure)

        val closedRes = GoogleFormsHtmlParser.parseViewForm(
            html = "<html><body>The form Test is no longer accepting responses.</body></html>",
            finalUrl = "https://docs.google.com/forms/d/e/abc/closedform",
        )
        assertTrue(closedRes is FormHtmlParseResult.Failure)
    }

    @Test
    fun `extracts viewscore link and parses correct answers`() {
        val responseHtml = """
            <html><body>
              <div>Your response has been recorded.</div>
              <a href="https://docs.google.com/forms/d/e/1FAIpQLScTest/viewscore?viewscore=AE0zAgB123&amp;hl=en">View score</a>
            </body></html>
        """.trimIndent()

        val respParsed = GoogleFormsScoreParser.parseFormResponsePage(
            html = responseHtml,
            baseUrl = "https://docs.google.com/forms/d/e/1FAIpQLScTest/formResponse",
        )
        assertTrue(respParsed.submittedSuccessfully)
        assertEquals(
            "https://docs.google.com/forms/d/e/1FAIpQLScTest/viewscore?viewscore=AE0zAgB123&hl=en",
            respParsed.viewScoreUrl,
        )

        val viewFormHtml = """
            <html><script>
              var FB_PUBLIC_LOAD_DATA_ = [null,["Desc",[[1,"What is the capital of France?",null,2,[[101,[["Berlin"],["Paris"],["Rome"]],1]]],[2,"Select prime numbers",null,4,[[102,[["2"],["3"],["4"]],0]]]],null,null,null,null,null,null,"Geo"]];
            </script></html>
        """.trimIndent()
        val parsedForm = (GoogleFormsHtmlParser.parseViewForm(viewFormHtml, "https://docs.google.com/forms/d/e/test/viewform") as FormHtmlParseResult.Success).form

        val viewScoreHtml = """
            <html><body>
              <div>Total points 0/2</div>
              <div role="listitem">
                <div>What is the capital of France?</div>
                <div>0/1</div>
                <div>Berlin</div>
                <div>Paris</div>
                <div>Correct answer</div>
                <div>Paris</div>
                <div>Feedback</div>
                <div>Paris has been the capital since the 10th century.</div>
              </div>
              <div role="listitem">
                <div>Select prime numbers</div>
                <div>0/1</div>
                <div>Correct answers</div>
                <div>2</div>
                <div>3</div>
              </div>
            </body></html>
        """.trimIndent()

        val score = GoogleFormsScoreParser.parseViewScorePage(viewScoreHtml, parsedForm.fields)
        assertEquals("0 / 2", score.scoreSummary)
        assertEquals(listOf("Paris"), score.questionScores[0].explicitCorrectAnswers)
        assertEquals("Paris has been the capital since the 10th century.", score.questionScores[0].feedback)
        assertEquals(listOf("2", "3"), score.questionScores[1].explicitCorrectAnswers)
    }

    @Test
    fun `formats clean indented json with Moshi`() {
        val payload = ExtractedFormJson(
            title = "Geo Quiz",
            description = null,
            sourceUrl = "https://docs.google.com/forms/d/e/abc/viewform",
            extractedAt = "2026-12-28T16:45:00Z",
            junkAttemptSubmitted = true,
            answersReleased = true,
            scoreSummary = "0 / 1",
            statusMessage = "OK",
            totalQuestions = 1,
            answersFound = 1,
            questions = listOf(
                ExtractedQuestionJson(
                    index = 1,
                    entryId = "entry.101",
                    question = "Capital of France?",
                    type = "multiple_choice",
                    required = true,
                    choices = listOf("Berlin", "Paris"),
                    answers = listOf("Paris"),
                    answerStatus = "found",
                    answerSource = "viewscore_correct_answer",
                ),
            ),
        )

        val json = GoogleFormsJsonBuilder.toPrettyJson(payload)
        assertNotNull(json)
        assertTrue(json.contains("\"title\": \"Geo Quiz\""))
        assertTrue(json.contains("\"type\": \"multiple_choice\""))
        assertTrue(json.contains("\"answers\": [\n        \"Paris\"\n      ]"))
    }
}
