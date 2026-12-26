package com.mediseen.app.ui

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mediseen.app.R
import com.mediseen.app.data.LoadState
import com.mediseen.app.data.ScanHistoryItem
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

enum class ScanStep(val label: String, val title: String) {
    PHOTO("Photo", "Scan a report"),
    SYMPTOMS("Symptoms", "Add symptoms"),
    REVIEW("Review", "Review your scan");

    val number: Int get() = ordinal + 1
}

@Composable
fun MediSeenScanWizard(
    step: ScanStep,
    photo: Uri?,
    photoName: String,
    symptoms: String,
    analyzing: Boolean,
    analysisError: String?,
    notice: String?,
    scanAvailable: Boolean,
    onHistory: () -> Unit,
    onChoosePhoto: () -> Unit,
    onCamera: () -> Unit,
    onSymptomsChange: (String) -> Unit,
    onStep: (ScanStep) -> Unit,
    onAnalyze: () -> Unit,
    locale: String = "en",
) {
    val focus = LocalFocusManager.current
    var previewOpen by rememberSaveable(photo) { mutableStateOf(false) }
    val move: (ScanStep) -> Unit = {
        focus.clearFocus()
        onStep(it)
    }
    val showAction = !analyzing && (step != ScanStep.PHOTO || photo != null)
    key(step) {
        ScanPage(
            step.title, "", locale, history = false, onTab = { if (it) onHistory() },
            footer = if (showAction) {
                {
                    when (step) {
                        ScanStep.PHOTO -> ScanPrimary("Continue", { move(ScanStep.SYMPTOMS) })
                        ScanStep.SYMPTOMS -> ScanPrimary("Continue to review", { move(ScanStep.REVIEW) })
                        ScanStep.REVIEW -> {
                            if (analysisError != null) PlannerMessage(analysisError)
                            ScanPrimary(
                                if (!scanAvailable) "Watch ad to unlock 1 scan" else if (analysisError != null) "Try again" else "Explain my report",
                                onAnalyze, enabled = photo != null,
                            )
                        }
                    }
                }
            } else null,
        ) {
            ScanProgress(step, enabled = !analyzing, onStep = move)
            when (step) {
                ScanStep.PHOTO -> {
                    ScanCapturePane(photo, onPreview = { previewOpen = true })
                    if (photo != null) {
                        ScanRow(photoName, "Photo attached", R.drawable.ic_scan) { previewOpen = true }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ScanSourceButton("Use camera", R.drawable.ic_scan_camera, Modifier.weight(1f), primary = photo == null, onClick = onCamera)
                        ScanSourceButton(if (photo == null) "Choose photo" else "Replace photo", R.drawable.ic_scan_photo,
                            Modifier.weight(1f), primary = false, onClick = onChoosePhoto)
                    }
                    ScanEducationNote()
                }
                ScanStep.SYMPTOMS -> {
                    if (photo != null) {
                        SymptomsReportCard(photo, photoName) { previewOpen = true }
                    }
                    ScanSymptomsCard(symptoms, onSymptomsChange)
                    ScanPromptCard(symptoms, onSymptomsChange)
                }
                ScanStep.REVIEW -> {
                    if (analyzing) ScanReadingCard()
                    else {
                        ReviewReportCard(
                            photo, photoName, onPreview = { previewOpen = true }, onChange = { move(ScanStep.PHOTO) },
                        )
                        ReviewNotesCard(symptoms) { move(ScanStep.SYMPTOMS) }
                        ScanEducationNote()
                    }
                }
            }
            if (notice != null) ScanSupporting(notice)
        }
    }
    if (previewOpen && photo != null) ScanPhotoPreview(photo, photoName) { previewOpen = false }
}

@Composable
private fun ReviewReportCard(photo: Uri?, photoName: String, onPreview: () -> Unit, onChange: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(ScanInk, Color(0xFF43266D)))).padding(13.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Report photo", color = Color.White, fontSize = 18.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold)
                Text(if (photo == null) "No photo attached" else photoName, color = ScanOnInk,
                    fontSize = 13.sp, lineHeight = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            TextButton(onClick = onChange, colors = ButtonDefaults.textButtonColors(
                containerColor = Color.White.copy(alpha = .11f), contentColor = Color.White,
            ), shape = RoundedCornerShape(12.dp)) {
                Text(if (photo == null) "Add photo" else "Change photo", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        if (photo != null) ScanCapturePane(photo, onPreview, compact = true)
    }
}

@Composable
private fun ReviewNotesCard(notes: String, onEdit: () -> Unit) {
    val hasNotes = notes.isNotBlank()
    Surface(
        onClick = onEdit, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp),
        color = Color.White, border = BorderStroke(1.dp, Hairline),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                ScanIconTile(R.drawable.ic_chat)
                Text("Symptoms or questions", Modifier.weight(1f), color = Ink, fontSize = 16.sp,
                    lineHeight = 21.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (hasNotes) "Edit" else "Add",
                    Modifier.clip(RoundedCornerShape(10.dp)).background(VioletSoft).padding(horizontal = 10.dp, vertical = 6.dp),
                    color = VioletDeep, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold,
                )
            }
            Text(notes.trim().ifBlank { "None added" }, color = if (hasNotes) Ink else Muted,
                fontSize = 14.sp, lineHeight = 20.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
    }
}

private val scanFocusOptions = listOf(
    "Key points" to "Summarize the key points in the report.",
    "Medical terms" to "Explain unfamiliar terms in plain language.",
    "Questions to ask" to "Suggest questions I can ask my clinician about this report.",
)

internal fun toggleScanFocus(context: String, prompt: String): String {
    val lines = context.lines()
    if (prompt in lines) return lines.filterNot { it == prompt }.joinToString("\n")
    val next = if (context.isEmpty()) prompt else "$context\n$prompt"
    return if (next.length <= SCAN_CONTEXT_LIMIT) next else context
}

private const val SCAN_CONTEXT_LIMIT = 2_000

@Composable
private fun SymptomsReportCard(photo: Uri, photoName: String, onPreview: () -> Unit) {
    val chevron = if (LocalLayoutDirection.current == LayoutDirection.Ltr) -90f else 90f
    Surface(
        onClick = onPreview, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp),
        color = ScanInk,
    ) {
        Row(
            Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(ScanInk, Color(0xFF43266D)))).padding(13.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ScanPhoto(photo, Modifier.size(54.dp).clip(RoundedCornerShape(12.dp)).background(ScanInkRaised))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Attached report", color = Color.White, fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold)
                Text(photoName, color = ScanOnInk, fontSize = 13.sp, lineHeight = 18.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(painterResource(R.drawable.ic_chevron_down), null, tint = ScanOnInk, modifier = Modifier.size(19.dp).rotate(chevron))
        }
    }
}

@Composable
private fun ScanSymptomsCard(notes: String, onChange: (String) -> Unit) {
    ScanCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            ScanIconTile(R.drawable.ic_chat)
            Text("Symptoms or questions", Modifier.weight(1f), color = Ink, fontSize = 16.sp,
                lineHeight = 21.sp, fontWeight = FontWeight.Bold)
            Text("Optional", color = Muted, fontSize = 12.sp)
        }
        OutlinedTextField(
            value = notes, onValueChange = { onChange(it.take(SCAN_CONTEXT_LIMIT)) },
            minLines = 3, maxLines = 6,
            placeholder = { Text("e.g. I’ve felt tired for a few days.") }, shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Violet, unfocusedBorderColor = Color(0xFF8A92A6),
                unfocusedContainerColor = CanvasColor, focusedContainerColor = Color.White,
            ),
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Symptoms or questions" },
        )
        if (notes.length >= 1800) Text("${notes.length} / 2,000", Modifier.align(Alignment.End), color = Muted, fontSize = 12.sp)
    }
}

@Composable
private fun ScanPromptCard(notes: String, onChange: (String) -> Unit) {
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = VioletSoft) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            ScanHeading("Quick prompts")
            scanFocusOptions.forEach { (label, prompt) ->
                val selected = notes.lineSequence().any { it == prompt }
                val nextNotes = toggleScanFocus(notes, prompt)
                val enabled = nextNotes != notes
                Surface(
                    checked = selected, onCheckedChange = { onChange(nextNotes) }, enabled = enabled,
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(11.dp),
                    color = if (selected) Color(0xFFDECEF8) else Color.White,
                    contentColor = if (enabled) VioletDeep else Muted,
                ) {
                    Row(
                        Modifier.heightIn(min = 48.dp).padding(horizontal = 11.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(label, Modifier.weight(1f), fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold)
                        Text(if (selected) "✓" else "+", Modifier.clearAndSetSemantics {}, fontSize = 19.sp, lineHeight = 22.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun ScanSourceButton(label: String, icon: Int, modifier: Modifier, primary: Boolean, onClick: () -> Unit) {
    Surface(onClick = onClick, modifier = modifier.heightIn(min = 78.dp), shape = RoundedCornerShape(16.dp),
        color = if (primary) VioletDeep else Color.White,
        border = if (primary) null else BorderStroke(1.dp, Hairline)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(painterResource(icon), null, tint = if (primary) Color.White else VioletDeep, modifier = Modifier.size(22.dp))
            Text(label, color = if (primary) Color.White else Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun ScanReadingCard() {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Brush.linearGradient(listOf(ScanInk, ScanInkRaised)))
            .padding(16.dp).semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ReportCaptureArtwork(Modifier.fillMaxWidth().height(126.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            CircularProgressIndicator(Modifier.size(17.dp), color = ScanOnInk, strokeWidth = 2.dp)
            Text("Analyzing your report…", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun MediSeenScanHistory(
    state: LoadState<List<ScanHistoryItem>>,
    selected: ScanHistoryItem?,
    onScan: () -> Unit,
    onOpen: (ScanHistoryItem) -> Unit,
    onBack: () -> Unit,
    onReload: () -> Unit,
    onOpenReport: (String) -> Unit,
    locale: String = "en",
) {
    var query by rememberSaveable { mutableStateOf("") }
    key(selected?.id) {
        if (selected != null) {
            ScanPage("Saved report", scanDate(selected.timestamp), locale, history = true, onTab = { if (!it) onScan() }) {
                ScanCard {
                    ScanHeading(selected.disease.ifBlank { "Saved explanation" })
                    ScanSupporting(selected.summary.ifBlank { "No explanation is available for this saved scan." })
                }
                ScanEducationNote()
                selected.reportUrl?.takeIf { it.isNotBlank() }?.let { ScanSecondary("Open full report", { onOpenReport(it) }) }
                ScanSecondary("Back to history", onBack)
            }
        } else ScanPage("Scan history", "Open a saved report to revisit its explanation.", locale, history = true, onTab = { if (!it) onScan() }) {
            when (state) {
                LoadState.Idle, LoadState.Loading -> ScanLoading("Loading saved scans…")
                is LoadState.Error -> ScanCard {
                    PlannerMessage(state.message)
                    ScanSecondary("Try again", onReload)
                }
                is LoadState.Success -> {
                    if (state.value.isEmpty()) ScanCard {
                        Box(Modifier.fillMaxWidth().height(105.dp).clip(RoundedCornerShape(15.dp)).background(ScanInk)) {
                            ReportCaptureArtwork(Modifier.fillMaxSize().padding(7.dp))
                        }
                        ScanHeading("No saved scans yet")
                        ScanSupporting("Completed scans will appear here.")
                        ScanPrimary("Scan a report", onScan)
                    } else {
                        val focus = LocalFocusManager.current
                        OutlinedTextField(
                            value = query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                            label = { Text("Find a saved report") }, shape = RoundedCornerShape(14.dp),
                            leadingIcon = { Icon(painterResource(R.drawable.ic_scan_search), null, tint = VioletDeep) },
                            trailingIcon = if (query.isNotEmpty()) {
                                {
                                    IconButton(onClick = { query = "" }) {
                                        Icon(painterResource(R.drawable.ic_close), "Clear search", tint = Muted)
                                    }
                                }
                            } else null,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
                            colors = OutlinedTextFieldDefaults.colors(unfocusedContainerColor = Color.White, focusedContainerColor = Color.White,
                                unfocusedBorderColor = Hairline, focusedBorderColor = Violet, focusedLabelColor = VioletDeep),
                        )
                        val filter = query.trim()
                        val items = state.value.filter { it.disease.contains(filter, ignoreCase = true) || it.summary.contains(filter, ignoreCase = true) }
                        if (items.isEmpty()) ScanSupporting("No matching reports.")
                        else {
                            ScanHeading(if (filter.isBlank()) "Recent" else "Matches")
                            items.forEach { item ->
                                ScanRow(item.disease.ifBlank { "Saved report" }, scanDate(item.timestamp).ifBlank { "Saved" }, R.drawable.ic_scan) {
                                    focus.clearFocus()
                                    onOpen(item)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ScanPage(
    title: String,
    hint: String,
    locale: String,
    history: Boolean,
    onTab: (Boolean) -> Unit,
    footer: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().background(CanvasColor).consumeWindowInsets(WindowInsets.navigationBars).imePadding()) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(title, Modifier.weight(1f), color = Ink, fontSize = 26.sp, lineHeight = 31.sp, fontWeight = FontWeight.Bold,
                        letterSpacing = (-.5).sp)
                    Surface(onClick = { onTab(!history) }, modifier = Modifier.widthIn(max = 128.dp), shape = RoundedCornerShape(13.dp),
                        color = VioletSoft) {
                        Row(Modifier.heightIn(min = 46.dp).padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(painterResource(if (history) R.drawable.ic_scan else R.drawable.ic_scan_history), null, tint = VioletDeep,
                                modifier = Modifier.size(16.dp))
                            Text(tr(locale, if (history) "scan_report" else "scan_history"), color = VioletDeep,
                                fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                if (hint.isNotBlank()) ScanSupporting(hint)
            }
            content()
        }
        if (footer != null) Surface(color = Color.White, shadowElevation = 4.dp, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                footer()
            }
        }
    }
}

@Composable
private fun ScanProgress(step: ScanStep, enabled: Boolean, onStep: (ScanStep) -> Unit) {
    Column(
        Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text("Step ${step.number} of 3", color = Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            ScanStep.entries.forEach { segment ->
                val completed = segment.ordinal < step.ordinal
                val current = segment == step
                val action = if (completed && enabled) Modifier.clickable(role = Role.Button) { onStep(segment) } else Modifier
                Column(
                    Modifier.weight(1f).heightIn(min = 46.dp).clip(RoundedCornerShape(8.dp)).then(action)
                        .semantics { stateDescription = if (current) "Current step" else if (completed) "Complete" else "Upcoming" },
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp)).background(when {
                        current -> VioletDeep
                        completed -> Violet
                        else -> Hairline
                    }))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (completed) Text("✓", Modifier.clearAndSetSemantics {}, color = VioletDeep, fontSize = 12.sp)
                        Text(segment.label, color = if (current || completed) VioletDeep else Muted, fontSize = 13.sp,
                            fontWeight = if (current) FontWeight.Bold else FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
private fun ScanCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), color = Color.White, border = BorderStroke(1.dp, Hairline)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

@Composable
private fun ScanRow(
    title: String, subtitle: String, icon: Int, enabled: Boolean = true, photo: Uri? = null, onClick: () -> Unit,
) {
    val chevron = if (LocalLayoutDirection.current == LayoutDirection.Ltr) -90f else 90f
    Surface(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(15.dp),
        color = Color.White, border = BorderStroke(1.dp, Hairline)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 66.dp).padding(12.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (photo == null) ScanIconTile(icon)
            else ScanPhoto(photo, Modifier.size(42.dp).clip(RoundedCornerShape(11.dp)).background(CanvasColor))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                ScanSupporting(subtitle, maxLines = 2)
            }
            Icon(painterResource(R.drawable.ic_chevron_down), null, tint = Muted, modifier = Modifier.size(18.dp).rotate(chevron))
        }
    }
}

@Composable
private fun ScanIconTile(icon: Int, background: Color = VioletSoft) {
    Box(Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(background), contentAlignment = Alignment.Center) {
        Icon(painterResource(icon), null, tint = VioletDeep, modifier = Modifier.size(22.dp))
    }
}

@Composable
internal fun ScanEducationNote() {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(VioletSoft).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Text("ⓘ", Modifier.clearAndSetSemantics {}, color = VioletDeep, fontSize = 16.sp)
        Text("For education only. Ask a clinician about your results.", color = Ink, fontSize = 12.sp, lineHeight = 17.sp)
    }
}

@Composable
private fun ScanLoading(message: String) {
    Row(Modifier.fillMaxWidth().padding(12.dp).semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator(Modifier.size(19.dp), color = Violet, strokeWidth = 2.dp)
        Text(message, modifier = Modifier.padding(start = 10.dp), color = Ink, fontSize = 14.sp)
    }
}

@Composable
private fun ScanPrimary(label: String, onClick: () -> Unit, enabled: Boolean = true) {
    Button(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        shape = RoundedCornerShape(13.dp), colors = ButtonDefaults.buttonColors(containerColor = Violet)) {
        Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
internal fun ScanSecondary(label: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        shape = RoundedCornerShape(13.dp), border = BorderStroke(1.dp, Hairline),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White, contentColor = VioletDeep)) {
        Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ScanHeading(text: String) {
    Text(text, color = Ink, fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold)
}

@Composable
private fun ScanSupporting(text: String, maxLines: Int = Int.MAX_VALUE) {
    Text(text, color = Muted, fontSize = 13.sp, lineHeight = 19.sp, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
}

private fun scanDate(value: String): String {
    val date = runCatching { Instant.parse(value).atZone(ZoneId.systemDefault()).toLocalDate() }.getOrNull()
        ?: runCatching { LocalDate.parse(value.take(10)) }.getOrNull()
    return date?.format(DateTimeFormatter.ofPattern("d MMM yyyy")).orEmpty()
}
