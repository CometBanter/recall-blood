package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.forms.QuestionBlockParser
import com.example.data.model.AnswerStatus
import com.example.data.model.ExtractedQuestionJson
import com.example.data.model.QuestionType
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalRecallColors

@Composable
fun PasteBlocksScreen(
    onBack: () -> Unit,
    onAddParsedQuestions: (title: String, questions: List<ExtractedQuestionJson>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val rc = LocalRecallColors.current
    var examTitle by remember { mutableStateOf("") }
    var rawText by remember { mutableStateOf("") }
    val parsed = remember(rawText) { QuestionBlockParser.parse(rawText) }

    Box(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(onClick = onBack, shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.size(46.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Close, contentDescription = "Close")
                    }
                }
                Text("Paste questions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                TextButton(
                    onClick = {
                        rawText = """
                            Q: A 2 kg block slides down a frictionless incline at 30°. What is its acceleration?
                            A: 4.9 m/s²
                            X: 8.5 m/s²
                            X: 9.8 m/s²
                            W: Along the slope only mg sin 30° acts.

                            Q: Momentum is conserved in every collision.
                            A: True
                            X: False
                            W: Even when kinetic energy is lost.
                        """.trimIndent()
                    },
                ) {
                    Text("Example")
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Q: question   A: correct   X: wrong   W: why",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }

                OutlinedTextField(
                    value = examTitle,
                    onValueChange = { examTitle = it },
                    label = { Text("Exam title") },
                    placeholder = { Text("e.g. Physics — Final Revision") },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().testTag("paste_exam_title_input"),
                )

                OutlinedTextField(
                    value = rawText,
                    onValueChange = { rawText = it },
                    placeholder = {
                        Text(
                            text = "Q: What is the capital of France?\nA: Paris\nX: Berlin\nX: Rome\nW: Capital since the 10th century.",
                            fontFamily = JetBrainsMonoFontFamily,
                        )
                    },
                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                    shape = RoundedCornerShape(22.dp),
                    minLines = 10,
                    maxLines = 18,
                    modifier = Modifier.fillMaxWidth().testTag("paste_blocks_input"),
                )

                if (rawText.isNotBlank()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(rc.limeContainer)
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = "✓ ${parsed.validQuestions.size} ready",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = rc.onLimeContainer,
                            )
                        }
                        if (parsed.issues.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(rc.coralContainer)
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = "${parsed.issues.size} need${if (parsed.issues.size == 1) "s" else ""} fixing",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = rc.onCoralContainer,
                                )
                            }
                        }
                    }

                    parsed.issues.firstOrNull()?.let { issue ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = rc.coralContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = rc.onCoralContainer)
                                Text(
                                    text = issue.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = rc.onCoralContainer,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 12.dp)) {
                Button(
                    onClick = { onAddParsedQuestions(examTitle.ifBlank { "Pasted Exam" }, parsed.validQuestions) },
                    enabled = parsed.validQuestions.isNotEmpty(),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth().height(56.dp).testTag("add_parsed_blocks_button"),
                ) {
                    Text(
                        text = "Add ${parsed.validQuestions.size} question${if (parsed.validQuestions.size == 1) "" else "s"}",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(20.dp))
                }
                Text(
                    text = "Every question needs an A: and at least one X:.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
fun NewQuestionScreen(
    initialExamTitle: String,
    onBack: () -> Unit,
    onSaveQuestion: (examTitle: String, question: ExtractedQuestionJson, addAnother: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val rc = LocalRecallColors.current
    var examTitle by remember { mutableStateOf(initialExamTitle.ifBlank { "Custom Exam" }) }
    var isTrueFalse by remember { mutableStateOf(false) }
    var questionText by remember { mutableStateOf("") }
    var correctAnswer by remember { mutableStateOf("") }
    var tfAnswerIsTrue by remember { mutableStateOf(true) }
    val wrongChoices = remember { mutableStateListOf("", "") }
    var whyText by remember { mutableStateOf("") }

    val canSave = questionText.isNotBlank() && if (isTrueFalse) {
        true
    } else {
        correctAnswer.isNotBlank() && wrongChoices.any { it.isNotBlank() }
    }

    fun buildQuestion(): ExtractedQuestionJson {
        val answers = if (isTrueFalse) listOf(if (tfAnswerIsTrue) "True" else "False") else listOf(correctAnswer.trim())
        val choices = if (isTrueFalse) {
            listOf("True", "False")
        } else {
            (answers + wrongChoices.map { it.trim() }.filter { it.isNotEmpty() }).distinct()
        }
        return ExtractedQuestionJson(
            index = 1,
            entryId = "entry.hand_${System.currentTimeMillis()}",
            question = questionText.trim(),
            type = QuestionType.MULTIPLE_CHOICE.jsonName,
            required = true,
            choices = choices,
            answers = answers,
            answerStatus = AnswerStatus.FOUND.jsonName,
            answerSource = "manual",
            feedback = whyText.trim().takeIf { it.isNotEmpty() },
        )
    }

    Box(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(onClick = onBack, shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.size(46.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Close, contentDescription = "Close")
                    }
                }
                Text("New question", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.width(46.dp))
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = !isTrueFalse,
                        onClick = { isTrueFalse = false },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        label = { Text("Multiple choice") },
                    )
                    SegmentedButton(
                        selected = isTrueFalse,
                        onClick = { isTrueFalse = true },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        label = { Text("True / false") },
                    )
                }

                OutlinedTextField(
                    value = examTitle,
                    onValueChange = { examTitle = it },
                    label = { Text("Exam title") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Text("QUESTION", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = questionText,
                    onValueChange = { questionText = it },
                    placeholder = { Text("Write the question here…") },
                    shape = RoundedCornerShape(18.dp),
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("new_q_text_input"),
                )

                Text("CORRECT ANSWER · A", style = MaterialTheme.typography.labelSmall, color = rc.onLimeContainer)
                if (isTrueFalse) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(true to "True", false to "False").forEach { (valBool, label) ->
                            val selected = tfAnswerIsTrue == valBool
                            Surface(
                                onClick = { tfAnswerIsTrue = valBool },
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) rc.limeContainer else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.5.dp, if (selected) rc.lime else MaterialTheme.colorScheme.outline),
                                modifier = Modifier.weight(1f).height(52.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    if (selected) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = rc.onLimeContainer, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    Text(label, fontWeight = FontWeight.Bold, color = if (selected) rc.onLimeContainer else MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = rc.limeContainer,
                        border = BorderStroke(1.5.dp, rc.lime),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = rc.onLimeContainer)
                            OutlinedTextField(
                                value = correctAnswer,
                                onValueChange = { correctAnswer = it },
                                placeholder = { Text("The right choice") },
                                singleLine = true,
                                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
                                    unfocusedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
                                ),
                                modifier = Modifier.weight(1f).testTag("new_q_correct_input"),
                            )
                        }
                    }

                    Text("WRONG CHOICES · X", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    wrongChoices.forEachIndexed { idx, value ->
                        OutlinedTextField(
                            value = value,
                            onValueChange = { wrongChoices[idx] = it },
                            placeholder = { Text("Wrong option ${idx + 1}") },
                            singleLine = true,
                            trailingIcon = if (wrongChoices.size > 1) {
                                {
                                    IconButton(onClick = { wrongChoices.removeAt(idx) }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Remove")
                                    }
                                }
                            } else null,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { wrongChoices.add("") },
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add a choice", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                Text("WHY · W (OPTIONAL)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(
                    value = whyText,
                    onValueChange = { whyText = it },
                    placeholder = { Text("Short explanation shown after answering") },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(bottom = 12.dp)) {
                Button(
                    onClick = { onSaveQuestion(examTitle, buildQuestion(), false) },
                    enabled = canSave,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth().height(56.dp).testTag("save_new_q_button"),
                ) {
                    Text("Add question", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(Icons.Filled.Check, contentDescription = null)
                }
                TextButton(
                    onClick = {
                        onSaveQuestion(examTitle, buildQuestion(), true)
                        questionText = ""
                        correctAnswer = ""
                        whyText = ""
                        wrongChoices.clear()
                        wrongChoices.add("")
                        wrongChoices.add("")
                    },
                    enabled = canSave,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Save and add another")
                }
            }
        }
    }
}

@Composable
fun PasteResultsPageScreen(
    onBack: () -> Unit,
    onParseResultsHtml: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var htmlInput by remember { mutableStateOf("") }
    Box(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier.fillMaxSize().widthIn(max = 680.dp).padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(onClick = onBack, shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.size(46.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Close, contentDescription = "Close")
                        }
                    }
                    Text("Paste results page", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = "Paste the text or HTML from your Google Forms View score page. Recall will pull out every Correct answer block locally on your phone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = htmlInput,
                    onValueChange = { htmlInput = it },
                    placeholder = { Text("Paste results page HTML or text here…") },
                    minLines = 10,
                    maxLines = 20,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth().weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = { onParseResultsHtml(htmlInput) },
                enabled = htmlInput.isNotBlank(),
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) {
                Text("Extract answers", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
