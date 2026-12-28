package com.councilcj.pygamespike.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val KEYWORDS = Regex("\\b(def|class|if|elif|else|for|while|in|import|from|as|return|True|False|None|and|or|not|break|continue|pass|print|range|len)\\b")
private val STRINGS = Regex("\"[^\"\\n]*\"|'[^'\\n]*'")
private val COMMENTS = Regex("#.*")
private val NUMBERS = Regex("\\b\\d+(\\.\\d+)?\\b")

private class PythonHighlighter(
    val kw: Color, val str: Color, val com: Color, val num: Color, val errBg: Color, val errorLine: Int?,
) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val src = text.text
        val a = buildAnnotatedString {
            append(src)
            KEYWORDS.findAll(src).forEach { addStyle(SpanStyle(color = kw, fontWeight = FontWeight.Bold), it.range.first, it.range.last + 1) }
            NUMBERS.findAll(src).forEach { addStyle(SpanStyle(color = num), it.range.first, it.range.last + 1) }
            STRINGS.findAll(src).forEach { addStyle(SpanStyle(color = str), it.range.first, it.range.last + 1) }
            COMMENTS.findAll(src).forEach { addStyle(SpanStyle(color = com), it.range.first, it.range.last + 1) }
            if (errorLine != null && errorLine > 0) {
                var start = 0
                src.split("\n").forEachIndexed { i, l ->
                    if (i + 1 == errorLine && l.isNotEmpty()) addStyle(SpanStyle(background = errBg), start, start + l.length)
                    start += l.length + 1
                }
            }
        }
        return TransformedText(a, OffsetMapping.Identity)
    }
}

private fun autoIndent(old: TextFieldValue, nv: TextFieldValue): TextFieldValue {
    if (nv.text.length == old.text.length + 1 && nv.selection.collapsed) {
        val pos = nv.selection.start
        if (pos > 0 && nv.text[pos - 1] == '\n') {
            val prevLine = nv.text.substring(0, pos - 1).substringAfterLast('\n')
            var indent = prevLine.takeWhile { it == ' ' }
            if (prevLine.trimEnd().endsWith(":")) indent += "    "
            if (indent.isNotEmpty()) {
                return TextFieldValue(nv.text.substring(0, pos) + indent + nv.text.substring(pos), TextRange(pos + indent.length))
            }
        }
    }
    return nv
}

@Composable
fun CodeEditor(code: String, onCodeChange: (String) -> Unit, errorLine: Int?, modifier: Modifier = Modifier, minHeight: Int = 140) {
    var tfv by remember { mutableStateOf(TextFieldValue(code)) }
    LaunchedEffect(code) { if (code != tfv.text) tfv = TextFieldValue(code, TextRange(code.length)) }
    val cs = MaterialTheme.colorScheme
    val hl = remember(cs, errorLine) { PythonHighlighter(cs.primary, cs.tertiary, cs.onSurfaceVariant.copy(alpha = 0.7f), cs.secondary, cs.error.copy(alpha = 0.3f), errorLine) }

    fun insert(sym: String, cursorBack: Int = 0) {
        val sel = tfv.selection
        val t = tfv.text.replaceRange(sel.min, sel.max, sym)
        tfv = TextFieldValue(t, TextRange(sel.min + sym.length - cursorBack))
        onCodeChange(t)
    }

    Column(modifier) {
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color(0xFF0A0A10)).padding(16.dp)) {
            BasicTextField(
                value = tfv,
                onValueChange = { nv -> val f = autoIndent(tfv, nv); tfv = f; onCodeChange(f.text) },
                textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 16.sp, lineHeight = 24.sp, color = cs.onSurface),
                cursorBrush = SolidColor(cs.primary),
                visualTransformation = hl,
                modifier = Modifier.fillMaxWidth().heightIn(min = minHeight.dp),
            )
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                Triple(":", ":", 0), Triple("( )", "()", 1), Triple("\" \"", "\"\"", 1), Triple("[ ]", "[]", 1),
                Triple("{ }", "{}", 1), Triple("=", "=", 0), Triple("==", "==", 0), Triple("#", "#", 0),
                Triple("tab", "    ", 0), Triple("_", "_", 0),
            ).forEach { (label, ins, back) ->
                Box(
                    Modifier.clip(RoundedCornerShape(14.dp)).background(cs.surfaceVariant)
                        .clickable { insert(ins, back) }.padding(horizontal = 16.dp, vertical = 9.dp),
                ) { Text(label, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = cs.onSurfaceVariant) }
            }
        }
    }
}
