package com.mediseen.app

import android.graphics.Bitmap
import android.graphics.Rect
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.FrameLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.mediseen.app.data.DietInput
import com.mediseen.app.data.DietPlan
import com.mediseen.app.data.LoadState
import com.mediseen.app.data.Meal
import com.mediseen.app.ui.MealPlannerDraft
import com.mediseen.app.ui.MediSeenMealResult
import com.mediseen.app.ui.MediSeenMealSetup
import java.io.File
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MealPlanResultSmokeTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val automation get() = instrumentation.uiAutomation

    @Test
    fun mealsCanBeSelectedOrSwipedAndGroceriesOpenFromResults() {
        val plan = DietPlan(
            calories = 1850.0, protein = 92.0, carbs = 217.0, fats = 68.0,
            meals = listOf(
                Meal("Breakfast", listOf("Oats with berries", "Plain yogurt"), 430.0),
                Meal("Lunch", listOf("Chickpea salad", "Whole-grain flatbread"), 540.0),
                Meal("Snack", listOf("Apple slices", "Plain yogurt"), 230.0),
                Meal("Dinner", listOf("Roasted vegetables", "Lentils and rice"), 650.0),
            ),
            avoid = emptyList(), recommended = listOf("Whole grains"),
        )
        val groceries = mutableStateOf<LoadState<List<String>>>(LoadState.Idle)
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            showPreview(scenario) {
                MediSeenMealResult(
                    plan = plan, condition = "Example plan", groceries = groceries.value,
                    onEdit = {}, onLoadGroceries = { groceries.value = LoadState.Success(listOf("Rolled oats", "Chickpeas")) },
                    createPlanAd = null, createGroceryAd = null,
                )
            }

            waitForLabel("Your meal plan")
            waitForLabel("Oats with berries")
            capturePreview("captureMealPlan", "meal-plan-result-preview.png")
            tapLabel("Lunch")
            val lunchItem = checkNotNull(waitForLabel("Chickpea salad"))
            waitForLabel("Oats with berries", visible = false)
            swipeMeal(lunchItem)
            waitForLabel("Apple slices")
            tapLabel("Grocery list")
            waitForLabel("Rolled oats")
            tapLabel("Close grocery list")
            waitForLabel("Rolled oats", visible = false)
            waitForLabel("Apple slices")
        }
    }

    @Test
    fun detailsAcceptMeasurementsWithTheConditionLeftBlank() {
        val draft = mutableStateOf(MealPlannerDraft())
        val submitted = AtomicReference<DietInput?>()
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            showPreview(scenario) {
                MediSeenMealSetup(draft.value, LoadState.Idle, { draft.value = it }, onBack = {},
                    onGenerate = submitted::set, createAd = null)
            }

            waitForLabel("Your details")
            waitForLabel("Health condition (optional)")
            capturePreview("captureMealDetails", "meal-plan-details-preview.png")
            tapLabel("Create my plan")
            waitForLabel("Enter an age from 1 to 120.")
            enterMeasurement("Age in years", "32")
            enterMeasurement("Weight in kg", "70")
            enterMeasurement("Height in cm", "172")
            runInput("input keyevent KEYCODE_BACK")
            waitForLabel("Enter an age from 1 to 120.", visible = false)
            tapLabel("Create my plan")
            instrumentation.waitForIdleSync()

            val input = checkNotNull(submitted.get())
            assertEquals(32, input.age)
            assertEquals(70.0, input.weight, 0.0)
            assertEquals(172.0, input.height, 0.0)
            assertEquals("General wellness", input.disease)
        }
    }

    private fun showPreview(scenario: ActivityScenario<MainActivity>, content: @Composable () -> Unit) {
        scenario.onActivity { activity ->
            val preview = ComposeView(activity).apply {
                setContent { MaterialTheme { Box(Modifier.fillMaxSize().safeDrawingPadding()) { content() } } }
            }
            activity.addContentView(preview, FrameLayout.LayoutParams(-1, -1))
        }
    }

    private fun capturePreview(flag: String, filename: String) {
        if (InstrumentationRegistry.getArguments().getString(flag) != "true") return
        val destination = File(instrumentation.targetContext.getExternalFilesDir(null), filename)
        val screenshot = checkNotNull(automation.takeScreenshot())
        destination.outputStream().use { screenshot.compress(Bitmap.CompressFormat.PNG, 100, it) }
        screenshot.recycle()
    }

    private fun enterMeasurement(label: String, value: String) {
        val field = checkNotNull(waitForLabel(label))
        val bounds = Rect()
        field.getBoundsInScreen(bounds)
        runInput("input tap ${bounds.centerX()} ${bounds.centerY()}")
        instrumentation.waitForIdleSync()
        runInput("input text $value")
        waitForLabel(value)
    }

    private fun swipeMeal(item: AccessibilityNodeInfo) {
        val window = Rect()
        automation.rootInActiveWindow?.getBoundsInScreen(window)
        val itemBounds = Rect()
        item.getBoundsInScreen(itemBounds)
        val start = window.left + (window.width() * .78f).toInt()
        val end = window.left + (window.width() * .23f).toInt()
        val y = itemBounds.centerY()
        runInput("input swipe $start $y $end $y 320")
    }

    private fun runInput(input: String) {
        val command = automation.executeShellCommand(input)
        ParcelFileDescriptor.AutoCloseInputStream(command).use { it.readBytes() }
    }

    private fun tapLabel(label: String) {
        var node = waitForLabel(label)
        while (node != null && !node.isClickable) node = node.parent
        check(node?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true) { "Could not tap $label" }
    }

    private fun waitForLabel(label: String, visible: Boolean = true): AccessibilityNodeInfo? {
        val timeout = SystemClock.uptimeMillis() + 8_000
        do {
            val node = automation.rootInActiveWindow?.let { findLabel(it, label) }
            if ((node != null) == visible) return node
            SystemClock.sleep(100)
        } while (SystemClock.uptimeMillis() < timeout)
        error("Unexpected visibility for $label")
    }

    private fun findLabel(node: AccessibilityNodeInfo, label: String): AccessibilityNodeInfo? {
        if (node.isVisibleToUser && (node.text?.toString()?.contains(label) == true || node.contentDescription?.toString()?.contains(label) == true)) return node
        for (index in 0 until node.childCount) {
            val match = node.getChild(index)?.let { findLabel(it, label) }
            if (match != null) return match
        }
        return null
    }
}
