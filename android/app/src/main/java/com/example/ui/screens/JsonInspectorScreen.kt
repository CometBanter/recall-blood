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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ExtractedFormResult
import com.example.ui.components.JsonCodeViewer
import com.example.ui.components.RecallCircleBackButton
import com.example.ui.theme.LocalRecallColors

@Composable
fun JsonInspectorScreen(
    result: ExtractedFormResult,
    onBack: () -> Unit,
    onShareJson: () -> Unit,
    onCopyJson: () -> Unit,
    onEditFields: () -> Unit,
    onUseExam: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rc = LocalRecallColors.current
    var showRaw by remember { mutableStateOf(true) }
    val sizeKb = remember(result.formattedJson) {
        val bytes = result.formattedJson.toByteArray(Charsets.UTF_8).size
        if (bytes < 1024) "$bytes B" else "${(bytes / 1024)} KB"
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
                Text("{ } exam.json", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Surface(onClick = onShareJson, shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.size(48.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Share, contentDescription = "Share JSON", modifier = Modifier.size(20.dp))
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
            ) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Outlined.CloudOff, contentDescription = null, modifier = Modifier.size(13.dp))
                                Text("on this phone", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Text(sizeKb, style = MaterialTheme.typography.labelSmall)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(rc.limeContainer)
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                        ) {
                            Text(
                                "${result.payload.totalQuestions} questions",
                                style = MaterialTheme.typography.labelSmall,
                                color = rc.onLimeContainer,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                item {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = !showRaw,
                            onClick = { showRaw = false },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                            label = { Text("Fields") },
                        )
                        SegmentedButton(
                            selected = showRaw,
                            onClick = { showRaw = true },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            label = { Text("Raw") },
                        )
                    }
                }

                if (showRaw) {
                    item {
                        JsonCodeViewer(
                            fileName = result.suggestedFileName,
                            jsonContent = result.formattedJson,
                            onCopyClick = onCopyJson,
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
                        Column(modifier = Modifier.fillMaxWidth()) {
                            FieldSummaryRow("title", result.payload.title)
                            HorizontalHairline()
                            FieldSummaryRow("questions", "${result.payload.totalQuestions} items")
                            HorizontalHairline()
                            FieldSummaryRow("answers", "${result.payload.answersFound} saved · ${result.payload.totalQuestions - result.payload.answersFound} missing")
                            HorizontalHairline()
                            FieldSummaryRow("source", result.payload.sourceUrl.take(36))
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onEditFields,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f).height(54.dp),
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Edit fields")
                }
                Button(
                    onClick = onUseExam,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1.2f).height(54.dp),
                ) {
                    Text("Use this exam")
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun FieldSummaryRow(key: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = key,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.width(88.dp),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

@Composable
private fun HorizontalHairline() {
    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outline))
}
