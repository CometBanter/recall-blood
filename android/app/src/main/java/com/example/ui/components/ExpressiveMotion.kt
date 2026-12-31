package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Functions
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import com.example.util.RecallHaptics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalRecallColors

fun Modifier.bouncePressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.965f,
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "bounce_scale",
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

data class FloatingNavDestination(
    val key: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val badgeCount: Int = 0,
    val testTag: String,
)

/**
 * Recall floating bottom pill bar (4 tabs: Library, Import, Progress, Settings).
 */
@Composable
fun RecallFloatingNavBar(
    destinations: List<FloatingNavDestination>,
    selectedKey: String,
    hapticsEnabled: Boolean,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val rc = LocalRecallColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = if (rc.isTrueBlack) 0.98f else 0.96f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shadowElevation = if (rc.isTrueBlack) 0.dp else 10.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                destinations.forEach { dest ->
                    val selected = dest.key == selectedKey
                    val interaction = remember { MutableInteractionSource() }
                    val pillBg by animateColorAsState(
                        targetValue = if (selected) rc.violetSoft else Color.Transparent,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "nav_pill_bg",
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (selected) rc.onVioletSoft else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(180),
                        label = "nav_icon_tint",
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier
                            .weight(1f)
                            .bouncePressScale(interaction, 0.94f)
                            .clip(RoundedCornerShape(22.dp))
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                                onClick = {
                                    if (!selected && hapticsEnabled) {
                                        RecallHaptics.lightTap(context, view, enabled = true)
                                    }
                                    onSelect(dest.key)
                                },
                            )
                            .padding(vertical = 4.dp)
                            .testTag(dest.testTag),
                    ) {
                        Box(
                            modifier = Modifier
                                .height(32.dp)
                                .width(56.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(pillBg),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                contentDescription = dest.label,
                                tint = iconTint,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                        Text(
                            text = dest.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Signature Recall gradient hero card with subtle translucent ambient orb on the right.
 */
@Composable
fun RecallHeroCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val rc = LocalRecallColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(Brush.linearGradient(listOf(rc.heroStart, rc.heroEnd))),
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                color = rc.heroOrb.copy(alpha = 0.34f),
                radius = size.minDimension * 0.72f,
                center = Offset(size.width * 0.92f, size.height * 0.85f),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = size.minDimension * 0.42f,
                center = Offset(size.width * 0.86f, size.height * 0.14f),
            )
        }
        Box(modifier = Modifier.padding(20.dp)) {
            content()
        }
    }
}

/**
 * Smooth sweeping circular progress ring matching Recall PDF (Lime on Hero OR Violet on Cream).
 */
@Composable
fun RecallScoreRing(
    percentage: Int,
    subtitle: String? = null,
    useLimeAccent: Boolean = true,
    onDarkSurface: Boolean = false,
    size: Dp = 96.dp,
    strokeWidth: Dp = 9.dp,
    modifier: Modifier = Modifier,
) {
    val rc = LocalRecallColors.current
    var target by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(percentage) {
        target = percentage.coerceIn(0, 100) / 100f
    }
    val progress by animateFloatAsState(
        targetValue = target,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessVeryLow),
        label = "recall_ring",
    )
    val arcColor = if (useLimeAccent) rc.lime else MaterialTheme.colorScheme.primary
    val trackColor = if (onDarkSurface) {
        Color.White.copy(alpha = 0.24f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val textColor = if (onDarkSurface) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (onDarkSurface) Color.White.copy(alpha = 0.84f) else MaterialTheme.colorScheme.onSurfaceVariant

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
            drawArc(
                color = arcColor,
                startAngle = -90f,
                sweepAngle = 360f * progress,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${(progress * 100f).toInt()}%",
                style = if (size >= 120.dp) {
                    MaterialTheme.typography.displaySmall
                } else {
                    MaterialTheme.typography.titleMedium
                },
                fontWeight = FontWeight.Bold,
                color = textColor,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = subColor,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Circular soft-tinted back button from the Recall PDF.
 */
@Composable
fun RecallCircleBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
            .size(48.dp)
            .bouncePressScale(interaction, 0.92f)
            .testTag("circle_back_button"),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/**
 * 3-step horizontal pill progress indicator for the Import Wizard (Pages 4-6).
 */
@Composable
fun RecallStepDots(
    currentStep: Int, // 0, 1, 2
    totalSteps: Int = 3,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (i in 0 until totalSteps) {
            val active = i <= currentStep
            val width by animateDpAsState(
                targetValue = if (i == currentStep) 26.dp else 18.dp,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "dot_width",
            )
            Box(
                modifier = Modifier
                    .height(5.dp)
                    .width(width)
                    .clip(CircleShape)
                    .background(
                        if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    ),
            )
        }
    }
}

/**
 * Pastel tinted squircle subject badge derived automatically from the exam title.
 */
@Composable
fun RecallCategoryIcon(
    title: String,
    size: Dp = 48.dp,
    modifier: Modifier = Modifier,
) {
    val rc = LocalRecallColors.current
    val lower = title.lowercase()
    val (bg, tint, icon) = when {
        lower.contains("chem") || lower.contains("bio") || lower.contains("كيمياء") ->
            Triple(rc.limeContainer, rc.onLimeContainer, Icons.Outlined.Science)
        lower.contains("math") || lower.contains("alg") || lower.contains("calc") || lower.contains("رياض") ->
            Triple(rc.violetSoft, rc.onVioletSoft, Icons.Outlined.Functions)
        lower.contains("phys") || lower.contains("فيزياء") ->
            Triple(rc.violetSoft, rc.onVioletSoft, Icons.Outlined.Bolt)
        lower.contains("lang") || lower.contains("arab") || lower.contains("دراسات") || lower.contains("english") ->
            Triple(rc.coralContainer, rc.onCoralContainer, Icons.Outlined.Translate)
        lower.contains("geo") || lower.contains("german") || lower.contains("hist") || lower.contains("world") ->
            Triple(rc.skyContainer, rc.onSkyContainer, Icons.Outlined.Public)
        lower.contains("code") || lower.contains("comp") || lower.contains("stat") ->
            Triple(rc.skyContainer, rc.onSkyContainer, Icons.Outlined.Calculate)
        else -> {
            when ((title.hashCode() and 0x7FFFFFFF) % 4) {
                0 -> Triple(rc.limeContainer, rc.onLimeContainer, Icons.Outlined.MenuBook)
                1 -> Triple(rc.violetSoft, rc.onVioletSoft, Icons.Outlined.Bolt)
                2 -> Triple(rc.skyContainer, rc.onSkyContainer, Icons.Outlined.Public)
                else -> Triple(rc.coralContainer, rc.onCoralContainer, Icons.Outlined.Translate)
            }
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(16.dp))
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(size * 0.48f),
        )
    }
}

/**
 * Brand squircle lightning bolt logo from PDF Page 2.
 */
@Composable
fun RecallLogoMark(
    size: Dp = 48.dp,
    modifier: Modifier = Modifier,
) {
    val rc = LocalRecallColors.current
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.32f))
            .background(Color(0xFF161510)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.Bolt,
            contentDescription = "Recall logo",
            tint = rc.lime,
            modifier = Modifier.size(size * 0.62f),
        )
    }
}
