package com.example.data.forms

import com.example.data.model.GridRow
import com.example.data.model.HiddenFormMetadata
import com.example.data.model.ParsedField
import com.example.data.model.ParsedFormStructure
import com.example.data.model.QuestionType

sealed interface FormHtmlParseResult {
    data class Success(val form: ParsedFormStructure) : FormHtmlParseResult
    data class Failure(val title: String, val message: String) : FormHtmlParseResult
}

object GoogleFormsHtmlParser {

    private val ACTION_REGEX = Regex("""<form[^>]*\baction="([^"]+)"""", RegexOption.IGNORE_CASE)
    private val HIDDEN_INPUT_REGEX = Regex("""<input[^>]*\btype="hidden"[^>]*>""", RegexOption.IGNORE_CASE)
    private val ATTR_NAME_REGEX = Regex("""\bname="([^"]+)"""", RegexOption.IGNORE_CASE)
    private val ATTR_VALUE_REGEX = Regex("""\bvalue="([^"]*)"""", RegexOption.IGNORE_CASE)
    private val TITLE_TAG_REGEX = Regex("""<title[^>]*>(.*?)</title>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val NUMERIC_ENTITY_REGEX = Regex("""&#(\d+);""")
    private val HEX_ENTITY_REGEX = Regex("""&#x([0-9a-fA-F]+);""")

    fun parseViewForm(html: String, finalUrl: String): FormHtmlParseResult {
        val lowerUrl = finalUrl.lowercase()
        val lowerHtml = html.lowercase()

        if (lowerUrl.contains("accounts.google.com/signin") ||
            lowerUrl.contains("accounts.google.com/v3/signin") ||
            lowerUrl.contains("accounts.google.com/servicelogin")
        ) {
            return FormHtmlParseResult.Failure(
                title = "Sign-in required",
                message = "This Google Form requires signing in to a Google account, so anonymous junk attempts cannot access it.",
            )
        }

        if (lowerHtml.contains("is no longer accepting responses") ||
            lowerHtml.contains("no longer accepting responses") ||
            lowerHtml.contains("this form is closed")
        ) {
            return FormHtmlParseResult.Failure(
                title = "Form is closed",
                message = "This form is no longer accepting responses. Re-open it or try another form link.",
            )
        }

        val jsonLiteral = extractPublicLoadDataLiteral(html)
            ?: return FormHtmlParseResult.Failure(
                title = "Could not read form",
                message = "The page did not contain Google Forms question data. Make sure the link opens a public Google Form.",
            )

        val root = try {
            SimpleJsonParser(jsonLiteral).parse() as? List<*>
        } catch (_: Exception) {
            null
        } ?: return FormHtmlParseResult.Failure(
            title = "Unsupported form format",
            message = "Found form data, but could not parse its structure.",
        )

        val formInfo = root.getOrNull(1) as? List<*>
            ?: return FormHtmlParseResult.Failure(
                title = "Empty form data",
                message = "This form does not expose any readable questions.",
            )

        val rawDescription = (formInfo.getOrNull(0) as? String)?.trim()?.takeIf { it.isNotEmpty() }
        val itemsList = formInfo.getOrNull(1) as? List<*> ?: emptyList<Any?>()
        val rawTitle = (formInfo.getOrNull(8) as? String)?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: extractHtmlTitle(html)
            ?: "Google Form"

        val hidden = extractHiddenMetadata(html)
        val settings = formInfo.getOrNull(10) as? List<*>
        val requiresEmailFromSettings = detectEmailCollection(settings, html)

        val fields = mutableListOf<ParsedField>()
        var currentPage = 0

        for (rawItem in itemsList) {
            val item = rawItem as? List<*> ?: continue
            val itemId = (item.getOrNull(0) as? Number)?.toLong() ?: continue
            val rawQuestionTitle = (item.getOrNull(1) as? String)?.trim().orEmpty()
            val rawQuestionDesc = (item.getOrNull(2) as? String)?.trim()?.takeIf { it.isNotEmpty() }
            val typeId = (item.getOrNull(3) as? Number)?.toInt() ?: -1

            // Page break marks subsequent questions on next page
            if (typeId == 8) {
                currentPage++
                continue
            }
            // Skip section headers (6), images (11), videos (12)
            if (typeId == 6 || typeId == 11 || typeId == 12) {
                continue
            }

            val subFields = item.getOrNull(4) as? List<*> ?: continue
            if (subFields.isEmpty()) continue

            val questionType = QuestionType.fromGoogleTypeId(typeId)

            if (questionType == QuestionType.MULTIPLE_CHOICE_GRID) {
                val parsedGrid = parseGridItem(
                    itemId = itemId,
                    title = rawQuestionTitle.ifEmpty { "Grid Question" },
                    description = rawQuestionDesc,
                    subFields = subFields,
                    pageIndex = currentPage,
                )
                if (parsedGrid != null) {
                    fields.add(parsedGrid)
                }
                continue
            }

            val primarySub = subFields.firstOrNull() as? List<*> ?: continue
            val entryId = (primarySub.getOrNull(0) as? Number)?.toLong() ?: continue
            val rawChoices = primarySub.getOrNull(1) as? List<*> ?: emptyList<Any?>()
            val required = ((primarySub.getOrNull(2) as? Number)?.toInt() ?: 0) == 1

            val choices = mutableListOf<String>()
            var hasOther = false
            for (choiceEntry in rawChoices) {
                val choiceArr = choiceEntry as? List<*> ?: continue
                val label = choiceArr.getOrNull(0) as? String
                val isOtherFlag = (choiceArr.getOrNull(4) as? Number)?.toInt() == 1
                if (isOtherFlag) {
                    hasOther = true
                }
                if (!label.isNullOrBlank()) {
                    choices.add(label.trim())
                }
            }

            // Text validation metadata is stored at primarySub[4]
            val validationFlags = parseValidationHints(primarySub.getOrNull(4), rawQuestionTitle)
            val maxScale = if (questionType == QuestionType.LINEAR_SCALE || questionType == QuestionType.RATING) {
                choices.mapNotNull { it.toIntOrNull() }.maxOrNull() ?: 5
            } else {
                5
            }

            val isEmail = validationFlags.isEmail ||
                (questionType == QuestionType.SHORT_ANSWER &&
                    rawQuestionTitle.contains("email", ignoreCase = true) &&
                    !rawQuestionTitle.contains("favorite", ignoreCase = true))

            fields.add(
                ParsedField(
                    itemId = itemId,
                    entryId = entryId,
                    title = rawQuestionTitle.ifEmpty { "Untitled question" },
                    description = rawQuestionDesc,
                    type = questionType,
                    required = required,
                    choices = choices,
                    hasOtherOption = hasOther,
                    validationHint = validationFlags.hint,
                    isEmailField = isEmail,
                    isNumberField = validationFlags.isNumber,
                    isUrlField = validationFlags.isUrl,
                    pageIndex = currentPage,
                    maxScale = maxScale,
                ),
            )
        }

        val totalPages = currentPage + 1
        val pageHistoryValue = (0 until totalPages).joinToString(",")

        return FormHtmlParseResult.Success(
            ParsedFormStructure(
                title = rawTitle,
                description = rawDescription,
                canonicalUrl = finalUrl,
                metadata = hidden.copy(
                    pageHistory = if (totalPages > 1) pageHistoryValue else hidden.pageHistory,
                    requiresEmailCollection = hidden.requiresEmailCollection || requiresEmailFromSettings,
                ),
                fields = fields,
                totalPages = totalPages,
            ),
        )
    }

    private fun parseGridItem(
        itemId: Long,
        title: String,
        description: String?,
        subFields: List<*>,
        pageIndex: Int,
    ): ParsedField? {
        val rows = mutableListOf<GridRow>()
        val columnSet = linkedSetOf<String>()
        var isRequired = false
        var isCheckboxGrid = false

        for (rawSub in subFields) {
            val sub = rawSub as? List<*> ?: continue
            val entryId = (sub.getOrNull(0) as? Number)?.toLong() ?: continue
            val rawCols = sub.getOrNull(1) as? List<*> ?: emptyList<Any?>()
            val rowRequired = ((sub.getOrNull(2) as? Number)?.toInt() ?: 0) == 1
            if (rowRequired) isRequired = true

            val rowLabelList = sub.getOrNull(3) as? List<*>
            val rowLabel = (rowLabelList?.firstOrNull() as? String)?.trim().orEmpty()
            val colValues = rawCols.mapNotNull { col ->
                ((col as? List<*>)?.getOrNull(0) as? String)?.trim()?.takeIf { it.isNotEmpty() }
            }
            columnSet.addAll(colValues)

            // sub[11] == [1] often marks checkbox grid vs [0] radio grid
            val gridModeFlag = (sub.getOrNull(11) as? List<*>)?.firstOrNull()
            if (gridModeFlag is Number && gridModeFlag.toInt() == 1) {
                isCheckboxGrid = true
            }

            rows.add(
                GridRow(
                    entryId = entryId,
                    label = rowLabel.ifEmpty { "Row ${rows.size + 1}" },
                    columns = colValues,
                ),
            )
        }

        if (rows.isEmpty()) return null
        return ParsedField(
            itemId = itemId,
            entryId = rows.first().entryId,
            title = title,
            description = description,
            type = if (isCheckboxGrid) QuestionType.CHECKBOX_GRID else QuestionType.MULTIPLE_CHOICE_GRID,
            required = isRequired,
            choices = columnSet.toList(),
            gridRows = rows,
            isCheckboxGrid = isCheckboxGrid,
            pageIndex = pageIndex,
        )
    }

    private data class ValidationFlags(
        val isEmail: Boolean = false,
        val isNumber: Boolean = false,
        val isUrl: Boolean = false,
        val hint: String? = null,
    )

    private fun parseValidationHints(rawValidation: Any?, title: String): ValidationFlags {
        val list = rawValidation as? List<*> ?: return ValidationFlags()
        val firstRule = list.firstOrNull() as? List<*> ?: return ValidationFlags()
        val ruleType = (firstRule.getOrNull(0) as? Number)?.toInt()
        val ruleSubType = (firstRule.getOrNull(1) as? Number)?.toInt()
        val hint = (firstRule.getOrNull(3) as? String)?.takeIf { it.isNotBlank() }

        // Google Forms validation codes: 1 = number, 2 = text (102 = email, 103 = URL)
        val isNumber = ruleType == 1
        val isEmail = (ruleType == 2 && ruleSubType == 102) || title.contains("e-mail", ignoreCase = true)
        val isUrl = ruleType == 2 && ruleSubType == 103
        return ValidationFlags(
            isEmail = isEmail,
            isNumber = isNumber,
            isUrl = isUrl,
            hint = hint,
        )
    }

    /**
     * Only trusts real evidence of email collection: the hidden `emailAddress`
     * input Google renders when a form collects emails. The settings array's
     * slot 6 is set on forms that collect nothing, which used to stop imports
     * at the safety screen for no reason.
     */
    private fun detectEmailCollection(settings: List<*>?, html: String): Boolean {
        return html.contains("name=\"emailAddress\"", ignoreCase = true) ||
            html.contains("name='emailAddress'", ignoreCase = true)
    }

    fun extractHiddenMetadata(html: String): HiddenFormMetadata {
        val action = ACTION_REGEX.find(html)?.groupValues?.getOrNull(1)
        var fbzx: String? = null
        var fvv = "1"
        var draftResponse = "[]"
        var pageHistory = "0"
        var requiresEmail = html.contains("name=\"emailAddress\"", ignoreCase = true)

        for (match in HIDDEN_INPUT_REGEX.findAll(html)) {
            val tag = match.value
            val name = ATTR_NAME_REGEX.find(tag)?.groupValues?.getOrNull(1) ?: continue
            val value = decodeHtmlEntities(ATTR_VALUE_REGEX.find(tag)?.groupValues?.getOrNull(1).orEmpty())
            when (name) {
                "fbzx" -> fbzx = value
                "fvv" -> if (value.isNotEmpty()) fvv = value
                "draftResponse" -> if (value.isNotEmpty()) draftResponse = value
                "pageHistory" -> if (value.isNotEmpty()) pageHistory = value
                "emailAddress" -> requiresEmail = true
            }
        }

        return HiddenFormMetadata(
            formActionUrl = action,
            fbzx = fbzx,
            fvv = fvv,
            draftResponse = draftResponse,
            pageHistory = pageHistory,
            requiresEmailCollection = requiresEmail,
        )
    }

    /**
     * Bracket-balanced extractor for `var FB_PUBLIC_LOAD_DATA_ = [...];`
     * Safely skips string literals and backslash-escaped characters so brackets inside
     * question descriptions never corrupt extraction.
     */
    fun extractPublicLoadDataLiteral(html: String): String? {
        val marker = "FB_PUBLIC_LOAD_DATA_"
        val markerIdx = html.indexOf(marker)
        if (markerIdx == -1) return null

        val startIdx = html.indexOf('[', markerIdx + marker.length)
        if (startIdx == -1) return null

        var depth = 0
        var inString = false
        var escaped = false

        for (i in startIdx until html.length) {
            val ch = html[i]
            if (inString) {
                when {
                    escaped -> escaped = false
                    ch == '\\' -> escaped = true
                    ch == '"' -> inString = false
                }
            } else {
                when (ch) {
                    '"' -> inString = true
                    '[' -> depth++
                    ']' -> {
                        depth--
                        if (depth == 0) {
                            return html.substring(startIdx, i + 1)
                        }
                    }
                }
            }
        }
        return null
    }

    private fun extractHtmlTitle(html: String): String? {
        val raw = TITLE_TAG_REGEX.find(html)?.groupValues?.getOrNull(1) ?: return null
        val cleaned = decodeHtmlEntities(raw).trim()
        return cleaned.takeIf { it.isNotEmpty() }
    }

    fun decodeHtmlEntities(input: String): String {
        if (!input.contains('&')) return input
        var out = input
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&#x27;", "'")
            .replace("&nbsp;", " ")
        out = NUMERIC_ENTITY_REGEX.replace(out) { m ->
            val code = m.groupValues[1].toIntOrNull()
            if (code != null && code in 1..0x10FFFF) {
                String(Character.toChars(code))
            } else {
                m.value
            }
        }
        out = HEX_ENTITY_REGEX.replace(out) { m ->
            val code = m.groupValues[1].toIntOrNull(16)
            if (code != null && code in 1..0x10FFFF) {
                String(Character.toChars(code))
            } else {
                m.value
            }
        }
        return out
    }
}

/**
 * Lightweight, dependency-free recursive descent JSON parser for reading
 * Google Forms' embedded `FB_PUBLIC_LOAD_DATA_` JS array on JVM and Android.
 */
internal class SimpleJsonParser(private val src: String) {
    private var pos = 0

    fun parse(): Any? {
        skipWhitespace()
        return parseValue()
    }

    private fun skipWhitespace() {
        while (pos < src.length && src[pos].isWhitespace()) pos++
    }

    private fun parseValue(): Any? {
        skipWhitespace()
        if (pos >= src.length) return null
        return when (val ch = src[pos]) {
            '[' -> parseArray()
            '{' -> parseObject()
            '"' -> parseString()
            't' -> parseLiteral("true", true)
            'f' -> parseLiteral("false", false)
            'n' -> parseLiteral("null", null)
            '-', in '0'..'9' -> parseNumber()
            else -> throw IllegalArgumentException("Unexpected char '$ch' at index $pos")
        }
    }

    private fun parseArray(): List<Any?> {
        pos++ // skip '['
        val list = mutableListOf<Any?>()
        skipWhitespace()
        if (pos < src.length && src[pos] == ']') {
            pos++
            return list
        }
        while (pos < src.length) {
            skipWhitespace()
            if (pos < src.length && src[pos] == ']') {
                pos++
                break
            }
            if (pos < src.length && src[pos] == ',') {
                // JS arrays occasionally contain elided elements like [1,,2]
                list.add(null)
                pos++
                continue
            }
            list.add(parseValue())
            skipWhitespace()
            if (pos < src.length && src[pos] == ',') {
                pos++
            } else if (pos < src.length && src[pos] == ']') {
                pos++
                break
            } else {
                break
            }
        }
        return list
    }

    private fun parseObject(): Map<String, Any?> {
        pos++ // skip '{'
        val map = linkedMapOf<String, Any?>()
        skipWhitespace()
        if (pos < src.length && src[pos] == '}') {
            pos++
            return map
        }
        while (pos < src.length) {
            skipWhitespace()
            if (pos >= src.length || src[pos] == '}') {
                pos++
                break
            }
            val key = parseString()
            skipWhitespace()
            if (pos < src.length && src[pos] == ':') pos++
            val value = parseValue()
            map[key] = value
            skipWhitespace()
            if (pos < src.length && src[pos] == ',') {
                pos++
            } else if (pos < src.length && src[pos] == '}') {
                pos++
                break
            } else {
                break
            }
        }
        return map
    }

    private fun parseString(): String {
        pos++ // skip opening '"'
        val sb = StringBuilder()
        while (pos < src.length) {
            val ch = src[pos++]
            if (ch == '"') return sb.toString()
            if (ch == '\\' && pos < src.length) {
                when (val esc = src[pos++]) {
                    '"' -> sb.append('"')
                    '\\' -> sb.append('\\')
                    '/' -> sb.append('/')
                    'b' -> sb.append('\b')
                    'f' -> sb.append('\u000C')
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    't' -> sb.append('\t')
                    'u' -> {
                        if (pos + 4 <= src.length) {
                            val hex = src.substring(pos, pos + 4)
                            hex.toIntOrNull(16)?.let { sb.append(it.toChar()) }
                            pos += 4
                        }
                    }
                    else -> sb.append(esc)
                }
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun parseLiteral(expected: String, value: Any?): Any? {
        if (src.startsWith(expected, pos)) {
            pos += expected.length
            return value
        }
        throw IllegalArgumentException("Expected '$expected' at index $pos")
    }

    private fun parseNumber(): Number {
        val start = pos
        if (src[pos] == '-') pos++
        while (pos < src.length && src[pos].isDigit()) pos++
        var isFloat = false
        if (pos < src.length && src[pos] == '.') {
            isFloat = true
            pos++
            while (pos < src.length && src[pos].isDigit()) pos++
        }
        if (pos < src.length && (src[pos] == 'e' || src[pos] == 'E')) {
            isFloat = true
            pos++
            if (pos < src.length && (src[pos] == '+' || src[pos] == '-')) pos++
            while (pos < src.length && src[pos].isDigit()) pos++
        }
        val numStr = src.substring(start, pos)
        return if (isFloat) {
            numStr.toDoubleOrNull() ?: 0.0
        } else {
            numStr.toLongOrNull() ?: numStr.toDoubleOrNull() ?: 0L
        }
    }
}
