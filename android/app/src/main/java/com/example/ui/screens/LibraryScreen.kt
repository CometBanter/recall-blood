package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.FormExportEntity
import com.example.ui.components.BidiText
import com.example.ui.components.RecallCategoryIcon
import com.example.ui.components.RecallHeroCard
import com.example.ui.components.RecallScoreRing
import com.example.ui.components.bouncePressScale
import com.example.ui.theme.LocalRecallColors
import com.example.ui.theme.LocalRecallStrings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LibraryScreen(
    exams: List<FormExportEntity>,
    sortMode: String,
    onCycleSortMode: () -> Unit,
    onOpenExam: (FormExportEntity) -> Unit,
    onResumeExam: (FormExportEntity) -> Unit,
    onPracticeMissedExam: (FormExportEntity) -> Unit,
    onOpenImportHub: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rc = LocalRecallColors.current
    val s = LocalRecallStrings.current
    val isRtlApp = s === com.example.ui.theme.ArabicRecallStrings
    val dateLocale = if (isRtlApp) Locale.forLanguageTag("ar") else Locale.getDefault()
    val dateLabel = remember(isRtlApp) {
        SimpleDateFormat("EEEE · d MMM", dateLocale).format(Date()).uppercase(dateLocale)
    }
    val sortLabel = when (sortMode) {
        "Name" -> s.sortName
        "Score" -> s.sortScore
        else -> s.sortRecent
    }
    val sortedExams = remember(exams, sortMode) {
        when (sortMode) {
            "Name" -> exams.sortedBy { it.title.lowercase() }
            "Score" -> exams.sortedByDescending { it.bestScorePct ?: -1 }
            else -> exams.sortedByDescending { it.lastAttemptEpochMs ?: it.extractedAtEpochMs }
        }
    }
    val heroExam = remember(exams) {
        exams.firstOrNull { it.lastResumeIndex > 0 } ?: exams.firstOrNull()
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Top header matching Page 3
            item(key = "lib_header") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = s.yourExams,
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "R",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.background,
                            )
                        }
                    }
                }
            }

            // Continue Hero Card or First-Time Prompt
            if (heroExam != null) {
                item(key = "continue_hero") {
                    val missedCount = heroExam.missedIndicesCsv
                        .split(',')
                        .count { it.isNotBlank() }
                    val resumeQ = (heroExam.lastResumeIndex + 1).coerceAtMost(heroExam.totalQuestions.coerceAtLeast(1))
                    val pct = if (heroExam.lastResumeIndex > 0 && heroExam.totalQuestions > 0) {
                        ((heroExam.lastResumeIndex.toFloat() / heroExam.totalQuestions) * 100f).toInt()
                    } else {
                        heroExam.bestScorePct ?: if (heroExam.totalQuestions > 0) {
                            ((heroExam.answersFound.toFloat() / heroExam.totalQuestions) * 100f).toInt()
                        } else 0
                    }

                    RecallHeroCard {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                    Text(
                                        text = if (heroExam.lastResumeIndex > 0) {
                                            s.continueWhereLeftOff
                                        } else {
                                            if (isRtlApp) "جاهز للتدريب" else "READY TO PRACTICE"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.8f),
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    BidiText(
                                        text = heroExam.title,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = Color.White,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (heroExam.lastResumeIndex > 0) {
                                            if (isRtlApp) {
                                                "السؤال $resumeQ من ${heroExam.totalQuestions} · $missedCount أخطاء حتى الآن"
                                            } else {
                                                "Question $resumeQ of ${heroExam.totalQuestions} · $missedCount missed so far"
                                            }
                                        } else {
                                            if (isRtlApp) {
                                                "${heroExam.answersFound}/${heroExam.totalQuestions} إجابة محفوظة · ${if (missedCount > 0) "$missedCount للمراجعة" else "يعمل بلا إنترنت"}"
                                            } else {
                                                "${heroExam.answersFound}/${heroExam.totalQuestions} keys saved · ${if (missedCount > 0) "$missedCount to retry" else "works offline"}"
                                            }
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.85f),
                                    )
                                }
                                RecallScoreRing(
                                    percentage = pct,
                                    useLimeAccent = true,
                                    onDarkSurface = true,
                                    size = 78.dp,
                                    strokeWidth = 7.dp,
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                val resumeInteraction = remember { MutableInteractionSource() }
                                Button(
                                    onClick = { onResumeExam(heroExam) },
                                    interactionSource = resumeInteraction,
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White,
                                        contentColor = MaterialTheme.colorScheme.primary,
                                    ),
                                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .bouncePressScale(resumeInteraction)
                                        .testTag("hero_resume_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (heroExam.lastResumeIndex > 0) s.resume else s.startQuiz,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                if (missedCount > 0) {
                                    Surface(
                                        onClick = { onPracticeMissedExam(heroExam) },
                                        shape = RoundedCornerShape(50),
                                        color = Color.White.copy(alpha = 0.22f),
                                        modifier = Modifier.height(48.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 18.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = s.missedOnly,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = Color.White,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                item(key = "empty_library_hero") {
                    RecallHeroCard {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = if (isRtlApp) "خزنتك بلا إنترنت" else "YOUR OFFLINE VAULT",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.8f),
                            )
                            Text(
                                text = s.noExamsTitle,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White,
                            )
                            Text(
                                text = s.noExamsBody,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.86f),
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = onOpenImportHub,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = MaterialTheme.colorScheme.primary,
                                ),
                                modifier = Modifier.height(48.dp).testTag("empty_library_import_btn"),
                            ) {
                                Text(s.addFirstExam, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Section Header with Sort Toggle
            if (exams.isNotEmpty()) {
                item(key = "all_exams_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${s.allExams} · ${exams.size}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        TextButton(onClick = onCycleSortMode) {
                            Icon(
                                imageVector = Icons.Outlined.SwapVert,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = sortLabel,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                items(items = sortedExams, key = { it.id }) { exam ->
                    val interaction = remember { MutableInteractionSource() }
                    val missing = (exam.totalQuestions - exam.answersFound).coerceAtLeast(0)
                    val missedCount = exam.missedIndicesCsv.split(',').count { it.isNotBlank() }

                    Surface(
                        onClick = { onOpenExam(exam) },
                        interactionSource = interaction,
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .bouncePressScale(interaction)
                            .testTag("exam_card_${exam.id}"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            RecallCategoryIcon(title = exam.title, size = 48.dp)
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                BidiText(
                                    text = exam.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = when {
                                        missing > 0 -> "${s.questionsCount(exam.totalQuestions)} · ${s.missingAnswers(missing)}"
                                        missedCount > 0 -> "${s.questionsCount(exam.totalQuestions)} · ${s.toReview(missedCount)}"
                                        exam.attemptCount == 0 -> "${s.questionsCount(exam.totalQuestions)} · ${s.noAttemptsYet}"
                                        else -> if (isRtlApp) {
                                            "${s.questionsCount(exam.totalQuestions)} · ${exam.attemptCount} محاولات"
                                        } else {
                                            "${s.questionsCount(exam.totalQuestions)} · ${exam.attemptCount} attempt${if (exam.attemptCount == 1) "" else "s"}"
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (missing > 0) {
                                        rc.onCoralContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                )
                            }

                            val best = exam.bestScorePct
                            if (best != null) {
                                Column(
                                    horizontalAlignment = Alignment.End,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "$best%",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (best >= 70) rc.onLimeContainer else rc.onCoralContainer,
                                    )
                                    LinearProgressIndicator(
                                        progress = { (best / 100f).coerceIn(0f, 1f) },
                                        color = if (best >= 70) rc.lime else rc.coral,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .width(58.dp)
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(4.dp)),
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Open",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
