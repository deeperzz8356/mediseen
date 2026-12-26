package com.mediseen.app.ui

import android.content.Context
import android.view.View
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.mediseen.app.R
import com.mediseen.app.activity.StepStreaks

internal val CanvasColor = Color(0xFFF6F7FB)
internal val Ink = Color(0xFF0D172C)
internal val Muted = Color(0xFF536174)
internal val Hairline = Color(0xFFE6E8F0)
internal val Violet = Color(0xFF7C3AED)
internal val VioletDeep = Color(0xFF5B21B6)
internal val VioletSoft = Color(0xFFF1EAFE)
internal val WaterBlue = Color(0xFF2563EB)

data class HomeActivitySnapshot(
    val steps: Int? = null,
    val stepGoal: Int = StepStreaks.DEFAULT_GOAL,
    val stepAction: String? = null,
    val waterGlasses: Int = 0,
)

@Composable
fun MediSeenAppHeader(
    locale: String,
    onProfile: () -> Unit,
    onLanguage: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .background(Color.White),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onProfile, modifier = Modifier.size(48.dp)) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Color(0xFF8B59EE), Color(0xFF3662DC)))),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(painterResource(R.drawable.ic_profile), contentDescription = "Open profile",
                        tint = Color.White, modifier = Modifier.size(22.dp))
                }
            }
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = Ink)) { append("Medi") }
                    withStyle(SpanStyle(color = VioletDeep)) { append("Seen") }
                },
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.6).sp,
                lineHeight = 28.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            IconButton(onClick = onLanguage, modifier = Modifier.size(48.dp)) {
                Row(
                    modifier = Modifier.size(width = 48.dp, height = 34.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFF6F7FB)),
                    horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(painterResource(R.drawable.ic_globe), contentDescription = "Choose language",
                        tint = Muted, modifier = Modifier.size(15.dp))
                    Text(locale.uppercase(), color = Ink, fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp)
                }
            }
        }
        Spacer(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(1.dp).background(Hairline))
    }
}

private data class Destination(val route: String, val label: String, val icon: Int)

@Composable
fun MediSeenBottomNavigation(locale: String, selectedRoute: String?, onNavigate: (String) -> Unit) {
    val destinations = listOf(
        Destination("home", tr(locale, "home"), R.drawable.ic_home),
        Destination("health", tr(locale, "health"), R.drawable.ic_health),
        Destination("diagnose", "Scan", R.drawable.ic_scan),
        Destination("library", tr(locale, "library"), R.drawable.ic_library),
        Destination("chat", "AI", R.drawable.ic_chat),
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .background(Color.White)
            .selectableGroup()
            .padding(horizontal = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        destinations.forEach { destination ->
            val selected = destination.route == selectedRoute
            val color = if (selected) Violet else Muted
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .selectable(selected = selected, role = Role.Tab, onClick = { onNavigate(destination.route) }),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 52.dp, height = 32.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) VioletSoft else Color.Transparent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(destination.icon),
                        contentDescription = null,
                        tint = color,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(destination.label, color = color, fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun MediSeenHome(
    activity: HomeActivitySnapshot,
    createAd: ((Context) -> View)?,
    onScan: () -> Unit,
    onPlanMeals: () -> Unit,
    onAskAssistant: () -> Unit,
    onOpenActivity: () -> Unit,
    onStepAction: () -> Unit,
    onEditGoal: () -> Unit,
    onAddWater: () -> Unit,
    onUndoWater: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasColor)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ReportHero(onScan)
        SectionHeading("Today")
        HomeActivityCards(activity, onOpenActivity, onStepAction, onEditGoal, onAddWater, onUndoWater)

        SectionHeading("Quick actions")
        QuickAction("Plan meals", R.drawable.ic_diet, onPlanMeals)
        QuickAction("Ask MediSeen", R.drawable.ic_chat, onAskAssistant)
        if (createAd != null) AndroidView(factory = createAd, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun ReportHero(onScan: () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(VioletSoft)
                .heightIn(min = 194.dp),
        ) {
            val copyWidth = maxWidth * 0.55f
            Image(
                painter = painterResource(R.drawable.home_report_assistant),
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
            )
            Column(
                modifier = Modifier
                    .width(copyWidth)
                    .align(Alignment.CenterStart)
                    .padding(start = 16.dp, top = 16.dp, end = 7.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text("Report insights", color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold, lineHeight = 26.sp)
                Text("Understand your results in plain language.", color = Muted, fontSize = 13.sp, lineHeight = 18.sp)
                Button(
                    onClick = onScan,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = VioletDeep, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                ) {
                    Text("Start a scan", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, lineHeight = 18.sp, letterSpacing = 0.sp)
                }
            }
        }
    }
}

@Composable
private fun HomeActivityCards(
    activity: HomeActivitySnapshot,
    onOpenActivity: () -> Unit,
    onStepAction: () -> Unit,
    onEditGoal: () -> Unit,
    onAddWater: () -> Unit,
    onUndoWater: () -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        if (maxWidth < 310.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CompactSteps(Modifier.fillMaxWidth(), activity, onOpenActivity, onStepAction, onEditGoal)
                CompactWater(Modifier.fillMaxWidth(), activity.waterGlasses, onAddWater, onUndoWater)
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CompactSteps(Modifier.weight(1f).fillMaxHeight(), activity, onOpenActivity, onStepAction, onEditGoal)
                CompactWater(Modifier.weight(1f).fillMaxHeight(), activity.waterGlasses, onAddWater, onUndoWater)
            }
        }
    }
}

@Composable
private fun ActivityCard(
    modifier: Modifier,
    title: String,
    icon: Int,
    accent: Color,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier.heightIn(min = 172.dp).clip(shape).background(Color.White)
            .border(1.dp, Hairline, shape).padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(painterResource(icon), contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Ink, lineHeight = 18.sp, letterSpacing = 0.sp)
        }
        content()
    }
}

@Composable
private fun CompactSteps(
    modifier: Modifier,
    activity: HomeActivitySnapshot,
    onOpenActivity: () -> Unit,
    onStepAction: () -> Unit,
    onEditGoal: () -> Unit,
) {
    ActivityCard(modifier, "Steps", R.drawable.ic_steps, Violet) {
        Box(Modifier.fillMaxWidth().height(88.dp), contentAlignment = Alignment.Center) {
            val progress = ((activity.steps ?: 0).toFloat() / activity.stepGoal.coerceAtLeast(1)).coerceIn(0f, 1f)
            Box(
                Modifier.size(86.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onOpenActivity),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.size(86.dp)) {
                    val stroke = 8.dp.toPx()
                    val inset = stroke / 2f
                    val area = Size(size.width - stroke, size.height - stroke)
                    drawArc(VioletSoft, -90f, 360f, false, Offset(inset, inset), area, style = Stroke(stroke))
                    if (progress > 0f) {
                        drawArc(Violet, -90f, progress * 360f, false,
                            Offset(inset, inset), area, style = Stroke(stroke, cap = StrokeCap.Round))
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(activity.steps?.let { "%,d".format(it) } ?: "—", color = Ink, fontSize = 17.sp,
                        fontWeight = FontWeight.Bold, lineHeight = 20.sp, letterSpacing = 0.sp)
                    Text("steps", color = Muted, fontSize = 10.sp, lineHeight = 12.sp, letterSpacing = 0.sp)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("Goal\n%,d".format(activity.stepGoal), Modifier.weight(1f), color = Muted, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.sp)
            MiniButton(
                modifier = Modifier.weight(1f),
                label = activity.stepAction ?: "Edit goal",
                fill = VioletSoft,
                color = VioletDeep,
                onClick = if (activity.stepAction == null) onEditGoal else onStepAction,
            )
        }
    }
}

@Composable
private fun CompactWater(modifier: Modifier, count: Int, onAdd: () -> Unit, onUndo: () -> Unit) {
    ActivityCard(modifier, "Water", R.drawable.ic_water, WaterBlue) {
        Column(Modifier.fillMaxWidth().heightIn(min = 88.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(if (count == 1) "$count glass" else "$count glasses", color = Ink,
                fontSize = 19.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.sp)
            Text("%,d / 2,000 ml".format(count * 250), color = Muted, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                repeat(8) { index ->
                    Icon(painterResource(R.drawable.ic_water), contentDescription = null,
                        tint = if (index < count) WaterBlue else Color(0xFFBACDF0), modifier = Modifier.size(12.dp))
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MiniButton(Modifier.weight(0.42f), "Undo", Color(0xFFF1F3F7), Muted, count > 0, onUndo)
            MiniButton(Modifier.weight(0.58f), "+250 ml", Color(0xFFE8EFFC), Color(0xFF2252A5), onClick = onAdd)
        }
    }
}

@Composable
private fun MiniButton(
    modifier: Modifier,
    label: String,
    fill: Color,
    color: Color,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier.heightIn(min = 44.dp).clip(RoundedCornerShape(10.dp))
            .background(fill).clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 5.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (enabled) color else color.copy(alpha = 0.45f), fontSize = 11.sp,
            lineHeight = 14.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp, textAlign = TextAlign.Center)
    }
}

@Composable
private fun SectionHeading(text: String) {
    Text(text, color = Ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, lineHeight = 21.sp, letterSpacing = 0.sp)
}

@Composable
private fun QuickAction(title: String, icon: Int, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        shape = shape,
        color = Color.White,
        border = BorderStroke(1.dp, Hairline),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(VioletSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(icon), contentDescription = null, tint = Violet, modifier = Modifier.size(22.dp))
            }
            Text(title, Modifier.weight(1f), color = Ink, fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp)
            Box(Modifier.size(26.dp).clip(CircleShape).background(CanvasColor), contentAlignment = Alignment.Center) {
                Text("›", color = VioletDeep, fontSize = 22.sp, lineHeight = 24.sp)
            }
        }
    }
}

@Composable
fun MediSeenLanguageSelection(
    selectedLanguage: String,
    flagForLanguage: (String) -> Int,
    createAd: ((Context) -> View)?,
    onSelect: (String) -> Unit,
    onConfirm: (String) -> Unit,
) {
    var selection by remember(selectedLanguage) { mutableStateOf(selectedLanguage) }
    Column(modifier = Modifier.fillMaxSize().background(CanvasColor)) {
        Row(
            modifier = Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 20.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(R.drawable.ic_language), contentDescription = null, tint = Violet, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(10.dp))
            Text("Choose language", Modifier.weight(1f), color = Ink, fontSize = 21.sp, fontWeight = FontWeight.Bold)
        }
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Select your preferred language", color = Muted, fontSize = 14.sp)
            Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                supportedLanguages.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { language ->
                            LanguageTile(
                                modifier = Modifier.weight(1f),
                                language = language,
                                flag = flagForLanguage(language.code),
                                selected = selection == language.code,
                                onClick = { selection = language.code; onSelect(language.code) },
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
            Button(
                onClick = { onConfirm(selection) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Violet, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text("Done", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        if (createAd != null) AndroidView(factory = createAd, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun LanguageTile(
    modifier: Modifier,
    language: LanguageOption,
    flag: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = modifier
            .heightIn(min = 58.dp)
            .clip(shape)
            .background(if (selected) VioletSoft else Color.White)
            .border(1.dp, if (selected) Violet else Hairline, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (flag != 0) {
            Image(painterResource(flag), contentDescription = null,
                modifier = Modifier.size(width = 26.dp, height = 19.dp).clip(RoundedCornerShape(3.dp)),
                contentScale = ContentScale.Crop)
        } else {
            Box(Modifier.size(width = 26.dp, height = 24.dp).clip(RoundedCornerShape(5.dp)).background(VioletSoft),
                contentAlignment = Alignment.Center) {
                Text(language.code.uppercase(), color = VioletDeep, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Column(Modifier.weight(1f)) {
            Text(language.nativeName, color = Ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            if (language.nativeName != language.name) Text(language.name, color = Muted, fontSize = 11.sp)
        }
        if (selected) Text("✓", color = Violet, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}
