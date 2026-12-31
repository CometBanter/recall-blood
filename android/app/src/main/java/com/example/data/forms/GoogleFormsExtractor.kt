package com.example.data.forms

import com.example.data.model.AnswerStatus
import com.example.data.model.ExtractedFormJson
import com.example.data.model.ExtractedFormResult
import com.example.data.model.ExtractedQuestionJson
import com.example.data.model.ExtractionOutcome
import com.example.data.model.ExtractionStage
import com.example.data.model.ParsedField
import com.example.data.model.ParsedFormStructure
import com.example.data.model.QuestionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

data class FetchedFormBundle(
    val form: ParsedFormStructure,
    val rawHtml: String,
    val safetyReport: FormSafetyReport,
    val sessionCookies: List<Cookie> = emptyList(),
)

sealed interface FormFetchOutcome {
    data class Success(val bundle: FetchedFormBundle) : FormFetchOutcome
    data class Failure(val title: String, val message: String) : FormFetchOutcome
}

data class LearnedLiveItem(
    val questionNumber: Int,
    val title: String,
    val badge: String,
)

data class ScorePageContext(
    val viewScoreUrl: String? = null,
    val confirmationHtml: String? = null,
    val formResponseUrl: String? = null,
    val cookies: List<Cookie> = emptyList(),
)

class GoogleFormsExtractor(
    private val baseClient: OkHttpClient = defaultHttpClient(),
) {

    /**
     * Step 1 (Read-only): Fetches the Google Form HTML, parses all questions & choices,
     * and runs the 5-rule safety check without submitting anything.
     */
    suspend fun fetchFormReadOnly(rawUrl: String): FormFetchOutcome = withContext(Dispatchers.IO) {
        val normalizedUrl = GoogleFormsUrlValidator.normalizeInput(rawUrl)
        if (!GoogleFormsUrlValidator.isValidGoogleFormUrl(normalizedUrl)) {
            return@withContext FormFetchOutcome.Failure(
                title = "Invalid link",
                message = "Please paste a valid docs.google.com/forms/... or forms.gle/... URL.",
            )
        }

        val sessionCookies = InMemoryCookieJar()
        val client = baseClient.newBuilder().cookieJar(sessionCookies).build()

        val formResponse = try {
            val req = Request.Builder()
                .url(normalizedUrl)
                .header("User-Agent", DESKTOP_USER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "en-US,en;q=0.9")
                .get()
                .build()
            client.newCall(req).execute()
        } catch (e: IOException) {
            return@withContext FormFetchOutcome.Failure(
                title = "Network error",
                message = "Could not reach Google Forms. Check your connection and try again.",
            )
        } catch (_: IllegalArgumentException) {
            return@withContext FormFetchOutcome.Failure(
                title = "Invalid URL",
                message = "That link could not be parsed as a valid web address.",
            )
        }

        val formHtml: String
        val finalFormUrl: String
        formResponse.use { resp ->
            finalFormUrl = resp.request.url.toString()
            if (!resp.isSuccessful && resp.code !in 300..399) {
                return@withContext FormFetchOutcome.Failure(
                    title = "Could not open form (${resp.code})",
                    message = "Google returned HTTP ${resp.code}. Make sure the form is public.",
                )
            }
            formHtml = resp.body?.string().orEmpty()
        }

        val parsedResult = GoogleFormsHtmlParser.parseViewForm(formHtml, finalFormUrl)
        val form = when (parsedResult) {
            is FormHtmlParseResult.Failure -> {
                return@withContext FormFetchOutcome.Failure(
                    title = parsedResult.title,
                    message = parsedResult.message,
                )
            }
            is FormHtmlParseResult.Success -> parsedResult.form
        }

        if (form.fields.isEmpty()) {
            return@withContext FormFetchOutcome.Failure(
                title = "No questions found",
                message = "This form appears to have no extractable question fields.",
            )
        }

        val safety = FormSafetyChecker.evaluate(form, formHtml)
        FormFetchOutcome.Success(
            FetchedFormBundle(
                form = form,
                rawHtml = formHtml,
                safetyReport = safety,
                sessionCookies = sessionCookies.allCookies(),
            ),
        )
    }

    /**
     * Converts a read-only parsed form into an ExtractedFormResult (0 answers yet),
     * ready for manual key entry or pasting a results page.
     */
    fun buildStructureOnlyResult(form: ParsedFormStructure): ExtractedFormResult {
        val questionJsonList = form.fields.mapIndexed { idx, field ->
            ExtractedQuestionJson(
                index = idx + 1,
                entryId = "entry.${field.entryId}",
                question = field.title,
                description = field.description,
                type = field.type.jsonName,
                required = field.required,
                choices = field.choices,
                answers = emptyList(),
                answerStatus = AnswerStatus.NOT_RELEASED.jsonName,
                answerSource = null,
                feedback = null,
                gridRows = field.gridRows.takeIf { it.isNotEmpty() }?.map { it.label },
            )
        }
        return wrapResult(
            form = form,
            questions = questionJsonList,
            junkSubmitted = false,
            answersReleased = false,
            scoreSummary = null,
            statusMessage = "Read ${questionJsonList.size} questions. Ready to add answers.",
        )
    }

    /**
     * Parses a results/viewscore HTML page (and optional rendered innerText from WebView)
     * and merges discovered answers into a fresh ExtractedFormResult.
     */
    fun applyPastedResultsPage(
        form: ParsedFormStructure,
        pastedHtml: String,
        plainText: String = "",
        junkSubmitted: Boolean = false,
    ): ExtractedFormResult {
        val fields = form.fields
        val scoreParsed = GoogleFormsScoreParser.parseViewScoreTextOrHtml(pastedHtml, plainText, fields)
        var answersFoundCount = 0
        val questions = fields.mapIndexed { idx, field ->
            val info = scoreParsed.questionScores.getOrNull(idx)
            val explicit = info?.explicitCorrectAnswers.orEmpty()
            val resolved = when {
                explicit.isNotEmpty() -> explicit
                info?.isMarkedCorrect == true && field.submittedValues.isNotEmpty() -> field.submittedValues
                else -> emptyList()
            }
            if (resolved.isNotEmpty()) {
                answersFoundCount++
                ExtractedQuestionJson(
                    index = idx + 1,
                    entryId = "entry.${field.entryId}",
                    question = field.title,
                    description = field.description,
                    type = field.type.jsonName,
                    required = field.required,
                    choices = field.choices,
                    answers = resolved,
                    answerStatus = AnswerStatus.FOUND.jsonName,
                    answerSource = if (explicit.isNotEmpty()) "viewscore_correct_answer" else "junk_attempt_scored_correct",
                    feedback = info?.feedback,
                    gridRows = field.gridRows.takeIf { it.isNotEmpty() }?.map { it.label },
                )
            } else {
                ExtractedQuestionJson(
                    index = idx + 1,
                    entryId = "entry.${field.entryId}",
                    question = field.title,
                    description = field.description,
                    type = field.type.jsonName,
                    required = field.required,
                    choices = field.choices,
                    answers = emptyList(),
                    answerStatus = AnswerStatus.NOT_RELEASED.jsonName,
                    answerSource = null,
                    feedback = info?.feedback,
                    gridRows = field.gridRows.takeIf { it.isNotEmpty() }?.map { it.label },
                )
            }
        }
        return wrapResult(
            form = form,
            questions = questions,
            junkSubmitted = junkSubmitted,
            answersReleased = answersFoundCount > 0 || scoreParsed.scoreSummary != null,
            scoreSummary = scoreParsed.scoreSummary,
            statusMessage = if (answersFoundCount > 0) {
                "Read $answersFoundCount answer${if (answersFoundCount == 1) "" else "s"} from the score page."
            } else {
                "Could not detect explicit Correct answer blocks. You can tap any question to set it manually."
            },
        )
    }

    /**
     * Submits one anonymous Guest attempt on an already-fetched form and reads its View score page.
     */
    suspend fun submitAndLearnFromBundle(
        bundle: FetchedFormBundle,
        fallbackEmail: String = "guest@example.com",
        onScoreContextReady: (ScorePageContext) -> Unit = {},
        onStageChange: (ExtractionStage, Int, Int, List<LearnedLiveItem>) -> Unit = { _, _, _, _ -> },
    ): ExtractedFormResult = withContext(Dispatchers.IO) {
        val form = bundle.form
        val sessionCookies = InMemoryCookieJar(bundle.sessionCookies)
        val client = baseClient.newBuilder().cookieJar(sessionCookies).build()

        val fieldsWithJunk = form.fields.map { field ->
            field.copy(submittedValues = buildJunkValues(field, fallbackEmail))
        }

        val total = fieldsWithJunk.size
        var junkSubmitted = false
        var answersReleased = false
        var scoreSummary: String? = null
        var submitNote: String? = null
        val scoreMap = mutableMapOf<Int, com.example.data.model.QuestionScoreInfo>()
        val liveFeed = mutableListOf<LearnedLiveItem>()

        onStageChange(ExtractionStage.SUBMITTING_ATTEMPT, 0, total, emptyList())
        val responseUrl = GoogleFormsUrlValidator.toFormResponseUrl(
            formUrl = form.canonicalUrl,
            formActionOverride = form.metadata.formActionUrl,
        )
        val postBody = buildFormResponseBody(form, fieldsWithJunk, fallbackEmail, useMinimalMeta = false)
        try {
            val firstResult = executeFormPost(client, responseUrl, form.canonicalUrl, postBody)

            val confirmedResult = if (!firstResult.submitted && firstResult.httpCode in listOf(400, 403, 500)) {
                val retryBody = buildFormResponseBody(form, fieldsWithJunk, fallbackEmail, useMinimalMeta = true)
                executeFormPost(client, responseUrl, form.canonicalUrl, retryBody)
            } else {
                firstResult
            }

            junkSubmitted = confirmedResult.submitted
            submitNote = if (!confirmedResult.submitted && confirmedResult.httpCode >= 400 && confirmedResult.note.isNullOrBlank()) {
                "Google returned HTTP ${confirmedResult.httpCode} when submitting the attempt."
            } else if (!confirmedResult.submitted && confirmedResult.httpCode >= 400) {
                "${confirmedResult.note} (HTTP ${confirmedResult.httpCode})"
            } else {
                confirmedResult.note
            }

            val rawViewScoreUrl = confirmedResult.viewScoreUrl?.let { GoogleFormsScoreParser.unescapeUrl(it) }
            if (confirmedResult.submitted || rawViewScoreUrl != null) {
                onScoreContextReady(
                    ScorePageContext(
                        viewScoreUrl = rawViewScoreUrl,
                        confirmationHtml = confirmedResult.rawHtml.takeIf { it.isNotBlank() },
                        formResponseUrl = confirmedResult.finalUrl,
                        cookies = sessionCookies.allCookies(),
                    ),
                )
            }

            if (rawViewScoreUrl != null) {
                onStageChange(ExtractionStage.READING_SCORE, 0, total, emptyList())
                // Try the exact signed viewscore URL first; fall back to &hl=en only if 0 answers found
                val urlsToTry = listOf(rawViewScoreUrl, ensureEnglishHl(rawViewScoreUrl)).distinct()
                for (candidateUrl in urlsToTry) {
                    val scoreReq = Request.Builder()
                        .url(candidateUrl)
                        .header("User-Agent", DESKTOP_USER_AGENT)
                        .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                        .header("Accept-Language", "en-US,en;q=0.9")
                        .header("Referer", confirmedResult.finalUrl)
                        .get()
                        .build()
                    val matchedInPass = try {
                        client.newCall(scoreReq).execute().use { scoreResp ->
                            if (!scoreResp.isSuccessful) {
                                0
                            } else {
                                val scoreHtml = scoreResp.body?.string().orEmpty()
                                val scoreParsed = GoogleFormsScoreParser.parseViewScorePage(
                                    html = scoreHtml,
                                    fields = fieldsWithJunk,
                                )
                                scoreSummary = scoreSummary ?: scoreParsed.scoreSummary
                                var matchedSoFar = 0
                                scoreMap.clear()
                                liveFeed.clear()
                                scoreParsed.questionScores.forEachIndexed { idx, info ->
                                    scoreMap[idx] = info
                                    val firstAns = info.explicitCorrectAnswers.firstOrNull()
                                        ?: if (info.isMarkedCorrect) fieldsWithJunk[idx].submittedValues.firstOrNull() else null
                                    if (firstAns != null) {
                                        matchedSoFar++
                                        liveFeed.add(
                                            0,
                                            LearnedLiveItem(
                                                questionNumber = idx + 1,
                                                title = fieldsWithJunk[idx].title,
                                                badge = firstAns.take(12),
                                            ),
                                        )
                                    }
                                }
                                matchedSoFar
                            }
                        }
                    } catch (_: IOException) {
                        0
                    }
                    if (matchedInPass > 0) {
                        answersReleased = true
                        onStageChange(
                            ExtractionStage.BUILDING_JSON,
                            matchedInPass,
                            total,
                            liveFeed.take(4),
                        )
                        break
                    }
                }
                if (scoreSummary != null) {
                    answersReleased = true
                }
            }
        } catch (_: IOException) {
            submitNote = "Submitted check failed due to a network error. Questions are still saved."
        }

        var answersFoundCount = 0
        val questionJsonList = fieldsWithJunk.mapIndexed { idx, field ->
            val scoreInfo = scoreMap[idx]
            val explicit = scoreInfo?.explicitCorrectAnswers.orEmpty()
            val resolvedAnswers: List<String>
            val status: AnswerStatus
            val source: String?
            when {
                explicit.isNotEmpty() -> {
                    resolvedAnswers = explicit
                    status = AnswerStatus.FOUND
                    source = "viewscore_correct_answer"
                    answersFoundCount++
                }
                scoreInfo?.isMarkedCorrect == true && field.submittedValues.isNotEmpty() -> {
                    resolvedAnswers = field.submittedValues
                    status = AnswerStatus.FOUND
                    source = "junk_attempt_scored_correct"
                    answersFoundCount++
                }
                answersReleased && scoreInfo?.pointsPossible != null && scoreInfo.pointsPossible == 0.0 -> {
                    resolvedAnswers = emptyList()
                    status = AnswerStatus.UNGRADED
                    source = null
                }
                else -> {
                    resolvedAnswers = emptyList()
                    status = AnswerStatus.NOT_RELEASED
                    source = null
                }
            }

            ExtractedQuestionJson(
                index = idx + 1,
                entryId = "entry.${field.entryId}",
                question = field.title,
                description = field.description,
                type = field.type.jsonName,
                required = field.required,
                choices = field.choices,
                answers = resolvedAnswers,
                answerStatus = status.jsonName,
                answerSource = source,
                feedback = scoreInfo?.feedback,
                gridRows = field.gridRows.takeIf { it.isNotEmpty() }?.map { it.label },
            )
        }

        val statusMessage = when {
            answersFoundCount > 0 ->
                "Learned $answersFoundCount of ${questionJsonList.size} answers from the results page."
            junkSubmitted ->
                "Attempt submitted, but this form didn't release answers right away. Tap any question to set it."
            !submitNote.isNullOrBlank() ->
                "Saved ${questionJsonList.size} questions. $submitNote"
            else ->
                "Saved ${questionJsonList.size} questions (answers unavailable)."
        }

        wrapResult(
            form = form,
            questions = questionJsonList,
            junkSubmitted = junkSubmitted,
            answersReleased = answersReleased,
            scoreSummary = scoreSummary,
            statusMessage = statusMessage,
        )
    }

    suspend fun extract(
        rawUrl: String,
        submitJunkAttempt: Boolean,
        fallbackEmail: String = "guest@example.com",
        onStageChange: (ExtractionStage) -> Unit = {},
    ): ExtractionOutcome {
        onStageChange(ExtractionStage.FETCHING_FORM)
        val fetched = when (val outcome = fetchFormReadOnly(rawUrl)) {
            is FormFetchOutcome.Failure -> return ExtractionOutcome.Failure(outcome.title, outcome.message)
            is FormFetchOutcome.Success -> outcome.bundle
        }
        return if (submitJunkAttempt) {
            ExtractionOutcome.Success(
                submitAndLearnFromBundle(fetched, fallbackEmail) { stage, _, _, _ ->
                    onStageChange(stage)
                },
            )
        } else {
            ExtractionOutcome.Success(buildStructureOnlyResult(fetched.form))
        }
    }

    private fun wrapResult(
        form: ParsedFormStructure,
        questions: List<ExtractedQuestionJson>,
        junkSubmitted: Boolean,
        answersReleased: Boolean,
        scoreSummary: String?,
        statusMessage: String,
    ): ExtractedFormResult {
        val nowEpoch = System.currentTimeMillis()
        val isoTimestamp = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date(nowEpoch))
        val found = questions.count { it.answers.isNotEmpty() }
        val payload = ExtractedFormJson(
            title = form.title,
            description = form.description,
            sourceUrl = form.canonicalUrl,
            extractedAt = isoTimestamp,
            junkAttemptSubmitted = junkSubmitted,
            answersReleased = answersReleased,
            scoreSummary = scoreSummary,
            statusMessage = statusMessage,
            totalQuestions = questions.size,
            answersFound = found,
            questions = questions,
        )
        return ExtractedFormResult(
            payload = payload,
            formattedJson = GoogleFormsJsonBuilder.toPrettyJson(payload),
            suggestedFileName = GoogleFormsUrlValidator.sanitizeFileName(form.title),
            extractedAtEpochMs = nowEpoch,
        )
    }

    internal fun buildJunkValues(field: ParsedField, fallbackEmail: String): List<String> {
        val safeEmail = fallbackEmail.trim().ifEmpty { "guest@example.com" }
        return when (field.type) {
            QuestionType.MULTIPLE_CHOICE,
            QuestionType.DROPDOWN,
            QuestionType.LINEAR_SCALE,
            QuestionType.RATING,
            QuestionType.CHECKBOXES,
            -> {
                val firstChoice = field.choices.firstOrNull()
                when {
                    firstChoice != null -> listOf(firstChoice)
                    field.hasOtherOption -> listOf("__other_option__")
                    else -> listOf("1")
                }
            }
            QuestionType.SHORT_ANSWER -> {
                when {
                    field.isEmailField -> listOf(safeEmail)
                    field.isNumberField -> listOf("1")
                    field.isUrlField -> listOf("https://example.com")
                    else -> listOf("test")
                }
            }
            QuestionType.PARAGRAPH -> listOf("test response")
            QuestionType.DATE -> listOf("2025-01-01")
            QuestionType.TIME -> listOf("12:00")
            QuestionType.MULTIPLE_CHOICE_GRID,
            QuestionType.CHECKBOX_GRID,
            -> field.gridRows.mapNotNull { row ->
                row.columns.firstOrNull()?.let { "${row.label}: $it" }
            }
            QuestionType.FILE_UPLOAD, QuestionType.UNKNOWN -> emptyList()
        }
    }

    private data class PostAttemptResult(
        val submitted: Boolean,
        val viewScoreUrl: String?,
        val note: String?,
        val httpCode: Int,
        val finalUrl: String,
        val rawHtml: String,
    )

    private fun executeFormPost(
        client: OkHttpClient,
        responseUrl: String,
        refererUrl: String,
        postBody: FormBody,
    ): PostAttemptResult {
        val postReq = Request.Builder()
            .url(responseUrl)
            .header("User-Agent", DESKTOP_USER_AGENT)
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .header("Accept-Language", "en-US,en;q=0.9")
            .header("Referer", refererUrl)
            .header("Origin", "https://docs.google.com")
            .post(postBody)
            .build()

        client.newCall(postReq).execute().use { postResp ->
            val postFinalUrl = postResp.request.url.toString()
            val postHtml = postResp.body?.string().orEmpty()
            val confirmation = GoogleFormsScoreParser.parseFormResponsePage(postHtml, postFinalUrl)
            return PostAttemptResult(
                submitted = confirmation.submittedSuccessfully,
                viewScoreUrl = confirmation.viewScoreUrl,
                note = confirmation.errorReason ?: confirmation.confirmationMessage,
                httpCode = postResp.code,
                finalUrl = postFinalUrl,
                rawHtml = postHtml,
            )
        }
    }

    private fun ensureEnglishHl(url: String): String {
        if (url.contains("hl=", ignoreCase = true)) return url
        return if (url.contains('?')) "$url&hl=en" else "$url?hl=en"
    }

    private fun buildFormResponseBody(
        form: ParsedFormStructure,
        fields: List<ParsedField>,
        fallbackEmail: String,
        useMinimalMeta: Boolean = false,
    ): FormBody {
        val builder = FormBody.Builder()
        val safeEmail = fallbackEmail.trim().ifEmpty { "guest@example.com" }
        for (field in fields) {
            when (field.type) {
                QuestionType.MULTIPLE_CHOICE_GRID, QuestionType.CHECKBOX_GRID -> {
                    for (row in field.gridRows) {
                        val firstCol = row.columns.firstOrNull() ?: continue
                        builder.add("entry.${row.entryId}", firstCol)
                        builder.add("entry.${row.entryId}_sentinel", "")
                    }
                }
                QuestionType.DATE -> {
                    builder.add("entry.${field.entryId}_year", "2025")
                    builder.add("entry.${field.entryId}_month", "01")
                    builder.add("entry.${field.entryId}_day", "01")
                }
                QuestionType.TIME -> {
                    builder.add("entry.${field.entryId}_hour", "12")
                    builder.add("entry.${field.entryId}_minute", "00")
                }
                QuestionType.MULTIPLE_CHOICE,
                QuestionType.DROPDOWN,
                QuestionType.CHECKBOXES,
                QuestionType.LINEAR_SCALE,
                QuestionType.RATING,
                -> {
                    val value = field.submittedValues.firstOrNull() ?: continue
                    if (value == "__other_option__") {
                        builder.add("entry.${field.entryId}", "__other_option__")
                        builder.add("entry.${field.entryId}.other_option_response", "test")
                    } else {
                        builder.add("entry.${field.entryId}", value)
                    }
                    builder.add("entry.${field.entryId}_sentinel", "")
                }
                QuestionType.FILE_UPLOAD -> Unit
                else -> field.submittedValues.forEach { builder.add("entry.${field.entryId}", it) }
            }
        }
        if (form.metadata.requiresEmailCollection) {
            builder.add("emailAddress", safeEmail)
        }
        builder.add("fvv", if (useMinimalMeta) "1" else form.metadata.fvv)
        if (!useMinimalMeta) {
            builder.add("draftResponse", form.metadata.draftResponse)
        }
        val pageHistory = if (form.totalPages > 1) {
            (0 until form.totalPages).joinToString(",")
        } else {
            form.metadata.pageHistory.ifBlank { "0" }
        }
        builder.add("pageHistory", pageHistory)
        form.metadata.fbzx?.takeIf { it.isNotBlank() }?.let { builder.add("fbzx", it) }
        return builder.build()
    }

    private class InMemoryCookieJar(initial: List<Cookie> = emptyList()) : CookieJar {
        private val store = mutableListOf<Cookie>().apply { addAll(initial) }

        override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
            for (cookie in cookies) {
                store.removeAll { it.name == cookie.name && it.path == cookie.path && it.domain == cookie.domain }
                store.add(cookie)
            }
        }

        override fun loadForRequest(url: HttpUrl): List<Cookie> {
            val now = System.currentTimeMillis()
            store.removeAll { it.expiresAt < now }
            return store.filter { it.matches(url) }.distinctBy { "${it.name}:${it.domain}:${it.path}" }
        }

        fun allCookies(): List<Cookie> = store.toList()
    }

    companion object {
        private const val DESKTOP_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

        fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }
}
