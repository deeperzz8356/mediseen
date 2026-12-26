package com.mediseen.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mediseen.app.R
import com.mediseen.app.activity.StepDay
import com.mediseen.app.activity.StepStreaks
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.time.DayOfWeek

data class HealthActivitySnapshot(
    val activity: HomeActivitySnapshot = HomeActivitySnapshot(),
    val date: LocalDate = LocalDate.now(),
    val stepHistory: Map<LocalDate, StepDay> = emptyMap(),
    val waterHistory: Map<LocalDate, Int> = emptyMap(),
    val trackingStatus: String = "",
    val canPause: Boolean = false,
    val canConnect: Boolean = false,
    val connected: Boolean = false,
)

private enum class HealthMetric(val label: String, val icon: Int, val accent: Color, val soft: Color) {
    STEPS("Steps", R.drawable.ic_steps, Violet, VioletSoft),
    WATER("Water", R.drawable.ic_water, WaterBlue, Color(0xFFEAF1FE))
}

private enum class ReportPeriod(val label: String) { DAY("Day"), WEEK("Week"), MONTH("Month") }

@Composable
fun MediSeenHealthEntry(
    snapshot: HealthActivitySnapshot,
    onPlanMeals: () -> Unit,
    onEnableSteps: () -> Unit,
    onEditGoal: () -> Unit,
    onConnect: () -> Unit,
    onPause: () -> Unit,
    onAddWater: () -> Unit,
    onUndoWater: () -> Unit,
) {
    var metric by rememberSaveable { mutableStateOf(HealthMetric.STEPS) }
    Column(
        modifier = Modifier.fillMaxSize().background(CanvasColor)
            .verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Your health", color = Ink, fontSize = 26.sp, fontWeight = FontWeight.Bold, lineHeight = 32.sp)
            Text(snapshot.date.format(DateTimeFormatter.ofPattern("EEEE, d MMMM")), color = Muted, fontSize = 13.sp)
        }
        PlanMealsShortcut(onPlanMeals)
        Segments(HealthMetric.entries.map { it.label }, metric.ordinal, metric.accent) { metric = HealthMetric.entries[it] }
        if (metric == HealthMetric.STEPS) {
            StepsToday(snapshot, onEnableSteps, onEditGoal, onConnect, onPause)
        } else {
            WaterToday(snapshot.activity.waterGlasses, onAddWater, onUndoWater)
        }
        ActivityReport(snapshot, metric)
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun PlanMealsShortcut(onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) .98f else 1f, tween(140), label = "Meal planner press")
    val chevron = if (LocalLayoutDirection.current == LayoutDirection.Ltr) -90f else 90f
    Surface(
        onClick = onClick, interactionSource = interaction,
        modifier = Modifier.fillMaxWidth().scale(scale), shape = RoundedCornerShape(20.dp), color = VioletSoft,
        border = BorderStroke(1.dp, Color(0xFFE0D3FA)),
    ) {
        Row(
            Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(VioletSoft, Color(0xFFE7EDFE))))
                .padding(start = 16.dp, end = 12.dp, top = 9.dp, bottom = 9.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Plan meals", color = Ink, fontWeight = FontWeight.Bold, fontSize = 19.sp, lineHeight = 23.sp)
                Text("Build a daily menu", color = Muted, fontSize = 13.sp, lineHeight = 17.sp)
            }
            Image(painterResource(R.drawable.meal_plan_bowl), contentDescription = null, contentScale = ContentScale.Fit,
                modifier = Modifier.size(76.dp))
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(12.dp)).background(VioletDeep), contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.ic_chevron_down), contentDescription = null, tint = Color.White,
                    modifier = Modifier.size(20.dp).rotate(chevron))
            }
        }
    }
}

@Composable
private fun Segments(labels: List<String>, selected: Int, accent: Color, onSelect: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFFE9ECF4))
            .padding(4.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        labels.forEachIndexed { index, label ->
            val active = index == selected
            Box(
                Modifier.weight(1f).heightIn(min = 40.dp).clip(RoundedCornerShape(10.dp))
                    .background(if (active) accent else Color.Transparent)
                    .selectable(active, role = Role.Tab, onClick = { onSelect(index) }).padding(6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, color = if (active) Color.White else Muted, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun HealthCard(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp), color = Color.White, border = BorderStroke(1.dp, Hairline)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
private fun StepsToday(snapshot: HealthActivitySnapshot, onEnable: () -> Unit, onEditGoal: () -> Unit, onConnect: () -> Unit, onPause: () -> Unit) {
    val activity = snapshot.activity
    val steps = activity.steps
    val goal = activity.stepGoal.coerceAtLeast(1)
    val streak = StepStreaks.current(snapshot.stepHistory, snapshot.date)
    val best = StepStreaks.best(snapshot.stepHistory)
    var showTrackingSettings by rememberSaveable { mutableStateOf(false) }
    HealthCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_steps), null, tint = Violet, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
            Text("Today's steps", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            TextButton(onClick = onEditGoal) { Text("Edit goal", color = VioletDeep, fontWeight = FontWeight.SemiBold) }
        }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            ProgressDial(HealthMetric.STEPS, (steps ?: 0).toFloat() / goal, steps?.let { "%,d".format(it) } ?: "—", "steps", if (steps == null) "Tracking needed" else "${(steps * 100L / goal).coerceAtMost(100)}% of goal")
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile(Modifier.weight(1f), "Daily goal", "%,d".format(goal))
            StatTile(Modifier.weight(1f), "Steps left", steps?.let { "%,d".format((goal - it).coerceAtLeast(0)) } ?: "—")
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile(Modifier.weight(1f), "Est. distance", steps?.let { "%.2f km".format(it * 0.00075) } ?: "—")
            StatTile(Modifier.weight(1f), "Est. calories", steps?.let { "%,d kcal".format((it * 0.04).toInt()) } ?: "—")
            StatTile(Modifier.weight(1f), "Streak", "$streak d")
        }
        if (best > 0) Text("Best streak · $best days", color = Muted, fontSize = 12.sp)
        if (activity.stepAction != null && activity.stepAction != "Connect") {
            Button(onClick = onEnable, modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp), colors = ButtonDefaults.buttonColors(containerColor = Violet), shape = RoundedCornerShape(13.dp)) {
                Text(if (activity.stepAction == "Resume") "Resume tracking" else "Enable step tracking", fontWeight = FontWeight.SemiBold)
            }
        }
        if (snapshot.canConnect || snapshot.canPause) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(snapshot.trackingStatus, modifier = Modifier.weight(1f), color = Muted, fontSize = 12.sp, lineHeight = 16.sp)
                TextButton(onClick = { showTrackingSettings = !showTrackingSettings }) {
                    Text(if (showTrackingSettings) "Hide settings" else "Tracking settings", color = VioletDeep, fontSize = 12.sp)
                }
            }
            if (showTrackingSettings) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                if (snapshot.canConnect) TextButton(onClick = onConnect) { Text(if (snapshot.connected) "Refresh steps" else "Connect steps", color = VioletDeep) }
                if (snapshot.canPause) TextButton(onClick = onPause) { Text("Pause tracking", color = Muted) }
            }
        } else if (snapshot.trackingStatus.isNotBlank()) Text(snapshot.trackingStatus, color = Muted, fontSize = 12.sp, lineHeight = 16.sp)
    }
}

@Composable
private fun WaterToday(count: Int, onAdd: () -> Unit, onUndo: () -> Unit) {
    HealthCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(painterResource(R.drawable.ic_water), null, tint = WaterBlue, modifier = Modifier.size(22.dp))
            Text("Today's water", color = Ink, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            ProgressDial(HealthMetric.WATER, count / 8f, count.toString(), if (count == 1) "glass" else "glasses", "%,d ml".format(count * 250L))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            repeat(8) { index -> Icon(painterResource(R.drawable.ic_water), null, tint = if (index < count) WaterBlue else Color(0xFFD8E5FA), modifier = Modifier.size(24.dp)) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile(Modifier.weight(1f), "Daily target", "2,000 ml")
            StatTile(Modifier.weight(1f), "Remaining", "%,d ml".format((8 - count).coerceAtLeast(0) * 250))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onUndo, enabled = count > 0, modifier = Modifier.weight(.75f)) { Text("Undo", color = if (count > 0) Muted else Muted.copy(alpha = .45f)) }
            Button(onClick = onAdd, modifier = Modifier.weight(1.25f).heightIn(min = 48.dp), shape = RoundedCornerShape(13.dp), colors = ButtonDefaults.buttonColors(containerColor = WaterBlue)) {
                Text("+ 250 ml", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ProgressDial(metric: HealthMetric, progress: Float, value: String, unit: String, detail: String) {
    val ratio = progress.coerceIn(0f, 1f)
    Box(Modifier.size(184.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = if (metric == HealthMetric.STEPS) 5.dp.toPx() else 10.dp.toPx()
            val inset = stroke / 2 + 2.dp.toPx()
            val arc = Size(size.width - 2 * inset, size.height - 2 * inset)
            val count = if (metric == HealthMetric.STEPS) 48 else 8
            val angle = 360f / count
            val sweep = angle * if (metric == HealthMetric.STEPS) .48f else .76f
            repeat(count) { index ->
                val start = -90f + angle * index
                drawArc(metric.soft, start, sweep, false, Offset(inset, inset), arc, style = Stroke(stroke, cap = StrokeCap.Round))
                val filled = (ratio * count - index).coerceIn(0f, 1f)
                if (filled > 0f) drawArc(metric.accent, start, sweep * filled, false, Offset(inset, inset), arc, style = Stroke(stroke, cap = StrokeCap.Round))
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(value, color = Ink, fontSize = 36.sp, fontWeight = FontWeight.Bold, lineHeight = 42.sp, letterSpacing = (-1).sp)
            Text(unit, color = Muted, fontSize = 13.sp)
            Text(detail, color = metric.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun StatTile(modifier: Modifier, label: String, value: String) {
    Column(modifier.clip(RoundedCornerShape(12.dp)).background(CanvasColor).padding(9.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = Muted, fontSize = 11.sp, lineHeight = 14.sp)
        Text(value, color = Ink, fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold)
    }
}

private data class ReportDay(val date: LocalDate, val amount: Long?, val goal: Long)
private data class ReportBar(val label: String, val detail: String, val amount: Long?, val goal: Long)

@Composable
private fun ActivityReport(snapshot: HealthActivitySnapshot, metric: HealthMetric) {
    var period by rememberSaveable { mutableStateOf(ReportPeriod.WEEK) }
    var offset by rememberSaveable(period) { mutableStateOf(0) }
    val today = snapshot.date
    val start = when (period) {
        ReportPeriod.DAY -> today.minusDays(offset.toLong())
        ReportPeriod.WEEK -> today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks(offset.toLong())
        ReportPeriod.MONTH -> today.withDayOfMonth(1).minusMonths(offset.toLong())
    }
    val count = when (period) { ReportPeriod.DAY -> 1; ReportPeriod.WEEK -> 7; ReportPeriod.MONTH -> start.lengthOfMonth() }
    val end = start.plusDays(count.toLong() - 1)
    val days = (0 until count).map { index ->
        val date = start.plusDays(index.toLong())
        val saved = snapshot.stepHistory[date]
        val value = when (metric) {
            HealthMetric.STEPS -> if (date == today) snapshot.activity.steps?.toLong() ?: saved?.steps?.toLong() else saved?.steps?.toLong()
            HealthMetric.WATER -> snapshot.waterHistory[date]?.let { it * 250L }
        }
        ReportDay(date, if (date.isAfter(today)) null else value, if (metric == HealthMetric.STEPS) (saved?.goal ?: snapshot.activity.stepGoal).toLong() else 2000L)
    }
    val unit = if (metric == HealthMetric.STEPS) "steps" else "ml"
    val recorded = days.filter { it.amount != null }
    val total = recorded.sumOf { it.amount ?: 0 }
    val met = recorded.count { (it.amount ?: 0) >= it.goal }
    val best = recorded.maxOfOrNull { it.amount ?: 0 }
    val groups = if (period == ReportPeriod.MONTH) days.chunked(7) else days.map { listOf(it) }
    val bars = groups.map { group ->
        val known = group.mapNotNull { it.amount }
        val first = group.first().date
        val last = group.last().date
        val label = when (period) {
            ReportPeriod.DAY -> first.format(DateTimeFormatter.ofPattern("d MMM"))
            ReportPeriod.WEEK -> first.format(DateTimeFormatter.ofPattern("EEE"))
            ReportPeriod.MONTH -> "${first.dayOfMonth}–${last.dayOfMonth}"
        }
        ReportBar(label, if (group.size == 1) first.format(DateTimeFormatter.ofPattern("d MMM")) else "${first.dayOfMonth}–${last.dayOfMonth} ${first.format(DateTimeFormatter.ofPattern("MMM"))}", known.takeIf { it.isNotEmpty() }?.sum(), group.filter { it.amount != null }.sumOf { it.goal }.takeIf { it > 0 } ?: group.sumOf { it.goal })
    }
    var selected by remember(metric, period, offset, today) { mutableStateOf<Int?>(null) }
    HealthCard {
        Text(if (metric == HealthMetric.STEPS) "Activity report" else "Water report", color = Ink, fontWeight = FontWeight.Bold, fontSize = 19.sp)
        Segments(ReportPeriod.entries.map { it.label }, period.ordinal, metric.accent) { period = ReportPeriod.entries[it] }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { offset++ }, enabled = start.isAfter(today.minusDays(StepStreaks.HISTORY_DAYS))) {
                Text("‹", color = if (start.isAfter(today.minusDays(StepStreaks.HISTORY_DAYS))) Ink else Hairline, fontSize = 29.sp, modifier = Modifier.semantics { contentDescription = "Previous ${period.label.lowercase()}" })
            }
            val range = when (period) {
                ReportPeriod.DAY -> start.format(DateTimeFormatter.ofPattern("d MMM yyyy"))
                ReportPeriod.WEEK -> "${start.format(DateTimeFormatter.ofPattern("d MMM"))} – ${end.format(DateTimeFormatter.ofPattern("d MMM"))}"
                ReportPeriod.MONTH -> start.format(DateTimeFormatter.ofPattern("MMMM yyyy"))
            }
            Text(range, color = Ink, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            IconButton(onClick = { offset-- }, enabled = offset > 0) {
                Text("›", color = if (offset > 0) Ink else Hairline, fontSize = 29.sp, modifier = Modifier.semantics { contentDescription = "Next ${period.label.lowercase()}" })
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(if (recorded.isEmpty()) "—" else "%,d".format(total), color = Ink, fontSize = 30.sp, fontWeight = FontWeight.Bold, lineHeight = 36.sp)
            Text("$unit total" + if (period == ReportPeriod.MONTH) " · grouped by week" else "", color = Muted, fontSize = 12.sp)
        }
        ReportChart(bars, unit, metric, selected) { selected = it }
        val bar = selected?.let(bars::getOrNull)
        Text(when {
            bar != null -> "${bar.detail} · ${bar.amount?.let { "%,d $unit".format(it) } ?: "No data"}"
            recorded.isEmpty() -> "No recorded activity for this period"
            else -> "Tap a bar to see its total"
        }, color = Muted, fontSize = 12.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile(Modifier.weight(1f), "Daily average", if (recorded.isEmpty()) "—" else "%,d".format(total / recorded.size))
            StatTile(Modifier.weight(1f), "Best day", best?.let { "%,d".format(it) } ?: "—")
            StatTile(Modifier.weight(1f), "Goal days", "$met/${recorded.size}")
        }
    }
}

@Composable
private fun ReportChart(bars: List<ReportBar>, unit: String, metric: HealthMetric, selected: Int?, onSelect: (Int) -> Unit) {
    val maximum = bars.maxOf { maxOf(it.amount ?: 0L, it.goal) }.coerceAtLeast(1)
    Row(Modifier.fillMaxWidth().height(132.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
        bars.forEachIndexed { index, bar ->
            val active = selected == index
            Column(
                Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(8.dp))
                    .background(if (active) metric.soft else Color.Transparent)
                    .selectable(active, role = Role.Button, onClick = { onSelect(index) })
                    .semantics { contentDescription = "${bar.detail}, ${bar.amount?.let { "%,d $unit".format(it) } ?: "no data"}" }
                    .padding(horizontal = 3.dp, vertical = 3.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                    Canvas(Modifier.fillMaxSize()) {
                        val width = size.width.coerceAtMost(32.dp.toPx())
                        val x = (size.width - width) / 2
                        val radius = androidx.compose.ui.geometry.CornerRadius(5.dp.toPx())
                        val targetHeight = size.height * (bar.goal.toFloat() / maximum).coerceIn(0f, 1f)
                        drawRoundRect(metric.soft, Offset(x, size.height - targetHeight), Size(width, targetHeight), radius)
                        if (bar.amount != null) {
                            val height = (size.height * (bar.amount.toFloat() / maximum)).coerceIn(3.dp.toPx(), size.height)
                            drawRoundRect(if (active) metric.accent else metric.accent.copy(alpha = .82f), Offset(x, size.height - height), Size(width, height), radius)
                        }
                    }
                }
                Text(bar.label, color = if (active) metric.accent else Muted, fontSize = 10.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Normal, textAlign = TextAlign.Center, maxLines = 1)
            }
        }
    }
}
