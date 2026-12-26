package com.mediseen.app

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import android.os.ParcelFileDescriptor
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
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.mediseen.app.data.DiagnosisResult
import com.mediseen.app.data.LoadState
import com.mediseen.app.data.ScanHistoryItem
import com.mediseen.app.ui.MediSeenScanHistory
import com.mediseen.app.ui.MediSeenScanResult
import com.mediseen.app.ui.MediSeenScanWizard
import com.mediseen.app.ui.ScanStep
import java.io.File
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ScanFlowSmokeTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val automation get() = instrumentation.uiAutomation

    @Test
    fun photoSymptomsReviewResultsAndHistoryUseTheSameScanFlow() {
        val step = mutableStateOf(ScanStep.PHOTO)
        val photo = mutableStateOf<Uri?>(null)
        val notes = mutableStateOf("")
        val reachedResult = mutableStateOf(false)
        val showingHistory = mutableStateOf(false)
        val saved = mutableStateOf<ScanHistoryItem?>(null)
        val item = ScanHistoryItem("sample", "Example finding", .8,
            "The example report shows a measurement. It is listed on the first page. The full sample includes this extra sentence.",
            "2026-01-01T12:00:00Z")
        val result = DiagnosisResult(
            "sample", item.disease, item.confidence, item.summary,
            "The sample does not describe the cause of the reading.",
            listOf("Ask what the entry measures.", "Bring the full report to your visit."),
            listOf("Example symptom"), null, null,
        )
        val examplePhoto = createExamplePhoto()
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                activity.findViewById<View>(R.id.app_root).importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                val preview = ComposeView(activity).apply {
                    setContent {
                        MaterialTheme {
                            Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                                when {
                                    showingHistory.value -> MediSeenScanHistory(
                                        state = LoadState.Success(listOf(item)), selected = saved.value,
                                        onScan = { showingHistory.value = false }, onOpen = { saved.value = it },
                                        onBack = { saved.value = null }, onReload = {}, onOpenReport = {},
                                    )
                                    reachedResult.value -> MediSeenScanResult(
                                        result, "Example report.jpg", null, onHistory = { showingHistory.value = true },
                                        onNewScan = { reachedResult.value = false; step.value = ScanStep.PHOTO }, onOpenReport = {},
                                    )
                                    else -> MediSeenScanWizard(
                                        step = step.value, photo = photo.value, photoName = "Example report.jpg", symptoms = notes.value,
                                        analyzing = false, analysisError = null, notice = null, scanAvailable = true,
                                        onHistory = { showingHistory.value = true }, onChoosePhoto = {
                                            photo.value = Uri.fromFile(examplePhoto)
                                        }, onCamera = {}, onSymptomsChange = { notes.value = it }, onStep = { step.value = it },
                                        onAnalyze = { reachedResult.value = true },
                                    )
                                }
                            }
                        }
                    }
                }
                activity.addContentView(preview, FrameLayout.LayoutParams(-1, -1))
            }
            findLabel("Step 1 of 3")
            check(automation.rootInActiveWindow?.let { findMatch(it, "Continue") } == null)
            capturePage("scan-photo-preview.png")
            tap("Choose photo")
            findLabel("Example report.jpg")
            tap("Photo attached")
            tap("Close photo preview")
            tap("Continue")
            findLabel("Step 2 of 3")
            findLabel("Add symptoms")
            findLabel("Continue to review")
            capturePage("scan-symptoms-preview.png")
            tap("Attached report")
            tap("Close photo preview")
            tapPrompt("Key points")
            instrumentation.waitForIdleSync()
            scenario.onActivity { check(notes.value == "Summarize the key points in the report.") }
            tapPrompt("Key points")
            instrumentation.waitForIdleSync()
            scenario.onActivity { check(notes.value.isEmpty()) }
            tapPrompt("Key points")
            tap("Continue to review")
            findLabel("Step 3 of 3")
            findLabel("Report photo")
            findLabel("Symptoms or questions")
            findLabel("Summarize the key points in the report.")
            capturePage("scan-review-preview.png")
            tap("Preview")
            tap("Close photo preview")
            tap("Change photo")
            findLabel("Step 1 of 3")
            tap("Continue")
            tap("Continue to review")
            findLabel("Step 3 of 3")
            tap("Symptoms or questions")
            findLabel("Step 2 of 3")
            tap("Continue to review")
            findLabel("Summarize the key points in the report.")
            tap("Explain my report")
            findLabel("Scan results")
            findLabel("Example finding")
            findLabel("It is listed on the first page.")
            check(automation.rootInActiveWindow?.let { findMatch(it, "The full sample includes this extra sentence.") } == null)
            capturePage("scan-results-preview.png")
            tap("Read full explanation")
            findLabel("The full sample includes this extra sentence.")
            tap("Close section")
            tap("Discuss with a clinician")
            findLabel("Ask what the entry measures.")
            tap("Close section")
            tap("Related symptoms")
            findLabel("Example symptom")
            tap("Close section")
            tap("Report details")
            findLabel("AI confidence")
            tap("Close section")
            tap("History")
            findLabel("Scan history")
            tap("Example finding")
            findLabel("The example report shows a measurement.")
            tap("Back to history")
            findLabel("Find a saved report")
        }
        examplePhoto.delete()
    }

    private fun createExamplePhoto(): File {
        val file = File.createTempFile("scan-example-", ".png", instrumentation.targetContext.cacheDir)
        val page = Bitmap.createBitmap(440, 584, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(page)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        canvas.drawColor(Color.WHITE)
        paint.color = Color.rgb(36, 31, 60)
        paint.textSize = 30f
        canvas.drawText("Example report", 32f, 64f, paint)
        paint.color = Color.rgb(109, 84, 155)
        paint.textSize = 19f
        canvas.drawText("Sample document", 32f, 99f, paint)
        paint.color = Color.rgb(216, 209, 230)
        repeat(9) { index ->
            val top = 138f + index * 42f
            val end = if (index % 3 == 2) 295f else 405f
            canvas.drawRoundRect(32f, top, end, top + 10f, 5f, 5f, paint)
        }
        file.outputStream().use { page.compress(Bitmap.CompressFormat.PNG, 100, it) }
        page.recycle()
        return file
    }

    private fun capturePage(filename: String) {
        if (InstrumentationRegistry.getArguments().getString("captureScanReview") != "true") return
        instrumentation.waitForIdleSync()
        val file = File(instrumentation.targetContext.getExternalFilesDir(null), filename)
        val image = checkNotNull(automation.takeScreenshot())
        file.outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        image.recycle()
    }

    private fun tap(label: String) {
        val timeout = SystemClock.uptimeMillis() + 3_000
        do {
            val button = clickableAncestor(findLabel(label))
            if (button.isEnabled && button.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return
            SystemClock.sleep(100)
        } while (SystemClock.uptimeMillis() < timeout)
        error("Could not tap $label")
    }

    private fun clickableAncestor(node: AccessibilityNodeInfo): AccessibilityNodeInfo =
        generateSequence(node) { it.parent }.firstOrNull { it.isClickable } ?: node

    private fun tapPrompt(label: String) {
        instrumentation.waitForIdleSync()
        val bounds = Rect()
        clickableAncestor(findLabel(label)).getBoundsInScreen(bounds)
        val command = automation.executeShellCommand("input tap ${bounds.centerX()} ${bounds.centerY()}")
        ParcelFileDescriptor.AutoCloseInputStream(command).use { it.readBytes() }
    }

    private fun findLabel(label: String): AccessibilityNodeInfo {
        val timeout = SystemClock.uptimeMillis() + 8_000
        do {
            val result = automation.rootInActiveWindow?.let { findMatch(it, label) }
            if (result != null) return result
            SystemClock.sleep(100)
        } while (SystemClock.uptimeMillis() < timeout)
        error("Could not find $label")
    }

    private fun findMatch(node: AccessibilityNodeInfo, label: String): AccessibilityNodeInfo? {
        if (node.isVisibleToUser && (node.text?.toString()?.contains(label) == true || node.contentDescription?.toString()?.contains(label) == true)) return node
        for (index in 0 until node.childCount) {
            val match = node.getChild(index)?.let { findMatch(it, label) }
            if (match != null) return match
        }
        return null
    }
}
