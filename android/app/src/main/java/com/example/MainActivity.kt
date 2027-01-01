package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.forms.QuestionBlockParser
import com.example.ui.AppScreen
import com.example.ui.PrimaryTab
import com.example.ui.RecallViewModel
import com.example.ui.components.FloatingNavDestination
import com.example.ui.components.ManualAnswerSheet
import com.example.ui.components.RecallFloatingNavBar
import com.example.ui.screens.ExamDetailScreen
import com.example.ui.screens.ImportHubScreen
import com.example.ui.screens.ImportWizardScreen
import com.example.ui.screens.JsonInspectorScreen
import com.example.ui.screens.LanguagePickerScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.MissedReviewScreen
import com.example.ui.screens.NewQuestionScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PasteBlocksScreen
import com.example.ui.screens.PasteResultsPageScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.QuizResultsScreen
import com.example.ui.screens.RecallQuizRunnerScreen
import com.example.ui.screens.ReviewAnswersScreen
import com.example.ui.screens.ScoreBrowserScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.Form2JsonTheme
import com.example.ui.theme.LocalRecallStrings
import com.example.util.JsonFileHelper
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RecallRoot()
        }
    }
}

@Composable
private fun RecallRoot(
    viewModel: RecallViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val savedExams by viewModel.savedExams.collectAsStateWithLifecycle()
    val allAttempts by viewModel.allAttempts.collectAsStateWithLifecycle()
    val hostedDevices by viewModel.hostedDevices.collectAsStateWithLifecycle()

    val forceRtl = when (uiState.settings.languageCode) {
        "ar" -> true
        "en" -> false
        else -> Locale.getDefault().language == "ar" || Locale.getDefault().language == "ur"
    }

    Form2JsonTheme(
        themeMode = uiState.settings.themeMode,
        trueBlack = uiState.settings.trueBlack,
        fontScaleMultiplier = uiState.settings.fontScale,
        forceRtl = forceRtl,
    ) {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val snackbarHostState = remember { SnackbarHostState() }

        // SAF Save .json launcher (single exam or full backup)
        var pendingSavePayload by remember { mutableStateOf<Pair<String, String>?>(null) }
        val createDocumentLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("application/json"),
        ) { uri ->
            val pending = pendingSavePayload
            pendingSavePayload = null
            if (uri != null && pending != null) {
                val (fileName, jsonContent) = pending
                scope.launch {
                    val ok = JsonFileHelper.writeJsonToUri(context, uri, jsonContent)
                    viewModel.notifyMessage(
                        if (ok) "Saved $fileName" else "Failed to save JSON file.",
                    )
                }
            }
        }

        // SAF Save .html launcher for dynamic offline HTML exam export
        var pendingHtmlPayload by remember { mutableStateOf<Pair<String, String>?>(null) }
        val createHtmlLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument("text/html"),
        ) { uri ->
            val pending = pendingHtmlPayload
            pendingHtmlPayload = null
            if (uri != null && pending != null) {
                val (fileName, htmlContent) = pending
                scope.launch {
                    val ok = JsonFileHelper.writeJsonToUri(context, uri, htmlContent)
                    viewModel.notifyMessage(
                        if (ok) "Saved $fileName" else "Failed to save HTML file.",
                    )
                }
            }
        }

        // SAF Import .json launcher (zero storage permissions)
        val openDocumentLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument(),
        ) { uri ->
            if (uri != null) {
                scope.launch {
                    val content = JsonFileHelper.readTextFromUri(context, uri)
                    if (content != null) {
                        viewModel.importJsonFromText(content)
                    } else {
                        viewModel.notifyMessage("Could not read selected file.")
                    }
                }
            }
        }

        val launchJsonImporter = {
            openDocumentLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
        }

        val exportJson: (String, String) -> Unit = { fileName, json ->
            pendingSavePayload = fileName to json
            createDocumentLauncher.launch(fileName)
        }

        val exportHtml: () -> Unit = {
            val pair = viewModel.buildActiveExamHtml()
            if (pair != null) {
                pendingHtmlPayload = pair
                createHtmlLauncher.launch(pair.first)
            }
        }

        val shareJson: (String, String) -> Unit = { fileName, json ->
            scope.launch {
                val shareIntent = JsonFileHelper.createShareIntent(
                    context = context,
                    fileName = fileName,
                    jsonContent = json,
                )
                if (shareIntent != null) {
                    context.startActivity(shareIntent)
                } else {
                    viewModel.notifyMessage("Could not share JSON file.")
                }
            }
        }

        LaunchedEffect(Unit) {
            if (BuildConfig.DEBUG) {
                val activity = context as? android.app.Activity
                val flowUrl = activity?.intent?.getStringExtra("recallFlowTest")
                val flowCheck = activity?.intent?.getStringExtra("recallFlowCheck")
                if (!flowUrl.isNullOrBlank()) {
                    FlowProbe.runImport(viewModel, context.applicationContext, flowUrl)
                    return@LaunchedEffect
                }
                if (!flowCheck.isNullOrBlank()) {
                    FlowProbe.runCheck(viewModel, context.applicationContext)
                    return@LaunchedEffect
                }
                ScreenshotDemo.apply(
                    viewModel = viewModel,
                    shot = (context as? android.app.Activity)?.intent?.getStringExtra("recallShot"),
                )
            }
        }

        LaunchedEffect(uiState.snackbarMessage) {
            val msg = uiState.snackbarMessage ?: return@LaunchedEffect
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeSnackbar()
        }

        // Back handling across all Recall screens & wizard steps
        val canHandleBack = uiState.editingQuestion != null ||
            uiState.screen != AppScreen.MainTabs ||
            uiState.activeTab != PrimaryTab.LIBRARY

        BackHandler(enabled = canHandleBack) {
            viewModel.navigateBack()
        }

        // Manual answer editor modal bottom sheet (shared by ReviewAnswers & ExamDetail)
        uiState.editingQuestion?.let { targetQuestion ->
            ManualAnswerSheet(
                question = targetQuestion,
                onSave = { newAnswers ->
                    viewModel.saveManualAnswers(targetQuestion.index, newAnswers)
                },
                onDismiss = viewModel::dismissEditingQuestion,
            )
        }

        val s = LocalRecallStrings.current
        val navDestinations = listOf(
            FloatingNavDestination(
                key = PrimaryTab.LIBRARY.name,
                label = s.navLibrary,
                selectedIcon = Icons.Filled.MenuBook,
                unselectedIcon = Icons.Outlined.MenuBook,
                testTag = "nav_library",
            ),
            FloatingNavDestination(
                key = PrimaryTab.IMPORT.name,
                label = s.navImport,
                selectedIcon = Icons.Filled.Download,
                unselectedIcon = Icons.Outlined.Download,
                testTag = "nav_import",
            ),
            FloatingNavDestination(
                key = PrimaryTab.PROGRESS.name,
                label = s.navProgress,
                selectedIcon = Icons.Filled.TrendingUp,
                unselectedIcon = Icons.Outlined.TrendingUp,
                testTag = "nav_progress",
            ),
            FloatingNavDestination(
                key = PrimaryTab.SETTINGS.name,
                label = s.navSettings,
                selectedIcon = Icons.Filled.Settings,
                unselectedIcon = Icons.Outlined.Settings,
                testTag = "nav_settings",
            ),
        )

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 840.dp
            val showPrimaryNav = uiState.screen == AppScreen.MainTabs

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(
                            bottom = if (showPrimaryNav && !useNavRail) 78.dp else 8.dp,
                        ),
                    )
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useNavRail && showPrimaryNav) {
                            NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                                navDestinations.forEach { dest ->
                                    val tab = PrimaryTab.valueOf(dest.key)
                                    val selected = uiState.activeTab == tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { viewModel.switchTab(tab) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label,
                                            )
                                        },
                                        label = { Text(dest.label) },
                                        modifier = Modifier.testTag("rail_${dest.key.lowercase()}"),
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                            AnimatedContent(
                                targetState = uiState.screen,
                                transitionSpec = {
                                    (fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) +
                                        slideInVertically(spring(stiffness = Spring.StiffnessMediumLow)) { it / 32 }) togetherWith
                                        fadeOut()
                                },
                                label = "recall_screen_transition",
                            ) { screen ->
                                when (screen) {
                                    AppScreen.Onboarding -> OnboardingScreen(
                                        onImportFormClick = { viewModel.finishOnboarding(openImportWizard = true) },
                                        onImportJsonClick = launchJsonImporter,
                                        onSkipToLibrary = { viewModel.finishOnboarding(openImportWizard = false) },
                                    )

                                    AppScreen.MainTabs -> {
                                        AnimatedContent(
                                            targetState = uiState.activeTab,
                                            transitionSpec = {
                                                fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) togetherWith fadeOut()
                                            },
                                            label = "recall_tab_transition",
                                        ) { tab ->
                                            when (tab) {
                                                PrimaryTab.LIBRARY -> LibraryScreen(
                                                    exams = savedExams,
                                                    sortMode = uiState.sortMode,
                                                    onCycleSortMode = viewModel::cycleSortMode,
                                                    onOpenExam = viewModel::openExam,
                                                    onResumeExam = { exam ->
                                                        viewModel.startQuiz(entity = exam, resumeFromSaved = true)
                                                    },
                                                    onPracticeMissedExam = { exam ->
                                                        viewModel.startQuiz(entity = exam, missedOnly = true)
                                                    },
                                                    onOpenImportHub = { viewModel.switchTab(PrimaryTab.IMPORT) },
                                                )

                                                PrimaryTab.IMPORT -> ImportHubScreen(
                                                    onGoogleFormClick = { viewModel.startNewImportWizard() },
                                                    onPasteBlocksClick = viewModel::openPasteBlocks,
                                                    onCopyAiPromptClick = {
                                                        JsonFileHelper.copyToClipboard(
                                                            context = context,
                                                            label = "Recall AI Prompt",
                                                            text = QuestionBlockParser.AI_PROMPT_TEMPLATE,
                                                        )
                                                        viewModel.notifyMessage("AI prompt copied — paste it with your exam screenshots!")
                                                    },
                                                    onWriteByHandClick = { viewModel.openNewQuestionBuilder() },
                                                    onImportJsonFileClick = launchJsonImporter,
                                                )

                                                PrimaryTab.PROGRESS -> ProgressScreen(
                                                    exams = savedExams,
                                                    attempts = allAttempts,
                                                    onOpenExam = viewModel::openExam,
                                                    onGoToLibrary = { viewModel.switchTab(PrimaryTab.LIBRARY) },
                                                )

                                                PrimaryTab.SETTINGS -> SettingsScreen(
                                                    settings = uiState.settings,
                                                    exams = savedExams,
                                                    onToggleHaptics = viewModel::setHaptics,
                                                    onToggleSounds = viewModel::setSounds,
                                                    onToggleShowAnswerImmediately = viewModel::setShowAnswerImmediately,
                                                    onSelectThemeMode = viewModel::setThemeMode,
                                                    onToggleTrueBlack = viewModel::setTrueBlack,
                                                    onFontScaleChange = viewModel::setFontScale,
                                                    onOpenLanguagePicker = { viewModel.navigateTo(AppScreen.LanguagePicker) },
                                                    onExportAll = {
                                                        val backupJson = viewModel.buildExportAllJson(savedExams)
                                                        exportJson("recall_backup.json", backupJson)
                                                    },
                                                    onClearAllExams = viewModel::clearAllExams,
                                                )
                                            }
                                        }
                                    }

                                    AppScreen.ImportWizard -> ImportWizardScreen(
                                        wizard = uiState.wizard,
                                        recentExams = savedExams,
                                        showAllPreview = uiState.showAllWizardPreview,
                                        onBack = { viewModel.navigateBack() },
                                        onUrlChange = viewModel::updateWizardUrl,
                                        onPasteClick = {
                                            val pasted = JsonFileHelper.readClipboardText(context)
                                            if (pasted != null) {
                                                viewModel.updateWizardUrl(pasted)
                                            } else {
                                                viewModel.notifyMessage("Clipboard is empty")
                                            }
                                        },
                                        onToggleJunkAttempt = viewModel::toggleWizardJunkAttempt,
                                        onExtractDirectClick = viewModel::extractDirectLikeForm2Json,
                                        onReadQuestionsClick = viewModel::readWizardForm,
                                        onOpenRecentExam = viewModel::openExam,
                                        onToggleShowAllPreview = viewModel::toggleShowAllWizardPreview,
                                        onGoToMethodSelection = {
                                            viewModel.proceedToWizardStep(com.example.ui.WizardStep.HOW_TO_GET_KEYS)
                                        },
                                        onSelectMethod = viewModel::selectWizardMethod,
                                        onContinueFromMethod = viewModel::continueFromMethodSelection,
                                        onEmailChange = viewModel::updateWizardEmail,
                                        onConfirmSendAttempt = viewModel::sendOneGuestAttemptAndLearn,
                                        onFallbackPasteKey = { viewModel.navigateTo(AppScreen.PasteBlocks) },
                                        onFallbackManual = {
                                            viewModel.selectWizardMethod("manual")
                                            viewModel.continueFromMethodSelection()
                                        },
                                        onCheckScoreClick = viewModel::openScoreBrowser,
                                    )

                                    AppScreen.PasteBlocks -> PasteBlocksScreen(
                                        onBack = { viewModel.navigateBack() },
                                        onAddParsedQuestions = viewModel::addQuestionsFromBlocks,
                                    )

                                    AppScreen.NewQuestion -> NewQuestionScreen(
                                        initialExamTitle = uiState.builderExamTitle,
                                        onBack = { viewModel.navigateBack() },
                                        onSaveQuestion = viewModel::saveHandwrittenQuestion,
                                    )

                                    AppScreen.PasteResultsPage -> PasteResultsPageScreen(
                                        onBack = { viewModel.navigateBack() },
                                        onParseResultsHtml = viewModel::applyPastedResultsHtml,
                                    )

                                    AppScreen.ScoreBrowser -> {
                                        val scoreCtx = uiState.wizard.scorePageContext
                                        if (scoreCtx != null) {
                                            ScoreBrowserScreen(
                                                contextData = scoreCtx,
                                                onBack = { viewModel.navigateBack() },
                                                onReadAnswers = viewModel::applyWebViewScorePage,
                                            )
                                        }
                                    }

                                    AppScreen.ReviewAnswers -> {
                                        val active = uiState.activeResult
                                        if (active != null) {
                                            val hasScorePage = uiState.wizard.scorePageContext?.let {
                                                it.viewScoreUrl != null || it.confirmationHtml != null
                                            } == true
                                            ReviewAnswersScreen(
                                                result = active,
                                                onBack = { viewModel.navigateBack() },
                                                onEditQuestion = viewModel::startEditingQuestion,
                                                onSaveExam = viewModel::saveActiveExamAndOpenDetail,
                                                hasScorePage = hasScorePage,
                                                onOpenScorePage = viewModel::openScoreBrowser,
                                            )
                                        }
                                    }

                                    AppScreen.ExamDetail -> {
                                        val active = uiState.activeResult
                                        if (active != null) {
                                            val examAttempts = remember(allAttempts, uiState.activeExamId) {
                                                allAttempts.filter { it.examId == uiState.activeExamId }
                                            }
                                            ExamDetailScreen(
                                                entity = uiState.activeExamEntity,
                                                result = active,
                                                attempts = examAttempts,
                                                onBack = { viewModel.switchTab(PrimaryTab.LIBRARY) },
                                                onStartQuiz = {
                                                    viewModel.startQuiz(
                                                        entity = uiState.activeExamEntity,
                                                        missedOnly = false,
                                                        resumeFromSaved = false,
                                                    )
                                                },
                                                onPracticeMissed = {
                                                    viewModel.startQuiz(
                                                        entity = uiState.activeExamEntity,
                                                        missedOnly = true,
                                                    )
                                                },
                                                onOpenReviewAnswers = { viewModel.navigateTo(AppScreen.ReviewAnswers) },
                                                onOpenJsonInspector = { viewModel.navigateTo(AppScreen.JsonInspector) },
                                                onExportJson = { exportJson(active.suggestedFileName, active.formattedJson) },
                                                onShareJson = { shareJson(active.suggestedFileName, active.formattedJson) },
                                                onDeleteExam = viewModel::deleteActiveExam,
                                                onExportHtml = exportHtml,
                                            )
                                        }
                                    }

                                    AppScreen.QuizRunner -> RecallQuizRunnerScreen(
                                        session = uiState.quizSession,
                                        flaggedIndices = uiState.flaggedQuestionIndices,
                                        hapticsEnabled = uiState.settings.hapticsEnabled,
                                        showAnswerImmediately = uiState.settings.showAnswerImmediately,
                                        onClose = { viewModel.navigateTo(AppScreen.ExamDetail, pushToBackStack = false) },
                                        onToggleFlag = viewModel::toggleFlagCurrentQuestion,
                                        onSelectSingle = viewModel::selectSingleChoice,
                                        onToggleMulti = viewModel::toggleMultiChoice,
                                        onTextChange = viewModel::updateQuizTextAnswer,
                                        onDontKnow = viewModel::markDontKnowAndCheck,
                                        onCheckAnswer = viewModel::checkCurrentAnswer,
                                        onNextQuestion = viewModel::nextQuizQuestion,
                                    )

                                    AppScreen.QuizResults -> QuizResultsScreen(
                                        session = uiState.quizSession,
                                        isPersonalBest = uiState.lastAttemptWasPersonalBest,
                                        onClose = { viewModel.navigateTo(AppScreen.ExamDetail, pushToBackStack = false) },
                                        onReviewMissed = { viewModel.navigateTo(AppScreen.MissedReview) },
                                        onRetryMissed = viewModel::retryMissedFromCurrentResults,
                                        onRetryAll = {
                                            viewModel.startQuiz(
                                                entity = uiState.activeExamEntity,
                                                missedOnly = false,
                                                resumeFromSaved = false,
                                            )
                                        },
                                    )

                                    AppScreen.MissedReview -> MissedReviewScreen(
                                        session = uiState.quizSession,
                                        onBack = { viewModel.navigateBack() },
                                        onPracticeMissed = viewModel::retryMissedFromCurrentResults,
                                    )

                                    AppScreen.JsonInspector -> {
                                        val active = uiState.activeResult
                                        if (active != null) {
                                            JsonInspectorScreen(
                                                result = active,
                                                onBack = { viewModel.navigateBack() },
                                                onShareJson = { shareJson(active.suggestedFileName, active.formattedJson) },
                                                onCopyJson = {
                                                    JsonFileHelper.copyToClipboard(
                                                        context = context,
                                                        label = active.suggestedFileName,
                                                        text = active.formattedJson,
                                                    )
                                                    viewModel.notifyMessage("JSON copied to clipboard")
                                                },
                                                onEditFields = { viewModel.navigateTo(AppScreen.ReviewAnswers) },
                                                onUseExam = {
                                                    if (uiState.activeExamId != null) {
                                                        viewModel.navigateTo(AppScreen.ExamDetail, pushToBackStack = false)
                                                    } else {
                                                        viewModel.saveActiveExamAndOpenDetail()
                                                    }
                                                },
                                            )
                                        }
                                    }

                                    AppScreen.LanguagePicker -> LanguagePickerScreen(
                                        currentCode = uiState.settings.languageCode,
                                        onBack = { viewModel.navigateBack() },
                                        onSelectLanguage = { code ->
                                            viewModel.setLanguageCode(code)
                                            viewModel.notifyMessage(
                                                when (code) {
                                                    "ar" -> "Switched layout to Arabic (RTL)"
                                                    "en" -> "Switched layout to English (LTR)"
                                                    else -> "Following phone language"
                                                },
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    }

                    // Floating Recall 4-tab pill dock on compact & medium screens
                    if (showPrimaryNav && !useNavRail) {
                        RecallFloatingNavBar(
                            destinations = navDestinations,
                            selectedKey = uiState.activeTab.name,
                            hapticsEnabled = uiState.settings.hapticsEnabled,
                            onSelect = { key -> viewModel.switchTab(PrimaryTab.valueOf(key)) },
                            modifier = Modifier.align(Alignment.BottomCenter),
                        )
                    }
                }
            }
        }
    }
}
