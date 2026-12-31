package com.example.data.forms

import com.example.data.model.AnswerStatus
import com.example.data.model.ExtractedFormJson
import com.squareup.moshi.JsonWriter
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okio.Buffer

object GoogleFormsJsonBuilder {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(ExtractedFormJson::class.java)

    fun toPrettyJson(payload: ExtractedFormJson): String {
        val buffer = Buffer()
        JsonWriter.of(buffer).use { writer ->
            writer.indent = "  "
            writer.serializeNulls = true
            adapter.toJson(writer, payload)
        }
        return buffer.readUtf8()
    }

    fun fromJson(rawJson: String): Result<ExtractedFormJson> {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("The selected file is empty."))
        }
        return try {
            val parsed = adapter.fromJson(trimmed)
                ?: return Result.failure(IllegalArgumentException("Could not read JSON content."))
            if (parsed.questions.isEmpty()) {
                return Result.failure(IllegalArgumentException("No questions found in this JSON file."))
            }
            val normalizedQuestions = parsed.questions.mapIndexed { idx, q ->
                val cleanAnswers = q.answers.map { it.trim() }.filter { it.isNotEmpty() }
                val fixedStatus = when {
                    cleanAnswers.isNotEmpty() -> AnswerStatus.FOUND.jsonName
                    q.answerStatus.isBlank() -> AnswerStatus.NOT_RELEASED.jsonName
                    else -> q.answerStatus
                }
                q.copy(
                    index = if (q.index > 0) q.index else idx + 1,
                    entryId = q.entryId.ifBlank { "entry.imported_${idx + 1}" },
                    question = q.question.trim().ifBlank { "Question ${idx + 1}" },
                    choices = q.choices.map { it.trim() }.filter { it.isNotEmpty() },
                    answers = cleanAnswers,
                    answerStatus = fixedStatus,
                )
            }
            val answersCount = normalizedQuestions.count { it.answers.isNotEmpty() }
            val normalized = parsed.copy(
                title = parsed.title.trim().ifBlank { "Imported Quiz" },
                totalQuestions = normalizedQuestions.size,
                answersFound = answersCount,
                statusMessage = parsed.statusMessage.ifBlank {
                    "Imported ${normalizedQuestions.size} questions ($answersCount with answers)."
                },
                questions = normalizedQuestions,
            )
            Result.success(normalized)
        } catch (e: Exception) {
            Result.failure(
                IllegalArgumentException(
                    "Invalid Form2JSON format: ${e.localizedMessage ?: "could not parse JSON"}",
                ),
            )
        }
    }
}
