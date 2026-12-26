package com.mediseen.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mediseen.app.R
import com.mediseen.app.data.ChatMessage

private val replyHeading = Regex("""^#{1,6}\s+(\S.*)$""")
private val replyBullet = Regex("""^\s*[-*+]\s+(?=\S)""")
private val replyEmphasis = Regex("""\*\*(\S(?:[^*\r\n]*?\S)?)\*\*""")
private val connectionReplies = setOf(
    "Chat service is currently unavailable (API Key missing).",
    "I'm having trouble connecting to my medical database. Please try again later.",
    "An unexpected error occurred while processing your request.",
)

internal fun readableAssistantReply(body: String): AnnotatedString = buildAnnotatedString {
    body.lineSequence().forEachIndexed { index, line ->
        if (index > 0) append('\n')
        val heading = replyHeading.matchEntire(line)
        if (heading != null) {
            withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                append(heading.groupValues[1].removeSurrounding("**"))
            }
        } else {
            val content = replyBullet.replaceFirst(line, "• ")
            var cursor = 0
            replyEmphasis.findAll(content).forEach { match ->
                append(content.substring(cursor, match.range.first))
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(match.groupValues[1]) }
                cursor = match.range.last + 1
            }
            append(content.substring(cursor))
        }
    }
}

internal fun isAssistantConnectionReply(text: String): Boolean = text.trim() in connectionReplies

@Composable
internal fun AssistantConversationMessage(message: ChatMessage) {
    if (message.role == "user") {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("You", Modifier.padding(end = 4.dp), color = Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            Surface(
                Modifier.widthIn(max = 310.dp), color = VioletSoft,
                shape = RoundedCornerShape(topStart = 17.dp, topEnd = 5.dp, bottomStart = 17.dp, bottomEnd = 17.dp),
            ) {
                Text(message.text, Modifier.padding(horizontal = 13.dp, vertical = 10.dp), color = Ink,
                    fontSize = 14.sp, lineHeight = 21.sp)
            }
        }
    } else if (isAssistantConnectionReply(message.text)) {
        AssistantConversationError("The assistant couldn’t connect. Try again in a moment.")
    } else {
        val reply = remember(message.text) { readableAssistantReply(message.text) }
        Surface(Modifier.widthIn(max = 540.dp).fillMaxWidth(), color = Color.White,
            border = BorderStroke(1.dp, Hairline), shape = RoundedCornerShape(17.dp)) {
            Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(29.dp).clip(RoundedCornerShape(9.dp)).background(VioletSoft), contentAlignment = Alignment.Center) {
                        Icon(painterResource(R.drawable.ic_chat), null, tint = VioletDeep, modifier = Modifier.size(17.dp))
                    }
                    Text("MediSeen AI", color = VioletDeep, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                SelectionContainer {
                    Text(reply, color = Ink, fontSize = 15.sp, lineHeight = 23.sp)
                }
            }
        }
    }
}

@Composable
internal fun AssistantConversationError(message: String) {
    Surface(
        Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        color = Color(0xFFFFF3E6), shape = RoundedCornerShape(14.dp),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("Couldn’t get a reply", color = Color(0xFF784923), fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text(message, color = Ink, fontSize = 13.sp, lineHeight = 18.sp)
        }
    }
}
