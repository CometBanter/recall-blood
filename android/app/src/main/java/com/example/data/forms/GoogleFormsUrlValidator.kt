package com.example.data.forms

import java.net.URI
import java.util.Locale

object GoogleFormsUrlValidator {

    private val ALLOWED_HOSTS = setOf(
        "docs.google.com",
        "forms.gle",
    )

    fun normalizeInput(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        return if (!trimmed.startsWith("http://", ignoreCase = true) &&
            !trimmed.startsWith("https://", ignoreCase = true)
        ) {
            "https://$trimmed"
        } else {
            trimmed
        }
    }

    fun isValidGoogleFormUrl(raw: String): Boolean {
        val normalized = normalizeInput(raw)
        if (normalized.isEmpty()) return false
        return try {
            val uri = URI(normalized)
            val host = uri.host?.lowercase(Locale.US) ?: return false
            val path = uri.path ?: ""
            when (host) {
                "forms.gle" -> path.length > 1
                "docs.google.com" -> path.startsWith("/forms/")
                else -> host in ALLOWED_HOSTS
            }
        } catch (_: Exception) {
            false
        }
    }

    fun toFormResponseUrl(formUrl: String, formActionOverride: String? = null): String {
        if (!formActionOverride.isNullOrBlank()) {
            val unescaped = GoogleFormsHtmlParser.decodeHtmlEntities(formActionOverride.trim())
            if (unescaped.startsWith("https://") || unescaped.startsWith("http://")) {
                return unescaped
            }
            if (unescaped.startsWith("/")) {
                return "https://docs.google.com$unescaped"
            }
        }

        val cleanBase = formUrl.substringBefore('#').substringBefore('?')
        return when {
            cleanBase.endsWith("/viewform") -> cleanBase.removeSuffix("/viewform") + "/formResponse"
            cleanBase.endsWith("/formResponse") -> cleanBase
            cleanBase.endsWith("/edit") -> cleanBase.removeSuffix("/edit") + "/formResponse"
            cleanBase.endsWith("/") -> cleanBase + "formResponse"
            else -> "$cleanBase/formResponse"
        }
    }

    fun resolveRelativeUrl(baseUrl: String, candidate: String): String {
        val decoded = GoogleFormsHtmlParser.decodeHtmlEntities(candidate.trim())
        if (decoded.startsWith("http://") || decoded.startsWith("https://")) {
            return decoded
        }
        return try {
            URI(baseUrl).resolve(decoded).toString()
        } catch (_: Exception) {
            decoded
        }
    }

    fun sanitizeFileName(title: String): String {
        val base = title
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(40)
            .ifEmpty { "google_form" }
        return "${base}_quiz.json"
    }
}
