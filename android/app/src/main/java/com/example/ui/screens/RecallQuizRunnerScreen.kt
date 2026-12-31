package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.forms.QuizEngine
import com.example.data.model.QuestionType
import com.example.data.model.QuizQuestionItem
import com.example.data.model.QuizSessionState
import com.example.ui.components.BidiDirectionBox
import com.example.ui.components.BidiHelper
import com.example.ui.components.BidiText
import com.example.ui.components.bouncePressScale
import com.example.ui.theme.LocalRecallColors
import com.example.ui.theme.LocalRecallStrings
import com.example.ui.theme.RecallStrings
import com.example.util.RecallHaptics

private fun isTrueFalseQuestion(item: QuizQuestionItem): Boolean {
    val choices = item.displayChoices
    if (choices.size != 2) return false
    val lower = choices.map { it.trim().lowercase() }
    val hasTrue = lower.any { it == "true" || it == "صح" || it == "yes" }
    val hasFalse = lower.any { it == "false" || it == "خطأ" || it == "no" }
    return hasTrue && hasFalse
}

private fun isPositiveTrueChoice(choice: String): Boolean {
    val lower = choice.trim().lowercase()
    return lower == "true" || lower == "صح" || lower == "yes"
}

private fun questionTypeBadgeLabel(item: QuizQuestionItem, s: RecallStrings): String = when {
    isTrueFalseQuestion(item) -> s.trueFalse
    item.source.type == QuestionType.CHECKBOXES.jsonName -> s.multiSelect
    item.source.type == QuestionType.MULTIPLE_CHOICE.jsonName -> s.multipleChoice
    item.source.type == QuestionType.DROPDOWN.jsonName -> s.multipleChoice
    item.source.type == QuestionType.SHORT_ANSWER.jsonName -> s.shortAnswer
    item.source.type == QuestionType.PARAGRAPH.jsonName -> s.shortAnswer
    else -> s.multipleChoice
}

/**
 * Recall Quiz Runner (PDF Pages 12-14 & Arabic RTL Pages 34-36).
 * Uses hardware Vibrator haptics, localized RecallStrings, and per-question BiDi/RTL
 * formatting so Arabic exams always render properly even when the app UI is in English.
 */
@Composable
fun RecallQuizRunnerScreen(
    session: QuizSessionState,
    flaggedIndices: Set<Int>,
    hapticsEnabled: Boolean,
    showAnswerImmediately: Boolean,
    onClose: () -> Unit,
    onToggleFlag: () -> Unit,
    onSelectSingle: (String) -> Unit,
    onToggleMulti: (String) -> Unit,
    onTextChange: (String) -> Unit,
    onDontKnow: () -> Unit,
    onCheckAnswer: () -> Unit,
    onNextQuestion: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rc = LocalRecallColors.current
    val s = LocalRecallStrings.current
    val context = LocalContext.current
    val view = LocalView.current
    val total = session.items.size.coerceAtLeast(1)
    val currentNumber = (session.currentIndex + 1).coerceIn(1, total)
    val currentItem = session.currentItem

    val progressFraction by animateFloatAsState(
        targetValue = currentNumber.toFloat() / total.toFloat(),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "quiz_progress",
    )

    var showHint by remember(session.currentIndex) { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            // Top bar: Close (X), progress counter "34 / 80", Flag toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    onClick = {
                        RecallHaptics.lightTap(context, view, hapticsEnabled)
                        onClose()
                    },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("quiz_close_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Close quiz",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Text(
                    text = "$currentNumber / $total",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )

                val isFlagged = currentItem != null && currentItem.source.index in flaggedIndices
                Surface(
                    onClick = {
                        RecallHaptics.lightTap(context, view, hapticsEnabled)
                        onToggleFlag()
                    },
                    shape = CircleShape,
                    color = if (isFlagged) rc.coralContainer else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("quiz_flag_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isFlagged) Icons.Filled.Flag else Icons.Outlined.Flag,
                            contentDescription = if (isFlagged) "Unflag question" else "Flag question",
                            tint = if (isFlagged) rc.onCoralContainer else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Smooth rounded iris progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressFraction.coerceIn(0f, 1f))
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (currentItem == null) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("No questions available.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                return@Column
            }

            // Animated question body
            AnimatedContent(
                targetState = currentItem to session.currentIndex,
                transitionSpec = {
                    if (targetState.second >= initialState.second) {
                        (fadeIn(tween(220)) + slideInHorizontally(tween(240)) { it / 8 }) togetherWith
                            (fadeOut(tween(150)) + slideOutHorizontally(tween(200)) { -it / 10 })
                    } else {
                        (fadeIn(tween(220)) + slideInHorizontally(tween(240)) { -it / 8 }) togetherWith
                            (fadeOut(tween(150)) + slideOutHorizontally(tween(200)) { it / 10 })
                    }
                },
                modifier = Modifier.weight(1f),
                label = "quiz_question_content",
            ) { (item, _) ->
                val isTF = remember(item.source.index, item.displayChoices) { isTrueFalseQuestion(item) }
                val isChoice = QuizEngine.isChoiceBased(item.source)
                val isMulti = QuizEngine.isMultiSelect(item.source)
                val questionIsRtl = remember(item.source.question, item.displayChoices) {
                    BidiHelper.isRtlText(item.source.question) ||
                        item.displayChoices.any { BidiHelper.isRtlText(it) }
                }
                val expectedSet = remember(item.source.answers) {
                    item.source.answers.map { it.trim().lowercase() }.toSet()
                }
                val hasHint = !item.source.feedback.isNullOrBlank()

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 6.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Type badge & points chip
                    item(key = "badges") {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val badgeBg = if (isTF) rc.limeContainer else rc.violetSoft
                            val badgeFg = if (isTF) rc.onLimeContainer else rc.onVioletSoft
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(badgeBg)
                                    .padding(horizontal = 12.dp, vertical = 5.dp),
                            ) {
                                Text(
                                    text = questionTypeBadgeLabel(item, s),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = badgeFg,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(horizontal = 12.dp, vertical = 5.dp),
                            ) {
                                Text(
                                    text = if (item.isGradable) s.onePoint else s.unscored,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    // Question prompt — ALWAYS formatted in its own script direction (RTL for Arabic!)
                    item(key = "prompt") {
                        BidiText(
                            text = item.source.question,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 6.dp),
                        )
                    }

                    // Choice cards OR Text input
                    if (isChoice) {
                        items(
                            count = item.displayChoices.size,
                            key = { idx -> "choice_${item.source.index}_$idx" },
                        ) { idx ->
                            val choice = item.displayChoices[idx]
                            val isSelected = item.userSelections.any { it.equals(choice, ignoreCase = true) }
                            val isCorrectOption = choice.trim().lowercase() in expectedSet
                            val isRevealed = item.isChecked && showAnswerImmediately
                            val choiceLabel = when {
                                isTF -> null
                                questionIsRtl || BidiHelper.isRtlText(choice) -> BidiHelper.arabicChoiceLetter(idx)
                                else -> ('A' + (idx % 26)).toString()
                            }

                            RecallOptionCard(
                                label = choiceLabel,
                                isTrueFalsePositive = if (isTF) isPositiveTrueChoice(choice) else null,
                                text = choice,
                                forceRtlLayout = questionIsRtl || BidiHelper.isRtlText(choice),
                                correctTag = s.correctBadge,
                                yoursTag = s.yoursBadge,
                                isSelected = isSelected,
                                isRevealed = isRevealed,
                                isCorrectOption = isCorrectOption,
                                isGradable = item.isGradable,
                                isMulti = isMulti,
                                onClick = {
                                    if (!item.isChecked) {
                                        RecallHaptics.lightTap(context, view, hapticsEnabled)
                                        if (isMulti) onToggleMulti(choice) else onSelectSingle(choice)
                                    }
                                },
                                modifier = Modifier.testTag("quiz_option_$idx"),
                            )
                        }
                    } else {
                        item(key = "text_answer") {
                            OutlinedTextField(
                                value = item.userTextAnswer,
                                onValueChange = { if (!item.isChecked) onTextChange(it) },
                                enabled = !item.isChecked,
                                label = { Text(s.yourAnswerLabel) },
                                placeholder = { Text("…") },
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    textDirection = if (questionIsRtl || BidiHelper.isRtlText(item.userTextAnswer)) {
                                        androidx.compose.ui.text.style.TextDirection.Rtl
                                    } else {
                                        androidx.compose.ui.text.style.TextDirection.ContentOrLtr
                                    },
                                ),
                                shape = RoundedCornerShape(18.dp),
                                singleLine = item.source.type != QuestionType.PARAGRAPH.jsonName,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quiz_text_input"),
                            )
                            if (item.isChecked && showAnswerImmediately && item.isGradable) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = rc.limeContainer,
                                    border = BorderStroke(1.5.dp, rc.lime),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(
                                            text = s.correctBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = rc.onLimeContainer,
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        BidiText(
                                            text = item.source.answers.joinToString(" / "),
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = rc.onLimeContainer,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Subtle haptic cue helper for True/False
                    if (isTF && !item.isChecked && hapticsEnabled) {
                        item(key = "haptic_tip") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(top = 4.dp, start = 4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Vibration,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = s.hapticTip,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    // Hint strip (before check) OR WHY explanation card (after check)
                    if (!item.isChecked) {
                        item(key = "hint_row") {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Lightbulb,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            if (showHint) {
                                                BidiText(
                                                    text = item.source.feedback?.takeIf { it.isNotBlank() }
                                                        ?: s.hintPrompt,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.weight(1f),
                                                )
                                            } else {
                                                Text(
                                                    text = s.hintPrompt,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                        TextButton(
                                            onClick = {
                                                RecallHaptics.lightTap(context, view, hapticsEnabled)
                                                showHint = !showHint
                                            },
                                            modifier = Modifier.testTag("quiz_hint_toggle"),
                                        ) {
                                            Text(
                                                text = if (showHint) s.hideBtn else s.showBtn,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else if (showAnswerImmediately) {
                        item(key = "why_card") {
                            AnimatedVisibility(
                                visible = true,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut(),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Lightbulb,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = s.whyLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                        BidiText(
                                            text = if (hasHint) {
                                                item.source.feedback.orEmpty()
                                            } else if (item.isGradable) {
                                                item.source.answers.joinToString(", ")
                                            } else {
                                                s.unscored
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Bottom action bar
            val hasInput = QuizEngine.hasUserProvidedInput(currentItem)
            val isLast = session.currentIndex >= session.items.lastIndex
            val checkInteraction = remember { MutableInteractionSource() }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (!currentItem.isChecked) {
                    val isTF = isTrueFalseQuestion(currentItem)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (!isTF) {
                            OutlinedButton(
                                onClick = {
                                    RecallHaptics.errorBuzz(context, view, hapticsEnabled)
                                    onDontKnow()
                                },
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .weight(0.95f)
                                    .height(54.dp)
                                    .testTag("quiz_dont_know_button"),
                            ) {
                                Text(
                                    text = s.iDontKnow,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }

                        Button(
                            onClick = {
                                val expected = QuizEngine.evaluateAnswer(currentItem)
                                if (expected == false) {
                                    RecallHaptics.errorBuzz(context, view, hapticsEnabled)
                                } else if (expected == true) {
                                    RecallHaptics.success(context, view, hapticsEnabled)
                                } else {
                                    RecallHaptics.lightTap(context, view, hapticsEnabled)
                                }
                                onCheckAnswer()
                            },
                            enabled = hasInput || !currentItem.isGradable,
                            interactionSource = checkInteraction,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .weight(1.25f)
                                .height(54.dp)
                                .bouncePressScale(checkInteraction)
                                .testTag("quiz_check_button"),
                        ) {
                            Text(text = s.checkBtn, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                } else {
                    Button(
                        onClick = {
                            RecallHaptics.lightTap(context, view, hapticsEnabled)
                            onNextQuestion()
                        },
                        interactionSource = checkInteraction,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .bouncePressScale(checkInteraction)
                            .testTag("quiz_next_button"),
                    ) {
                        Text(
                            text = if (isLast) s.seeResults else s.nextQuestion,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    if (currentItem.isCorrect == false) {
                        Text(
                            text = s.wrongSavedNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecallOptionCard(
    label: String?,
    isTrueFalsePositive: Boolean?,
    text: String,
    forceRtlLayout: Boolean,
    correctTag: String,
    yoursTag: String,
    isSelected: Boolean,
    isRevealed: Boolean,
    isCorrectOption: Boolean,
    isGradable: Boolean,
    isMulti: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rc = LocalRecallColors.current
    val interaction = remember { MutableInteractionSource() }
    val isTF = isTrueFalsePositive != null

    val isCorrectHighlight = isRevealed && isGradable && isCorrectOption
    val isWrongSelected = isRevealed && isGradable && isSelected && !isCorrectOption

    val bgColor by animateColorAsState(
        targetValue = when {
            isCorrectHighlight -> rc.limeContainer
            isWrongSelected -> rc.coralContainer
            isSelected && !isTF -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.surface
        },
        animationSpec = tween(180),
        label = "opt_bg",
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isCorrectHighlight -> rc.lime
            isWrongSelected -> rc.coral
            isSelected -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.outline
        },
        animationSpec = tween(180),
        label = "opt_border",
    )
    val textColor = when {
        isCorrectHighlight -> rc.onLimeContainer
        isWrongSelected -> rc.onCoralContainer
        isSelected && !isTF -> Color.White
        isRevealed && !isSelected && !isCorrectOption -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
        else -> MaterialTheme.colorScheme.onSurface
    }
    val badgeBg = when {
        isCorrectHighlight -> rc.lime
        isWrongSelected -> rc.coral
        isSelected && !isTF -> Color.White.copy(alpha = 0.22f)
        isSelected && isTF -> rc.violetSoft
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val badgeFg = when {
        isCorrectHighlight -> rc.onLimeContainer
        isWrongSelected -> rc.onCoralContainer
        isSelected && !isTF -> Color.White
        isSelected && isTF -> rc.onVioletSoft
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val dirSample = if (forceRtlLayout) "ع" else text

    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(22.dp),
        color = bgColor,
        border = BorderStroke(if (isSelected || isCorrectHighlight || isWrongSelected) 2.dp else 1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .bouncePressScale(interaction, 0.975f),
    ) {
        BidiDirectionBox(sampleText = dirSample) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = if (isTF) 18.dp else 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(if (isTF) 42.dp else 36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(badgeBg),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isTF) {
                        Icon(
                            imageVector = if (isTrueFalsePositive == true) Icons.Filled.Check else Icons.Outlined.Close,
                            contentDescription = null,
                            tint = badgeFg,
                            modifier = Modifier.size(20.dp),
                        )
                    } else {
                        Text(
                            text = label.orEmpty(),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = badgeFg,
                        )
                    }
                }

                BidiText(
                    text = text,
                    style = if (isTF) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
                    fontWeight = if (isSelected || isCorrectHighlight) FontWeight.Bold else FontWeight.Medium,
                    color = textColor,
                    modifier = Modifier.weight(1f),
                )

                when {
                    isCorrectHighlight -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = correctTag,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = rc.onLimeContainer,
                            )
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = correctTag,
                                tint = rc.onLimeContainer,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    isWrongSelected -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = yoursTag,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = rc.onCoralContainer,
                            )
                            Icon(
                                imageVector = Icons.Filled.Cancel,
                                contentDescription = yoursTag,
                                tint = rc.onCoralContainer,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    isSelected && !isRevealed -> {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = if (isMulti) "Checked" else "Selected",
                            tint = if (isTF) MaterialTheme.colorScheme.primary else Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }
}
