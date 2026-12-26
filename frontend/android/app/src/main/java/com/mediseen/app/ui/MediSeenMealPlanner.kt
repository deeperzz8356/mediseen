package com.mediseen.app.ui

import android.content.Context
import android.view.View
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.mediseen.app.R
import com.mediseen.app.data.DietInput
import com.mediseen.app.data.DietPlan
import com.mediseen.app.data.LoadState
import com.mediseen.app.data.Meal
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

data class MealPlannerDraft(
    val condition: String = "",
    val weight: String = "",
    val height: String = "",
    val age: String = "",
    val gender: String = "male",
    val goal: String = "maintenance",
    val dietType: String = "veg",
    val budget: String = "medium",
) {
    val weightKg: Double? get() = positiveDecimal(weight)
    val heightCm: Double? get() = positiveDecimal(height)
    val ageYears: Int? get() = age.trim().toIntOrNull()?.takeIf { it in 1..120 }

    fun toInput(): DietInput? {
        return DietInput(
            condition.trim().ifBlank { "General wellness" }, weightKg ?: return null, heightCm ?: return null,
            ageYears ?: return null, gender, 1.375, goal, dietType, budget,
        )
    }

    private fun positiveDecimal(value: String): Double? = value.trim().replace(',', '.').toDoubleOrNull()
        ?.takeIf { it.isFinite() && it > 0 }
}

@Composable
fun MediSeenMealSetup(
    draft: MealPlannerDraft,
    state: LoadState<DietPlan>,
    onDraftChange: (MealPlannerDraft) -> Unit,
    onBack: () -> Unit,
    onGenerate: (DietInput) -> Unit,
    createAd: ((Context) -> View)?,
) {
    val loading = state is LoadState.Loading
    var attempted by rememberSaveable { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    Column(Modifier.fillMaxSize().background(CanvasColor).consumeWindowInsets(WindowInsets.navigationBars).imePadding()) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MealPageHeader("Plan meals", "Back", onBack)
            MealPlannerDetails(draft, attempted, enabled = !loading, onDraftChange = onDraftChange)
            MealCard {
                MealHeading("Food preferences")
                MealChoices(listOf("Vegetarian" to "veg", "Non-vegetarian" to "non-veg"), draft.dietType, !loading) {
                    onDraftChange(draft.copy(dietType = it))
                }
                Text("Budget", color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                MealChoices(listOf("Low" to "low", "Medium" to "medium", "High" to "high"), draft.budget, !loading) {
                    onDraftChange(draft.copy(budget = it))
                }
            }
            if (createAd != null && !loading) AndroidView(factory = createAd, modifier = Modifier.fillMaxWidth())
        }
        Surface(color = Color.White, shadowElevation = 4.dp) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (state is LoadState.Error) PlannerMessage(state.message)
                Button(
                    onClick = {
                        attempted = true
                        val input = draft.toInput()
                        if (input != null) {
                            focusManager.clearFocus()
                            onGenerate(input)
                        }
                    },
                    enabled = !loading, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = Violet),
                ) {
                    if (loading) CircularProgressIndicator(Modifier.size(17.dp).padding(end = 1.dp), color = VioletDeep, strokeWidth = 2.dp)
                    Text(if (loading) "Creating your plan…" else "Create my plan", modifier = Modifier.padding(start = if (loading) 8.dp else 0.dp),
                        fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediSeenMealResult(
    plan: DietPlan,
    condition: String,
    groceries: LoadState<List<String>>,
    onEdit: () -> Unit,
    onLoadGroceries: () -> Unit,
    createPlanAd: ((Context) -> View)?,
    createGroceryAd: ((Context) -> View)?,
) {
    var groceryOpen by rememberSaveable { mutableStateOf(false) }
    Column(
        Modifier.fillMaxSize().background(CanvasColor).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        MealPageHeader("Your meal plan", "Back to plan setup", onEdit)
        MealEnergySummary(plan, condition)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Daily meals", modifier = Modifier.weight(1f), color = Ink, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Button(
                onClick = {
                    groceryOpen = true
                    if (groceries is LoadState.Idle) onLoadGroceries()
                },
                modifier = Modifier.heightIn(min = 48.dp), shape = RoundedCornerShape(13.dp),
                colors = ButtonDefaults.buttonColors(containerColor = VioletSoft, contentColor = VioletDeep),
            ) {
                Icon(painterResource(R.drawable.ic_grocery_basket), contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Grocery list", modifier = Modifier.padding(start = 7.dp), fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
        if (plan.meals.isEmpty()) MealCard { Text("No meals were returned for this plan.", color = Muted) }
        else DailyMealCard(plan.meals)
        if (plan.recommended.isNotEmpty() || plan.avoid.isNotEmpty()) {
            PlanDisclosure("Food guidance", R.drawable.ic_library) {
                if (plan.recommended.isNotEmpty()) {
                    MealHeading("Recommended foods")
                    FoodList(plan.recommended)
                }
                if (plan.avoid.isNotEmpty()) {
                    MealHeading("Foods to limit")
                    FoodList(plan.avoid)
                }
            }
        }
        if (createPlanAd != null && groceries !is LoadState.Success) AndroidView(factory = createPlanAd, modifier = Modifier.fillMaxWidth())
        Text("This plan is general guidance. Check major diet changes with your clinician if you have a medical condition.",
            color = Muted, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.padding(horizontal = 3.dp, vertical = 5.dp))
    }

    if (groceryOpen) ModalBottomSheet(onDismissRequest = { groceryOpen = false }, containerColor = Color.White) {
        Column(
            Modifier.fillMaxWidth().heightIn(max = 500.dp).verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MealResultIcon(R.drawable.ic_grocery_basket)
                Text("Grocery list", Modifier.weight(1f), color = Ink, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                IconButton(onClick = { groceryOpen = false }) {
                    Icon(painterResource(R.drawable.ic_close), "Close grocery list", tint = Muted, modifier = Modifier.size(20.dp))
                }
            }
            when (groceries) {
                LoadState.Idle, LoadState.Loading -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(Modifier.size(20.dp), color = Violet, strokeWidth = 2.dp)
                    Text("Preparing your list…", color = Muted)
                }
                is LoadState.Error -> {
                    PlannerMessage(groceries.message)
                    TextButton(onClick = onLoadGroceries) { Text("Try again", color = VioletDeep) }
                }
                is LoadState.Success -> {
                    if (groceries.value.isEmpty()) Text("No ingredients were returned.", color = Muted)
                    else MealCard {
                        groceries.value.forEachIndexed { index, item ->
                            if (index > 0) HorizontalDivider(color = Hairline)
                            Text(item, color = Ink, fontSize = 15.sp, lineHeight = 21.sp, modifier = Modifier.padding(vertical = 3.dp))
                        }
                    }
                    if (createGroceryAd != null) AndroidView(factory = createGroceryAd, modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun MealEnergySummary(plan: DietPlan, condition: String) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF261641), Color(0xFF4F268C))))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("Estimated daily energy", color = Color(0xFFE7DCF9), fontSize = 13.sp, lineHeight = 17.sp)
                Text(nutritionValue(plan.calories, "kcal"), color = Color.White, fontWeight = FontWeight.Bold,
                    fontSize = 30.sp, lineHeight = 34.sp, letterSpacing = (-0.4).sp)
                if (condition.isNotBlank()) Text(condition, color = Color(0xFFE7DCF9), fontSize = 13.sp, lineHeight = 17.sp,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Image(painterResource(R.drawable.meal_plan_bowl), contentDescription = null, contentScale = ContentScale.Fit,
                modifier = Modifier.size(104.dp))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MacroTile("Protein", plan.protein, Modifier.weight(1f))
            MacroTile("Carbs", plan.carbs, Modifier.weight(1f))
            MacroTile("Fats", plan.fats, Modifier.weight(1f))
        }
    }
}

@Composable
private fun MealPageHeader(title: String, backLabel: String, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
            Icon(painterResource(R.drawable.ic_arrow_back), backLabel, tint = Ink, modifier = Modifier.size(22.dp))
        }
        Text(title, color = Ink, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 31.sp, letterSpacing = (-0.4).sp)
    }
}

@Composable
private fun MealCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(color = Color.White, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, Hairline), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

@Composable
private fun MealHeading(label: String) {
    Text(label, color = Ink, fontWeight = FontWeight.Bold, fontSize = 17.sp, lineHeight = 22.sp)
}

@Composable
private fun MealChoices(options: List<Pair<String, String>>, selection: String, enabled: Boolean, onSelect: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (label, value) ->
            val picked = selection == value
            val shape = RoundedCornerShape(12.dp)
            Surface(Modifier.weight(1f).clip(shape).selectable(picked, enabled = enabled, role = Role.RadioButton, onClick = { onSelect(value) }),
                color = if (picked) VioletSoft else CanvasColor, shape = shape, border = BorderStroke(1.dp, if (picked) Violet else Hairline)) {
                Box(Modifier.heightIn(min = 48.dp).padding(6.dp), contentAlignment = Alignment.Center) {
                    Text(label, color = if (picked) VioletDeep else Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun MacroTile(label: String, grams: Double, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(12.dp)).background(Color.White.copy(alpha = .13f)).padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, color = Color(0xFFE7DCF9), fontSize = 12.sp)
        Text(nutritionValue(grams, "g"), color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun DailyMealCard(meals: List<Meal>) {
    val pager = rememberPagerState { meals.size }
    val tabs = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val page = pager.currentPage.coerceIn(meals.indices)

    if (meals.size > 1) {
        LaunchedEffect(pager.settledPage) {
            val selected = pager.settledPage.coerceIn(meals.indices)
            val layout = tabs.layoutInfo
            val tab = layout.visibleItemsInfo.firstOrNull { it.index == selected }
            if (tab == null || tab.offset < layout.viewportStartOffset || tab.offset + tab.size > layout.viewportEndOffset) {
                tabs.scrollToItem(selected)
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp),
        color = Color.White, border = BorderStroke(1.dp, Hairline),
    ) {
        Column {
            if (meals.size > 1) LazyRow(
                modifier = Modifier.fillMaxWidth().selectableGroup(), state = tabs,
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                itemsIndexed(meals) { index, meal ->
                    val selected = index == page
                    val style = MealStyle.forName(meal.name)
                    Text(
                        mealLabel(meal),
                        modifier = Modifier.widthIn(max = 176.dp).clip(RoundedCornerShape(11.dp))
                            .background(if (selected) style.ink else CanvasColor)
                            .selectable(selected, role = Role.Tab) {
                                scope.launch {
                                    if (coroutineContext[MotionDurationScale]?.scaleFactor == 0f) pager.scrollToPage(index)
                                    else pager.animateScrollToPage(index, animationSpec = tween(225))
                                }
                            }
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 12.dp, vertical = 13.dp),
                        color = if (selected) Color.White else Muted,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        fontSize = 13.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            HorizontalPager(state = pager, verticalAlignment = Alignment.Top) { index ->
                MealPage(meals[index], hasTabs = meals.size > 1)
            }
        }
    }
}

@Composable
private fun MealPage(meal: Meal, hasTabs: Boolean) {
    val style = MealStyle.forName(meal.name)
    Column(
        Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = if (hasTabs) 0.dp else 12.dp, bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                .background(Brush.horizontalGradient(listOf(style.tint, style.tint.copy(alpha = .48f))))
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(48.dp).clip(RoundedCornerShape(13.dp)).background(Color.White.copy(alpha = .76f)),
                contentAlignment = Alignment.Center) {
                Icon(painterResource(style.icon), contentDescription = null, tint = style.ink, modifier = Modifier.size(26.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(mealLabel(meal), color = Ink, fontSize = 19.sp, lineHeight = 23.sp, fontWeight = FontWeight.Bold)
                Text(nutritionValue(meal.calories, "kcal"), color = style.ink, fontSize = 14.sp, lineHeight = 18.sp,
                    fontWeight = FontWeight.SemiBold)
            }
        }
        Box(Modifier.padding(horizontal = 8.dp)) {
            if (meal.items.isEmpty()) Text("No meal items were returned.", color = Muted, fontSize = 14.sp)
            else FoodList(meal.items, bulletColor = style.ink)
        }
    }
}

private fun mealLabel(meal: Meal): String = meal.name.trim().replaceFirstChar(Char::uppercase).ifBlank { "Meal" }

private enum class MealStyle(val tint: Color, val ink: Color, val icon: Int) {
    BREAKFAST(Color(0xFFFFECCC), Color(0xFF814000), R.drawable.ic_meal_sunrise),
    LUNCH(Color(0xFFDDF4E9), Color(0xFF125D43), R.drawable.ic_meal_sun),
    SNACK(Color(0xFFFFE8E8), Color(0xFF8F3A47), R.drawable.ic_meal_fruit),
    DINNER(Color(0xFFEBE4FC), Color(0xFF56269C), R.drawable.ic_meal_moon),
    OTHER(VioletSoft, VioletDeep, R.drawable.ic_diet);

    companion object {
        fun forName(name: String): MealStyle = when (name.trim().lowercase(Locale.ROOT)) {
            "breakfast" -> BREAKFAST
            "lunch" -> LUNCH
            "snack", "snacks" -> SNACK
            "dinner" -> DINNER
            else -> OTHER
        }
    }
}

@Composable
private fun PlanDisclosure(
    title: String,
    icon: Int,
    content: @Composable ColumnScope.() -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val chevron by animateFloatAsState(if (expanded) 180f else 0f, label = "Food guidance chevron")
    Surface(color = Color.White, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, if (expanded) Color(0xFFDCCCF9) else Hairline),
        modifier = Modifier.fillMaxWidth()) {
        Column {
            Surface(onClick = { expanded = !expanded }, color = Color.White,
                modifier = Modifier.semantics { stateDescription = if (expanded) "Expanded" else "Collapsed" }) {
                Row(Modifier.fillMaxWidth().heightIn(min = 62.dp).padding(horizontal = 13.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                    MealResultIcon(icon)
                    Text(title, modifier = Modifier.weight(1f), color = Ink, fontSize = 16.sp, fontWeight = FontWeight.Bold, lineHeight = 20.sp)
                    Icon(painterResource(R.drawable.ic_chevron_down), contentDescription = null, tint = VioletDeep,
                        modifier = Modifier.size(20.dp).rotate(chevron))
                }
            }
            AnimatedVisibility(expanded) {
                Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                    .clip(RoundedCornerShape(12.dp)).background(CanvasColor).padding(13.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp), content = content)
            }
        }
    }
}

@Composable
private fun MealResultIcon(icon: Int) {
    Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(VioletSoft), contentAlignment = Alignment.Center) {
        Icon(painterResource(icon), contentDescription = null, tint = VioletDeep, modifier = Modifier.size(21.dp))
    }
}

@Composable
internal fun FoodList(items: List<String>, bulletColor: Color = VioletDeep) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items.forEach { item ->
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("•", color = bulletColor, fontSize = 14.sp, lineHeight = 20.sp)
                Text(item, color = Ink, fontSize = 14.sp, lineHeight = 20.sp)
            }
        }
    }
}

@Composable
internal fun PlannerMessage(message: String) {
    Text(message, color = MaterialTheme.colorScheme.error, fontSize = 13.sp, lineHeight = 17.sp,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
}

private fun nutritionValue(value: Double, unit: String): String =
    if (value.isFinite()) "%,d %s".format(value.roundToInt(), unit) else "—"
