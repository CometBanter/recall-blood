package com.example.data.forms

import com.example.data.model.ParsedField
import com.example.data.model.QuestionScoreInfo
import com.example.data.model.ResponsePageParseResult
import com.example.data.model.ScorePageParseResult

object GoogleFormsScoreParser {

    private val VIEW_SCORE_HREF_REGEX = Regex(
        """(?:href|data-href)\s*=\s*["']([^"']*viewscore\?[^"']*)["']""",
        RegexOption.IGNORE_CASE,
    )
    private val VIEW_SCORE_GENERIC_REGEX = Regex(
        """https://docs\.google\.com/forms/[^"'\s<>\\]*viewscore\?[^"'\s<>\\]+""",
        RegexOption.IGNORE_CASE,
    )
    private val VIEW_SCORE_RELATIVE_REGEX = Regex(
        """/forms/d/[^"'\s<>\\]+/viewscore\?[^"'\s<>\\]+""",
        RegexOption.IGNORE_CASE,
    )
    private val TOTAL_POINTS_REGEX = Regex(
        """(?:Total points|Score|إجمالي النقاط|النقاط)[^0-9٠-٩]{0,24}([0-9٠-٩]+(?:\.[0-9٠-٩]+)?)\s*/\s*([0-9٠-٩]+(?:\.[0-9٠-٩]+)?)""",
        RegexOption.IGNORE_CASE,
    )
    private val ARIA_SCORE_REGEX = Regex(
        """aria-label="([0-9٠-٩]+(?:\.[0-9٠-٩]+)?)\s*(?:out of|/|من)\s*([0-9٠-٩]+(?:\.[0-9٠-٩]+)?)\s*(?:points?|نقط[ةه]|نقاط)""",
        RegexOption.IGNORE_CASE,
    )
    private val INLINE_FRACTION_REGEX = Regex(
        """\b([0-9٠-٩]+(?:\.[0-9٠-٩]+)?)\s*/\s*([0-9٠-٩]+(?:\.[0-9٠-٩]+)?)\b""",
    )
    private val HTML_TAG_REGEX = Regex("""<[^>]+>""")
    private val SCRIPT_STYLE_REGEX = Regex("""<(script|style)[^>]*>.*?</\1>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val LIST_ITEM_SPLIT_REGEX = Regex("""<div[^>]*\brole\s*=\s*["']listitem["'][^>]*>""", RegexOption.IGNORE_CASE)
    private val CORRECT_ANSWER_MARKER_REGEX = Regex(
        """(?:Correct\s+answers?|Right\s+answers?|الإجاب[ةه]\s+الصحيح[ةه]|الإجابات\s+الصحيح[ةه]|إجاب[ةه]\s+صحيح[ةه]|الرد\s+الصحيح)""",
        RegexOption.IGNORE_CASE,
    )
    private val WHITESPACE_REGEX = Regex("""\s+""")

    fun unescapeUrl(raw: String): String {
        return raw
            .trim()
            .replace("\\/", "/")
            .replace("\\u003d", "=", ignoreCase = true)
            .replace("\\u0026", "&", ignoreCase = true)
            .replace("\\u003D", "=", ignoreCase = true)
            .replace("\\x3d", "=", ignoreCase = true)
            .replace("\\x26", "&", ignoreCase = true)
            .replace("&#61;", "=")
            .replace("&#38;", "&")
            .replace("&#x3d;", "=", ignoreCase = true)
            .replace("&#x26;", "&", ignoreCase = true)
            .replace("&amp;", "&", ignoreCase = true)
    }

    private fun normalizeDigits(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            when (ch) {
                in '٠'..'٩' -> sb.append(('0' + (ch - '٠')))
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun parseFormResponsePage(html: String, baseUrl: String): ResponsePageParseResult {
        val lower = html.lowercase()

        if (baseUrl.lowercase().contains("accounts.google.com")) {
            return ResponsePageParseResult(
                submittedSuccessfully = false,
                viewScoreUrl = null,
                confirmationMessage = null,
                errorReason = "Form redirected to Google Sign-In during submission.",
            )
        }

        val normalizedForUrls = unescapeUrl(html)

        val viewScoreMatch = VIEW_SCORE_HREF_REGEX.find(html)?.groupValues?.getOrNull(1)
            ?.let(::unescapeUrl)
            ?: VIEW_SCORE_GENERIC_REGEX.find(normalizedForUrls)?.value
            ?: VIEW_SCORE_RELATIVE_REGEX.find(normalizedForUrls)?.value

        val resolvedViewScore = viewScoreMatch?.let {
            GoogleFormsUrlValidator.resolveRelativeUrl(baseUrl, it)
        }

        val confirmed = resolvedViewScore != null ||
            lower.contains("your response has been recorded") ||
            lower.contains("submit another response") ||
            lower.contains("freebirdformviewerviewresponseconfirmationmessage") ||
            html.contains("تم تسجيل ردك") ||
            html.contains("إرسال رد آخر") ||
            html.contains("عرض النتيجة")

        val errorReason = when {
            confirmed -> null
            lower.contains("recaptcha") || lower.contains("captcha") ->
                "Form requires CAPTCHA verification before submitting."
            lower.contains("already responded") || lower.contains("one response") ||
                html.contains("أرسلت رد") || html.contains("رد واحد فقط") ->
                "Form limits users to 1 response and requires Google Sign-In."
            lower.contains("this is a required question") || html.contains("هذا السؤال مطلوب") ->
                "Google rejected the attempt due to a required field format or multi-page validation."
            else ->
                "Could not confirm submission (form may have strict validation or require sign-in)."
        }

        val confirmationMsg = when {
            resolvedViewScore != null -> "Junk attempt submitted! View score link found."
            confirmed -> "Junk attempt submitted, but this form does not release answers immediately."
            else -> null
        }

        return ResponsePageParseResult(
            submittedSuccessfully = confirmed,
            viewScoreUrl = resolvedViewScore,
            confirmationMessage = confirmationMsg,
            errorReason = errorReason,
        )
    }

    /**
     * Parses both raw HTML and rendered plain text (`document.body.innerText`) from a WebView,
     * returning whichever result extracts the most explicit answers.
     */
    fun parseViewScoreTextOrHtml(
        html: String,
        plainText: String,
        fields: List<ParsedField>,
    ): ScorePageParseResult {
        val htmlResult = if (html.isNotBlank()) parseViewScorePage(html, fields) else ScorePageParseResult(null, emptyList())
        val htmlCount = htmlResult.questionScores.count { it.explicitCorrectAnswers.isNotEmpty() || it.isMarkedCorrect }
        if (plainText.isBlank()) return htmlResult

        val textResult = parseViewScorePlainText(plainText, fields)
        val textCount = textResult.questionScores.count { it.explicitCorrectAnswers.isNotEmpty() || it.isMarkedCorrect }

        if (textCount > htmlCount) {
            return textResult.copy(scoreSummary = textResult.scoreSummary ?: htmlResult.scoreSummary)
        }

        // Merge any missing question answers from plainText into htmlResult
        val merged = fields.mapIndexed { idx, field ->
            val h = htmlResult.questionScores.getOrNull(idx)
            val t = textResult.questionScores.getOrNull(idx)
            when {
                h != null && (h.explicitCorrectAnswers.isNotEmpty() || h.isMarkedCorrect) -> h
                t != null && (t.explicitCorrectAnswers.isNotEmpty() || t.isMarkedCorrect) -> t
                h != null -> h.copy(feedback = h.feedback ?: t?.feedback)
                t != null -> t
                else -> QuestionScoreInfo(questionTitle = field.title)
            }
        }
        return ScorePageParseResult(
            scoreSummary = htmlResult.scoreSummary ?: textResult.scoreSummary,
            questionScores = merged,
        )
    }

    fun parseViewScorePlainText(plainText: String, fields: List<ParsedField>): ScorePageParseResult {
        val scoreSummary = TOTAL_POINTS_REGEX.find(plainText)?.let {
            "${normalizeDigits(it.groupValues[1])} / ${normalizeDigits(it.groupValues[2])}"
        }
        val blocks = sliceQuestionBlocks(plainText, fields)
        val scores = fields.mapIndexed { idx, field ->
            val block = blocks.getOrNull(idx).orEmpty()
            if (block.isBlank()) {
                QuestionScoreInfo(questionTitle = field.title)
            } else {
                val lines = block.split('\n').map { it.replace(WHITESPACE_REGEX, " ").trim() }.filter { it.isNotEmpty() }
                parseScoreFromLines(lines, block, field)
            }
        }
        return ScorePageParseResult(scoreSummary = scoreSummary, questionScores = scores)
    }

    fun parseViewScorePage(html: String, fields: List<ParsedField>): ScorePageParseResult {
        // First strip scripts/styles for readable text-line extraction, keeping aria-labels
        val withoutScripts = SCRIPT_STYLE_REGEX.replace(html, "\n")

        // Extract total score summary
        val scoreSummary = TOTAL_POINTS_REGEX.find(withoutScripts)?.let {
            "${normalizeDigits(it.groupValues[1])} / ${normalizeDigits(it.groupValues[2])}"
        } ?: ARIA_SCORE_REGEX.find(withoutScripts)?.let {
            "${normalizeDigits(it.groupValues[1])} / ${normalizeDigits(it.groupValues[2])}"
        }

        // Strategy 1: Slice HTML around each question's title in document order
        val questionBlocks = sliceQuestionBlocks(withoutScripts, fields)
        val slicedScores = fields.mapIndexed { idx, field ->
            val block = questionBlocks.getOrNull(idx).orEmpty()
            parseSingleQuestionBlock(block, field)
        }

        // Strategy 2: Split by <div role="listitem"> blocks as fallback for missed questions
        val listItemChunks = LIST_ITEM_SPLIT_REGEX.split(withoutScripts).drop(1)
        val finalScores = if (listItemChunks.isNotEmpty()) {
            val normalizedChunks = listItemChunks.map { chunk ->
                chunk to normalizeForMatch(htmlToReadableLines(chunk).joinToString(" "))
            }
            fields.mapIndexed { idx, field ->
                val primary = slicedScores[idx]
                if (primary.explicitCorrectAnswers.isNotEmpty() || primary.isMarkedCorrect) {
                    primary
                } else {
                    val needle = normalizeForMatch(field.title)
                    val matchedChunk = if (needle.length >= 2) {
                        normalizedChunks.firstOrNull { (_, normText) -> normText.contains(needle) }?.first
                    } else null
                    if (matchedChunk != null) {
                        val fallback = parseSingleQuestionBlock(matchedChunk, field)
                        if (fallback.explicitCorrectAnswers.isNotEmpty() || fallback.isMarkedCorrect) fallback else primary
                    } else {
                        primary
                    }
                }
            }
        } else {
            slicedScores
        }

        return ScorePageParseResult(
            scoreSummary = scoreSummary,
            questionScores = finalScores,
        )
    }

    private fun normalizeForMatch(text: String): String {
        return GoogleFormsHtmlParser.decodeHtmlEntities(text)
            .replace('\u00A0', ' ')
            .replace('’', '\'')
            .replace('‘', '\'')
            .replace('“', '"')
            .replace('”', '"')
            .replace(WHITESPACE_REGEX, " ")
            .trim()
            .lowercase()
    }

    private fun sliceQuestionBlocks(html: String, fields: List<ParsedField>): List<String> {
        if (fields.isEmpty()) return emptyList()

        val positions = mutableListOf<Int>()
        var searchFrom = 0

        for (field in fields) {
            val escapedTitle = escapeForSearch(field.title)
            val compactTitle = field.title.replace(WHITESPACE_REGEX, " ").trim()
            val candidates = listOf(field.title, escapedTitle, compactTitle).distinct().filter { it.isNotBlank() }
            var foundPos = -1
            for (cand in candidates) {
                val idx = html.indexOf(cand, startIndex = searchFrom, ignoreCase = true)
                if (idx != -1) {
                    foundPos = idx
                    break
                }
            }
            if (foundPos == -1) {
                for (cand in candidates) {
                    val idx = html.indexOf(cand, startIndex = 0, ignoreCase = true)
                    if (idx != -1) {
                        foundPos = idx
                        break
                    }
                }
            }
            // Fallback: match the first 18+ characters if the title wraps across tags/newlines
            if (foundPos == -1 && compactTitle.length > 18) {
                val prefix = compactTitle.take(18).trim()
                val idx = html.indexOf(prefix, startIndex = searchFrom, ignoreCase = true)
                    .takeIf { it != -1 }
                    ?: html.indexOf(prefix, startIndex = 0, ignoreCase = true)
                if (idx != -1) foundPos = idx
            }
            positions.add(foundPos)
            if (foundPos != -1) {
                searchFrom = foundPos + field.title.length.coerceAtLeast(1)
            }
        }

        return positions.mapIndexed { index, start ->
            if (start == -1) {
                ""
            } else {
                val nextStart = positions.drop(index + 1).firstOrNull { it > start } ?: html.length
                html.substring(start, nextStart.coerceAtMost(html.length))
            }
        }
    }

    private fun parseSingleQuestionBlock(blockHtml: String, field: ParsedField): QuestionScoreInfo {
        if (blockHtml.isBlank()) {
            return QuestionScoreInfo(questionTitle = field.title)
        }
        val lines = htmlToReadableLines(blockHtml)
        return parseScoreFromLines(lines, blockHtml, field)
    }

    private fun parseScoreFromLines(
        lines: List<String>,
        rawBlock: String,
        field: ParsedField,
    ): QuestionScoreInfo {
        val joined = lines.joinToString("\n")

        // Points earned / possible (e.g., "0/1", "1 / 1", "٠/١")
        var earned: Double? = null
        var possible: Double? = null
        val ariaPoint = ARIA_SCORE_REGEX.find(rawBlock)
        if (ariaPoint != null) {
            earned = normalizeDigits(ariaPoint.groupValues[1]).toDoubleOrNull()
            possible = normalizeDigits(ariaPoint.groupValues[2]).toDoubleOrNull()
        } else {
            val headerSample = lines.take(5).joinToString(" ")
            val frac = INLINE_FRACTION_REGEX.find(headerSample)
            if (frac != null) {
                earned = normalizeDigits(frac.groupValues[1]).toDoubleOrNull()
                possible = normalizeDigits(frac.groupValues[2]).toDoubleOrNull()
            }
        }

        val isMarkedCorrect = (earned != null && possible != null && possible > 0 && earned >= possible) ||
            rawBlock.contains("aria-label=\"Correct\"", ignoreCase = true) ||
            rawBlock.contains("aria-label=\"صحيح\"")

        val explicitAnswers = extractCorrectAnswersFromLines(lines, field)
        val feedback = extractFeedbackFromLines(lines)
        val regexFallbackAnswers = if (explicitAnswers.isEmpty() && CORRECT_ANSWER_MARKER_REGEX.containsMatchIn(joined)) {
            extractCorrectAnswersInlineFallback(joined, field)
        } else {
            emptyList()
        }

        return QuestionScoreInfo(
            questionTitle = field.title,
            pointsEarned = earned,
            pointsPossible = possible,
            explicitCorrectAnswers = if (explicitAnswers.isNotEmpty()) explicitAnswers else regexFallbackAnswers,
            feedback = feedback,
            isMarkedCorrect = isMarkedCorrect,
        )
    }

    private fun isCorrectAnswerHeading(line: String): Boolean {
        val clean = line.trim()
        return clean.equals("Correct answer", ignoreCase = true) ||
            clean.equals("Correct answers", ignoreCase = true) ||
            clean.equals("Right answer", ignoreCase = true) ||
            clean.startsWith("Correct answer:", ignoreCase = true) ||
            clean.startsWith("Correct answers:", ignoreCase = true) ||
            clean.equals("الإجابة الصحيحة") ||
            clean.equals("الإجابات الصحيحة") ||
            clean.equals("إجابة صحيحة") ||
            clean.equals("الرد الصحيح") ||
            clean.startsWith("الإجابة الصحيحة:") ||
            clean.startsWith("الإجابات الصحيحة:") ||
            clean.startsWith("إجابة صحيحة:") ||
            clean.startsWith("الرد الصحيح:")
    }

    private fun extractCorrectAnswersFromLines(lines: List<String>, field: ParsedField): List<String> {
        val markerIndex = lines.indexOfFirst { isCorrectAnswerHeading(it) }
        if (markerIndex == -1) return emptyList()

        val markerLine = lines[markerIndex]
        val results = mutableListOf<String>()

        val colonIdx = markerLine.indexOf(':')
        if (colonIdx != -1) {
            val inlineVal = markerLine.substring(colonIdx + 1).trim()
            if (inlineVal.isNotEmpty()) {
                results.addAll(splitAnswerTokens(inlineVal, field))
            }
        }

        for (i in (markerIndex + 1) until lines.size) {
            val line = lines[i].trim()
            if (line.isEmpty()) continue
            if (line.equals("Feedback", ignoreCase = true) ||
                line.startsWith("Feedback:", ignoreCase = true) ||
                line.equals("الملاحظات") ||
                line.startsWith("الملاحظات:") ||
                line.equals("تعليقات") ||
                line.equals("This form was created inside", ignoreCase = true) ||
                line.startsWith("This content is neither created", ignoreCase = true) ||
                line.equals("Google Forms", ignoreCase = true) ||
                line.equals("نماذج Google") ||
                line.startsWith("Report Abuse", ignoreCase = true) ||
                line.equals("Required", ignoreCase = true) ||
                line.equals("مطلوب") ||
                line.equals("View score", ignoreCase = true) ||
                line.equals("عرض النتيجة")
            ) {
                break
            }
            if (line.startsWith("Points:", ignoreCase = true) || line.startsWith("النقاط:")) continue
            results.add(line)
            if (results.size >= 15) break
        }

        return results.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
    }

    private fun extractCorrectAnswersInlineFallback(joined: String, field: ParsedField): List<String> {
        val match = Regex(
            """(?:Correct\s+answers?|Right\s+answers?|الإجاب[ةه]\s+الصحيح[ةه]|الإجابات\s+الصحيح[ةه]|إجاب[ةه]\s+صحيح[ةه]|الرد\s+الصحيح)\s*:?\s*([^\n]+)""",
            RegexOption.IGNORE_CASE,
        ).find(joined) ?: return emptyList()
        val raw = match.groupValues[1].trim()
        return splitAnswerTokens(raw, field)
    }

    private fun splitAnswerTokens(raw: String, field: ParsedField): List<String> {
        if (field.choices.isNotEmpty()) {
            val matchedChoices = field.choices.filter { choice ->
                raw.contains(choice, ignoreCase = true)
            }
            if (matchedChoices.isNotEmpty()) return matchedChoices
        }
        return raw.split(Regex("""\s*,\s*"""))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }

    private fun extractFeedbackFromLines(lines: List<String>): String? {
        val idx = lines.indexOfFirst {
            it.equals("Feedback", ignoreCase = true) ||
                it.startsWith("Feedback:", ignoreCase = true) ||
                it.equals("الملاحظات") ||
                it.startsWith("الملاحظات:") ||
                it.equals("تعليقات")
        }
        if (idx == -1) return null
        val collected = mutableListOf<String>()
        val colonIdx = lines[idx].indexOf(':')
        if (colonIdx != -1) {
            val inline = lines[idx].substring(colonIdx + 1).trim()
            if (inline.isNotEmpty()) collected.add(inline)
        }
        for (i in (idx + 1) until lines.size) {
            val line = lines[i].trim()
            if (line.isEmpty()) continue
            if (line.equals("Google Forms", ignoreCase = true) ||
                line.equals("نماذج Google") ||
                line.startsWith("This content is neither created", ignoreCase = true) ||
                line.startsWith("Report Abuse", ignoreCase = true)
            ) {
                break
            }
            collected.add(line)
            if (collected.size >= 4) break
        }
        return collected.joinToString(" ").trim().takeIf { it.isNotEmpty() }
    }

    internal fun htmlToReadableLines(htmlFragment: String): List<String> {
        val withBreaks = htmlFragment
            .replace(Regex("""</?(?:div|p|li|tr|br|h[1-6]|section|label)[^>]*>""", RegexOption.IGNORE_CASE), "\n")
            .replace(HTML_TAG_REGEX, " ")

        return withBreaks
            .split('\n')
            .map { line ->
                GoogleFormsHtmlParser.decodeHtmlEntities(line)
                    .replace(WHITESPACE_REGEX, " ")
                    .trim()
            }
            .filter { it.isNotEmpty() }
    }

    private fun escapeForSearch(text: String): String {
        return text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
    }
}
