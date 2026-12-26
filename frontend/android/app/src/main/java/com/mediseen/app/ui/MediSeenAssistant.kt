package com.mediseen.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mediseen.app.R
import com.mediseen.app.data.ChatMessage

private val assistantStarters = listOf(
    "What can I ask you?" to "What can I ask you?",
    "Help me understand a report" to "How can I read a medical report?",
)

@Composable
internal fun MediSeenAssistant(
    messages: List<ChatMessage>,
    draft: TextFieldValue,
    busy: Boolean,
    error: String?,
    questionAvailable: Boolean,
    rewardMessage: String?,
    onDraftChange: (TextFieldValue) -> Unit,
    onSend: () -> Unit,
    onUnlockQuestions: () -> Unit,
    onClose: () -> Unit,
) {
    val transcript = rememberLazyListState()
    val composerFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = LocalFocusManager.current
    val conversation = if (messages.firstOrNull() == ChatMessage.Welcome) messages.drop(1) else messages
    val hasConversation = conversation.isNotEmpty()
    val extraRows = listOf(busy, error != null, !questionAvailable, rewardMessage != null).count { it }
    val rowCount = (if (hasConversation) conversation.size else 3) + extraRows
    val sendEnabled = draft.text.isNotBlank() && !busy && questionAvailable
    val send = {
        if (sendEnabled) {
            focus.clearFocus()
            keyboard?.hide()
            onSend()
        }
    }
    LaunchedEffect(rowCount, busy, error, questionAvailable, rewardMessage) {
        if (hasConversation || !questionAvailable) transcript.scrollToItem(rowCount - 1)
    }
    Column(
        Modifier.fillMaxSize().background(CanvasColor)
            .consumeWindowInsets(WindowInsets.navigationBars).imePadding(),
    ) {
        AssistantHeader(onClose)
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            state = transcript,
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (hasConversation) {
                items(conversation) { message -> AssistantConversationMessage(message) }
            } else {
                item { AssistantWelcome() }
                item {
                    AssistantStarters(enabled = draft.text.isBlank()) { prompt ->
                        onDraftChange(TextFieldValue(prompt, TextRange(prompt.length)))
                        composerFocus.requestFocus()
                        keyboard?.show()
                    }
                }
                item { AssistantEducationNote() }
            }
            if (busy) item {
                Row(
                    Modifier.padding(9.dp).semantics { liveRegion = LiveRegionMode.Polite },
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CircularProgressIndicator(Modifier.size(18.dp), color = VioletDeep, strokeWidth = 2.dp)
                    Text("Thinking…", color = Muted, fontSize = 14.sp)
                }
            }
            if (error != null) item { AssistantConversationError(error) }
            if (!questionAvailable) item { AssistantQuestionLimit(onUnlockQuestions) }
            if (rewardMessage != null) item {
                Text(
                    rewardMessage, Modifier.padding(horizontal = 4.dp).semantics { liveRegion = LiveRegionMode.Polite },
                    color = Ink, fontSize = 13.sp, lineHeight = 18.sp,
                )
            }
        }
        AssistantComposer(draft, onDraftChange, composerFocus, sendEnabled, hasConversation, send)
    }
}

@Composable
private fun AssistantHeader(onClose: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = 18.dp, end = 12.dp, top = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text("Ask MediSeen", Modifier.semantics { heading() }, color = Ink, fontSize = 25.sp,
                lineHeight = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = (-.4).sp)
            Text("Health questions in plain language.", color = Muted, fontSize = 14.sp, lineHeight = 19.sp)
        }
        IconButton(onClick = onClose, modifier = Modifier.align(Alignment.Top)) {
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(VioletSoft), contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.ic_close), stringResource(R.string.cd_close_assistant),
                    tint = VioletDeep, modifier = Modifier.size(19.dp))
            }
        }
    }
}

@Composable
private fun AssistantWelcome() {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        BoxWithConstraints(Modifier.fillMaxWidth().clip(RoundedCornerShape(21.dp)).background(VioletSoft)) {
            val sideBySide = maxWidth >= 285.dp && LocalDensity.current.fontScale < 1.4f
            if (sideBySide) {
                val copyWidth = maxWidth * .49f
                Box(Modifier.fillMaxWidth().heightIn(min = (maxWidth * .66f).coerceAtMost(252.dp))) {
                    Image(painterResource(R.drawable.home_report_assistant), null, Modifier.matchParentSize(),
                        contentScale = ContentScale.Crop, alignment = Alignment.TopEnd)
                    AssistantIntro(Modifier.align(Alignment.CenterStart).width(copyWidth)
                        .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp))
                }
            } else {
                Column {
                    AssistantIntro(Modifier.fillMaxWidth().padding(16.dp))
                    Image(painterResource(R.drawable.home_report_assistant), null, Modifier.fillMaxWidth().height(152.dp),
                        contentScale = ContentScale.Crop, alignment = Alignment.TopEnd)
                }
            }
        }
    }
}

@Composable
private fun AssistantIntro(modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Hi, I’m MediSeen.", color = Ink, fontSize = 23.sp, lineHeight = 28.sp, fontWeight = FontWeight.Bold)
        Text("What would you like to understand?", color = Muted, fontSize = 14.sp, lineHeight = 19.sp)
    }
}

@Composable
private fun AssistantStarters(enabled: Boolean, onPick: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Start with a question", Modifier.semantics { heading() }, color = Ink, fontSize = 16.sp,
            lineHeight = 23.sp, fontWeight = FontWeight.Bold)
        assistantStarters.forEachIndexed { index, (label, prompt) ->
            val highlighted = index == 0
            Surface(
                onClick = { onPick(prompt) }, enabled = enabled, modifier = Modifier.fillMaxWidth(),
                color = if (highlighted) VioletSoft else Color.White,
                border = if (highlighted) null else BorderStroke(1.dp, Hairline), shape = RoundedCornerShape(14.dp),
            ) {
                Box(
                    Modifier.heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, color = if (enabled) VioletDeep else Muted, fontSize = 14.sp,
                        lineHeight = 19.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

private const val ASSISTANT_EDUCATION = "For education only. A clinician can help with care decisions."

@Composable
private fun AssistantEducationNote() {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(VioletSoft).padding(11.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Text("ⓘ", Modifier.clearAndSetSemantics {}, color = VioletDeep, fontSize = 17.sp)
        Text(ASSISTANT_EDUCATION, color = Ink, fontSize = 12.sp, lineHeight = 17.sp)
    }
}

@Composable
private fun AssistantComposer(
    draft: TextFieldValue,
    onDraftChange: (TextFieldValue) -> Unit,
    focusRequester: FocusRequester,
    sendEnabled: Boolean,
    showEducationNote: Boolean,
    onSend: () -> Unit,
) {
    Surface(
        color = CanvasColor, shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)) {
            OutlinedTextField(
                value = draft, onValueChange = onDraftChange,
                modifier = Modifier.fillMaxWidth().heightIn(min = 62.dp).focusRequester(focusRequester),
                label = { Text("Ask a health question") }, maxLines = 4, shape = RoundedCornerShape(17.dp),
                trailingIcon = {
                    IconButton(
                        onClick = onSend, enabled = sendEnabled,
                        modifier = Modifier.padding(end = 6.dp).size(48.dp).clip(RoundedCornerShape(13.dp))
                            .background(if (sendEnabled) Violet else VioletSoft),
                    ) {
                        Icon(painterResource(R.drawable.ic_send), stringResource(R.string.cd_send_message),
                            modifier = Modifier.size(21.dp), tint = if (sendEnabled) Color.White else VioletDeep)
                    }
                },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSend() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Violet, focusedLabelColor = VioletDeep, unfocusedBorderColor = Color(0xFF8A92A6),
                    focusedContainerColor = Color.White, unfocusedContainerColor = Color.White,
                ),
            )
            if (showEducationNote) Text(ASSISTANT_EDUCATION, color = Muted, fontSize = 12.sp, lineHeight = 16.sp)
        }
    }
}

@Composable
private fun AssistantQuestionLimit(onUnlockQuestions: () -> Unit) {
    Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = VioletSoft) {
        Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text("Daily questions used", color = Ink, fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold)
            Text("An optional ad unlocks 5 more questions.", color = Muted, fontSize = 13.sp, lineHeight = 18.sp)
            Button(onClick = onUnlockQuestions, shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = VioletDeep, contentColor = Color.White)) {
                Text("Watch ad for 5 questions")
            }
        }
    }
}
