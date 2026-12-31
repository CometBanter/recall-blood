package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.data.local.HostedDeviceEntity
import com.example.data.local.QuizAttemptEntity
import com.example.ui.components.BidiText
import com.example.ui.components.HostedDeviceCard
import com.example.ui.components.RecallHeroCard
import com.example.ui.components.RecallScoreRing
import com.example.ui.components.RenameDeviceDialog
import com.example.ui.theme.ArabicRecallStrings
import com.example.ui.theme.LocalRecallColors
import com.example.ui.theme.LocalRecallStrings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProgressScreen(
    exams: List<FormExportEntity>,
    attempts: List<QuizAttemptEntity>,
    onOpenExam: (FormExportEntity) -> Unit,
    onGoToLibrary: () -> Unit,
    hostedDevices: List<HostedDeviceEntity> = emptyList(),
    onRenameDevice: (deviceId: String, deviceKey: String, newName: String) -> Unit = { _, _, _ -> },
    onDeleteDevice: (deviceKey: String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val rc = LocalRecallColors.current
    val s = LocalRecallStrings.current
    val isRtlApp = s === ArabicRecallStrings
    val dateLocale = if (isRtlApp) Locale.forLanguageTag("ar") else Locale.getDefault()
    val totalQuestionsSaved = remember(exams) { exams.sumOf { it.totalQuestions } }
    val avgScore = remember(attempts) {
        if (attempts.isEmpty()) 0 else attempts.map { it.scorePct }.average().toInt()
    }
    val totalCorrect = remember(attempts) { attempts.sumOf { it.correctCount } }
    val totalMissed = remember(attempts) { attempts.sumOf { it.wrongCount } }

    var selectedExamFilterId by remember { mutableStateOf<Long?>(null) }
    var renamingDevice by remember { mutableStateOf<HostedDeviceEntity?>(null) }
    val distinctDeviceExams = remember(hostedDevices) {
        hostedDevices.map { it.examId to it.examTitle }.distinctBy { it.first }
    }
    val filteredDevices = remember(hostedDevices, selectedExamFilterId) {
        val target = selectedExamFilterId
        if (target == null) hostedDevices else hostedDevices.filter { it.examId == target }
    }

    renamingDevice?.let { target ->
        RenameDeviceDialog(
            device = target,
            onDismiss = { renamingDevice = null },
            onConfirm = { newName ->
                onRenameDevice(target.deviceId, target.deviceKey, newName)
                renamingDevice = null
            },
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "prog_header") {
                Column(modifier = Modifier.padding(top = 4.dp)) {
                    Text(
                        text = s.progressTitle,
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = s.progressSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Overall accuracy Hero card
            item(key = "prog_hero") {
                RecallHeroCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        RecallScoreRing(
                            percentage = avgScore,
                            subtitle = if (attempts.isEmpty()) {
                                if (isRtlApp) "لا محاولات" else "no runs"
                            } else {
                                if (isRtlApp) "متوسط" else "avg score"
                            },
                            useLimeAccent = true,
                            onDarkSurface = true,
                            size = 108.dp,
                            strokeWidth = 9.dp,
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = s.overallAccuracy,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.78f),
                            )
                            Text(
                                text = if (isRtlApp) {
                                    when {
                                        attempts.isEmpty() -> "جاهز لأول محاولة"
                                        avgScore >= 85 -> "أداء ممتاز بلا إنترنت"
                                        avgScore >= 65 -> "تقدّم قوي وثابت"
                                        else -> "واصل مراجعة الأخطاء"
                                    }
                                } else {
                                    when {
                                        attempts.isEmpty() -> "Ready for your first run"
                                        avgScore >= 85 -> "Crushing it offline"
                                        avgScore >= 65 -> "Building solid mastery"
                                        else -> "Keep reviewing missed"
                                    }
                                },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                            Text(
                                text = if (isRtlApp) "$totalCorrect صحيح · $totalMissed خطأ في ${attempts.size} محاولات"
                                else "$totalCorrect right · $totalMissed missed across ${attempts.size} runs",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f),
                            )
                        }
                    }
                }
            }

            // 3 compact stat tiles
            item(key = "prog_stats") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ProgressStatCard(
                        value = "${exams.size}",
                        label = s.examsStat,
                        modifier = Modifier.weight(1f),
                    )
                    ProgressStatCard(
                        value = "${attempts.size}",
                        label = s.attemptsStat,
                        modifier = Modifier.weight(1f),
                    )
                    ProgressStatCard(
                        value = "$totalQuestionsSaved",
                        label = s.questionsStat,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Hosted / connected devices tracker (persisted across sessions)
            if (hostedDevices.isNotEmpty()) {
                item(key = "prog_devices_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (isRtlApp) "الأجهزة المشاركة (${hostedDevices.size})"
                            else "Connected devices (${hostedDevices.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
                if (distinctDeviceExams.size > 1) {
                    item(key = "prog_devices_filters") {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                val selected = selectedExamFilterId == null
                                Surface(
                                    onClick = { selectedExamFilterId = null },
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) rc.violetSoft else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    ),
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = if (isRtlApp) "الكل" else "All",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) rc.onVioletSoft else MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                            items(distinctDeviceExams, key = { "filter_${it.first}" }) { (exId, exTitle) ->
                                val selected = selectedExamFilterId == exId
                                Surface(
                                    onClick = { selectedExamFilterId = exId },
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) rc.violetSoft else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    ),
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        BidiText(
                                            text = exTitle.take(24),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) rc.onVioletSoft else MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                items(filteredDevices, key = { "dev_${it.deviceKey}" }) { device ->
                    HostedDeviceCard(
                        device = device,
                        showExamTitle = true,
                        onRenameClick = { renamingDevice = device },
                        onDeleteClick = { onDeleteDevice(device.deviceKey) },
                    )
                }
            }

            // Recent attempts list
            item(key = "prog_recent_header") {
                Text(
                    text = s.recentAttempts,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            if (attempts.isEmpty()) {
                item(key = "prog_empty") {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(rc.violetSoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoGraph,
                                    contentDescription = null,
                                    tint = rc.onVioletSoft,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                            Text(
                                text = s.noRunsYet,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (isRtlApp) "أكمل اختباراً بلا إنترنت لتتبع نتائجك ونقاط ضعفك هنا."
                                else "Finish an offline practice quiz to track scores and weak spots here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(
                                onClick = onGoToLibrary,
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.testTag("progress_open_library_button"),
                            ) {
                                Text(s.goToLibrary)
                            }
                        }
                    }
                }
            } else {
                items(attempts, key = { it.id }) { attempt ->
                    val matchingExam = exams.firstOrNull { it.id == attempt.examId }
                    val barColor = when {
                        attempt.scorePct >= 75 -> rc.lime
                        attempt.scorePct >= 50 -> MaterialTheme.colorScheme.primary
                        else -> rc.coral
                    }
                    val dateText = remember(attempt.timestampEpochMs, isRtlApp) {
                        SimpleDateFormat("d MMM · HH:mm", dateLocale)
                            .format(Date(attempt.timestampEpochMs))
                    }
                    Surface(
                        onClick = { matchingExam?.let(onOpenExam) },
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    BidiText(
                                        text = attempt.examTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = if (isRtlApp) "${attempt.correctCount}/${attempt.totalGradable} صحيح · $dateText"
                                        else "${attempt.correctCount}/${attempt.totalGradable} right · $dateText",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = "${attempt.scorePct}%",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (attempt.scorePct >= 75) rc.onLimeContainer else rc.onCoralContainer,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((attempt.scorePct.coerceIn(0, 100) / 100f))
                                        .height(7.dp)
                                        .clip(CircleShape)
                                        .background(barColor),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgressStatCard(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
