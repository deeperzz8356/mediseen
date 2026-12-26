package com.mediseen.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mediseen.app.R

@Composable
internal fun LibraryNutritionCard(recommended: List<String>, toLimit: List<String>, onPlanMeals: () -> Unit) {
    Surface(
        Modifier.fillMaxWidth(), shape = RoundedCornerShape(21.dp), color = Color.White,
        border = BorderStroke(1.dp, Hairline),
    ) {
        Column {
            Row(
                Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(VioletSoft, Color(0xFFEAF1FF))))
                    .padding(13.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(Color.White), contentAlignment = Alignment.Center) {
                    Icon(painterResource(R.drawable.ic_diet), null, tint = VioletDeep, modifier = Modifier.size(21.dp))
                }
                Text("Food guidance", Modifier.weight(1f).semantics { heading() }, color = Ink,
                    fontSize = 20.sp, lineHeight = 25.sp, fontWeight = FontWeight.Bold)
            }
            Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                if (recommended.isNotEmpty()) {
                    LibraryFoodSection("Choose more often", recommended, Color(0xFFEAF6F2), Color(0xFF155B53))
                }
                if (toLimit.isNotEmpty()) {
                    LibraryFoodSection("Limit when possible", toLimit, Color(0xFFFFF3E6), Color(0xFF825327))
                }
                Button(
                    onClick = onPlanMeals, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = VioletDeep, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text("Plan meals", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun LibraryFoodSection(title: String, items: List<String>, background: Color, accent: Color) {
    var expanded by remember(items) { mutableStateOf(false) }
    val previewSize = 3
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(13.dp)).background(background).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Text(title, Modifier.semantics { heading() }, color = accent, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold)
        FoodList(if (expanded) items else items.take(previewSize), bulletColor = accent)
        if (items.size > previewSize) {
            val action = if (expanded) "Show less" else "Show ${items.size - previewSize} more"
            TextButton(
                onClick = { expanded = !expanded },
                modifier = Modifier.semantics { contentDescription = "$action in $title" },
                colors = ButtonDefaults.textButtonColors(contentColor = accent),
            ) {
                Text(action, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
