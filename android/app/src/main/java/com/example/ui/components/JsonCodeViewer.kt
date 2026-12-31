package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DataObject
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.JsonSyntaxPalette
import com.example.ui.theme.LocalJsonSyntaxPalette

private val JSON_TOKEN_REGEX = Regex(
    """("(?:\\.|[^"\\])*")(\s*:)?|\b(true|false|null)\b|-?\d+(?:\.\d+)?(?:[eE][+-]?\d+)?|[{}\[\],:]""",
)

@Composable
fun JsonCodeViewer(
    fileName: String,
    jsonContent: String,
    onCopyClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalJsonSyntaxPalette.current
    val lines = remember(jsonContent) { jsonContent.split('\n') }
    val sizeKb = remember(jsonContent) {
        val bytes = jsonContent.toByteArray(Charsets.UTF_8).size
        if (bytes < 1024) "$bytes B" else "${"%.1f".format(bytes / 1024f)} KB"
    }
    val lineNumWidth = remember(lines.size) {
        val digits = lines.size.toString().length
        (digits * 8 + 12).dp
    }
    val highlighted = remember(jsonContent, palette) {
        highlightJson(jsonContent, palette)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("json_code_viewer"),
        shape = RoundedCornerShape(16.dp),
        color = palette.background,
        tonalElevation = 0.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Code header bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White.copy(alpha = 0.06f))
                    .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DataObject,
                        contentDescription = null,
                        tint = palette.key,
                    )
                    Text(
                        text = fileName,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFE2E8F0),
                        maxLines = 1,
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.White.copy(alpha = 0.1f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = sizeKb,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.punctuation,
                        )
                    }
                }
                IconButton(
                    onClick = onCopyClick,
                    modifier = Modifier.testTag("json_viewer_copy_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = "Copy JSON",
                        tint = Color(0xFFCBD5E1),
                    )
                }
            }

            // Scrollable monospace body with line numbers
            val horizontalScroll = rememberScrollState()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(horizontalScroll)
                    .padding(horizontal = 12.dp, vertical = 14.dp),
            ) {
                // Line number gutter
                Column(modifier = Modifier.width(lineNumWidth)) {
                    for (i in 1..lines.size) {
                        Text(
                            text = i.toString(),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.5.sp,
                            lineHeight = 17.sp,
                            color = palette.lineNumber,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                SelectionContainer {
                    Text(
                        text = highlighted,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.5.sp,
                        lineHeight = 17.sp,
                    )
                }
            }
        }
    }
}

private fun highlightJson(source: String, palette: JsonSyntaxPalette): AnnotatedString {
    return buildAnnotatedString {
        append(source)
        for (match in JSON_TOKEN_REGEX.findAll(source)) {
            val range = match.range
            val token = match.value
            val isKey = match.groups[2] != null
            val style = when {
                isKey -> SpanStyle(color = palette.key)
                token.startsWith("\"") -> SpanStyle(color = palette.stringValue)
                token == "true" || token == "false" || token == "null" ->
                    SpanStyle(color = palette.booleanNull)
                token.length == 1 && token[0] in "{}[]:," ->
                    SpanStyle(color = palette.punctuation)
                else -> SpanStyle(color = palette.numberValue)
            }
            addStyle(style, range.first, range.last + 1)
            if (isKey) {
                val colonStart = match.groups[2]!!.range.first
                addStyle(SpanStyle(color = palette.punctuation), colonStart, range.last + 1)
            }
        }
    }
}
