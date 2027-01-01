package com.example.ui

import android.app.Application
import android.media.AudioManager
import android.media.ToneGenerator
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.forms.FetchedFormBundle
import com.example.data.forms.FormFetchOutcome
import com.example.data.forms.GoogleFormsExtractor
import com.example.data.forms.GoogleFormsJsonBuilder
import com.example.data.forms.GoogleFormsUrlValidator
import com.example.data.forms.LearnedLiveItem
import com.example.data.forms.QuestionBlockParser
import com.example.data.forms.QuizEngine
import com.example.data.forms.ScorePageContext
import com.example.data.host.ExamHtmlGenerator
import com.example.data.local.AppDatabase
import com.example.data.local.AppSettings
import com.example.data.local.AppSettingsStore
import com.example.data.local.FormExportEntity
import com.example.data.local.FormExportRepository
import com.example.data.local.HostedDeviceEntity
import com.example.data.local.QuizAttemptEntity
import com.example.data.model.ExtractedFormResult
import com.example.data.model.ExtractedQuestionJson
import com.example.data.model.ExtractionStage
import com.example.data.model.QuizPhase
import com.example.data.model.QuizQuestionItem
import com.example.data.model.QuizSessionState
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class PrimaryTab {
    LIBRARY,
    IMPORT,
    PROGRESS,
    SETTINGS,
}

sealed interface AppScreen {
    data object Onboarding : AppScreen
    data object MainTabs : AppScreen
    data object ImportWizard : AppScreen
    data object PasteBlocks : AppScreen
    data object NewQuestion : AppScreen
    data object PasteResultsPage : AppScreen
    data object ScoreBrowser : AppScreen
    data object ReviewAnswers : AppScreen
    data object ExamDetail : AppScreen
    data object QuizRunner : AppScreen
    data object QuizResults : AppScreen
    data object MissedReview : AppScreen
    data object JsonInspector : AppScreen
    data object LanguagePicker : AppScreen
}

enum class WizardStep {
    LINK_INPUT,       // Page 4
    WHAT_WE_FOUND,    // Page 5
    HOW_TO_GET_KEYS,  // Page 6
    SAFETY_CHECK,     // Pages 7 & 9
    LEARNING_LIVE,    // Page 8
}

data class WizardState(
    val step: WizardStep = WizardStep.LINK_INPUT,
    val urlInput: String = "",
    val urlError: String? = null,
    val isLoading: Boolean = false,
    val fetchedBundle: FetchedFormBundle? = null,
    val fetchErrorTitle: String? = null,
    val fetchErrorMessage: String? = null,
    val selectedMethod: String = "auto", // auto | paste_key | paste_results | manual
    val learningStage: ExtractionStage = ExtractionStage.SUBMITTING_ATTEMPT,
    val learningMatchedCount: Int = 0,
    val learningTotalCount: Int = 0,
    val learningLiveFeed: List<LearnedLiveItem> = emptyList(),
    val userEmail: String = "",
    val userEmailError: String? = null,
    val submitJunkAttempt: Boolean = true,
    val scorePageContext: ScorePageContext? = null,
)

data class RecallUiState(
    val settings: AppSettings = AppSettings(),
    val screen: AppScreen = AppScreen.MainTabs,
    val backStack: List<AppScreen> = emptyList(),
    val activeTab: PrimaryTab = PrimaryTab.LIBRARY,
    val sortMode: String = "Recent", // Recent | Name | Score
    val activeExamId: Long? = null,
    val activeExamEntity: FormExportEntity? = null,
    val activeResult: ExtractedFormResult? = null,
    val editingQuestion: ExtractedQuestionJson? = null,
    val wizard: WizardState = WizardState(),
    val quizSession: QuizSessionState = QuizSessionState(),
    val flaggedQuestionIndices: Set<Int> = emptySet(),
    val lastAttemptWasPersonalBest: Boolean = false,
    val snackbarMessage: String? = null,
    val showAllWizardPreview: Boolean = false,
    val builderExamTitle: String = "",
)

class RecallViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext: Application = application

    private val settingsStore = AppSettingsStore(application)
    private val extractor = GoogleFormsExtractor()
    private val repository = FormExportRepository(AppDatabase.getInstance(application).formExportDao())

    private val initialSettings = settingsStore.load()
    private val _uiState = MutableStateFlow(
        RecallUiState(
            settings = initialSettings,
            screen = if (initialSettings.onboardingSeen) AppScreen.MainTabs else AppScreen.Onboarding,
        ),
    )
    val uiState: StateFlow<RecallUiState> = _uiState.asStateFlow()

    val savedExams: StateFlow<List<FormExportEntity>> = repository.savedExports
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allAttempts: StateFlow<List<QuizAttemptEntity>> = repository.allAttempts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val hostedDevices: StateFlow<List<HostedDeviceEntity>> = repository.allHostedDevices
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // --- Dynamic HTML Export ---
    fun buildActiveExamHtml(): Pair<String, String>? {
        val active = _uiState.value.activeResult ?: return null
        val examId = _uiState.value.activeExamId ?: 0L
        val fileName = ExamHtmlGenerator.suggestedHtmlFileName(active.payload.title)
        val html = ExamHtmlGenerator.generate(
            payload = active.payload,
            examId = examId,
            liveHostMode = false,
        )
        return fileName to html
    }

    // --- Navigation Helpers ---
    fun navigateTo(target: AppScreen, pushToBackStack: Boolean = true) {
        _uiState.update { state ->
            val nextStack = if (pushToBackStack && state.screen != target) {
                state.backStack + state.screen
            } else {
                state.backStack
            }
            state.copy(screen = target, backStack = nextStack)
        }
    }

    fun navigateBack(): Boolean {
        val current = _uiState.value
        if (current.editingQuestion != null) {
            dismissEditingQuestion()
            return true
        }
        if (current.screen == AppScreen.ImportWizard && current.wizard.step != WizardStep.LINK_INPUT && !current.wizard.isLoading) {
            val prev = when (current.wizard.step) {
                WizardStep.WHAT_WE_FOUND -> WizardStep.LINK_INPUT
                WizardStep.HOW_TO_GET_KEYS -> WizardStep.WHAT_WE_FOUND
                WizardStep.SAFETY_CHECK -> WizardStep.HOW_TO_GET_KEYS
                WizardStep.LEARNING_LIVE -> WizardStep.HOW_TO_GET_KEYS
                WizardStep.LINK_INPUT -> WizardStep.LINK_INPUT
            }
            _uiState.update { it.copy(wizard = it.wizard.copy(step = prev)) }
            return true
        }
        if (current.backStack.isNotEmpty()) {
            val popped = current.backStack.last()
            _uiState.update {
                it.copy(
                    screen = popped,
                    backStack = it.backStack.dropLast(1),
                )
            }
            return true
        }
        if (current.screen != AppScreen.MainTabs) {
            _uiState.update { it.copy(screen = AppScreen.MainTabs) }
            return true
        }
        if (current.activeTab != PrimaryTab.LIBRARY) {
            _uiState.update { it.copy(activeTab = PrimaryTab.LIBRARY) }
            return true
        }
        return false
    }

    fun switchTab(tab: PrimaryTab) {
        _uiState.update {
            it.copy(
                screen = AppScreen.MainTabs,
                backStack = emptyList(),
                activeTab = tab,
            )
        }
    }

    fun finishOnboarding(openImportWizard: Boolean = false) {
        updateSettings { it.copy(onboardingSeen = true) }
        if (openImportWizard) {
            startNewImportWizard()
        } else {
            _uiState.update {
                it.copy(
                    screen = AppScreen.MainTabs,
                    backStack = emptyList(),
                    activeTab = PrimaryTab.LIBRARY,
                )
            }
        }
    }

    // --- Settings ---
    private fun updateSettings(transform: (AppSettings) -> AppSettings) {
        _uiState.update { state ->
            val updated = transform(state.settings)
            settingsStore.save(updated)
            state.copy(settings = updated)
        }
    }

    fun setThemeMode(mode: ThemeMode) = updateSettings { it.copy(themeMode = mode) }
    fun setTrueBlack(enabled: Boolean) = updateSettings { it.copy(trueBlack = enabled) }
    fun setHaptics(enabled: Boolean) = updateSettings { it.copy(hapticsEnabled = enabled) }
    fun setSounds(enabled: Boolean) = updateSettings { it.copy(soundsEnabled = enabled) }
    fun setShowAnswerImmediately(enabled: Boolean) = updateSettings { it.copy(showAnswerImmediately = enabled) }
    fun setFontScale(scale: Float) = updateSettings { it.copy(fontScale = scale.coerceIn(0.85f, 1.25f)) }
    fun setLanguageCode(code: String) = updateSettings { it.copy(languageCode = code) }

    fun cycleSortMode() {
        val order = listOf("Recent", "Name", "Score")
        _uiState.update { state ->
            val next = order[(order.indexOf(state.sortMode) + 1) % order.size]
            state.copy(sortMode = next)
        }
    }

    // --- Import Wizard (Pages 4-9) ---
    fun startNewImportWizard(prefillUrl: String = "") {
        _uiState.update {
            it.copy(
                wizard = WizardState(step = WizardStep.LINK_INPUT, urlInput = prefillUrl),
                showAllWizardPreview = false,
                screen = AppScreen.ImportWizard,
                backStack = listOf(AppScreen.MainTabs),
            )
        }
    }

    fun updateWizardUrl(url: String) {
        _uiState.update {
            it.copy(
                wizard = it.wizard.copy(
                    urlInput = url,
                    urlError = null,
                    fetchErrorTitle = null,
                    fetchErrorMessage = null,
                ),
            )
        }
    }

    fun updateWizardEmail(email: String) {
        _uiState.update {
            it.copy(
                wizard = it.wizard.copy(
                    userEmail = email,
                    userEmailError = null,
                ),
            )
        }
    }

    fun toggleWizardJunkAttempt(enabled: Boolean) {
        _uiState.update {
            it.copy(wizard = it.wizard.copy(submitJunkAttempt = enabled))
        }
    }

    /**
     * Direct Form2JSON-style Google Forms extraction: fetches form structure,
     * submits one dummy attempt (if toggled on and sign-in is not required,
     * using the user's own email when collected), reads View score, and opens Review.
     */
    fun extractDirectLikeForm2Json() {
        val w = _uiState.value.wizard
        if (w.isLoading) return
        val url = w.urlInput.trim()
        if (!GoogleFormsUrlValidator.isValidGoogleFormUrl(url)) {
            _uiState.update {
                it.copy(
                    wizard = it.wizard.copy(
                        urlError = "Enter a valid docs.google.com/forms/... or forms.gle/... link.",
                    ),
                )
            }
            return
        }

        val enteredEmail = w.userEmail.trim()
        val emailValid = Regex("""^[^@\s]+@[^@\s]+\.[^@\s]+$""").matches(enteredEmail)

        _uiState.update {
            it.copy(
                wizard = it.wizard.copy(
                    isLoading = true,
                    urlError = null,
                    userEmailError = null,
                    fetchErrorTitle = null,
                    fetchErrorMessage = null,
                    step = WizardStep.LEARNING_LIVE,
                    learningStage = ExtractionStage.FETCHING_FORM,
                    learningMatchedCount = 0,
                    learningTotalCount = 0,
                    learningLiveFeed = emptyList(),
                    scorePageContext = null,
                ),
            )
        }

        viewModelScope.launch {
            when (val outcome = extractor.fetchFormReadOnly(url)) {
                is FormFetchOutcome.Failure -> {
                    _uiState.update {
                        it.copy(
                            wizard = it.wizard.copy(
                                isLoading = false,
                                step = WizardStep.LINK_INPUT,
                                fetchErrorTitle = outcome.title,
                                fetchErrorMessage = outcome.message,
                            ),
                        )
                    }
                }
                is FormFetchOutcome.Success -> {
                    val bundle = outcome.bundle
                    val signInRequired = bundle.safetyReport.rules
                        .firstOrNull { it.id == "no_signin" }?.passed == false
                    val requiresEmail = bundle.form.metadata.requiresEmailCollection ||
                        bundle.form.fields.any { it.isEmailField }

                    if (!w.submitJunkAttempt) {
                        val structureOnly = extractor.buildStructureOnlyResult(bundle.form)
                        _uiState.update {
                            it.copy(
                                wizard = it.wizard.copy(isLoading = false, fetchedBundle = bundle),
                                activeExamId = null,
                                activeExamEntity = null,
                                activeResult = structureOnly,
                                screen = AppScreen.ReviewAnswers,
                                backStack = listOf(AppScreen.MainTabs),
                            )
                        }
                        return@launch
                    }

                    if (signInRequired) {
                        _uiState.update {
                            it.copy(
                                wizard = it.wizard.copy(
                                    isLoading = false,
                                    fetchedBundle = bundle,
                                    step = WizardStep.SAFETY_CHECK,
                                ),
                            )
                        }
                        return@launch
                    }

                    if (requiresEmail && !emailValid) {
                        _uiState.update {
                            it.copy(
                                wizard = it.wizard.copy(
                                    isLoading = false,
                                    fetchedBundle = bundle,
                                    step = WizardStep.SAFETY_CHECK,
                                    userEmailError = if (enteredEmail.isEmpty()) {
                                        "This form collects emails — enter your own email address."
                                    } else {
                                        "Enter a valid email address."
                                    },
                                ),
                            )
                        }
                        return@launch
                    }

                    _uiState.update {
                        it.copy(
                            wizard = it.wizard.copy(
                                fetchedBundle = bundle,
                                learningStage = ExtractionStage.SUBMITTING_ATTEMPT,
                                learningTotalCount = bundle.form.fields.size,
                            ),
                        )
                    }
                    val result = extractor.submitAndLearnFromBundle(
                        bundle = bundle,
                        fallbackEmail = enteredEmail,
                        onScoreContextReady = { ctx ->
                            _uiState.update {
                                it.copy(wizard = it.wizard.copy(scorePageContext = ctx))
                            }
                        },
                    ) { stage, matched, total, liveFeed ->
                        _uiState.update {
                            it.copy(
                                wizard = it.wizard.copy(
                                    learningStage = stage,
                                    learningMatchedCount = matched,
                                    learningTotalCount = total,
                                    learningLiveFeed = liveFeed,
                                ),
                            )
                        }
                    }
                    val scoreCtx = _uiState.value.wizard.scorePageContext
                    val shouldOpenScoreBrowser = result.payload.answersFound == 0 &&
                        (scoreCtx?.viewScoreUrl != null || scoreCtx?.confirmationHtml != null)
                    // Persist as soon as the answers are learned, so closing the app
                    // before tapping Save can never lose them.
                    val learnedExamId = repository.saveResult(result)
                    val learnedExamEntity = repository.getById(learnedExamId)
                    _uiState.update {
                        val userInBrowser = it.screen == AppScreen.ScoreBrowser
                        it.copy(
                            wizard = it.wizard.copy(isLoading = false),
                            activeExamId = learnedExamId,
                            activeExamEntity = learnedExamEntity,
                            activeResult = if (userInBrowser && (it.activeResult?.payload?.answersFound ?: 0) >= result.payload.answersFound) {
                                it.activeResult
                            } else {
                                result
                            },
                            screen = when {
                                userInBrowser -> AppScreen.ScoreBrowser
                                shouldOpenScoreBrowser -> AppScreen.ScoreBrowser
                                else -> AppScreen.ReviewAnswers
                            },
                            backStack = when {
                                userInBrowser -> it.backStack
                                shouldOpenScoreBrowser -> listOf(AppScreen.MainTabs, AppScreen.ReviewAnswers)
                                else -> listOf(AppScreen.MainTabs)
                            },
                            snackbarMessage = if (!userInBrowser && shouldOpenScoreBrowser) {
                                "Tap View score below, then tap Read answers."
                            } else {
                                it.snackbarMessage
                            },
                        )
                    }
                }
            }
        }
    }

    fun readWizardForm() {
        val w = _uiState.value.wizard
        if (w.isLoading) return
        val url = w.urlInput.trim()
        if (!GoogleFormsUrlValidator.isValidGoogleFormUrl(url)) {
            _uiState.update {
                it.copy(
                    wizard = it.wizard.copy(
                        urlError = "Enter a valid docs.google.com/forms/... or forms.gle/... link.",
                    ),
                )
            }
            return
        }
        _uiState.update {
            it.copy(
                wizard = it.wizard.copy(
                    isLoading = true,
                    fetchErrorTitle = null,
                    fetchErrorMessage = null,
                ),
            )
        }
        viewModelScope.launch {
            when (val outcome = extractor.fetchFormReadOnly(url)) {
                is FormFetchOutcome.Success -> {
                    _uiState.update {
                        it.copy(
                            wizard = it.wizard.copy(
                                isLoading = false,
                                fetchedBundle = outcome.bundle,
                                step = WizardStep.WHAT_WE_FOUND,
                            ),
                        )
                    }
                }
                is FormFetchOutcome.Failure -> {
                    _uiState.update {
                        it.copy(
                            wizard = it.wizard.copy(
                                isLoading = false,
                                fetchErrorTitle = outcome.title,
                                fetchErrorMessage = outcome.message,
                            ),
                        )
                    }
                }
            }
        }
    }

    fun toggleShowAllWizardPreview() {
        _uiState.update { it.copy(showAllWizardPreview = !it.showAllWizardPreview) }
    }

    fun proceedToWizardStep(step: WizardStep) {
        _uiState.update { it.copy(wizard = it.wizard.copy(step = step)) }
    }

    fun selectWizardMethod(method: String) {
        _uiState.update { it.copy(wizard = it.wizard.copy(selectedMethod = method)) }
    }

    fun continueFromMethodSelection() {
        val w = _uiState.value.wizard
        val bundle = w.fetchedBundle ?: return
        when (w.selectedMethod) {
            "auto" -> proceedToWizardStep(WizardStep.SAFETY_CHECK)
            "paste_key" -> navigateTo(AppScreen.PasteBlocks)
            "paste_results" -> navigateTo(AppScreen.PasteResultsPage)
            "manual" -> {
                val res = extractor.buildStructureOnlyResult(bundle.form)
                _uiState.update {
                    it.copy(
                        activeExamId = null,
                        activeExamEntity = null,
                        activeResult = res,
                        screen = AppScreen.ReviewAnswers,
                        backStack = listOf(AppScreen.MainTabs),
                    )
                }
            }
        }
    }

    fun sendOneGuestAttemptAndLearn() {
        val w = _uiState.value.wizard
        val bundle = w.fetchedBundle ?: return
        val signInPassed = bundle.safetyReport.rules
            .firstOrNull { it.id == "no_signin" }?.passed ?: true
        if (!signInPassed) return

        val requiresEmail = bundle.form.metadata.requiresEmailCollection ||
            bundle.form.fields.any { it.isEmailField }
        val enteredEmail = w.userEmail.trim()
        val emailValid = Regex("""^[^@\s]+@[^@\s]+\.[^@\s]+$""").matches(enteredEmail)
        if (requiresEmail && !emailValid) {
            _uiState.update {
                it.copy(
                    wizard = it.wizard.copy(
                        userEmailError = if (enteredEmail.isEmpty()) {
                            "Enter your email address to continue."
                        } else {
                            "Enter a valid email address."
                        },
                    ),
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                wizard = it.wizard.copy(
                    step = WizardStep.LEARNING_LIVE,
                    isLoading = true,
                    userEmailError = null,
                    learningStage = ExtractionStage.SUBMITTING_ATTEMPT,
                    learningMatchedCount = 0,
                    learningTotalCount = bundle.form.fields.size,
                    learningLiveFeed = emptyList(),
                    scorePageContext = null,
                ),
            )
        }
        viewModelScope.launch {
            val result = extractor.submitAndLearnFromBundle(
                bundle = bundle,
                fallbackEmail = enteredEmail,
                onScoreContextReady = { ctx ->
                    _uiState.update {
                        it.copy(wizard = it.wizard.copy(scorePageContext = ctx))
                    }
                },
            ) { stage, matched, total, liveFeed ->
                _uiState.update {
                    it.copy(
                        wizard = it.wizard.copy(
                            learningStage = stage,
                            learningMatchedCount = matched,
                            learningTotalCount = total,
                            learningLiveFeed = liveFeed,
                        ),
                    )
                }
            }
            val scoreCtx = _uiState.value.wizard.scorePageContext
            val shouldOpenScoreBrowser = result.payload.answersFound == 0 &&
                (scoreCtx?.viewScoreUrl != null || scoreCtx?.confirmationHtml != null)
            _uiState.update {
                val userInBrowser = it.screen == AppScreen.ScoreBrowser
                it.copy(
                    wizard = it.wizard.copy(isLoading = false),
                    activeExamId = null,
                    activeExamEntity = null,
                    activeResult = if (userInBrowser && (it.activeResult?.payload?.answersFound ?: 0) >= result.payload.answersFound) {
                        it.activeResult
                    } else {
                        result
                    },
                    screen = when {
                        userInBrowser -> AppScreen.ScoreBrowser
                        shouldOpenScoreBrowser -> AppScreen.ScoreBrowser
                        else -> AppScreen.ReviewAnswers
                    },
                    backStack = when {
                        userInBrowser -> it.backStack
                        shouldOpenScoreBrowser -> listOf(AppScreen.MainTabs, AppScreen.ReviewAnswers)
                        else -> listOf(AppScreen.MainTabs)
                    },
                    snackbarMessage = if (!userInBrowser && shouldOpenScoreBrowser) {
                        "Tap View score below, then tap Read answers."
                    } else {
                        it.snackbarMessage
                    },
                )
            }
        }
    }

    fun openScoreBrowser() {
        val ctx = _uiState.value.wizard.scorePageContext ?: return
        if (ctx.viewScoreUrl == null && ctx.confirmationHtml == null) return
        navigateTo(AppScreen.ScoreBrowser)
    }

    fun applyWebViewScorePage(html: String, plainText: String) {
        val bundle = _uiState.value.wizard.fetchedBundle ?: return
        val result = extractor.applyPastedResultsPage(
            form = bundle.form,
            pastedHtml = html,
            plainText = plainText,
            junkSubmitted = true,
        )
        _uiState.update {
            it.copy(
                wizard = it.wizard.copy(isLoading = false),
                activeExamId = null,
                activeExamEntity = null,
                activeResult = result,
                screen = AppScreen.ReviewAnswers,
                backStack = listOf(AppScreen.MainTabs),
                snackbarMessage = result.payload.statusMessage,
            )
        }
    }

    fun applyPastedResultsHtml(rawHtml: String) {
        val bundle = _uiState.value.wizard.fetchedBundle ?: return
        val result = extractor.applyPastedResultsPage(bundle.form, rawHtml)
        _uiState.update {
            it.copy(
                activeExamId = null,
                activeExamEntity = null,
                activeResult = result,
                screen = AppScreen.ReviewAnswers,
                backStack = listOf(AppScreen.MainTabs),
                snackbarMessage = result.payload.statusMessage,
            )
        }
    }

    // --- Quick Add / Paste Blocks / New Question ---
    fun openPasteBlocks() {
        navigateTo(AppScreen.PasteBlocks)
    }

    fun openNewQuestionBuilder(titleHint: String = "") {
        _uiState.update { it.copy(builderExamTitle = titleHint) }
        navigateTo(AppScreen.NewQuestion)
    }

    fun addQuestionsFromBlocks(examTitle: String, questions: List<ExtractedQuestionJson>) {
        if (questions.isEmpty()) return
        val payload = QuestionBlockParser.buildExamFromQuestions(
            title = examTitle,
            questions = questions,
            sourceLabel = "pasted_blocks",
        )
        val pretty = GoogleFormsJsonBuilder.toPrettyJson(payload)
        val fileName = GoogleFormsUrlValidator.sanitizeFileName(payload.title)
        val res = ExtractedFormResult(
            payload = payload,
            formattedJson = pretty,
            suggestedFileName = fileName,
            extractedAtEpochMs = System.currentTimeMillis(),
        )
        _uiState.update {
            it.copy(
                activeExamId = null,
                activeExamEntity = null,
                activeResult = res,
                screen = AppScreen.ReviewAnswers,
                backStack = listOf(AppScreen.MainTabs),
            )
        }
    }

    fun saveHandwrittenQuestion(
        examTitle: String,
        question: ExtractedQuestionJson,
        addAnother: Boolean,
    ) {
        viewModelScope.launch {
            val existing = _uiState.value.activeResult
            val currentQuestions = if (existing != null && existing.payload.title.equals(examTitle.trim(), ignoreCase = true)) {
                existing.payload.questions + question.copy(index = existing.payload.questions.size + 1)
            } else {
                listOf(question.copy(index = 1))
            }
            val payload = QuestionBlockParser.buildExamFromQuestions(
                title = examTitle.ifBlank { existing?.payload?.title ?: "Custom Exam" },
                questions = currentQuestions,
                sourceLabel = "manual",
            )
            val pretty = GoogleFormsJsonBuilder.toPrettyJson(payload)
            val res = ExtractedFormResult(
                payload = payload,
                formattedJson = pretty,
                suggestedFileName = GoogleFormsUrlValidator.sanitizeFileName(payload.title),
                extractedAtEpochMs = System.currentTimeMillis(),
            )
            val existingId = if (existing != null && existing.payload.title.equals(payload.title, ignoreCase = true)) {
                _uiState.value.activeExamId
            } else {
                null
            }
            val savedId = repository.saveResult(res, existingId)
            val entity = repository.getById(savedId)
            _uiState.update {
                it.copy(
                    activeExamId = savedId,
                    activeExamEntity = entity,
                    activeResult = res,
                    builderExamTitle = payload.title,
                    snackbarMessage = if (addAnother) "Question saved — add the next one!" else "Question saved to ${payload.title}",
                    screen = if (addAnother) AppScreen.NewQuestion else AppScreen.ExamDetail,
                    backStack = if (addAnother) it.backStack else listOf(AppScreen.MainTabs),
                )
            }
        }
    }

    // --- JSON Import ---
    fun importJsonFromText(rawJson: String) {
        viewModelScope.launch {
            GoogleFormsJsonBuilder.fromJson(rawJson).fold(
                onSuccess = { payload ->
                    val pretty = GoogleFormsJsonBuilder.toPrettyJson(payload)
                    val res = ExtractedFormResult(
                        payload = payload,
                        formattedJson = pretty,
                        suggestedFileName = GoogleFormsUrlValidator.sanitizeFileName(payload.title),
                        extractedAtEpochMs = System.currentTimeMillis(),
                    )
                    val savedId = repository.saveResult(res)
                    val entity = repository.getById(savedId)
                    updateSettings { it.copy(onboardingSeen = true) }
                    _uiState.update {
                        it.copy(
                            activeExamId = savedId,
                            activeExamEntity = entity,
                            activeResult = res,
                            screen = AppScreen.JsonInspector,
                            backStack = listOf(AppScreen.MainTabs),
                            snackbarMessage = "Imported \"${payload.title}\" (${payload.totalQuestions} questions)",
                        )
                    }
                },
                onFailure = { err ->
                    notifyMessage(err.message ?: "Could not import JSON file.")
                },
            )
        }
    }

    // --- Review & Save Exam (Page 10) ---
    fun startEditingQuestion(q: ExtractedQuestionJson) {
        _uiState.update { it.copy(editingQuestion = q) }
    }

    fun dismissEditingQuestion() {
        _uiState.update { it.copy(editingQuestion = null) }
    }

    fun saveManualAnswers(questionIndex: Int, newAnswers: List<String>) {
        val current = _uiState.value.activeResult ?: return
        val updatedPayload = QuizEngine.applyManualAnswers(current.payload, questionIndex, newAnswers)
        val pretty = GoogleFormsJsonBuilder.toPrettyJson(updatedPayload)
        val updatedRes = current.copy(payload = updatedPayload, formattedJson = pretty)
        val existingId = _uiState.value.activeExamId

        viewModelScope.launch {
            val savedId = if (existingId != null) {
                repository.saveResult(updatedRes, existingId)
            } else {
                null
            }
            val refreshedEntity = savedId?.let { repository.getById(it) }
            _uiState.update {
                it.copy(
                    activeExamId = savedId ?: it.activeExamId,
                    activeExamEntity = refreshedEntity ?: it.activeExamEntity,
                    activeResult = updatedRes,
                    editingQuestion = null,
                    snackbarMessage = if (newAnswers.any { a -> a.isNotBlank() }) {
                        "Saved answer for Q$questionIndex"
                    } else {
                        "Cleared answer for Q$questionIndex"
                    },
                )
            }
        }
    }

    fun saveActiveExamAndOpenDetail() {
        val current = _uiState.value.activeResult ?: return
        viewModelScope.launch {
            val savedId = repository.saveResult(current, _uiState.value.activeExamId)
            val entity = repository.getById(savedId)
            updateSettings { it.copy(onboardingSeen = true) }
            _uiState.update {
                it.copy(
                    activeExamId = savedId,
                    activeExamEntity = entity,
                    screen = AppScreen.ExamDetail,
                    backStack = listOf(AppScreen.MainTabs),
                    snackbarMessage = "Saved \"${current.payload.title}\" offline",
                )
            }
        }
    }

    // --- Exam Detail & Library ---
    fun openExam(entity: FormExportEntity) {
        val res = repository.toExtractedResult(entity) ?: run {
            notifyMessage("Could not open this exam.")
            return
        }
        _uiState.update {
            it.copy(
                activeExamId = entity.id,
                activeExamEntity = entity,
                activeResult = res,
                screen = AppScreen.ExamDetail,
                backStack = listOf(AppScreen.MainTabs),
            )
        }
    }

    fun deleteActiveExam() {
        val id = _uiState.value.activeExamId ?: return
        viewModelScope.launch {
            repository.deleteExport(id)
            _uiState.update {
                it.copy(
                    activeExamId = null,
                    activeExamEntity = null,
                    activeResult = null,
                    screen = AppScreen.MainTabs,
                    backStack = emptyList(),
                    snackbarMessage = "Exam deleted",
                )
            }
        }
    }

    fun clearAllExams() {
        viewModelScope.launch {
            repository.clearAll()
            _uiState.update {
                it.copy(
                    activeExamId = null,
                    activeExamEntity = null,
                    activeResult = null,
                    snackbarMessage = "All local exams cleared",
                )
            }
        }
    }

    // --- Quiz Runner (Pages 12-16) ---
    fun startQuiz(
        entity: FormExportEntity? = _uiState.value.activeExamEntity,
        missedOnly: Boolean = false,
        resumeFromSaved: Boolean = false,
        onlyIndices: Set<Int>? = null,
    ) {
        val targetResult = if (entity != null) {
            repository.toExtractedResult(entity)
        } else {
            _uiState.value.activeResult
        } ?: return

        val targetId = entity?.id ?: _uiState.value.activeExamId
        val subset = when {
            onlyIndices != null -> onlyIndices
            missedOnly && entity != null -> repository.parseMissedIndices(entity).toSet().takeIf { it.isNotEmpty() }
            else -> null
        }

        val items = QuizEngine.buildQuizItems(
            form = targetResult.payload,
            shuffleQuestions = !resumeFromSaved && subset == null,
            shuffleChoices = !resumeFromSaved,
            includeUngraded = true,
            onlyIndices = subset,
        )
        if (items.isEmpty()) {
            notifyMessage("No questions available for this quiz.")
            return
        }

        val startIdx = if (resumeFromSaved && entity != null) {
            entity.lastResumeIndex.coerceIn(0, items.lastIndex)
        } else {
            0
        }

        _uiState.update {
            it.copy(
                activeExamId = targetId,
                activeExamEntity = entity ?: it.activeExamEntity,
                activeResult = targetResult,
                flaggedQuestionIndices = emptySet(),
                lastAttemptWasPersonalBest = false,
                quizSession = QuizSessionState(
                    phase = QuizPhase.IN_PROGRESS,
                    quizTitle = targetResult.payload.title,
                    items = items,
                    currentIndex = startIdx,
                    startedAtMs = System.currentTimeMillis(),
                ),
                screen = AppScreen.QuizRunner,
                backStack = listOf(AppScreen.MainTabs, AppScreen.ExamDetail),
            )
        }
    }

    fun toggleFlagCurrentQuestion() {
        val item = _uiState.value.quizSession.currentItem ?: return
        _uiState.update { state ->
            val qIdx = item.source.index
            val next = if (qIdx in state.flaggedQuestionIndices) {
                state.flaggedQuestionIndices - qIdx
            } else {
                state.flaggedQuestionIndices + qIdx
            }
            state.copy(flaggedQuestionIndices = next)
        }
    }

    fun selectSingleChoice(choice: String) {
        updateCurrentQuizItem { item ->
            if (item.isChecked) item else item.copy(userSelections = listOf(choice))
        }
    }

    fun toggleMultiChoice(choice: String) {
        updateCurrentQuizItem { item ->
            if (item.isChecked) return@updateCurrentQuizItem item
            val next = if (choice in item.userSelections) item.userSelections - choice else item.userSelections + choice
            item.copy(userSelections = next)
        }
    }

    fun updateQuizTextAnswer(text: String) {
        updateCurrentQuizItem { item ->
            if (item.isChecked) item else item.copy(userTextAnswer = text)
        }
    }

    fun markDontKnowAndCheck() {
        updateCurrentQuizItem { item ->
            if (item.isChecked) return@updateCurrentQuizItem item
            item.copy(
                userSelections = emptyList(),
                userTextAnswer = "",
                isChecked = true,
                isCorrect = if (item.isGradable) false else null,
            )
        }
        playSoundCue(isCorrect = false)
    }

    fun checkCurrentAnswer() {
        var resultCorrect: Boolean? = null
        updateCurrentQuizItem { item ->
            if (item.isChecked) return@updateCurrentQuizItem item
            resultCorrect = QuizEngine.evaluateAnswer(item)
            item.copy(isChecked = true, isCorrect = resultCorrect)
        }
        resultCorrect?.let { playSoundCue(it) }

        if (!_uiState.value.settings.showAnswerImmediately) {
            // Delay reveal until end — move smoothly to next question
            nextQuizQuestion()
        }
    }

    fun nextQuizQuestion() {
        val state = _uiState.value
        val session = state.quizSession
        val nextIdx = session.currentIndex + 1
        if (nextIdx >= session.items.size) {
            finishQuizSession()
        } else {
            _uiState.update {
                it.copy(quizSession = session.copy(currentIndex = nextIdx))
            }
            state.activeExamId?.let { id ->
                viewModelScope.launch { repository.updateResumeIndex(id, nextIdx) }
            }
        }
    }

    private fun finishQuizSession() {
        val state = _uiState.value
        val finished = state.quizSession.copy(
            phase = QuizPhase.SUMMARY,
            finishedAtMs = System.currentTimeMillis(),
            items = state.quizSession.items.map { item ->
                if (!item.isChecked) {
                    item.copy(isChecked = true, isCorrect = QuizEngine.evaluateAnswer(item))
                } else {
                    item
                }
            },
        )
        val gradable = finished.gradableCount
        val correct = finished.correctCount
        val wrong = finished.wrongCount
        val pct = if (gradable > 0) ((correct.toFloat() / gradable) * 100f).toInt() else 100
        val missedIndices = finished.items
            .filter { it.isGradable && it.isCorrect == false }
            .map { it.source.index }

        val prevBest = state.activeExamEntity?.bestScorePct ?: 0
        val isBest = gradable > 0 && pct >= prevBest && pct > 0

        _uiState.update {
            it.copy(
                quizSession = finished,
                lastAttemptWasPersonalBest = isBest,
                screen = AppScreen.QuizResults,
            )
        }

        state.activeExamId?.let { examId ->
            viewModelScope.launch {
                repository.recordAttempt(
                    examId = examId,
                    examTitle = finished.quizTitle,
                    scorePct = pct,
                    correctCount = correct,
                    totalGradable = gradable,
                    wrongCount = wrong,
                    elapsedSeconds = finished.elapsedSeconds,
                    missedIndices = missedIndices,
                )
                val updatedEntity = repository.getById(examId)
                _uiState.update { it.copy(activeExamEntity = updatedEntity) }
            }
        }
    }

    fun retryMissedFromCurrentResults() {
        val missed = _uiState.value.quizSession.items
            .filter { it.isGradable && it.isCorrect == false }
            .map { it.source.index }
            .toSet()
        startQuiz(onlyIndices = missed.takeIf { it.isNotEmpty() })
    }

    private fun updateCurrentQuizItem(transform: (QuizQuestionItem) -> QuizQuestionItem) {
        _uiState.update { state ->
            val session = state.quizSession
            val idx = session.currentIndex
            if (idx !in session.items.indices) return@update state
            val list = session.items.toMutableList()
            list[idx] = transform(list[idx])
            state.copy(quizSession = session.copy(items = list))
        }
    }

    private fun playSoundCue(isCorrect: Boolean) {
        if (!_uiState.value.settings.soundsEnabled) return
        try {
            val tone = if (isCorrect) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_NACK
            ToneGenerator(AudioManager.STREAM_MUSIC, 60).startTone(tone, 110)
        } catch (_: Exception) {
        }
    }

    fun buildExportAllJson(exams: List<FormExportEntity>): String {
        val body = exams.joinToString(",\n") { it.formattedJson }
        return "{\n  \"schema\": \"recall.backup.v1\",\n  \"count\": ${exams.size},\n  \"exams\": [\n$body\n  ]\n}"
    }

    fun notifyMessage(msg: String) {
        _uiState.update { it.copy(snackbarMessage = msg) }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }
}
