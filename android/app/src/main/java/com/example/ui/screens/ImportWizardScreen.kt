package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Link
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.FormExportEntity
import com.example.data.model.ExtractionStage
import com.example.ui.WizardState
import com.example.ui.WizardStep
import com.example.ui.components.BidiText
import com.example.ui.components.RecallCategoryIcon
import com.example.ui.components.RecallCircleBackButton
import com.example.ui.components.RecallScoreRing
import com.example.ui.components.RecallStepDots
import com.example.ui.components.bouncePressScale
import com.example.ui.theme.ArabicRecallStrings
import com.example.ui.theme.LocalRecallColors
import com.example.ui.theme.LocalRecallStrings

@Composable
fun ImportWizardScreen(
    wizard: WizardState,
    recentExams: List<FormExportEntity>,
    showAllPreview: Boolean,
    onBack: () -> Unit,
    onUrlChange: (String) -> Unit,
    onPasteClick: () -> Unit,
    onToggleJunkAttempt: (Boolean) -> Unit,
    onExtractDirectClick: () -> Unit,
    onReadQuestionsClick: () -> Unit,
    onOpenRecentExam: (FormExportEntity) -> Unit,
    onToggleShowAllPreview: () -> Unit,
    onGoToMethodSelection: () -> Unit,
    onSelectMethod: (String) -> Unit,
    onContinueFromMethod: () -> Unit,
    onEmailChange: (String) -> Unit,
    onConfirmSendAttempt: () -> Unit,
    onFallbackPasteKey: () -> Unit,
    onFallbackManual: () -> Unit,
    onCheckScoreClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val s = LocalRecallStrings.current
    Box(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(modifier = Modifier.fillMaxSize().widthIn(max = 680.dp)) {
            // Top bar with circular back button + 3-step pill dots
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                RecallCircleBackButton(onClick = onBack)
                when (wizard.step) {
                    WizardStep.LINK_INPUT -> RecallStepDots(currentStep = 0)
                    WizardStep.WHAT_WE_FOUND -> RecallStepDots(currentStep = 1)
                    WizardStep.HOW_TO_GET_KEYS -> RecallStepDots(currentStep = 2)
                    WizardStep.SAFETY_CHECK -> Text(
                        text = s.safetyCheckTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    WizardStep.LEARNING_LIVE -> Spacer(modifier = Modifier.width(48.dp))
                }
                Spacer(modifier = Modifier.width(48.dp))
            }

            AnimatedContent(
                targetState = wizard.step,
                transitionSpec = {
                    (fadeIn() + slideInHorizontally { it / 5 }) togetherWith
                        (fadeOut() + slideOutHorizontally { -it / 5 })
                },
                label = "wizard_step",
                modifier = Modifier.weight(1f),
            ) { step ->
                when (step) {
                    WizardStep.LINK_INPUT -> WizardStep1Link(
                        wizard = wizard,
                        recentExams = recentExams,
                        onUrlChange = onUrlChange,
                        onPasteClick = onPasteClick,
                        onEmailChange = onEmailChange,
                        onToggleJunkAttempt = onToggleJunkAttempt,
                        onExtractDirectClick = onExtractDirectClick,
                        onReadClick = onReadQuestionsClick,
                        onOpenRecent = onOpenRecentExam,
                    )
                    WizardStep.WHAT_WE_FOUND -> WizardStep2Found(
                        wizard = wizard,
                        showAll = showAllPreview,
                        onToggleShowAll = onToggleShowAllPreview,
                        onNext = onGoToMethodSelection,
                    )
                    WizardStep.HOW_TO_GET_KEYS -> WizardStep3Method(
                        selectedMethod = wizard.selectedMethod,
                        onSelectMethod = onSelectMethod,
                        onContinue = onContinueFromMethod,
                    )
                    WizardStep.SAFETY_CHECK -> WizardSafetyCheckStep(
                        wizard = wizard,
                        onEmailChange = onEmailChange,
                        onConfirmSend = onConfirmSendAttempt,
                        onCancel = onBack,
                        onFallbackPasteKey = onFallbackPasteKey,
                        onFallbackManual = onFallbackManual,
                    )
                    WizardStep.LEARNING_LIVE -> WizardLearningLiveStep(
                        wizard = wizard,
                        onCheckScoreClick = onCheckScoreClick,
                    )
                }
            }
        }
    }
}

@Composable
private fun WizardStep1Link(
    wizard: WizardState,
    recentExams: List<FormExportEntity>,
    onUrlChange: (String) -> Unit,
    onPasteClick: () -> Unit,
    onEmailChange: (String) -> Unit,
    onToggleJunkAttempt: (Boolean) -> Unit,
    onExtractDirectClick: () -> Unit,
    onReadClick: () -> Unit,
    onOpenRecent: (FormExportEntity) -> Unit,
) {
    val rc = LocalRecallColors.current
    val s = LocalRecallStrings.current
    val isRtlApp = s === ArabicRecallStrings
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Text(
                    text = s.stepOf(1, 3),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = s.pasteFormLinkTitle,
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = s.pasteFormLinkSub,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(rc.violetSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Link,
                                contentDescription = null,
                                tint = rc.onVioletSoft,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        OutlinedTextField(
                            value = wizard.urlInput,
                            onValueChange = onUrlChange,
                            placeholder = { Text("docs.google.com/forms/d/e/...") },
                            singleLine = true,
                            enabled = !wizard.isLoading,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                disabledBorderColor = Color.Transparent,
                            ),
                            modifier = Modifier.weight(1f).testTag("wizard_url_input"),
                        )
                        Surface(
                            onClick = onPasteClick,
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.height(48.dp).testTag("wizard_paste_button"),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = s.pasteBtn,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.background,
                                )
                            }
                        }
                    }
                }
                if (wizard.urlError != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = wizard.urlError,
                        style = MaterialTheme.typography.bodySmall,
                        color = rc.onCoralContainer,
                    )
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = s.submitJunkTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = s.submitJunkSub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = wizard.submitJunkAttempt,
                                onCheckedChange = onToggleJunkAttempt,
                                modifier = Modifier.testTag("wizard_junk_attempt_switch"),
                            )
                        }
                        if (wizard.submitJunkAttempt) {
                            OutlinedTextField(
                                value = wizard.userEmail,
                                onValueChange = onEmailChange,
                                label = { Text(s.yourEmailOptionalLabel) },
                                placeholder = { Text("you@example.com") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Email,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("wizard_step1_email_input"),
                            )
                        }
                    }
                }
            }

            if (wizard.fetchErrorTitle != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = rc.coralContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = wizard.fetchErrorTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = rc.onCoralContainer,
                            )
                            Text(
                                text = wizard.fetchErrorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = rc.onCoralContainer,
                            )
                        }
                    }
                }
            }

            if (recentExams.isNotEmpty()) {
                item {
                    Text(
                        text = s.recentlyImported,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                itemsIndexed(recentExams.take(2)) { _, exam ->
                    Surface(
                        onClick = { onOpenRecent(exam) },
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            RecallCategoryIcon(title = exam.title, size = 40.dp)
                            BidiText(
                                text = exam.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${exam.totalQuestions} Qs",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 16.dp, top = 8.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = if (isRtlApp) "يستخدم طريقة Form2JSON لروابط Google Forms العامة."
                    else "Uses Form2JSON logic for public Google Forms links.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            val interaction = remember { MutableInteractionSource() }
            Button(
                onClick = onExtractDirectClick,
                enabled = !wizard.isLoading && wizard.urlInput.isNotBlank(),
                interactionSource = interaction,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .bouncePressScale(interaction)
                    .testTag("wizard_extract_direct_button"),
            ) {
                if (wizard.isLoading) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.4.dp,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(s.extractingAnswers)
                } else {
                    Text(
                        text = if (wizard.submitJunkAttempt) s.getExamAnswers else s.readQuestionsOnly,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            TextButton(
                onClick = onReadClick,
                enabled = !wizard.isLoading && wizard.urlInput.isNotBlank(),
                modifier = Modifier.fillMaxWidth().testTag("wizard_read_button"),
            ) {
                Text(s.previewStepByStep)
            }
        }
    }
}

@Composable
private fun WizardStep2Found(
    wizard: WizardState,
    showAll: Boolean,
    onToggleShowAll: () -> Unit,
    onNext: () -> Unit,
) {
    val rc = LocalRecallColors.current
    val s = LocalRecallStrings.current
    val isRtlApp = s === ArabicRecallStrings
    val form = wizard.fetchedBundle?.form ?: return
    val groupedTypes = remember(form) {
        form.fields.groupingBy { it.type.displayLabel }.eachCount().entries.sortedByDescending { it.value }
    }
    val previewList = if (showAll) form.fields else form.fields.take(3)

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 8.dp),
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(bottom = 16.dp),
        ) {
            item {
                Text(s.stepOf(2, 3), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = s.whatWeFound,
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = form.fields.size.toString(),
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = if (isRtlApp) "سؤالاً\nفي ${groupedTypes.size} أنواع"
                        else "questions\nin ${groupedTypes.size} type${if (groupedTypes.size == 1) "" else "s"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    groupedTypes.take(2).forEachIndexed { idx, (label, count) ->
                        val bg = if (idx == 0) rc.violetSoft else rc.limeContainer
                        val fg = if (idx == 0) rc.onVioletSoft else rc.onLimeContainer
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(20.dp))
                                .background(bg)
                                .padding(16.dp),
                        ) {
                            Text(
                                text = count.toString(),
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = fg,
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = fg,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (showAll) "All ${form.fields.size}" else "First three",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    if (form.fields.size > 3) {
                        TextButton(onClick = onToggleShowAll) {
                            Text(if (showAll) "Show less" else "See all ${form.fields.size}")
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        previewList.forEachIndexed { idx, q ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                Text(
                                    text = "%02d".format(idx + 1),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    BidiText(
                                        text = q.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(if (q.choices.size == 2) rc.limeContainer else rc.violetSoft)
                                            .padding(horizontal = 9.dp, vertical = 3.dp),
                                    ) {
                                        Text(
                                            text = if (q.choices.isNotEmpty()) "${q.choices.size} choices" else q.type.displayLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (q.choices.size == 2) rc.onLimeContainer else rc.onVioletSoft,
                                        )
                                    }
                                }
                            }
                            if (idx < previewList.lastIndex) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .background(MaterialTheme.colorScheme.outline),
                                )
                            }
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = rc.coralContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Answers found: 0 of ${form.fields.size}. You add them in the next step.",
                        style = MaterialTheme.typography.bodySmall,
                        color = rc.onCoralContainer,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }
        }

        val interaction = remember { MutableInteractionSource() }
        Button(
            onClick = onNext,
            interactionSource = interaction,
            shape = RoundedCornerShape(50),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp, top = 8.dp)
                .height(56.dp)
                .bouncePressScale(interaction)
                .testTag("wizard_add_answers_button"),
        ) {
            Text(s.addTheAnswers, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(20.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WizardStep3Method(
    selectedMethod: String,
    onSelectMethod: (String) -> Unit,
    onContinue: () -> Unit,
) {
    val rc = LocalRecallColors.current
    val s = LocalRecallStrings.current
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(s.stepOf(3, 3), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = s.howShouldIGetAnswers,
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.Bold,
                )
            }

            item {
                val selected = selectedMethod == "auto"
                Surface(
                    onClick = { onSelectMethod("auto") },
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        if (selected) 2.dp else 1.dp,
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("method_auto_card"),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(15.dp))
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Filled.Bolt, contentDescription = null, tint = Color.White)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(s.learnItForMe, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(rc.violetSoft)
                                            .padding(horizontal = 7.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = if (s === ArabicRecallStrings) "محاولة واحدة" else "1 attempt",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = rc.onVioletSoft,
                                        )
                                    }
                                }
                                Text(
                                    text = if (s === ArabicRecallStrings) "يجيب Recall مرة واحدة كضيف، ويقرأ الإجابات المنشورة من صفحة النتائج."
                                    else "Recall answers once as Guest, reads released answers off the results page and keeps them.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (selected) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            MiniLimeTag(if (s === ArabicRecallStrings) "بلا تسجيل دخول" else "no sign-in")
                            MiniLimeTag(if (s === ArabicRecallStrings) "بلا بريد" else "no email")
                            MiniLimeTag(if (s === ArabicRecallStrings) "بلا اسم" else "no name")
                        }
                    }
                }
            }

            item {
                SimpleMethodCard(
                    icon = Icons.Outlined.Key,
                    iconBg = rc.limeContainer,
                    iconTint = rc.onLimeContainer,
                    title = s.myAnswerKey,
                    subtitle = if (s === ArabicRecallStrings) "الصق كتل Q/A/X/W بسرعة" else "Paste Q/A/X/W text blocks quickly",
                    selected = selectedMethod == "paste_key",
                    onClick = { onSelectMethod("paste_key") },
                )
            }
            item {
                SimpleMethodCard(
                    icon = Icons.Outlined.FactCheck,
                    iconBg = rc.skyContainer,
                    iconTint = rc.onSkyContainer,
                    title = s.myResultsPage,
                    subtitle = if (s === ArabicRecallStrings) "الصق صفحة HTML التي حصلت عليها بعد الإرسال" else "Paste the HTML page you got after submitting",
                    selected = selectedMethod == "paste_results",
                    onClick = { onSelectMethod("paste_results") },
                )
            }
            item {
                SimpleMethodCard(
                    icon = Icons.Outlined.EditNote,
                    iconBg = MaterialTheme.colorScheme.surfaceVariant,
                    iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                    title = s.typeThemMyself,
                    subtitle = if (s === ArabicRecallStrings) "نقرة لكل سؤال وتخطَّ الباقي" else "One tap per question, skip the rest",
                    selected = selectedMethod == "manual",
                    onClick = { onSelectMethod("manual") },
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 16.dp, top = 8.dp)) {
            val interaction = remember { MutableInteractionSource() }
            Button(
                onClick = onContinue,
                interactionSource = interaction,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .bouncePressScale(interaction)
                    .testTag("wizard_check_form_button"),
            ) {
                Text(
                    text = if (selectedMethod == "auto") s.checkThisForm else if (s === ArabicRecallStrings) "متابعة" else "Continue",
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(20.dp))
            }
            Text(
                text = "Recall checks the form's rules before it sends anything.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun MiniLimeTag(text: String) {
    val rc = LocalRecallColors.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(rc.limeContainer)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium, color = rc.onLimeContainer)
    }
}

@Composable
private fun SimpleMethodCard(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            if (selected) 2.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (selected) {
                Icon(Icons.Filled.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
            } else {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun WizardSafetyCheckStep(
    wizard: WizardState,
    onEmailChange: (String) -> Unit,
    onConfirmSend: () -> Unit,
    onCancel: () -> Unit,
    onFallbackPasteKey: () -> Unit,
    onFallbackManual: () -> Unit,
) {
    val rc = LocalRecallColors.current
    val s = LocalRecallStrings.current
    val bundle = wizard.fetchedBundle ?: return
    val report = bundle.safetyReport
    val isSafe = report.isSafeToAutoLearn
    val signInPassed = report.rules.firstOrNull { it.id == "no_signin" }?.passed ?: true
    val nonEmailRulesPassed = signInPassed
    val requiresUserEmail = bundle.form.metadata.requiresEmailCollection ||
        bundle.form.fields.any { it.isEmailField }
    val canProceedWithOwnEmail = signInPassed && requiresUserEmail
    val canSend = signInPassed

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item {
                when {
                    isSafe && !requiresUserEmail -> {
                        Text(
                            text = s.safeToPractise,
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (s === ArabicRecallStrings) "فحص Recall إعدادات النموذج قبل إرسال أي شيء."
                            else "Recall checked the form's own settings before sending anything.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    canProceedWithOwnEmail -> {
                        Text(
                            text = s.enterYourEmailTitle,
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (s === ArabicRecallStrings) "هذا النموذج يطلب بريداً إلكترونياً. أدخل بريدك لإرسال محاولة واحدة بطريقة Form2JSON وقراءة الإجابات المنشورة."
                            else "This form asks for an email address. Enter your own email to submit one attempt using Form2JSON logic and read any released answers.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    signInPassed -> {
                        Text(
                            text = s.readyForm2JsonTitle,
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (s === ArabicRecallStrings) "وُجدت تحذيرات أمان بالأسفل، لكن لا يتطلب تسجيل دخول. يمكنك إرسال محاولة واحدة أو إدخال الإجابات يدوياً."
                            else "One or more heuristic warnings were found below, but no sign-in is required. You can still send one attempt or enter answers manually.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    else -> {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(rc.coralContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Filled.Shield, contentDescription = null, tint = rc.onCoralContainer, modifier = Modifier.size(26.dp))
                            }
                            Text(
                                text = s.cantAutoLearnTitle,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        report.rules.forEachIndexed { idx, rule ->
                            val isEmailRuleOnly = !rule.passed && rule.id == "no_email" && nonEmailRulesPassed
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = when {
                                        rule.passed -> Icons.Filled.CheckCircle
                                        isEmailRuleOnly -> Icons.Outlined.Email
                                        else -> Icons.Filled.Cancel
                                    },
                                    contentDescription = when {
                                        rule.passed -> "Passed"
                                        isEmailRuleOnly -> "Needs your email"
                                        else -> "Blocked"
                                    },
                                    tint = when {
                                        rule.passed -> rc.onLimeContainer
                                        isEmailRuleOnly -> MaterialTheme.colorScheme.primary
                                        else -> rc.onCoralContainer
                                    },
                                    modifier = Modifier.size(22.dp),
                                )
                                Text(
                                    text = if (isEmailRuleOnly) {
                                        if (s === ArabicRecallStrings) "يجمع عناوين البريد — أدخل بريدك بالأسفل"
                                        else "Collects email addresses — enter yours below"
                                    } else {
                                        rule.label
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            if (idx < report.rules.lastIndex) {
                                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outline))
                            }
                        }
                    }
                }
            }

            if (canProceedWithOwnEmail) {
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = if (s === ArabicRecallStrings) "بريدك الإلكتروني" else "YOUR EMAIL ADDRESS",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedTextField(
                                value = wizard.userEmail,
                                onValueChange = onEmailChange,
                                placeholder = { Text("you@example.com") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Email,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                },
                                singleLine = true,
                                isError = wizard.userEmailError != null,
                                supportingText = {
                                    Text(
                                        text = wizard.userEmailError
                                            ?: if (s === ArabicRecallStrings) "يُرسل مرة واحدة مع هذا النموذج فقط ولا يُحفظ أو يُشارك."
                                            else "Only sent in this one submission to the form. Never saved or shared.",
                                    )
                                },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("wizard_user_email_input"),
                            )
                        }
                    }
                }
            }

            item {
                if (canSend) {
                    val trimmedEmail = wizard.userEmail.trim()
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Color(0xFF151412),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = s.whatWillHappen,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.65f),
                            )
                            Text(
                                text = if (requiresUserEmail && trimmedEmail.isNotEmpty()) {
                                    "One attempt using your email ($trimmedEmail). Recall reads the released answers from the results page, then never submits to this form again."
                                } else if (requiresUserEmail) {
                                    "One attempt using the email you enter above. Recall reads the released answers from the results page, then never submits to this form again."
                                } else {
                                    "One attempt, submitted as Guest. Recall reads the released answers from the results page, then never submits to this form again."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = rc.limeContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Filled.Shield, contentDescription = null, tint = rc.onLimeContainer)
                            Text(
                                text = "No attempt was sent. The form is untouched, and nothing with your name went anywhere.",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = rc.onLimeContainer,
                            )
                        }
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 16.dp, top = 8.dp)) {
            if (canSend) {
                Button(
                    onClick = onConfirmSend,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth().height(56.dp).testTag("send_one_attempt_button"),
                ) {
                    Text(s.sendOneAttempt, style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(Icons.Outlined.Bolt, contentDescription = null)
                }
                if (canProceedWithOwnEmail) {
                    OutlinedButton(
                        onClick = onFallbackPasteKey,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                    ) {
                        Text(s.pasteAnswerKey)
                    }
                } else {
                    TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) {
                        Text(s.cancel)
                    }
                }
            } else {
                Button(
                    onClick = onFallbackPasteKey,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                ) {
                    Icon(Icons.Outlined.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(s.pasteAnswerKey)
                }
                OutlinedButton(
                    onClick = onFallbackManual,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    Text(s.typeManually)
                }
            }
        }
    }
}

@Composable
private fun WizardLearningLiveStep(
    wizard: WizardState,
    onCheckScoreClick: () -> Unit,
) {
    val rc = LocalRecallColors.current
    val s = LocalRecallStrings.current
    val isRtlApp = s === ArabicRecallStrings
    val pct = if (wizard.learningTotalCount > 0) {
        ((wizard.learningMatchedCount.toFloat() / wizard.learningTotalCount) * 100f).toInt().coerceIn(5, 100)
    } else {
        40
    }
    val stageIdx = wizard.learningStage.ordinal
    val usedOwnEmail = wizard.userEmail.isNotBlank() && wizard.fetchedBundle?.let {
        it.form.metadata.requiresEmailCollection || it.form.fields.any { f -> f.isEmailField }
    } == true

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        RecallScoreRing(
            percentage = pct,
            subtitle = "${wizard.learningMatchedCount} answers",
            useLimeAccent = false,
            onDarkSurface = false,
            size = 152.dp,
            strokeWidth = 12.dp,
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = s.learningAnswers,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = if (usedOwnEmail) s.attemptUsingYourEmail else s.attemptAsGuest,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ExtractionStage.entries.forEachIndexed { idx, stage ->
                    val done = idx < stageIdx
                    val active = idx == stageIdx
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        when {
                            done -> Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = rc.onLimeContainer, modifier = Modifier.size(20.dp))
                            active -> CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            else -> Box(modifier = Modifier.size(18.dp).padding(3.dp).clip(CircleShape).background(MaterialTheme.colorScheme.outline))
                        }
                        Text(
                            text = stage.label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
        if (wizard.learningLiveFeed.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    wizard.learningLiveFeed.forEach { entry ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("Q${entry.questionNumber}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            BidiText(
                                text = entry.title,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(rc.limeContainer)
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                            ) {
                                BidiText(entry.badge, style = MaterialTheme.typography.labelSmall, color = rc.onLimeContainer, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
        val hasScoreContext = wizard.scorePageContext?.let {
            it.viewScoreUrl != null || it.confirmationHtml != null
        } == true
        if (hasScoreContext) {
            Button(
                onClick = onCheckScoreClick,
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("live_check_score_button"),
            ) {
                Icon(Icons.Outlined.FactCheck, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isRtlApp) "تحقّق من النتيجة الآن" else "Check your score",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}
