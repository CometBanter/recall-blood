package com.example

import com.example.data.forms.FormHtmlParseResult
import com.example.data.forms.FormSafetyChecker
import com.example.data.forms.GoogleFormsHtmlParser
import com.example.data.forms.GoogleFormsScoreParser
import com.example.data.forms.QuestionBlockParser
import com.example.ui.components.BidiHelper
import com.example.data.model.HiddenFormMetadata
import com.example.data.model.ParsedField
import com.example.data.model.ParsedFormStructure
import com.example.data.model.QuestionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecallFeaturesTest {

    @Test
    fun parseQuestionBlocks_handlesValidAndMissingLines() {
        val raw = """
            Q: A 2 kg block slides down a frictionless 30 degree incline. Acceleration?
            A: 4.9 m/s^2
            X: 8.5 m/s^2
            X: 9.8 m/s^2
            W: Only g sin 30 acts along the slope.

            Q: Momentum is conserved in every collision.
            A: True
            X: False
            W: Holds for isolated systems.

            Q: Missing answer question
            X: Choice one

            Q: Missing wrong choice question
            A: Only right
        """.trimIndent()

        val result = QuestionBlockParser.parse(raw)
        assertEquals(2, result.validQuestions.size)
        assertEquals(2, result.issues.size)
        assertEquals("4.9 m/s^2", result.validQuestions[0].answers.first())
        assertEquals(3, result.validQuestions[0].choices.size)
        assertEquals("Only g sin 30 acts along the slope.", result.validQuestions[0].feedback)
        assertTrue(result.issues[0].message.contains("no A: line"))
        assertTrue(result.issues[1].message.contains("at least one X:"))
    }

    @Test
    fun parseQuestionBlocks_supportsArabicTrueFalse() {
        val raw = """
            Q: الزخم الكلي محفوظ في كل تصادم معزول.
            A: صح
            X: خطأ
            W: قانون حفظ الزخم.
        """.trimIndent()

        val result = QuestionBlockParser.parse(raw)
        assertEquals(1, result.validQuestions.size)
        assertEquals(0, result.issues.size)
        assertEquals("صح", result.validQuestions[0].answers.first())
        assertTrue(result.validQuestions[0].choices.contains("خطأ"))
    }

    @Test
    fun safetyChecker_passesCleanPracticeForm() {
        val form = ParsedFormStructure(
            title = "Physics Practice",
            description = null,
            canonicalUrl = "https://docs.google.com/forms/d/e/test/viewform",
            metadata = HiddenFormMetadata(
                formActionUrl = "https://docs.google.com/forms/d/e/test/formResponse",
                fbzx = "123",
                requiresEmailCollection = false,
            ),
            fields = listOf(
                ParsedField(
                    itemId = 1,
                    entryId = 1001,
                    title = "What is 2 + 2?",
                    description = null,
                    type = QuestionType.MULTIPLE_CHOICE,
                    required = true,
                    choices = listOf("3", "4", "5"),
                ),
            ),
            totalPages = 1,
        )

        val report = FormSafetyChecker.evaluate(form, "<html><body>Quiz practice</body></html>")
        assertTrue(report.isSafeToAutoLearn)
        assertEquals(5, report.passedCount)
    }

    @Test
    fun safetyChecker_blocksEmailLimitOrIdentityField() {
        val form = ParsedFormStructure(
            title = "Midterm Exam",
            description = null,
            canonicalUrl = "https://docs.google.com/forms/d/e/exam/viewform",
            metadata = HiddenFormMetadata(
                formActionUrl = "https://docs.google.com/forms/d/e/exam/formResponse",
                fbzx = "123",
                requiresEmailCollection = true,
            ),
            fields = listOf(
                ParsedField(
                    itemId = 1,
                    entryId = 1001,
                    title = "Full Name",
                    description = null,
                    type = QuestionType.SHORT_ANSWER,
                    required = true,
                    choices = emptyList(),
                ),
            ),
            totalPages = 1,
        )

        val report = FormSafetyChecker.evaluate(form, "<html><body>Limit to 1 response</body></html>")
        assertFalse(report.isSafeToAutoLearn)
        assertFalse(report.rules.first { it.id == "no_email" }.passed)
        assertFalse(report.rules.first { it.id == "multi_response" }.passed)
        assertFalse(report.rules.first { it.id == "no_identity" }.passed)
    }

    @Test
    fun safetyChecker_blocksArabicRequiredNameField() {
        val form = ParsedFormStructure(
            title = "اختبار",
            description = null,
            canonicalUrl = "https://docs.google.com/forms/d/e/ar/viewform",
            metadata = HiddenFormMetadata(
                formActionUrl = "https://docs.google.com/forms/d/e/ar/formResponse",
                fbzx = "1",
                requiresEmailCollection = false,
            ),
            fields = listOf(
                ParsedField(
                    itemId = 1,
                    entryId = 2001,
                    title = "الاسم الرباعي",
                    description = null,
                    type = QuestionType.SHORT_ANSWER,
                    required = true,
                    choices = emptyList(),
                ),
            ),
            totalPages = 1,
        )

        val report = FormSafetyChecker.evaluate(form, "<html></html>")
        assertFalse(report.isSafeToAutoLearn)
        assertFalse(report.rules.first { it.id == "no_identity" }.passed)
    }

    @Test
    fun parseFormResponseAndViewScore_supportsArabicAndHexEscapes() {
        val responseHtml = """
            <html><body>
              <div>تم تسجيل ردك.</div>
              <script>
                var link = "https:\/\/docs.google.com\/forms\/d\/e\/1FAIpQLArTest\/viewscore?viewscore\x3dAE0zAgB999\x26usp\x3dsubmit";
              </script>
            </body></html>
        """.trimIndent()

        val resp = GoogleFormsScoreParser.parseFormResponsePage(
            html = responseHtml,
            baseUrl = "https://docs.google.com/forms/d/e/1FAIpQLArTest/formResponse",
        )
        assertTrue(resp.submittedSuccessfully)
        assertEquals(
            "https://docs.google.com/forms/d/e/1FAIpQLArTest/viewscore?viewscore=AE0zAgB999&usp=submit",
            resp.viewScoreUrl,
        )

        val viewFormHtml = """
            <html><script>
              var FB_PUBLIC_LOAD_DATA_ = [null,["وصف",[[1,"ما هي عاصمة مصر؟",null,2,[[301,[["الإسكندرية"],["القاهرة"],["الأقصر"]],1]]]],null,null,null,null,null,null,"اختبار جغرافيا"]];
            </script></html>
        """.trimIndent()
        val parsedForm = (GoogleFormsHtmlParser.parseViewForm(viewFormHtml, "https://docs.google.com/forms/d/e/1FAIpQLArTest/viewform") as FormHtmlParseResult.Success).form

        val viewScoreHtml = """
            <html><body>
              <div>إجمالي النقاط 0/1</div>
              <div role="listitem">
                <div>ما هي عاصمة مصر؟</div>
                <div>0/1</div>
                <div>الإسكندرية</div>
                <div>القاهرة</div>
                <div>الإجابة الصحيحة</div>
                <div>القاهرة</div>
                <div>الملاحظات</div>
                <div>القاهرة هي عاصمة مصر.</div>
              </div>
            </body></html>
        """.trimIndent()

        val score = GoogleFormsScoreParser.parseViewScorePage(viewScoreHtml, parsedForm.fields)
        assertEquals("0 / 1", score.scoreSummary)
        assertEquals(listOf("القاهرة"), score.questionScores[0].explicitCorrectAnswers)
        assertEquals("القاهرة هي عاصمة مصر.", score.questionScores[0].feedback)
    }

    @Test
    fun bidiHelper_detectsRtlArabicMixedAndLetters() {
        assertTrue(BidiHelper.isRtlText("ما هي عاصمة مصر؟"))
        assertTrue(BidiHelper.isRtlText("2 كجم تنزلق بتسارع g = 9.8"))
        assertFalse(BidiHelper.isRtlText("A 2 kg block slides down a 30° incline."))
        assertFalse(BidiHelper.isRtlText("4.9 m/s²"))
        assertEquals("أ", BidiHelper.arabicChoiceLetter(0))
        assertEquals("ب", BidiHelper.arabicChoiceLetter(1))
        assertEquals("ج", BidiHelper.arabicChoiceLetter(2))
        assertEquals("د", BidiHelper.arabicChoiceLetter(3))
    }

    @Test
    fun parseFormResponsePage_unescapesAmpAndMatchesSingleQuoteDataHrefAndRelative() {
        val htmlAmp = """
            <html><body>
              Your response has been recorded.
              <a href="https://docs.google.com/forms/d/e/1FAIpQLTest/viewscore?viewscore=ABC123&amp;usp=submit">View score</a>
            </body></html>
        """.trimIndent()
        val resAmp = GoogleFormsScoreParser.parseFormResponsePage(
            html = htmlAmp,
            baseUrl = "https://docs.google.com/forms/d/e/1FAIpQLTest/formResponse",
        )
        assertTrue(resAmp.submittedSuccessfully)
        assertEquals(
            "https://docs.google.com/forms/d/e/1FAIpQLTest/viewscore?viewscore=ABC123&usp=submit",
            resAmp.viewScoreUrl,
        )

        val htmlDataHref = """
            <html><body>
              <div role="button" data-href='/forms/d/e/1FAIpQLRel/viewscore?viewscore=REL99&#38;hl=ar'>عرض النتيجة</div>
            </body></html>
        """.trimIndent()
        val resRel = GoogleFormsScoreParser.parseFormResponsePage(
            html = htmlDataHref,
            baseUrl = "https://docs.google.com/forms/d/e/1FAIpQLRel/formResponse",
        )
        assertEquals(
            "https://docs.google.com/forms/d/e/1FAIpQLRel/viewscore?viewscore=REL99&hl=ar",
            resRel.viewScoreUrl,
        )
    }

    @Test
    fun parseViewScoreTextOrHtml_readsRenderedPlainTextEnglishAndArabic() {
        val enFormHtml = """
            <html><script>
              var FB_PUBLIC_LOAD_DATA_ = [null,["d",[[1,"What is the unit of force?",null,2,[[101,[["Joule"],["Newton"],["Watt"]],1]]]],null,null,null,null,null,null,"Physics"]];
            </script></html>
        """.trimIndent()
        val enFields = (GoogleFormsHtmlParser.parseViewForm(enFormHtml, "https://docs.google.com/forms/d/e/en/viewform") as FormHtmlParseResult.Success).form.fields
        val enText = """
            Total points 0/1
            What is the unit of force?
            0/1
            Joule
            Newton
            Watt
            Right answer
            Newton
            Feedback
            Force is measured in Newtons.
        """.trimIndent()
        val enParsed = GoogleFormsScoreParser.parseViewScoreTextOrHtml("", enText, enFields)
        assertEquals("0 / 1", enParsed.scoreSummary)
        assertEquals(listOf("Newton"), enParsed.questionScores[0].explicitCorrectAnswers)
        assertEquals("Force is measured in Newtons.", enParsed.questionScores[0].feedback)

        val arFormHtml = """
            <html><script>
              var FB_PUBLIC_LOAD_DATA_ = [null,["وصف",[[2,"ما هو رمز الماء الكيميائي؟",null,2,[[201,[["H2O"],["CO2"],["O2"]],1]]]],null,null,null,null,null,null,"كيمياء"]];
            </script></html>
        """.trimIndent()
        val arFields = (GoogleFormsHtmlParser.parseViewForm(arFormHtml, "https://docs.google.com/forms/d/e/ar2/viewform") as FormHtmlParseResult.Success).form.fields
        val arText = """
            إجمالي النقاط ٠/١
            ما هو رمز الماء الكيميائي؟
            ٠/١
            CO2
            إجابة صحيحة
            H2O
            عرض النتيجة
        """.trimIndent()
        val arParsed = GoogleFormsScoreParser.parseViewScoreTextOrHtml("", arText, arFields)
        assertEquals("0 / 1", arParsed.scoreSummary)
        assertEquals(listOf("H2O"), arParsed.questionScores[0].explicitCorrectAnswers)
    }
}

