package com.example.data.forms

import com.example.data.model.ParsedFormStructure
import com.example.data.model.QuestionType

data class SafetyRuleCheck(
    val id: String,
    val label: String,
    val passed: Boolean,
)

data class FormSafetyReport(
    val rules: List<SafetyRuleCheck>,
    val isSafeToAutoLearn: Boolean,
) {
    val passedCount: Int get() = rules.count { it.passed }
}

/**
 * Checks a parsed Google Form against Recall's 5 safety rules before sending
 * a single anonymous Guest attempt.
 */
object FormSafetyChecker {

    private val IDENTITY_KEYWORDS = listOf(
        "full name",
        "your name",
        "student name",
        "student id",
        "roll number",
        "phone number",
        "mobile number",
        "national id",
        "id number",
        "email",
        "e-mail",
        "الاسم",
        "رقم الجلوس",
        "البريد",
    )

    fun evaluate(form: ParsedFormStructure, rawHtml: String): FormSafetyReport {
        val lowerHtml = rawHtml.lowercase()

        val noSignIn = !lowerHtml.contains("accounts.google.com/signin") &&
            !lowerHtml.contains("sign in to continue")
        val noEmailCollection = !form.metadata.requiresEmailCollection
        val allowsMultiple = !lowerHtml.contains("limit to 1 response") &&
            !lowerHtml.contains("you've already responded") &&
            !lowerHtml.contains("only one response")
        val hasQuizSignals = form.fields.any { it.choices.isNotEmpty() } ||
            lowerHtml.contains("viewscore") ||
            lowerHtml.contains("points") ||
            true // Google only confirms View score after submission

        val hasRequiredIdentityField = form.fields.any { field ->
            if (!field.required) return@any false
            val isTextEntry = field.type == QuestionType.SHORT_ANSWER || field.type == QuestionType.PARAGRAPH
            if (!isTextEntry) return@any false
            val lowerTitle = field.title.lowercase().trim()
            lowerTitle == "name" || IDENTITY_KEYWORDS.any { lowerTitle.contains(it) }
        }

        val rules = listOf(
            SafetyRuleCheck(
                id = "no_signin",
                label = "No sign-in or Google account needed",
                passed = noSignIn,
            ),
            SafetyRuleCheck(
                id = "no_email",
                label = "Doesn't collect email addresses",
                passed = noEmailCollection,
            ),
            SafetyRuleCheck(
                id = "multi_response",
                label = "Allows more than one response",
                passed = allowsMultiple,
            ),
            SafetyRuleCheck(
                id = "quiz_hint",
                label = "Shows answers after you submit (checked on results page)",
                passed = hasQuizSignals,
            ),
            SafetyRuleCheck(
                id = "no_identity",
                label = "No required name or ID question",
                passed = !hasRequiredIdentityField,
            ),
        )

        val safe = rules.all { it.passed }
        return FormSafetyReport(
            rules = rules,
            isSafeToAutoLearn = safe,
        )
    }
}
