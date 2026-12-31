package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.data.model.QuizQuestionItem
import com.example.data.model.QuizSessionState
import com.example.ui.components.BidiDirectionBox
import com.example.ui.components.BidiText
import com.example.ui.components.RecallCircleBackButton
import com.example.ui.components.RecallHeroCard
import com.example.ui.components.RecallScoreRing
import com.example.ui.theme.ArabicRecallStrings
import com.example.ui.theme.LocalRecallColors
import com.example.ui.theme.LocalRecallStrings

private fun isTFItem(item: QuizQuestionItem): Boolean {
    if (item.displayChoices.size != 2) return false
    val lower = item.displayChoices.map { it.trim().lowercase() }
    val hasTrue = lower.any { it == "true" || it == "صح" || it == "yes" }
    val hasFalse = lower.any { it == "false" || it == "خطأ" || it == "no" }
    return hasTrue && hasFalse
}

private fun formatDuration(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "%d:%02d".format(mins, secs)
}

/**
 * Quiz Results Screen (PDF Page 15).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuizResultsScreen(
    session: QuizSessionState,
    isPersonalBest: Boolean,
    onClose: () -> Unit,
    onReviewMissed: () -> Unit,
    onRetryMissed: () -> Unit,
    onRetryAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rc = LocalRecallColors.current
    val s = LocalRecallStrings.current
    val isRtlApp = s === ArabicRecallStrings
    val gradable = session.gradableCount
    val correct = session.correctCount
    val wrong = session.wrongCount
    val pct = if (gradable > 0) ((correct.toFloat() / gradable) * 100f).toInt() else 100

    val mcItems = remember(session.items) { session.items.filter { it.isGradable && !isTFItem(it) } }
    val tfItems = remember(session.items) { session.items.filter { it.isGradable && isTFItem(it) } }
    val mcCorrect = mcItems.count { it.isCorrect == true }
    val tfCorrect = tfItems.count { it.isCorrect == true }

    val missedItems = remember(session.items) { session.items.filter { it.isGradable && it.isCorrect == false } }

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
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    onClick = onClose,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("results_close_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close results", modifier = Modifier.size(20.dp))
                    }
                }
                Text(
                    text = s.resultsTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(modifier = Modifier.size(48.dp))
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Hero card with Lime ring + Personal Best badge + 3 metric pills
                item(key = "hero") {
                    RecallHeroCard {
                        Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(18.dp),
                            ) {
                                RecallScoreRing(
                                    percentage = pct,
                                    subtitle = if (isRtlApp) "$correct من $gradable" else "$correct of $gradable",
                                    useLimeAccent = true,
                                    onDarkSurface = true,
                                    size = 124.dp,
                                    strokeWidth = 10.dp,
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (isPersonalBest) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(rc.lime)
                                                .padding(horizontal = 10.dp, vertical = 4.dp),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.EmojiEvents,
                                                    contentDescription = null,
                                                    tint = rc.onLimeContainer,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                                Text(
                                                    text = s.personalBest,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = rc.onLimeContainer,
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = if (isRtlApp) {
                                            when {
                                                wrong == 0 -> "أداء مثالي.\nكل الإجابات صحيحة."
                                                pct >= 80 -> "أداء جيد.\nبقي $wrong لإصلاحها."
                                                pct >= 50 -> "تقدّم رائع.\n$wrong للمراجعة."
                                                else -> "واصل التدريب.\n$wrong أخطاء اليوم."
                                            }
                                        } else {
                                            when {
                                                wrong == 0 -> "Flawless run.\nEvery answer nailed."
                                                pct >= 80 -> "Nice run.\n$wrong left to fix."
                                                pct >= 50 -> "Solid progress.\n$wrong to review."
                                                else -> "Keep drilling.\n$wrong missed today."
                                            }
                                        },
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                HeroStatPill(
                                    value = formatDuration(session.elapsedSeconds),
                                    label = s.timeLabel,
                                    modifier = Modifier.weight(1f),
                                )
                                HeroStatPill(
                                    value = "${session.items.size}",
                                    label = s.answeredLabel,
                                    modifier = Modifier.weight(1f),
                                )
                                HeroStatPill(
                                    value = "$wrong",
                                    label = s.missedLabel,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                // Breakdown by question type
                item(key = "breakdown") {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Text(
                                text = s.byQuestionType,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (mcItems.isNotEmpty()) {
                                TypeAccuracyBar(
                                    label = s.multipleChoice,
                                    earned = mcCorrect,
                                    total = mcItems.size,
                                    barColor = MaterialTheme.colorScheme.primary,
                                )
                            }
                            if (tfItems.isNotEmpty()) {
                                TypeAccuracyBar(
                                    label = s.trueFalse,
                                    earned = tfCorrect,
                                    total = tfItems.size,
                                    barColor = rc.lime,
                                )
                            }
                            if (mcItems.isEmpty() && tfItems.isEmpty()) {
                                Text(
                                    text = if (isRtlApp) "لا توجد أسئلة بدرجات في هذه الجلسة."
                                    else "No gradable questions in this session.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                // Missed topic pill summary (lightweight word tags from missed prompts)
                if (missedItems.isNotEmpty()) {
                    item(key = "missed_tags") {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            missedItems.take(6).forEach { m ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(rc.coralContainer)
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                ) {
                                    Text(
                                        text = if (isRtlApp) "س${m.source.index} خطأ" else "Q${m.source.index} missed",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = rc.onCoralContainer,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom action buttons
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (missedItems.isNotEmpty()) {
                    Button(
                        onClick = onReviewMissed,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("results_review_missed_button"),
                    ) {
                        Text(
                            text = s.reviewMissedBtn(missedItems.size),
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    OutlinedButton(
                        onClick = onRetryMissed,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("results_retry_missed_button"),
                    ) {
                        Text(
                            text = s.retryMissedBtn(missedItems.size),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                } else {
                    Button(
                        onClick = onRetryAll,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("results_retry_all_button"),
                    ) {
                        Text(s.practiceAgain, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onClose,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                    ) {
                        Text(s.backToExam, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroStatPill(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.16f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.8f),
        )
    }
}

@Composable
private fun TypeAccuracyBar(
    label: String,
    earned: Int,
    total: Int,
    barColor: Color,
) {
    var target by remember { mutableStateOf(0f) }
    LaunchedEffect(earned, total) {
        target = if (total > 0) earned.toFloat() / total.toFloat() else 0f
    }
    val progress by animateFloatAsState(
        targetValue = target,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessVeryLow),
        label = "type_bar",
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "$earned / $total",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(barColor),
            )
        }
    }
}

/**
 * Missed Review Screen (PDF Page 16).
 */
@Composable
fun MissedReviewScreen(
    session: QuizSessionState,
    onBack: () -> Unit,
    onPracticeMissed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rc = LocalRecallColors.current
    val s = LocalRecallStrings.current
    val isRtlApp = s === ArabicRecallStrings
    val allMissed = remember(session.items) {
        session.items.filter { it.isGradable && it.isCorrect == false }
    }
    val mcCount = remember(allMissed) { allMissed.count { !isTFItem(it) } }
    val tfCount = remember(allMissed) { allMissed.count { isTFItem(it) } }

    var filter by remember { mutableStateOf("all") } // all | mc | tf
    var searchVisible by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var expandedWhy by remember { mutableStateOf(setOf<Int>()) }

    val filtered = remember(allMissed, filter, searchQuery) {
        allMissed.filter { item ->
            val matchesType = when (filter) {
                "mc" -> !isTFItem(item)
                "tf" -> isTFItem(item)
                else -> true
            }
            val matchesQuery = searchQuery.isBlank() ||
                item.source.question.contains(searchQuery, ignoreCase = true) ||
                item.source.answers.any { it.contains(searchQuery, ignoreCase = true) }
            matchesType && matchesQuery
        }
    }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                RecallCircleBackButton(onClick = onBack)
                Text(
                    text = s.missedTitle(allMissed.size),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Surface(
                    onClick = { searchVisible = !searchVisible },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("missed_search_toggle"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (searchVisible) Icons.Outlined.Close else Icons.Outlined.Search,
                            contentDescription = "Search missed questions",
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            AnimatedVisibility(visible = searchVisible) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(if (isRtlApp) "ابحث في الأخطاء…" else "Search missed questions…") },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .testTag("missed_search_input"),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Filter pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = filter == "all",
                    onClick = { filter = "all" },
                    label = { Text(s.allFilter(allMissed.size)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = rc.violetSoft,
                        selectedLabelColor = rc.onVioletSoft,
                    ),
                )
                if (mcCount > 0) {
                    FilterChip(
                        selected = filter == "mc",
                        onClick = { filter = "mc" },
                        label = { Text("${s.multipleChoice} $mcCount") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = rc.violetSoft,
                            selectedLabelColor = rc.onVioletSoft,
                        ),
                    )
                }
                if (tfCount > 0) {
                    FilterChip(
                        selected = filter == "tf",
                        onClick = { filter = "tf" },
                        label = { Text("${s.trueFalse} $tfCount") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = rc.limeContainer,
                            selectedLabelColor = rc.onLimeContainer,
                        ),
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(filtered, key = { it.source.index }) { item ->
                    val tf = isTFItem(item)
                    val userAnswer = when {
                        item.userSelections.isNotEmpty() -> item.userSelections.joinToString(", ")
                        item.userTextAnswer.isNotBlank() -> item.userTextAnswer
                        else -> "Skipped"
                    }
                    val correctAnswer = item.source.answers.joinToString(", ")
                    val isWhyOpen = item.source.index in expandedWhy

                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = "Q${item.source.index}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(if (tf) rc.limeContainer else rc.violetSoft)
                                            .padding(horizontal = 10.dp, vertical = 3.dp),
                                    ) {
                                        Text(
                                            text = if (tf) s.trueFalse else s.multipleChoice,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (tf) rc.onLimeContainer else rc.onVioletSoft,
                                        )
                                    }
                                }
                                TextButton(
                                    onClick = {
                                        expandedWhy = if (isWhyOpen) {
                                            expandedWhy - item.source.index
                                        } else {
                                            expandedWhy + item.source.index
                                        }
                                    },
                                ) {
                                    Text(
                                        text = s.whyQuestion,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }

                            BidiText(
                                text = item.source.question,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.fillMaxWidth(),
                            )

                            // Side-by-side YOU coral vs CORRECT lime boxes (Page 16)
                            BidiDirectionBox(sampleText = item.source.question) { _ ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(rc.coralContainer)
                                            .padding(12.dp),
                                    ) {
                                        Text(
                                            text = s.youBox,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = rc.onCoralContainer,
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        BidiText(
                                            text = userAnswer,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = rc.onCoralContainer,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(rc.limeContainer)
                                            .padding(12.dp),
                                    ) {
                                        Text(
                                            text = s.correctBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = rc.onLimeContainer,
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        BidiText(
                                            text = correctAnswer,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = rc.onLimeContainer,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }
                            }

                            AnimatedVisibility(visible = isWhyOpen) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    BidiText(
                                        text = item.source.feedback?.takeIf { it.isNotBlank() }
                                            ?: if (isRtlApp) "الإجابة المحفوظة هي: $correctAnswer."
                                            else "The saved answer key lists: $correctAnswer.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (allMissed.isNotEmpty()) {
                Button(
                    onClick = onPracticeMissed,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .height(54.dp)
                        .testTag("missed_practice_all_button"),
                ) {
                    Text(
                        text = s.practiceThese(allMissed.size),
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
