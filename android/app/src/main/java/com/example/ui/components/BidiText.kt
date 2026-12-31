package com.example.ui.components

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection

/**
 * BiDi / RTL helpers so Arabic exams, questions, choices, and explanations
 * format cleanly in Right-to-Left order even when the app UI is set to English (LTR).
 */
object BidiHelper {

    fun isRtlChar(ch: Char): Boolean {
        val code = ch.code
        return code in 0x0590..0x05FF || // Hebrew
            code in 0x0600..0x06FF ||    // Arabic
            code in 0x0750..0x077F ||    // Arabic Supplement
            code in 0x08A0..0x08FF ||    // Arabic Extended-A
            code in 0xFB50..0xFDFF ||    // Arabic Presentation Forms-A
            code in 0xFE70..0xFEFF       // Arabic Presentation Forms-B
    }

    /**
     * Checks the first strong letter in [text]; falls back to checking if Arabic/RTL
     * letters are present in significant proportion (handles prompts starting with numbers like "2 كجم").
     */
    fun isRtlText(text: String): Boolean {
        var rtlCount = 0
        var ltrCount = 0
        var firstStrongRtl: Boolean? = null

        for (ch in text) {
            when {
                isRtlChar(ch) -> {
                    rtlCount++
                    if (firstStrongRtl == null) firstStrongRtl = true
                }
                ch in 'A'..'Z' || ch in 'a'..'z' -> {
                    ltrCount++
                    if (firstStrongRtl == null) firstStrongRtl = false
                }
            }
        }
        return when {
            rtlCount == 0 -> false
            ltrCount == 0 -> true
            rtlCount >= ltrCount -> true
            else -> firstStrongRtl ?: false
        }
    }

    fun directionFor(text: String): LayoutDirection {
        return if (isRtlText(text)) LayoutDirection.Rtl else LayoutDirection.Ltr
    }

    fun arabicChoiceLetter(index: Int): String {
        val letters = listOf("أ", "ب", "ج", "د", "هـ", "و", "ز", "ح")
        return letters.getOrElse(index) { ('A' + (index % 26)).toString() }
    }
}

/**
 * Renders user-authored exam text (titles, questions, choices, explanations) with
 * automatic per-element RTL/LTR direction and proper punctuation/BiDi reordering.
 */
@Composable
fun BidiText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    style: TextStyle = LocalTextStyle.current,
    fontWeight: FontWeight? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    textAlign: TextAlign? = null,
) {
    val isRtl = BidiHelper.isRtlText(text)
    val resolvedDir = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    val resolvedTextStyle = style.copy(
        textDirection = if (isRtl) TextDirection.Rtl else TextDirection.Ltr,
    )
    val resolvedAlign = textAlign ?: TextAlign.Start

    CompositionLocalProvider(LocalLayoutDirection provides resolvedDir) {
        Text(
            text = text,
            modifier = modifier,
            color = color,
            style = resolvedTextStyle,
            fontWeight = fontWeight,
            maxLines = maxLines,
            overflow = overflow,
            textAlign = resolvedAlign,
        )
    }
}

/**
 * Wraps a row/card containing exam content so badge + text naturally align RTL
 * for Arabic questions/choices even while the surrounding Recall app chrome stays LTR.
 */
@Composable
fun BidiDirectionBox(
    sampleText: String,
    content: @Composable (isRtlContent: Boolean) -> Unit,
) {
    val isRtl = BidiHelper.isRtlText(sampleText)
    val dir = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides dir) {
        content(isRtl)
    }
}
