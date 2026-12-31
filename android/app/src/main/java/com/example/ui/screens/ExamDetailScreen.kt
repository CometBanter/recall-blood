package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DataObject
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Html
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.FormExportEntity
import com.example.data.local.QuizAttemptEntity
import com.example.data.model.ExtractedFormResult
import com.example.ui.components.BidiText
import com.example.ui.components.RecallCircleBackButton
import com.example.ui.components.RecallHeroCard
import com.example.ui.theme.ArabicRecallStrings
import com.example.ui.theme.LocalRecallColors
import com.example.ui.theme.LocalRecallStrings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ExamDetailScreen(
    entity: FormExportEntity?,
    result: ExtractedFormResult,
    attempts: List<QuizAttemptEntity>,
    onBack: () -> Unit,
    onStartQuiz: () -> Unit,
    onPracticeMissed: () -> Unit,
    onOpenReviewAnswers: () -> Unit,
    onOpenJsonInspector: () -> Unit,
    onExportJson: () -> Unit,
    onShareJson: () -> Unit,
    onDeleteExam: () -> Unit,
    onExportHtml: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val rc = LocalRecallColors.current
    val s = LocalRecallStrings.current
    val isRtlApp = s === ArabicRecallStrings
    val payload = result.payload
    val typeCount = remember(payload) { payload.questions.map { it.type }.distinct().size }
    val missedCount = entity?.missedIndicesCsv?.split(',')?.count { it.isNotBlank() } ?: 0
    val manualCount = remember(payload) { payload.questions.count { it.answerSource == "manual" } }
    val learnedCount = (payload.answersFound - manualCount).coerceAtLeast(0)
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val dateLocale = if (isRtlApp) Locale.forLanguageTag("ar") else Locale.getDefault()
    val dateFmt = remember(isRtlApp) { SimpleDateFormat("MMM d", dateLocale) }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(if (isRtlApp) "حذف الامتحان؟" else "Delete exam?") },
            text = {
                Text(
                    if (isRtlApp) "سيتم حذف \"${payload.title}\" وسجل محاولاته من هذا الجهاز."
                    else "This removes \"${payload.title}\" and its local attempt history from this phone.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    onDeleteExam()
                }) {
                    Text(s.deleteBtn, color = rc.onCoralContainer)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text(s.cancel) }
            },
        )
    }

    Box(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(modifier = Modifier.fillMaxSize().widthIn(max = 680.dp).padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RecallCircleBackButton(onClick = onBack)
                Surface(onClick = onShareJson, shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.size(48.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Share, contentDescription = "Share JSON", modifier = Modifier.size(20.dp))
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
            ) {
                item {
                    RecallHeroCard {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = if (isRtlApp) "امتحان بلا إنترنت" else "OFFLINE EXAM",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.8f),
                            )
                            BidiText(
                                text = payload.title,
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TranslucentPill(s.questionsCount(payload.totalQuestions))
                                TranslucentPill(
                                    if (isRtlApp) "$typeCount أنواع"
                                    else "$typeCount type${if (typeCount == 1) "" else "s"}",
                                )
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(rc.lime)
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(Icons.Outlined.CloudOff, contentDescription = null, tint = Color(0xFF1F3005), modifier = Modifier.size(13.dp))
                                    Text(
                                        text = if (isRtlApp) "بلا إنترنت" else "Offline",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF1F3005),
                                    )
                                }
                            }
                        }
                    }
                }

                // 3 KPI tiles matching Page 11
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        DetailStatTile(
                            value = entity?.bestScorePct?.let { "$it%" } ?: "—",
                            label = s.bestScore,
                            bg = MaterialTheme.colorScheme.surface,
                            fg = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        DetailStatTile(
                            value = entity?.lastAttemptEpochMs?.let { dateFmt.format(Date(it)) } ?: if (isRtlApp) "جديد" else "New",
                            label = s.lastAttempt,
                            bg = MaterialTheme.colorScheme.surface,
                            fg = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        DetailStatTile(
                            value = missedCount.toString(),
                            label = s.stillMissed,
                            bg = if (missedCount > 0) rc.coralContainer else MaterialTheme.colorScheme.surface,
                            fg = if (missedCount > 0) rc.onCoralContainer else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Answers summary link -> ReviewAnswersScreen
                item {
                    Surface(
                        onClick = onOpenReviewAnswers,
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth().testTag("detail_review_answers_row"),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Filled.Bolt, contentDescription = null, tint = rc.onLimeContainer, modifier = Modifier.size(18.dp))
                            Text(
                                text = if (isRtlApp) "الإجابات: $learnedCount متعلّمة · $manualCount منك"
                                else "Answers: $learnedCount learned · $manualCount set by you",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                        }
                    }
                }

                // Recent Attempts horizontal bars
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = s.recentAttempts.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (attempts.isEmpty()) {
                                Text(
                                    text = if (isRtlApp) "لا توجد محاولات بعد — ابدأ أول اختبار بلا إنترنت بالأسفل."
                                    else "No attempts yet — start your first offline run below.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                attempts.take(4).forEach { att ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Text(
                                            text = "${att.scorePct}%",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.width(42.dp),
                                        )
                                        LinearProgressIndicator(
                                            progress = { (att.scorePct / 100f).coerceIn(0f, 1f) },
                                            color = if (att.scorePct >= 70) rc.lime else rc.coral,
                                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(8.dp)
                                                .clip(RoundedCornerShape(8.dp)),
                                        )
                                        Text(
                                            text = dateFmt.format(Date(att.timestampEpochMs)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(bottom = 10.dp)) {
                Button(
                    onClick = onStartQuiz,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth().height(56.dp).testTag("detail_start_quiz_button"),
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(s.startQuiz, style = MaterialTheme.typography.titleMedium)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onExportHtml,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("detail_export_html_button"),
                    ) {
                        Icon(Icons.Outlined.Html, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isRtlApp) "تصدير HTML" else "Export HTML",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                if (missedCount > 0) {
                    OutlinedButton(
                        onClick = onPracticeMissed,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("detail_practice_missed_button"),
                    ) {
                        Text(s.practiceMissedBtn(missedCount), style = MaterialTheme.typography.titleSmall)
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    FooterAction(Icons.Outlined.DataObject, "JSON", onOpenJsonInspector)
                    FooterAction(Icons.Outlined.Download, s.exportBtn, onExportJson)
                    FooterAction(Icons.Outlined.DeleteOutline, s.deleteBtn) { showDeleteConfirm = true }
                }
            }
        }
    }
}

@Composable
private fun TranslucentPill(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.2f))
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun DetailStatTile(
    value: String,
    label: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = bg,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = fg)
            Text(label, style = MaterialTheme.typography.labelSmall, color = fg.copy(alpha = 0.72f))
        }
    }
}

@Composable
private fun FooterAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(icon, contentDescription = label, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
