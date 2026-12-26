package com.mediseen.app.ui

import android.content.Context
import android.view.View
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.mediseen.app.R
import com.mediseen.app.data.LoadState
import com.mediseen.app.data.MedicalContext

private val libraryTopics = listOf(
    "Diabetes" to R.drawable.ic_condition_glucose,
    "PCOS" to R.drawable.ic_condition_pcos,
    "Hypertension" to R.drawable.ic_health,
    "Acidity" to R.drawable.ic_condition_stomach,
    "Anemia" to R.drawable.ic_condition_anemia,
    "Obesity" to R.drawable.ic_measure_weight,
    "Thyroid" to R.drawable.ic_condition_thyroid,
    "IBS" to R.drawable.ic_condition_ibs,
)

@Composable
internal fun MediSeenLibrary(
    locale: String,
    query: String,
    state: LoadState<MedicalContext>,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    createAd: ((Context) -> View)?,
) {
    val focus = LocalFocusManager.current
    val loading = state is LoadState.Loading
    val submit: (String) -> Unit = { text ->
        if (text.isNotBlank() && !loading) {
            focus.clearFocus()
            onSearch(text.trim())
        }
    }
    Column(
        Modifier.fillMaxSize().background(CanvasColor).consumeWindowInsets(WindowInsets.navigationBars).imePadding()
            .verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LibraryCover(tr(locale, "library_title"))
        OutlinedTextField(
            value = query, onValueChange = onQueryChange, enabled = !loading, modifier = Modifier.fillMaxWidth(),
            singleLine = true, label = { Text("Search symptoms or conditions") }, shape = RoundedCornerShape(14.dp),
            trailingIcon = {
                IconButton(onClick = { submit(query) }, enabled = query.isNotBlank() && !loading) {
                    Icon(painterResource(R.drawable.ic_scan_search), "Search", modifier = Modifier.size(22.dp))
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { submit(query) }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Violet, focusedLabelColor = VioletDeep, unfocusedBorderColor = Color(0xFF8A92A6),
                focusedContainerColor = Color.White, unfocusedContainerColor = Color.White,
                focusedTrailingIconColor = VioletDeep, unfocusedTrailingIconColor = VioletDeep,
            ),
        )
        when (state) {
            LoadState.Loading -> Row(
                Modifier.fillMaxWidth().padding(6.dp).semantics { liveRegion = LiveRegionMode.Polite },
                horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(Modifier.size(18.dp), color = Violet, strokeWidth = 2.dp)
                Text("Looking up your topic…", color = Muted, fontSize = 14.sp)
            }
            is LoadState.Error -> PlannerMessage(state.message)
            else -> Unit
        }
        Text("Common conditions", Modifier.semantics { heading() },
            color = Ink, fontSize = 19.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold)
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val columns = if (maxWidth >= 300.dp && LocalDensity.current.fontScale < 1.45f) 2 else 1
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                libraryTopics.chunked(columns).forEachIndexed { index, topics ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        topics.forEach { (label, icon) ->
                            LibraryTopicCard(label, icon, Modifier.weight(1f), enabled = !loading) { submit(label) }
                        }
                    }
                    if (createAd != null && (index + 1) * columns == 6) {
                        AndroidView(factory = createAd, modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
    }
}

@Composable
private fun LibraryCover(title: String) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(ScanInk, Color(0xFF43266D)))).padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, Modifier.semantics { heading() }, color = Color.White, fontSize = 26.sp,
                lineHeight = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = (-.4).sp)
            Text("Look up a symptom or condition.", color = ScanOnInk, fontSize = 13.sp, lineHeight = 18.sp)
        }
        if (LocalDensity.current.fontScale < 1.45f) {
            Box(Modifier.size(59.dp).clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = .12f)),
                contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.ic_library), null, tint = ScanOnInk, modifier = Modifier.size(31.dp))
            }
        }
    }
}

@Composable
private fun LibraryTopicCard(label: String, icon: Int, modifier: Modifier, enabled: Boolean, onClick: () -> Unit) {
    val chevron = if (LocalLayoutDirection.current == LayoutDirection.Ltr) -90f else 90f
    Surface(
        onClick = onClick, enabled = enabled, modifier = modifier, shape = RoundedCornerShape(17.dp),
        color = Color.White, border = BorderStroke(1.dp, Hairline),
    ) {
        Column(Modifier.heightIn(min = 82.dp).padding(10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(33.dp).clip(RoundedCornerShape(10.dp)).background(VioletSoft), contentAlignment = Alignment.Center) {
                    Icon(painterResource(icon), null, tint = VioletDeep, modifier = Modifier.size(20.dp))
                }
                Icon(painterResource(R.drawable.ic_chevron_down), null, tint = Muted, modifier = Modifier.size(17.dp).rotate(chevron))
            }
            Text(label, color = Ink, fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
