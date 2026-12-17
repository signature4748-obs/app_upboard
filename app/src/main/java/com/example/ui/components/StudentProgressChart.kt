package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.I18n
import com.example.model.Language
import com.example.model.StudentHistoryEntry
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.MonoFontFamily

@Composable
fun StudentProgressChart(
    history: List<StudentHistoryEntry>,
    lang: Language,
    modifier: Modifier = Modifier
) {
    var mode by remember { mutableStateOf("trend") } // "trend" | "subject"

    val chronological = remember(history) { history.take(15).reversed() }
    val subjectStats = remember(history, lang) {
        history.groupBy { it.subject }
            .map { (subj, entries) ->
                val totalQ = entries.sumOf { it.totalQuestions }.coerceAtLeast(1)
                val totalC = entries.sumOf { it.correctCount }
                val acc = ((totalC.toFloat() / totalQ.toFloat()) * 100f).toInt().coerceIn(0, 100)
                Triple(I18n.subjectLabel(subj, lang), acc, entries.size)
            }
            .sortedByDescending { it.second }
            .take(6)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = I18n.t(lang, "प्रगति विश्लेषण", "Progress Insights"),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        "trend" to I18n.t(lang, "समय ग्राफ", "Over Time"),
                        "subject" to I18n.t(lang, "विषयवार", "By Subject")
                    ).forEach { (key, label) ->
                        val active = mode == key
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(9.dp))
                                .background(
                                    if (active) IndigoPrimary else Color.Transparent
                                )
                                .clickable { mode = key }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("chart_toggle_$key")
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (history.isEmpty()) {
                Text(
                    text = I18n.t(
                        lang,
                        "ग्राफ देखने के लिए कम से कम 1 क्विज़ पूरा करें।",
                        "Complete at least 1 quiz to unlock your progress charts."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 18.dp)
                )
            } else if (mode == "trend") {
                val primaryColor = IndigoPrimary
                val fillTop = IndigoPrimary.copy(alpha = 0.28f)
                val fillBottom = IndigoPrimary.copy(alpha = 0.02f)
                val gridColor = MaterialTheme.colorScheme.outline

                Box(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                    Canvas(modifier = Modifier.fillMaxWidth().height(130.dp)) {
                        val w = size.width
                        val h = size.height
                        val padX = 16.dp.toPx()
                        val padY = 12.dp.toPx()
                        val plotW = (w - padX * 2).coerceAtLeast(10f)
                        val plotH = (h - padY * 2).coerceAtLeast(10f)

                        // Horizontal 0%, 50%, 100% grid lines
                        listOf(0f, 0.5f, 1f).forEach { frac ->
                            val y = padY + plotH * (1f - frac)
                            drawLine(
                                color = gridColor,
                                start = Offset(padX, y),
                                end = Offset(padX + plotW, y),
                                strokeWidth = 1.dp.toPx()
                            )
                        }

                        val pts = chronological.mapIndexed { idx, entry ->
                            val x = if (chronological.size == 1) {
                                padX + plotW / 2f
                            } else {
                                padX + (idx.toFloat() / (chronological.size - 1)) * plotW
                            }
                            val y = padY + plotH * (1f - (entry.accuracy.coerceIn(0, 100) / 100f))
                            Offset(x, y)
                        }

                        if (pts.size >= 2) {
                            val linePath = Path().apply {
                                moveTo(pts.first().x, pts.first().y)
                                for (i in 1 until pts.size) {
                                    val prev = pts[i - 1]
                                    val cur = pts[i]
                                    val midX = (prev.x + cur.x) / 2f
                                    cubicTo(midX, prev.y, midX, cur.y, cur.x, cur.y)
                                }
                            }
                            val areaPath = Path().apply {
                                addPath(linePath)
                                lineTo(pts.last().x, padY + plotH)
                                lineTo(pts.first().x, padY + plotH)
                                close()
                            }
                            drawPath(
                                path = areaPath,
                                brush = Brush.verticalGradient(listOf(fillTop, fillBottom))
                            )
                            drawPath(
                                path = linePath,
                                color = primaryColor,
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }

                        pts.forEach { p ->
                            drawCircle(
                                color = Color.White,
                                radius = 5.5.dp.toPx(),
                                center = p
                            )
                            drawCircle(
                                color = primaryColor,
                                radius = 3.8.dp.toPx(),
                                center = p
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = I18n.t(
                                lang,
                                "पिछले ${chronological.size} क्विज़ की सटीकता (%)",
                                "Accuracy % across last ${chronological.size} quizzes"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val latest = chronological.lastOrNull()?.accuracy ?: 0
                        Text(
                            text = "$latest%",
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelMedium,
                            color = primaryColor
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    subjectStats.forEach { (label, accuracy, count) ->
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "$label ($count)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "$accuracy%",
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (accuracy >= 70) EmeraldSuccess else IndigoPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Canvas(modifier = Modifier.fillMaxWidth().height(9.dp)) {
                                drawRoundRect(
                                    color = Color(0xFFE2E8F0),
                                    size = size,
                                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                )
                                val barColor = if (accuracy >= 70) EmeraldSuccess else IndigoPrimary
                                drawRoundRect(
                                    color = barColor,
                                    size = Size(size.width * (accuracy / 100f).coerceIn(0.04f, 1f), size.height),
                                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
