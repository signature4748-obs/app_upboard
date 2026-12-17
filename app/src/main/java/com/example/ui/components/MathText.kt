package com.example.ui.components

import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

private val LATEX_SYMBOLS = listOf(
    "\\rightleftharpoons" to "⇌",
    "\\longrightarrow" to "→",
    "\\Rightarrow" to "⇒",
    "\\rightarrow" to "→",
    "\\leftarrow" to "←",
    "\\leftrightarrow" to "↔",
    "\\times" to "×",
    "\\cdot" to "·",
    "\\div" to "÷",
    "\\pm" to "±",
    "\\approx" to "≈",
    "\\neq" to "≠",
    "\\leq" to "≤",
    "\\le" to "≤",
    "\\geq" to "≥",
    "\\ge" to "≥",
    "\\infty" to "∞",
    "\\propto" to "∝",
    "\\degree" to "°",
    "\\circ" to "°",
    "\\theta" to "θ",
    "\\alpha" to "α",
    "\\beta" to "β",
    "\\gamma" to "γ",
    "\\delta" to "δ",
    "\\Delta" to "Δ",
    "\\lambda" to "λ",
    "\\mu" to "μ",
    "\\pi" to "π",
    "\\rho" to "ρ",
    "\\sigma" to "σ",
    "\\omega" to "ω",
    "\\Omega" to "Ω",
    "\\varepsilon" to "ε",
    "\\epsilon" to "ε",
    "\\phi" to "φ",
    "\\Phi" to "Φ",
    "\\tau" to "τ",
    "\\eta" to "η",
    "\\sum" to "Σ",
    "\\int" to "∫",
    "\\sin" to "sin",
    "\\cos" to "cos",
    "\\tan" to "tan",
    "\\cot" to "cot",
    "\\sec" to "sec",
    "\\csc" to "cosec",
    "\\log" to "log",
    "\\ln" to "ln"
)

private fun normalizeMathString(raw: String): String {
    var text = raw.replace("$$", "").replace("$", "")
    // Convert \frac{a}{b} -> (a)/(b) or a/b when simple
    val fracRegex = Regex("\\\\(?:d|t)?frac\\{([^{}]+)\\}\\{([^{}]+)\\}")
    repeat(3) {
        text = fracRegex.replace(text) { m ->
            val num = m.groupValues[1].trim()
            val den = m.groupValues[2].trim()
            val nOut = if (num.contains(" ") || num.contains("+") || num.contains("-")) "($num)" else num
            val dOut = if (den.contains(" ") || den.contains("+") || den.contains("-")) "($den)" else den
            "$nOut/$dOut"
        }
    }
    val sqrtRegex = Regex("\\\\sqrt\\{([^{}]+)\\}")
    text = sqrtRegex.replace(text) { m -> "√(${m.groupValues[1].trim()})" }
    val vecRegex = Regex("\\\\vec\\{([^{}]+)\\}")
    text = vecRegex.replace(text) { m -> "${m.groupValues[1].trim()}⃗" }
    val textRegex = Regex("\\\\(?:text|mathrm|mathbf)\\{([^{}]+)\\}")
    text = textRegex.replace(text) { m -> m.groupValues[1] }

    for ((cmd, symbol) in LATEX_SYMBOLS) {
        text = text.replace(cmd, symbol)
    }
    text = text.replace("\\{", "{").replace("\\}", "}").replace("\\,", " ").replace("\\;", " ")
    return text
}

fun buildFormattedMathAnnotated(raw: String, baseFontSize: TextUnit): AnnotatedString {
    val clean = normalizeMathString(raw)
    val subSupSize = if (baseFontSize != TextUnit.Unspecified) (baseFontSize.value * 0.72f).sp else 10.sp

    return buildAnnotatedString {
        var i = 0
        while (i < clean.length) {
            when {
                // **Bold**
                clean.startsWith("**", i) -> {
                    val end = clean.indexOf("**", i + 2)
                    if (end > i + 2) {
                        pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                        append(clean.substring(i + 2, end))
                        pop()
                        i = end + 2
                    } else {
                        append('*')
                        i++
                    }
                }
                // ^{...}
                clean.startsWith("^{", i) -> {
                    val end = clean.indexOf('}', i + 2)
                    if (end > i + 2) {
                        pushStyle(SpanStyle(baselineShift = BaselineShift.Superscript, fontSize = subSupSize))
                        append(clean.substring(i + 2, end))
                        pop()
                        i = end + 1
                    } else {
                        append('^')
                        i++
                    }
                }
                // _{...}
                clean.startsWith("_{", i) -> {
                    val end = clean.indexOf('}', i + 2)
                    if (end > i + 2) {
                        pushStyle(SpanStyle(baselineShift = BaselineShift.Subscript, fontSize = subSupSize))
                        append(clean.substring(i + 2, end))
                        pop()
                        i = end + 1
                    } else {
                        append('_')
                        i++
                    }
                }
                // Single char superscript ^2
                clean[i] == '^' && i + 1 < clean.length && clean[i + 1].isLetterOrDigit() -> {
                    pushStyle(SpanStyle(baselineShift = BaselineShift.Superscript, fontSize = subSupSize))
                    append(clean[i + 1])
                    pop()
                    i += 2
                }
                // Single char subscript _0 (avoid breaking snake_case words like chapter_key)
                clean[i] == '_' && i + 1 < clean.length && clean[i + 1].isDigit() &&
                    (i == 0 || clean[i - 1].isLetterOrDigit()) -> {
                    pushStyle(SpanStyle(baselineShift = BaselineShift.Subscript, fontSize = subSupSize))
                    append(clean[i + 1])
                    pop()
                    i += 2
                }
                else -> {
                    append(clean[i])
                    i++
                }
            }
        }
    }
}

@Composable
fun MathText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    fontWeight: FontWeight? = null,
    fontStyle: FontStyle? = null,
    fontFamily: FontFamily? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip
) {
    val effectiveSize = if (style.fontSize != TextUnit.Unspecified) style.fontSize else 14.sp
    val annotated = remember(text, effectiveSize) {
        buildFormattedMathAnnotated(text, effectiveSize)
    }
    Text(
        text = annotated,
        modifier = modifier,
        style = style,
        color = color,
        fontWeight = fontWeight,
        fontStyle = fontStyle,
        fontFamily = fontFamily,
        maxLines = maxLines,
        overflow = overflow
    )
}
