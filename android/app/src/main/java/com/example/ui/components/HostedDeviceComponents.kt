package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.HostedDeviceEntity
import com.example.ui.theme.ArabicRecallStrings
import com.example.ui.theme.LocalRecallColors
import com.example.ui.theme.LocalRecallStrings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HostedDeviceCard(
    device: HostedDeviceEntity,
    showExamTitle: Boolean,
    onRenameClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rc = LocalRecallColors.current
    val s = LocalRecallStrings.current
    val isRtlApp = s === ArabicRecallStrings
    val nowMs = System.currentTimeMillis()
    val isRecentlyLive = !device.isFinished && (nowMs - device.lastSeenEpochMs) < 90_000L
    val dateLocale = if (isRtlApp) Locale.forLanguageTag("ar") else Locale.getDefault()
    val timeLabel = remember(device.lastSeenEpochMs, isRtlApp) {
        SimpleDateFormat("HH:mm", dateLocale).format(Date(device.lastSeenEpochMs))
    }
    val progressFraction = if (device.totalQuestions > 0) {
        (device.currentQuestion.toFloat() / device.totalQuestions).coerceIn(0f, 1f)
    } else {
        0f
    }
    val statusText = when {
        device.isFinished -> if (isRtlApp) "مكتمل" else "Done"
        isRecentlyLive -> if (isRtlApp) "مباشر" else "Live"
        else -> if (isRtlApp) "آخر ظهور $timeLabel" else "Seen $timeLabel"
    }
    val statusBg = when {
        device.isFinished -> rc.limeContainer
        isRecentlyLive -> rc.violetSoft
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val statusFg = when {
        device.isFinished -> rc.onLimeContainer
        isRecentlyLive -> rc.onVioletSoft
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val barColor = when {
        device.totalGradable > 0 && device.scorePct >= 75 -> rc.lime
        device.totalGradable > 0 && device.scorePct >= 50 -> MaterialTheme.colorScheme.primary
        device.totalGradable > 0 -> rc.coral
        else -> MaterialTheme.colorScheme.primary
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .fillMaxWidth()
            .testTag("hosted_device_card_${device.deviceId}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(statusBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Devices,
                        contentDescription = null,
                        tint = statusFg,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        BidiText(
                            text = device.displayName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(statusBg)
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = statusFg,
                            )
                        }
                    }
                    if (showExamTitle) {
                        BidiText(
                            text = device.examTitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    } else {
                        Text(
                            text = if (device.ipAddress.isNotBlank()) "${device.deviceInfo} · ${device.ipAddress}" else device.deviceInfo,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                IconButton(
                    onClick = onRenameClick,
                    modifier = Modifier.testTag("rename_device_${device.deviceId}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = if (isRtlApp) "إعادة تسمية الجهاز" else "Rename device",
                        modifier = Modifier.size(19.dp),
                    )
                }
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.testTag("delete_device_${device.deviceId}"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = if (isRtlApp) "حذف سجل الجهاز" else "Remove device",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }

            // Question position + live score metrics
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (device.isFinished) {
                        if (isRtlApp) "أنهى ${device.totalQuestions} سؤالاً" else "Finished ${device.totalQuestions} questions"
                    } else {
                        if (isRtlApp) "السؤال ${device.currentQuestion} من ${device.totalQuestions}"
                        else "On Q${device.currentQuestion} of ${device.totalQuestions}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                val scoreText = if (device.totalGradable > 0) {
                    "${device.correctCount}/${device.totalGradable} · ${device.scorePct}%"
                } else {
                    if (isRtlApp) "${device.answeredCount} مُجاب" else "${device.answeredCount} answered"
                }
                Text(
                    text = scoreText,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (device.totalGradable > 0 && device.scorePct >= 75) rc.onLimeContainer else MaterialTheme.colorScheme.primary,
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
                        .fillMaxWidth(if (device.isFinished) 1f else progressFraction)
                        .height(7.dp)
                        .clip(CircleShape)
                        .background(barColor),
                )
            }
        }
    }
}

@Composable
fun RenameDeviceDialog(
    device: HostedDeviceEntity,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val s = LocalRecallStrings.current
    val isRtlApp = s === ArabicRecallStrings
    var nameText by remember(device.deviceKey) { mutableStateOf(device.displayName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isRtlApp) "إعادة تسمية الجهاز" else "Rename device") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isRtlApp) "اختر اسماً واضحاً يظهر في شاشة التقدّم والاستضافة."
                    else "Pick a clear name shown on your Progress tab and live host view.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = nameText,
                    onValueChange = { if (it.length <= 48) nameText = it },
                    singleLine = true,
                    label = { Text(if (isRtlApp) "الاسم" else "Name") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rename_device_input"),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (nameText.isNotBlank()) onConfirm(nameText.trim())
                },
                enabled = nameText.isNotBlank(),
                modifier = Modifier.testTag("rename_device_save_button"),
            ) {
                Text(if (isRtlApp) "حفظ" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.cancel)
            }
        },
    )
}
