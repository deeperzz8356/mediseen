package com.mediseen.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mediseen.app.R
import com.mediseen.app.data.DiagnosisResult
import com.mediseen.app.data.MedicalContext

private enum class ReportSection(val title: String, val icon: Int, val tint: Color, val accent: Color) {
    EXPLANATION("Full explanation", R.drawable.ic_library, VioletSoft, VioletDeep),
    DISCUSSION("Discuss with a clinician", R.drawable.ic_chat, Color(0xFFEAF3FF), Color(0xFF234D84)),
    SYMPTOMS("Related symptoms", R.drawable.ic_health, Color(0xFFE8F5F2), Color(0xFF155B53)),
    DETAILS("Report details", R.drawable.ic_scan, VioletSoft, VioletDeep),
}

@Composable
fun MediSeenScanResult(
    result: DiagnosisResult,
    photoName: String,
    medical: MedicalContext?,
    onHistory: () -> Unit,
    onNewScan: () -> Unit,
    onOpenReport: (String) -> Unit,
    locale: String = "en",
) {
    val finding = result.disease.trim()
    val analysisFailed = finding.equals("Analysis Error", ignoreCase = true)
    val explanation = result.explanation.trim()
    val excerpt = remember(explanation, locale) { scanExplanationExcerpt(explanation, locale) }
    val confidence = result.confidence.takeIf { !analysisFailed && it.isFinite() && it in 0.0..100.0 }
    val discussion = result.managementSteps.filter(String::isNotBlank)
    val symptoms = result.likelySymptoms.filter(String::isNotBlank)
    val possibleCause = result.rootCause.trim()
    val recommendedFoods = medical?.recommended.orEmpty().filter(String::isNotBlank)
    val foodsToLimit = medical?.avoid.orEmpty().filter(String::isNotBlank)
    val details = listOfNotNull(
        "AI confidence".takeIf { confidence != null },
        "Possible cause".takeIf { possibleCause.isNotEmpty() },
        "Food notes".takeIf { recommendedFoods.isNotEmpty() || foodsToLimit.isNotEmpty() },
    )
    var openedSection by rememberSaveable(result.sessionId) { mutableStateOf<ReportSection?>(null) }

    ScanPage("Scan results", photoName, locale, history = false, onTab = { if (it) onHistory() }) {
        FindingCard(
            label = if (analysisFailed || finding.isEmpty()) "Scan status" else "Possible finding",
            finding = if (analysisFailed) "Scan couldn’t be completed" else finding.replaceFirstChar(Char::uppercase).ifBlank { "Finding unavailable" },
        )
        MeaningCard(excerpt, explanation, onRead = { openedSection = ReportSection.EXPLANATION })

        val topics = listOfNotNull(
            (ReportSection.DISCUSSION to "${discussion.size} ${if (discussion.size == 1) "point" else "points"} to bring up").takeIf { discussion.isNotEmpty() },
            (ReportSection.SYMPTOMS to "${symptoms.size} listed").takeIf { symptoms.isNotEmpty() },
        )
        if (topics.isNotEmpty() || details.isNotEmpty()) {
            Text("Explore this scan", color = Ink, fontSize = 18.sp, lineHeight = 23.sp, fontWeight = FontWeight.Bold)
            ReportTopics(topics) { openedSection = it }
            if (details.isNotEmpty()) ReportTopicRow(ReportSection.DETAILS, details.joinToString(" · ")) {
                openedSection = ReportSection.DETAILS
            }
        }
        ScanEducationNote()
        result.reportUrl?.takeIf { it.isNotBlank() }?.let { ScanSecondary("Open full report", { onOpenReport(it) }) }
        ScanSecondary("Scan another report", onNewScan)
    }

    openedSection?.let { section ->
        ReportSectionSheet(section, onClose = { openedSection = null }) {
            when (section) {
                ReportSection.EXPLANATION -> Text(explanation, color = Ink, fontSize = 15.sp, lineHeight = 23.sp)
                ReportSection.DISCUSSION -> ReportLines(discussion, section.accent)
                ReportSection.SYMPTOMS -> ReportLines(symptoms, section.accent)
                ReportSection.DETAILS -> {
                    if (possibleCause.isNotEmpty()) {
                        ReportHeading("Possible cause")
                        Text(possibleCause, color = Ink, fontSize = 15.sp, lineHeight = 23.sp)
                    }
                    if (recommendedFoods.isNotEmpty()) {
                        ReportHeading("Foods to consider")
                        ReportLines(recommendedFoods, section.accent)
                    }
                    if (foodsToLimit.isNotEmpty()) {
                        ReportHeading("Foods to limit")
                        ReportLines(foodsToLimit, section.accent)
                    }
                    if (confidence != null) {
                        Text("AI confidence · ${(if (confidence <= 1) confidence * 100 else confidence).toInt()}%",
                            color = Muted, fontSize = 14.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun FindingCard(label: String, finding: String) {
    BoxWithConstraints(Modifier.fillMaxWidth().clip(RoundedCornerShape(23.dp))
        .background(Brush.linearGradient(listOf(ScanInk, Color(0xFF43266D)))).padding(15.dp)) {
        val showArtwork = maxWidth >= 286.dp && LocalDensity.current.fontScale < 1.35f
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f).padding(vertical = 5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(label, color = ScanOnInk, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold)
                Text(finding, color = Color.White, fontSize = 24.sp, lineHeight = 29.sp, fontWeight = FontWeight.Bold)
            }
            if (showArtwork) Box(Modifier.size(104.dp).clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = .08f))) {
                ReportCaptureArtwork(Modifier.fillMaxSize().graphicsLayer {
                    scaleX = 1.35f
                    scaleY = 1.35f
                })
            }
        }
    }
}

@Composable
private fun MeaningCard(excerpt: String, explanation: String, onRead: () -> Unit) {
    Surface(modifier = Modifier.fillMaxWidth(), color = Color.White, shape = RoundedCornerShape(19.dp), border = BorderStroke(1.dp, Hairline)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                TopicIcon(ReportSection.EXPLANATION)
                ReportHeading("What it means")
            }
            if (excerpt.isNotEmpty()) Text(excerpt, color = Ink, fontSize = 15.sp, lineHeight = 23.sp)
            if (explanation.isEmpty()) Text("No explanation was returned for this scan.", color = Muted, fontSize = 14.sp)
            if (excerpt != explanation) Surface(onClick = onRead, modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp), color = VioletSoft) {
                Row(Modifier.heightIn(min = 46.dp).padding(horizontal = 11.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Read full explanation", Modifier.weight(1f), color = VioletDeep, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    ReportChevron(VioletDeep)
                }
            }
        }
    }
}

@Composable
private fun ReportTopics(topics: List<Pair<ReportSection, String>>, onOpen: (ReportSection) -> Unit) {
    if (topics.isEmpty()) return
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (topics.size == 2 && maxWidth >= 310.dp && LocalDensity.current.fontScale < 1.3f) {
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                topics.forEach { (section, subtitle) ->
                    Surface(onClick = { onOpen(section) }, modifier = Modifier.weight(1f).fillMaxHeight(), shape = RoundedCornerShape(17.dp), color = section.tint) {
                        Column(Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                TopicIcon(section, background = Color.White.copy(alpha = .8f))
                                Box(Modifier.weight(1f))
                                ReportChevron(section.accent)
                            }
                            Text(section.title, color = Ink, fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold)
                            Text(subtitle, color = section.accent, fontSize = 12.sp, lineHeight = 16.sp)
                        }
                    }
                }
            }
        } else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            topics.forEach { (section, subtitle) -> ReportTopicRow(section, subtitle) { onOpen(section) } }
        }
    }
}

@Composable
private fun ReportTopicRow(section: ReportSection, subtitle: String, onOpen: () -> Unit) {
    Surface(onClick = onOpen, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = Color.White,
        border = BorderStroke(1.dp, Hairline)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 65.dp).padding(11.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TopicIcon(section)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(section.title, color = Ink, fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold)
                Text(subtitle, color = Muted, fontSize = 12.sp, lineHeight = 16.sp)
            }
            ReportChevron(section.accent)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReportSectionSheet(section: ReportSection, onClose: () -> Unit, content: @Composable () -> Unit) {
    ModalBottomSheet(onDismissRequest = onClose, containerColor = Color.White) {
        Column(
            Modifier.fillMaxWidth().heightIn(max = 640.dp).verticalScroll(rememberScrollState())
                .padding(start = 18.dp, end = 18.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(section.tint).padding(start = 10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(painterResource(section.icon), null, tint = section.accent, modifier = Modifier.size(22.dp))
                Text(section.title, Modifier.weight(1f), color = Ink, fontSize = 19.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold)
                IconButton(onClick = onClose) {
                    Icon(painterResource(R.drawable.ic_close), "Close section", tint = section.accent)
                }
            }
            content()
        }
    }
}

@Composable
private fun ReportLines(items: List<String>, accent: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        items.forEachIndexed { index, line ->
            if (index > 0) HorizontalDivider(color = Hairline)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("•", Modifier.clearAndSetSemantics {}, color = accent, fontSize = 15.sp, lineHeight = 22.sp)
                Text(line, Modifier.weight(1f), color = Ink, fontSize = 15.sp, lineHeight = 22.sp)
            }
        }
    }
}

@Composable
private fun ReportHeading(text: String) {
    Text(text, color = Ink, fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold)
}

@Composable
private fun TopicIcon(section: ReportSection, background: Color = section.tint) {
    Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(background), contentAlignment = Alignment.Center) {
        Icon(painterResource(section.icon), null, tint = section.accent, modifier = Modifier.size(19.dp))
    }
}

@Composable
private fun ReportChevron(color: Color) {
    val rotate = if (LocalLayoutDirection.current == LayoutDirection.Ltr) -90f else 90f
    Icon(painterResource(R.drawable.ic_chevron_down), null, tint = color, modifier = Modifier.size(17.dp).rotate(rotate))
}
