package com.example

import com.example.ui.AppScreen
import com.example.ui.PrimaryTab
import com.example.ui.RecallViewModel
import kotlinx.coroutines.delay

/**
 * Debug-only helper used by CI to photograph each screen for the Android/iOS
 * side-by-side comparison. It seeds one demo exam through the app's normal JSON
 * import path, then navigates to the requested screen.
 *
 * Launch with: adb shell am start -n com.bloodlang.recall/com.example.MainActivity --es recallShot library
 */
object ScreenshotDemo {

    suspend fun apply(viewModel: RecallViewModel, shot: String?) {
        if (shot == null) return
        viewModel.importJsonFromText(DEMO_JSON)
        delay(2500)
        when (shot) {
            "library" -> viewModel.switchTab(PrimaryTab.LIBRARY)
            "import" -> viewModel.switchTab(PrimaryTab.IMPORT)
            "progress" -> viewModel.switchTab(PrimaryTab.PROGRESS)
            "settings" -> viewModel.switchTab(PrimaryTab.SETTINGS)
            "languagePicker" -> {
                viewModel.switchTab(PrimaryTab.SETTINGS)
                viewModel.navigateTo(AppScreen.LanguagePicker)
            }
            "examDetail" -> viewModel.savedExams.value.firstOrNull()?.let { viewModel.openExam(it) }
            "quizRunner" -> {
                val exam = viewModel.savedExams.value.firstOrNull() ?: return
                viewModel.openExam(exam)
                viewModel.startQuiz(entity = exam, resumeFromSaved = false)
            }
            "quizResults" -> {
                val exam = viewModel.savedExams.value.firstOrNull() ?: return
                viewModel.openExam(exam)
                viewModel.startQuiz(entity = exam, resumeFromSaved = false)
                delay(600)
                repeat(12) {
                    viewModel.markDontKnowAndCheck()
                    delay(120)
                    viewModel.nextQuizQuestion()
                    delay(120)
                }
            }
        }
    }

    private const val DEMO_JSON = """
{
  "title": "Biology Unit 4 · Cell Division",
  "description": "Mitosis, meiosis and the cell cycle.",
  "sourceUrl": "https://docs.google.com/forms/d/e/demo/viewform",
  "extractedAt": "2026-12-31T20:00:00Z",
  "junkAttemptSubmitted": true,
  "answersReleased": true,
  "statusMessage": "All 6 answers ready for offline practice.",
  "totalQuestions": 6,
  "answersFound": 6,
  "questions": [
    {"index": 1, "entryId": "e1", "question": "Which phase of mitosis do chromosomes line up along the equator?", "type": "multiple_choice", "required": true, "choices": ["Prophase", "Metaphase", "Anaphase", "Telophase"], "answers": ["Metaphase"], "answerStatus": "found", "answerSource": "learned"},
    {"index": 2, "entryId": "e2", "question": "Mitosis produces two genetically identical daughter cells.", "type": "multiple_choice", "required": true, "choices": ["True", "False"], "answers": ["True"], "answerStatus": "found", "answerSource": "learned"},
    {"index": 3, "entryId": "e3", "question": "During which phase does DNA replicate?", "type": "multiple_choice", "required": true, "choices": ["G1", "S", "G2", "M"], "answers": ["S"], "answerStatus": "found", "answerSource": "learned"},
    {"index": 4, "entryId": "e4", "question": "Meiosis halves the chromosome number.", "type": "multiple_choice", "required": true, "choices": ["True", "False"], "answers": ["True"], "answerStatus": "found", "answerSource": "learned"},
    {"index": 5, "entryId": "e5", "question": "Name the structure that pulls chromatids apart.", "type": "short_answer", "required": true, "choices": [], "answers": ["Spindle fibre"], "answerStatus": "found", "answerSource": "learned"},
    {"index": 6, "entryId": "e6", "question": "Crossing over happens in which stage of meiosis?", "type": "multiple_choice", "required": true, "choices": ["Prophase I", "Metaphase I", "Anaphase II", "Telophase II"], "answers": ["Prophase I"], "answerStatus": "found", "answerSource": "learned"}
  ]
}
"""
}
