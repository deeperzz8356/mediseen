package com.mediseen.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mediseen.app.R

@Composable
internal fun MealPlannerDetails(
    draft: MealPlannerDraft,
    attempted: Boolean,
    enabled: Boolean,
    onDraftChange: (MealPlannerDraft) -> Unit,
) {
    val weightFocus = remember { FocusRequester() }
    val heightFocus = remember { FocusRequester() }
    val conditionFocus = remember { FocusRequester() }
    val focus = LocalFocusManager.current
    val ready = listOf(draft.ageYears != null, draft.weightKg != null, draft.heightCm != null).count { it }
    Surface(
        Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp),
        color = Color.White, border = BorderStroke(1.dp, Hairline),
    ) {
        Column {
            Row(
                Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(VioletSoft, Color(0xFFEAF1FF))))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp),
            ) {
                Box(Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(Color.White), contentAlignment = Alignment.Center) {
                    Icon(painterResource(R.drawable.ic_profile), null, tint = VioletDeep, modifier = Modifier.size(23.dp))
                }
                Text("Your details", Modifier.weight(1f), color = Ink, fontSize = 19.sp,
                    lineHeight = 24.sp, fontWeight = FontWeight.Bold)
                MeasurementProgress(ready)
            }

            Column(
                Modifier.padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MeasurementField(
                    label = "Age", unit = "years", icon = R.drawable.ic_measure_age, value = draft.age,
                    onChange = { onDraftChange(draft.copy(age = it)) }, enabled = enabled,
                    errorMessage = "Enter an age from 1 to 120.".takeIf { attempted && draft.ageYears == null },
                    keyboard = KeyboardType.Number, onNext = { weightFocus.requestFocus() },
                )
                MeasurementField(
                    label = "Weight", unit = "kg", icon = R.drawable.ic_measure_weight, value = draft.weight,
                    onChange = { onDraftChange(draft.copy(weight = it)) }, modifier = Modifier.focusRequester(weightFocus),
                    enabled = enabled, errorMessage = "Enter your weight in kg.".takeIf { attempted && draft.weightKg == null },
                    keyboard = KeyboardType.Decimal, onNext = { heightFocus.requestFocus() },
                )
                MeasurementField(
                    label = "Height", unit = "cm", icon = R.drawable.ic_measure_height, value = draft.height,
                    onChange = { onDraftChange(draft.copy(height = it)) }, modifier = Modifier.focusRequester(heightFocus),
                    enabled = enabled, errorMessage = "Enter your height in cm.".takeIf { attempted && draft.heightCm == null },
                    keyboard = KeyboardType.Decimal, onNext = { conditionFocus.requestFocus() },
                )
                if (attempted && ready < 3) {
                    PlannerMessage(when {
                        draft.ageYears == null -> "Enter an age from 1 to 120."
                        draft.weightKg == null -> "Enter your weight in kg."
                        else -> "Enter your height in cm."
                    })
                }
                OutlinedTextField(
                    value = draft.condition, onValueChange = { onDraftChange(draft.copy(condition = it)) },
                    modifier = Modifier.fillMaxWidth().focusRequester(conditionFocus), enabled = enabled, singleLine = true,
                    shape = RoundedCornerShape(12.dp), label = { Text("Health condition (optional)") },
                    leadingIcon = { MeasurementIcon(R.drawable.ic_health) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                    colors = mealFieldColors(),
                )
            }
        }
    }
}

@Composable
private fun MeasurementProgress(complete: Int) {
    Column(
        horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier.clearAndSetSemantics {
            contentDescription = "Measurements complete"
            progressBarRangeInfo = ProgressBarRangeInfo(complete.toFloat(), 0f..3f, steps = 2)
        },
    ) {
        Text("$complete of 3", color = VioletDeep, fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(3) { index ->
                val fill by animateColorAsState(if (index < complete) Violet else Color(0xFFD9C9F0), label = "Measurement progress")
                Box(Modifier.size(width = 15.dp, height = 4.dp).clip(RoundedCornerShape(3.dp)).background(fill))
            }
        }
    }
}

@Composable
private fun MeasurementField(
    label: String,
    unit: String,
    icon: Int,
    value: String,
    onChange: (String) -> Unit,
    enabled: Boolean,
    errorMessage: String?,
    keyboard: KeyboardType,
    modifier: Modifier = Modifier,
    onNext: () -> Unit,
) {
    OutlinedTextField(
        value = value, onValueChange = onChange, singleLine = true, enabled = enabled,
        modifier = modifier.fillMaxWidth().semantics {
            contentDescription = "$label in $unit"
            if (errorMessage != null) error(errorMessage)
        },
        label = { Text(label) }, isError = errorMessage != null, shape = RoundedCornerShape(12.dp),
        leadingIcon = { MeasurementIcon(icon) },
        trailingIcon = {
            Text(unit, Modifier.padding(horizontal = 12.dp).clearAndSetSemantics {}, color = Muted, fontSize = 13.sp)
        },
        keyboardOptions = KeyboardOptions(keyboardType = keyboard, imeAction = ImeAction.Next),
        keyboardActions = KeyboardActions(onNext = { onNext() }),
        colors = mealFieldColors(),
    )
}

@Composable
private fun MeasurementIcon(icon: Int) {
    Icon(painterResource(icon), null, tint = VioletDeep, modifier = Modifier.size(19.dp))
}

@Composable
private fun mealFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Violet, focusedLabelColor = VioletDeep, unfocusedBorderColor = Color(0xFF8A92A6),
    focusedTextColor = Ink, unfocusedTextColor = Ink,
)
