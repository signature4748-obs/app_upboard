package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.I18n
import com.example.data.QuizAudioPlayer
import com.example.model.ClassLevel
import com.example.model.Language
import com.example.model.ModelPaperCatalogItem
import com.example.repository.ModelPaperPdfRepository
import com.example.ui.theme.BlueExam
import com.example.ui.theme.BlueSoft
import com.example.ui.theme.CrimsonLive
import com.example.ui.theme.CrimsonSoft
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.IndigoDeep
import com.example.ui.theme.IndigoPrimary
import com.example.ui.theme.IndigoSoft
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.delay

fun LazyListScope.modelPapersItems(
    lang: Language,
    selectedClass: ClassLevel,
    papers: List<ModelPaperCatalogItem>,
    onOpenPaper: (ModelPaperCatalogItem) -> Unit
) {
    item {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = BlueSoft,
            border = BorderStroke(1.dp, BlueExam.copy(alpha = 0.25f))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = I18n.t(
                        lang,
                        "आधिकारिक UPMSP 2026-27 मॉडल प्रश्न पत्र (कक्षा ${selectedClass.value})",
                        "Official UPMSP 2026-27 Model Papers (Class ${selectedClass.value})"
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = BlueExam
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = I18n.t(
                        lang,
                        "3 घंटे 15 मिनट के बोर्ड परीक्षा टाइमर के साथ मूल PDF प्रश्नपत्र हल करें।",
                        "Solve official board PDF papers directly in-app with the 3h 15m UP Board exam timer."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    items(papers, key = { it.paperKey }) { paper ->
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("model_paper_card_${paper.paperKey}"),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(shape = RoundedCornerShape(8.dp), color = IndigoSoft) {
                            Text(
                                text = "Code ${paper.subjectCode}",
                                fontFamily = MonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = IndigoDeep,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Surface(shape = RoundedCornerShape(8.dp), color = BlueSoft) {
                            Text(
                                text = paper.sessionLabel,
                                fontFamily = MonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = BlueExam,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "${paper.durationMinutes} min",
                            fontFamily = MonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (lang == Language.HI) paper.title_hi else paper.title_en,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = I18n.t(
                        lang,
                        "पूर्णांक: ${paper.totalMarks} अंक (${paper.mcqMarks} बहुविकल्पीय + ${paper.descriptiveMarks} वर्णनात्मक)",
                        "Total: ${paper.totalMarks} Marks (${paper.mcqMarks} MCQ + ${paper.descriptiveMarks} Descriptive)"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { onOpenPaper(paper) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_paper_${paper.paperKey}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Description,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = I18n.t(lang, "मॉडल पेपर व टाइमर खोलें", "Open Model Paper & Exam Timer"),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
fun ModelPaperExamScreen(
    paper: ModelPaperCatalogItem,
    lang: Language,
    soundEnabled: Boolean,
    pdfRepo: ModelPaperPdfRepository,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val totalSeconds = paper.durationMinutes * 60
    var remainingSeconds by remember(paper.paperKey) { mutableIntStateOf(totalSeconds) }
    var timerRunning by remember(paper.paperKey) { mutableStateOf(false) }
    var examFinished by remember(paper.paperKey) { mutableStateOf(false) }

    var pages by remember(paper.paperKey) { mutableStateOf<List<Bitmap>>(emptyList()) }
    var loadingPdf by remember(paper.paperKey) { mutableStateOf(true) }
    var pdfError by remember(paper.paperKey) { mutableStateOf<String?>(null) }
    var zoomScale by remember { mutableFloatStateOf(1.6f) }
    var reloadNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(paper.paperKey, zoomScale, reloadNonce) {
        loadingPdf = true
        pdfError = null
        val fileResult = pdfRepo.downloadAndCachePdf(paper.paperKey, paper.pdfUrl)
        fileResult.onSuccess { file ->
            val renderResult = pdfRepo.renderPdfPages(file, scale = zoomScale)
            renderResult.onSuccess { rendered ->
                pages = rendered
                loadingPdf = false
            }.onFailure { err ->
                pdfError = err.localizedMessage ?: "Failed to render PDF."
                loadingPdf = false
            }
        }.onFailure { err ->
            pdfError = err.localizedMessage ?: "Failed to download UPMSP PDF."
            loadingPdf = false
        }
    }

    DisposableEffect(paper.paperKey) {
        onDispose {
            pages.forEach { if (!it.isRecycled) it.recycle() }
        }
    }

    LaunchedEffect(timerRunning, examFinished) {
        if (!timerRunning || examFinished) return@LaunchedEffect
        while (timerRunning && remainingSeconds > 0 && !examFinished) {
            delay(1000L)
            remainingSeconds -= 1
        }
        if (remainingSeconds <= 0 && !examFinished) {
            timerRunning = false
            examFinished = true
            if (soundEnabled) QuizAudioPlayer.playCorrect()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("model_paper_back")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = I18n.t(lang, "वापस", "Back")
                            )
                        }
                        Column(modifier = Modifier.weight(1f).padding(horizontal = 6.dp)) {
                            Text(
                                text = "UPMSP ${paper.classLevel} · Code ${paper.subjectCode}",
                                style = MaterialTheme.typography.labelMedium,
                                color = IndigoPrimary
                            )
                            Text(
                                text = if (lang == Language.HI) paper.title_hi else paper.title_en,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = {
                                if (zoomScale > 1.2f) zoomScale -= 0.3f
                            },
                            modifier = Modifier.testTag("pdf_zoom_out")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ZoomOut,
                                contentDescription = I18n.t(lang, "छोटा करें", "Zoom Out")
                            )
                        }
                        IconButton(
                            onClick = {
                                if (zoomScale < 2.5f) zoomScale += 0.3f
                            },
                            modifier = Modifier.testTag("pdf_zoom_in")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ZoomIn,
                                contentDescription = I18n.t(lang, "बड़ा करें", "Zoom In")
                            )
                        }
                        IconButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(paper.pdfUrl)))
                                }
                            },
                            modifier = Modifier.testTag("pdf_open_external")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = I18n.t(lang, "ब्राउज़र में खोलें", "Open in Browser"),
                                tint = IndigoPrimary
                            )
                        }
                    }

                    // Exam Timer Bar
                    Surface(
                        color = if (examFinished) EmeraldSoft else IndigoSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (examFinished) Icons.Rounded.CheckCircle else Icons.Rounded.Timer,
                                    contentDescription = null,
                                    tint = if (examFinished) EmeraldSuccess else IndigoDeep,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = I18n.formatDuration(remainingSeconds),
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (remainingSeconds <= 300) CrimsonLive else IndigoDeep
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (!examFinished) {
                                    Button(
                                        onClick = { timerRunning = !timerRunning },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = IndigoPrimary),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("exam_timer_toggle")
                                    ) {
                                        Icon(
                                            imageVector = if (timerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (timerRunning) {
                                                I18n.t(lang, "रोकें", "Pause")
                                            } else if (remainingSeconds < totalSeconds) {
                                                I18n.t(lang, "जारी", "Resume")
                                            } else {
                                                I18n.t(lang, "शुरू", "Start")
                                            },
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            timerRunning = false
                                            examFinished = true
                                            if (soundEnabled) QuizAudioPlayer.playCorrect()
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("exam_timer_finish")
                                    ) {
                                        Text(
                                            text = I18n.t(lang, "समाप्त", "Finish"),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            remainingSeconds = totalSeconds
                                            examFinished = false
                                            timerRunning = false
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("exam_timer_reset")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = I18n.t(lang, "रीसेट", "Reset"),
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            when {
                loadingPdf -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center).padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = IndigoPrimary)
                        Text(
                            text = I18n.t(
                                lang,
                                "UPMSP आधिकारिक मॉडल पेपर PDF डाउनलोड हो रहा है...",
                                "Downloading & rendering UPMSP official PDF..."
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                pdfError != null -> {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(20.dp)
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = CrimsonSoft,
                        border = BorderStroke(1.dp, CrimsonLive.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = pdfError.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = CrimsonLive
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { reloadNonce++ },
                                    modifier = Modifier.height(48.dp).testTag("pdf_retry_button")
                                ) {
                                    Text(I18n.t(lang, "पुनः प्रयास", "Retry"))
                                }
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(paper.pdfUrl)))
                                        }
                                    },
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text(I18n.t(lang, "ब्राउज़र में खोलें", "Open in Browser"))
                                }
                            }
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        itemsIndexed(pages) { index, bitmap ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                shadowElevation = 3.dp,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                color = Color.White,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column {
                                    Image(
                                        bitmap = bitmap.asImageBitmap(),
                                        contentDescription = "Page ${index + 1}",
                                        contentScale = ContentScale.FillWidth,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(bitmap.width.toFloat() / bitmap.height.toFloat().coerceAtLeast(1f))
                                    )
                                    Text(
                                        text = "${I18n.t(lang, "पृष्ठ", "Page")} ${index + 1} / ${pages.size}",
                                        fontFamily = MonoFontFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
