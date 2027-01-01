package com.example

import android.content.Context
import com.example.ui.AppScreen
import com.example.ui.RecallViewModel
import kotlinx.coroutines.delay
import java.io.File

/**
 * Debug-only end-to-end probe used by CI, the Android twin of the iOS probe:
 * launch with `--es recallFlowTest <public form url>` to run a real import
 * (fetch, junk attempt, learn, save), or `--es recallFlowCheck 1` on a cold
 * start to report what the app still has saved on disk.
 */
object FlowProbe {

    suspend fun runImport(viewModel: RecallViewModel, context: Context, url: String) {
        viewModel.startNewImportWizard(prefillUrl = url)
        viewModel.updateWizardUrl(url)
        viewModel.toggleWizardJunkAttempt(true)
        delay(500)
        viewModel.extractDirectLikeForm2Json()

        var waited = 0
        while (waited < 120_000) {
            val state = viewModel.uiState.value
            val done = !state.wizard.isLoading &&
                (state.screen == AppScreen.ReviewAnswers || state.activeResult != null)
            if (done) break
            delay(1000)
            waited += 1000
        }

        val state = viewModel.uiState.value
        val payload = state.activeResult?.payload
        val json = buildString {
            append("{")
            append("\"answersFound\":").append(payload?.answersFound ?: -1).append(",")
            append("\"totalQuestions\":").append(payload?.totalQuestions ?: -1).append(",")
            append("\"statusMessage\":\"").append(escape(payload?.statusMessage ?: "")).append("\",")
            append("\"junkAttemptSubmitted\":").append(payload?.junkAttemptSubmitted ?: false).append(",")
            append("\"answersReleased\":").append(payload?.answersReleased ?: false).append(",")
            append("\"screen\":\"").append(state.screen::class.simpleName ?: "").append("\",")
            append("\"wizardStep\":\"").append(state.wizard.step.name).append("\",")
            append("\"errorTitle\":\"").append(escape(state.wizard.fetchErrorTitle ?: "")).append("\",")
            append("\"errorMessage\":\"").append(escape(state.wizard.fetchErrorMessage ?: "")).append("\",")
            append("\"savedExams\":").append(viewModel.savedExams.value.size)
            append("}")
        }
        File(context.filesDir, "flowtest.json").writeText(json)
    }

    suspend fun runCheck(viewModel: RecallViewModel, context: Context) {
        var waited = 0
        while (viewModel.savedExams.value.isEmpty() && waited < 15_000) {
            delay(500)
            waited += 500
        }
        val exams = viewModel.savedExams.value
        val newest = exams.maxByOrNull { it.extractedAtEpochMs }
        val json = buildString {
            append("{")
            append("\"examFound\":").append(newest != null).append(",")
            append("\"title\":\"").append(escape(newest?.title ?: "")).append("\",")
            append("\"answersInSavedExam\":").append(newest?.answersFound ?: -1).append(",")
            append("\"totalQuestions\":").append(newest?.totalQuestions ?: -1).append(",")
            append("\"statusMessage\":\"").append(escape(newest?.statusMessage ?: "")).append("\",")
            append("\"savedExams\":").append(exams.size)
            append("}")
        }
        File(context.filesDir, "flowcheck.json").writeText(json)
    }

    private fun escape(value: String): String = value
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\n", " ")
}
