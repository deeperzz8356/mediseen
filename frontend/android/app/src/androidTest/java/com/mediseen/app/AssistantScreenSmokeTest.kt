package com.mediseen.app

import android.graphics.Bitmap
import android.os.SystemClock
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.FrameLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.input.TextFieldValue
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.mediseen.app.data.ChatMessage
import com.mediseen.app.ui.MediSeenAssistant
import java.io.File
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AssistantScreenSmokeTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val automation get() = instrumentation.uiAutomation

    @Test
    fun starterCreatesAnEditableDraftAndSendOpensTheConversation() {
        val chat = mutableStateOf(listOf(ChatMessage.Welcome))
        val draft = mutableStateOf(TextFieldValue())
        val exampleReply = "## Start with the summary\n\n- Look for the report’s **main takeaway**.\n- Write down any unfamiliar terms."
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.findViewById<View>(R.id.app_root).importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                val preview = ComposeView(activity).apply {
                    setContent {
                        MaterialTheme {
                            Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                                MediSeenAssistant(
                                    messages = chat.value, draft = draft.value, busy = false, error = null,
                                    questionAvailable = true, rewardMessage = null,
                                    onDraftChange = { draft.value = it },
                                    onSend = {
                                        chat.value = chat.value + listOf(
                                            ChatMessage("user", draft.value.text), ChatMessage("assistant", exampleReply),
                                        )
                                        draft.value = TextFieldValue()
                                    },
                                    onUnlockQuestions = {}, onClose = {},
                                )
                            }
                        }
                    }
                }
                activity.addContentView(preview, FrameLayout.LayoutParams(-1, -1))
            }

            find("Ask MediSeen")
            find("What can I ask you?")
            find("Help me understand a report")
            check(!clickable(find("Send message")).isEnabled)
            tap("Help me understand a report")
            find("How can I read a medical report?", editable = true)
            check(chat.value.size == 1)
            tap("Send message")
            find("You")
            find("Start with the summary")
            find("Look for the report’s main takeaway.")
            check(chat.value[1].text == "How can I read a medical report?")
            check(!clickable(find("Send message")).isEnabled)
            captureConversation()
        }
    }

    private fun captureConversation() {
        if (InstrumentationRegistry.getArguments().getString("captureAssistantConversation") != "true") return
        instrumentation.waitForIdleSync()
        val destination = File(instrumentation.targetContext.getExternalFilesDir(null), "assistant-conversation-preview.png")
        val screenshot = checkNotNull(automation.takeScreenshot())
        destination.outputStream().use { screenshot.compress(Bitmap.CompressFormat.PNG, 100, it) }
        screenshot.recycle()
    }

    private fun tap(label: String) {
        check(clickable(find(label)).performAction(AccessibilityNodeInfo.ACTION_CLICK)) { "Could not tap $label" }
    }

    private fun clickable(node: AccessibilityNodeInfo): AccessibilityNodeInfo =
        generateSequence(node) { it.parent }.firstOrNull { it.isClickable } ?: node

    private fun find(label: String, editable: Boolean = false): AccessibilityNodeInfo {
        val timeout = SystemClock.uptimeMillis() + 8_000
        do {
            val match = automation.rootInActiveWindow?.let { findInTree(it, label, editable) }
            if (match != null) return match
            SystemClock.sleep(100)
        } while (SystemClock.uptimeMillis() < timeout)
        error("Could not find $label")
    }

    private fun findInTree(node: AccessibilityNodeInfo, label: String, editable: Boolean): AccessibilityNodeInfo? {
        if (node.isVisibleToUser && (!editable || node.isEditable) &&
            (node.text?.toString()?.contains(label) == true || node.contentDescription?.toString() == label)
        ) return node
        return (0 until node.childCount).firstNotNullOfOrNull { index ->
            node.getChild(index)?.let { findInTree(it, label, editable) }
        }
    }
}
