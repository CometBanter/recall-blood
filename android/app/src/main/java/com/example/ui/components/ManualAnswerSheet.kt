package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import com.example.util.RecallHaptics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.data.forms.QuizEngine
import com.example.data.model.ExtractedQuestionJson
import com.example.data.model.QuestionType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualAnswerSheet(
    question: ExtractedQuestionJson,
    onSave: (List<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val view = LocalView.current
    val isChoiceBased = QuizEngine.isChoiceBased(question)
    val isMulti = QuizEngine.isMultiSelect(question)

    val selectedChoices = remember(question.index, question.answers) {
        mutableStateListOf<String>().apply { addAll(question.answers) }
    }
    var customAnswerInput by remember(question.index) { mutableStateOf("") }
    val textAnswers = remember(question.index, question.answers) {
        mutableStateListOf<String>().apply { addAll(question.answers) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (question.answers.isEmpty()) "Add Answer" else "Edit Answer",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (isChoiceBased && isMulti) {
                            "Q${question.index} • Pick all correct options"
                        } else if (isChoiceBased) {
                            "Q${question.index} • Tap the correct option"
                        } else {
                            "Q${question.index} • Type one or more accepted answers"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (question.answers.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            RecallHaptics.lightTap(context, view)
                            onSave(emptyList())
                        },
                        modifier = Modifier.testTag("clear_manual_answer_button"),
                    ) {
                        Text(
                            text = "Clear",
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            // Question text card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                BidiText(
                    text = question.question,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                )
            }

            if (isChoiceBased) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    question.choices.forEach { choice ->
                        val isSelected = selectedChoices.any { it.equals(choice, ignoreCase = true) }
                        val interaction = remember { MutableInteractionSource() }
                        Surface(
                            onClick = {
                                RecallHaptics.lightTap(context, view)
                                if (isMulti) {
                                    val existing = selectedChoices.firstOrNull { it.equals(choice, ignoreCase = true) }
                                    if (existing != null) {
                                        selectedChoices.remove(existing)
                                    } else {
                                        selectedChoices.add(choice)
                                    }
                                } else {
                                    selectedChoices.clear()
                                    selectedChoices.add(choice)
                                }
                            },
                            interactionSource = interaction,
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.8.dp else 1.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .bouncePressScale(interaction),
                        ) {
                                BidiDirectionBox(sampleText = choice) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = when {
                                                isMulti && isSelected -> Icons.Filled.CheckBox
                                                isMulti -> Icons.Outlined.CheckBoxOutlineBlank
                                                isSelected -> Icons.Filled.CheckCircle
                                                else -> Icons.Outlined.RadioButtonUnchecked
                                            },
                                            contentDescription = if (isSelected) "Selected" else "Not selected",
                                            tint = if (isSelected) {
                                                MaterialTheme.colorScheme.secondary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(22.dp),
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        BidiText(
                                            text = choice,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.onSecondaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                        }
                    }
                }
            } else {
                // Free-text answer input with multiple accepted answers support
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = customAnswerInput,
                        onValueChange = { customAnswerInput = it },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("manual_answer_text_input"),
                        label = {
                            Text(
                                when (question.type) {
                                    QuestionType.DATE.jsonName -> "Expected date (e.g. 2025-05-01)"
                                    QuestionType.TIME.jsonName -> "Expected time (e.g. 14:30)"
                                    else -> "Correct answer text"
                                },
                            )
                        },
                        singleLine = question.type != QuestionType.PARAGRAPH.jsonName,
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                val cleaned = customAnswerInput.trim()
                                if (cleaned.isNotEmpty() && textAnswers.none { it.equals(cleaned, ignoreCase = true) }) {
                                    textAnswers.add(cleaned)
                                    customAnswerInput = ""
                                }
                            },
                        ),
                    )
                    IconButton(
                        onClick = {
                            val cleaned = customAnswerInput.trim()
                            if (cleaned.isNotEmpty() && textAnswers.none { it.equals(cleaned, ignoreCase = true) }) {
                                RecallHaptics.lightTap(context, view)
                                textAnswers.add(cleaned)
                                customAnswerInput = ""
                            }
                        },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "Add accepted answer",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                if (textAnswers.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Accepted answers",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            textAnswers.forEach { ans ->
                                InputChip(
                                    selected = true,
                                    onClick = { textAnswers.remove(ans) },
                                    label = { Text(ans, maxLines = 1) },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = "Remove $ans",
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            val saveInteraction = remember { MutableInteractionSource() }
            Button(
                onClick = {
                    RecallHaptics.success(context, view)
                    val finalAnswers = if (isChoiceBased) {
                        selectedChoices.toList()
                    } else {
                        val pending = customAnswerInput.trim()
                        if (pending.isNotEmpty() && textAnswers.none { it.equals(pending, ignoreCase = true) }) {
                            textAnswers + pending
                        } else {
                            textAnswers.toList()
                        }
                    }
                    onSave(finalAnswers)
                },
                interactionSource = saveInteraction,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .bouncePressScale(saveInteraction)
                    .testTag("save_manual_answer_button"),
            ) {
                Text(
                    text = "Save to JSON",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}
