package com.example.data.local

import com.example.data.model.ExtractedFormJson
import com.example.data.model.ExtractedFormResult
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow

class FormExportRepository(
    private val dao: FormExportDao,
) {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val payloadAdapter = moshi.adapter(ExtractedFormJson::class.java)

    val savedExports: Flow<List<FormExportEntity>> = dao.observeAll()
    val allAttempts: Flow<List<QuizAttemptEntity>> = dao.observeAllAttempts()
    val allHostedDevices: Flow<List<HostedDeviceEntity>> = dao.observeAllHostedDevices()

    suspend fun getById(id: Long): FormExportEntity? = dao.getById(id)

    suspend fun saveResult(result: ExtractedFormResult, existingId: Long? = null): Long {
        val p = result.payload
        val existing = existingId?.takeIf { it > 0L }?.let { dao.getById(it) }
        val entity = FormExportEntity(
            id = existing?.id ?: 0L,
            title = p.title,
            sourceUrl = p.sourceUrl,
            suggestedFileName = result.suggestedFileName,
            totalQuestions = p.totalQuestions,
            answersFound = p.answersFound,
            junkAttemptSubmitted = p.junkAttemptSubmitted,
            answersReleased = p.answersReleased,
            scoreSummary = p.scoreSummary,
            statusMessage = p.statusMessage,
            formattedJson = result.formattedJson,
            extractedAtEpochMs = result.extractedAtEpochMs,
            bestScorePct = existing?.bestScorePct,
            attemptCount = existing?.attemptCount ?: 0,
            lastAttemptEpochMs = existing?.lastAttemptEpochMs,
            lastResumeIndex = existing?.lastResumeIndex ?: 0,
            missedIndicesCsv = existing?.missedIndicesCsv.orEmpty(),
        )
        return if (existing != null) {
            dao.update(entity)
            existing.id
        } else {
            dao.insert(entity)
        }
    }

    suspend fun recordAttempt(
        examId: Long,
        examTitle: String,
        scorePct: Int,
        correctCount: Int,
        totalGradable: Int,
        wrongCount: Int,
        elapsedSeconds: Int,
        missedIndices: List<Int>,
    ) {
        val now = System.currentTimeMillis()
        dao.insertAttempt(
            QuizAttemptEntity(
                examId = examId,
                examTitle = examTitle,
                scorePct = scorePct,
                correctCount = correctCount,
                totalGradable = totalGradable,
                wrongCount = wrongCount,
                elapsedSeconds = elapsedSeconds,
                timestampEpochMs = now,
            ),
        )
        val existing = dao.getById(examId) ?: return
        val newBest = maxOf(existing.bestScorePct ?: 0, scorePct)
        dao.update(
            existing.copy(
                bestScorePct = newBest,
                attemptCount = existing.attemptCount + 1,
                lastAttemptEpochMs = now,
                lastResumeIndex = 0,
                missedIndicesCsv = missedIndices.distinct().sorted().joinToString(","),
            ),
        )
    }

    suspend fun updateResumeIndex(examId: Long, index: Int) {
        val existing = dao.getById(examId) ?: return
        dao.update(existing.copy(lastResumeIndex = index.coerceAtLeast(0)))
    }

    fun parseMissedIndices(entity: FormExportEntity): List<Int> {
        if (entity.missedIndicesCsv.isBlank()) return emptyList()
        return entity.missedIndicesCsv.split(',')
            .mapNotNull { it.trim().toIntOrNull() }
    }

    fun toExtractedResult(entity: FormExportEntity): ExtractedFormResult? {
        val parsed = try {
            payloadAdapter.fromJson(entity.formattedJson)
        } catch (_: Exception) {
            null
        } ?: return null

        return ExtractedFormResult(
            payload = parsed,
            formattedJson = entity.formattedJson,
            suggestedFileName = entity.suggestedFileName,
            extractedAtEpochMs = entity.extractedAtEpochMs,
        )
    }

    suspend fun deleteExport(id: Long) {
        dao.deleteAttemptsForExam(id)
        dao.deleteHostedDevicesForExam(id)
        dao.deleteById(id)
    }

    suspend fun clearAll() {
        dao.deleteAllAttempts()
        dao.deleteAllHostedDevices()
        dao.deleteAll()
    }
}

