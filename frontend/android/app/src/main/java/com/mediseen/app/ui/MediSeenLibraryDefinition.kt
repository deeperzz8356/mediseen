package com.mediseen.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

internal data class LibraryDefinition(val text: String, val source: LibraryDefinitionSource? = null)

internal data class LibraryDefinitionSource(val publisher: String, val url: String)

private enum class ConditionDefinition(val text: String, val source: LibraryDefinitionSource, vararg val names: String) {
    DIABETES(
        "Diabetes is a group of conditions that keep blood sugar too high. It happens when the body makes too little insulin or cannot use it well. Insulin helps move sugar from the blood into cells for energy.",
        LibraryDefinitionSource("NIDDK", "https://www.niddk.nih.gov/health-information/diabetes/overview/what-is-diabetes"),
        "diabetes", "diabetes mellitus",
    ),
    PCOS(
        "Polycystic ovary syndrome (PCOS) is a hormone disorder that affects how the ovaries work. It can make it harder for an ovary to release an egg regularly, which can lead to irregular periods.",
        LibraryDefinitionSource("Office on Women’s Health", "https://womenshealth.gov/a-z-topics/polycystic-ovary-syndrome"),
        "pcos", "polycystic ovary syndrome", "polycystic ovarian syndrome",
    ),
    HYPERTENSION(
        "Hypertension means blood pressure stays higher than it should. It often causes no symptoms. Over time, the extra pressure can strain the heart and damage blood vessels and kidneys.",
        LibraryDefinitionSource("WHO", "https://www.who.int/news-room/fact-sheets/detail/hypertension"),
        "hypertension", "high blood pressure",
    ),
    ACIDITY(
        "People often use “acidity” to describe burning from acid reflux. Reflux happens when stomach contents flow back into the tube that carries food to the stomach. Reflux that repeatedly causes troublesome symptoms or complications is called GERD.",
        LibraryDefinitionSource("NIDDK", "https://www.niddk.nih.gov/health-information/digestive-diseases/acid-reflux-ger-gerd-adults/definition-facts"),
        "acidity", "acid reflux",
    ),
    ANEMIA(
        "Anemia means your blood carries less oxygen than it should because it has too few healthy red blood cells or too little hemoglobin, the protein that carries oxygen. This can leave you tired or weak.",
        LibraryDefinitionSource("NHLBI", "https://www.nhlbi.nih.gov/health/anemia"),
        "anemia", "anaemia",
    ),
    OBESITY(
        "Obesity is a long-term health condition in which excess body fat can affect health. Biology, environment, and other factors can all play a part. It can increase the risk of type 2 diabetes and heart disease.",
        LibraryDefinitionSource("WHO", "https://www.who.int/news-room/fact-sheets/detail/obesity-and-overweight"),
        "obesity",
    ),
    THYROID(
        "The thyroid is a gland in the front of the neck. It makes hormones that help control how the body uses energy. Thyroid disorders include an underactive thyroid that makes too little hormone and an overactive thyroid that makes too much.",
        LibraryDefinitionSource("NIDDK", "https://www.niddk.nih.gov/health-information/diagnostic-tests/thyroid"),
        "thyroid", "thyroid disease", "thyroid disorder", "thyroid disorders",
    ),
    IBS(
        "Irritable bowel syndrome (IBS) affects how the gut and brain work together. It causes recurring belly pain and changes in bowel movements, such as diarrhea, constipation, or both. These symptoms occur without visible damage to the digestive tract.",
        LibraryDefinitionSource("NIDDK", "https://www.niddk.nih.gov/health-information/digestive-diseases/irritable-bowel-syndrome/definition-facts"),
        "ibs", "irritable bowel syndrome",
    ),
}

internal fun libraryDefinition(name: String, publishedDefinition: String): LibraryDefinition? {
    val condition = name.trim().lowercase(Locale.ROOT)
    val builtIn = ConditionDefinition.entries.firstOrNull { condition in it.names }
    if (builtIn != null) return LibraryDefinition(builtIn.text, builtIn.source)
    return publishedDefinition.trim().takeIf(String::isNotEmpty)?.let { LibraryDefinition(it) }
}

@Composable
internal fun LibraryDefinitionCard(name: String, definition: LibraryDefinition?, onOpenSource: (String) -> Unit) {
    Surface(
        Modifier.fillMaxWidth(), shape = RoundedCornerShape(21.dp), color = Color.White,
        border = BorderStroke(1.dp, Hairline),
    ) {
        Column {
            Text(
                name, Modifier.fillMaxWidth().semantics { heading() }
                    .background(Brush.horizontalGradient(listOf(ScanInk, Color(0xFF43266D)))).padding(16.dp),
                color = Color.White, fontSize = 27.sp, lineHeight = 33.sp, fontWeight = FontWeight.Bold,
            )
            Column(Modifier.padding(15.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("What it is", Modifier.semantics { heading() }, color = Ink, fontSize = 17.sp,
                    lineHeight = 22.sp, fontWeight = FontWeight.Bold)
                Text(definition?.text ?: "A definition isn’t available for this topic yet.", color = Ink,
                    fontSize = 15.sp, lineHeight = 22.sp)
                definition?.source?.let { source ->
                    TextButton(onClick = { onOpenSource(source.url) },
                        colors = ButtonDefaults.textButtonColors(contentColor = VioletDeep)) {
                        Text("Read more at ${source.publisher}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
