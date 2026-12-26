package com.mediseen.app

import android.Manifest
import android.app.Activity
import android.content.SharedPreferences
import com.mediseen.app.activity.StepStore
import com.mediseen.app.activity.StepStreaks
import com.mediseen.app.activity.HealthSteps
import androidx.lifecycle.lifecycleScope
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.CancellationException
import com.mediseen.app.activity.StepTrackingService
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.hardware.Sensor
import android.hardware.SensorManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.provider.OpenableColumns
import android.util.Patterns
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.airbnb.lottie.LottieAnimationView
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import com.mediseen.app.ads.AdsRuntime
import com.mediseen.app.ads.AssistantAccess
import com.mediseen.app.ads.AppOpenAds
import com.mediseen.app.ads.BannerAdPlacement
import com.mediseen.app.ads.LibraryCompletionInterstitial
import com.mediseen.app.ads.NativeAdPlacement
import com.mediseen.app.ads.RewardedScanAd
import com.mediseen.app.ads.RewardedAssistantAd
import com.mediseen.app.ads.ScanAccess
import com.mediseen.app.ads.TimedNavigationInterstitial
import com.mediseen.app.ads.loadBannerAd
import com.mediseen.app.ads.loadNativeAd
import com.mediseen.app.data.DiagnoseInput
import com.mediseen.app.data.LoadState
import com.mediseen.app.data.MedicalContext
import com.mediseen.app.data.UserProfile
import com.mediseen.app.ui.MediSeenAppHeader
import com.mediseen.app.ui.MediSeenAssistant
import com.mediseen.app.ui.MediSeenBottomNavigation
import com.mediseen.app.ui.MediSeenHome
import com.mediseen.app.ui.HomeActivitySnapshot
import com.mediseen.app.ui.MediSeenHealthEntry
import com.mediseen.app.ui.MediSeenLibrary
import com.mediseen.app.ui.HealthActivitySnapshot
import com.mediseen.app.ui.LibraryDefinitionCard
import com.mediseen.app.ui.LibraryNutritionCard
import com.mediseen.app.ui.libraryDefinition
import com.mediseen.app.ui.MediSeenLanguageSelection
import com.mediseen.app.ui.MealPlannerDraft
import com.mediseen.app.ui.MediSeenMealSetup
import com.mediseen.app.ui.MediSeenMealResult
import com.mediseen.app.ui.MediSeenScanWizard
import com.mediseen.app.ui.MediSeenScanHistory
import com.mediseen.app.ui.MediSeenScanResult
import com.mediseen.app.ui.ScanStep
import com.mediseen.app.ui.supportedLanguages
import com.mediseen.app.ui.tr
import com.mediseen.app.ui.views.action
import com.mediseen.app.ui.views.body
import com.mediseen.app.ui.views.bullet
import com.mediseen.app.ui.views.choices
import com.mediseen.app.ui.views.dp
import com.mediseen.app.ui.views.error
import com.mediseen.app.ui.views.gap
import com.mediseen.app.ui.views.margin
import com.mediseen.app.ui.views.heading
import com.mediseen.app.ui.views.image
import com.mediseen.app.ui.views.input
import com.mediseen.app.ui.views.loading
import com.mediseen.app.ui.views.panel
import com.mediseen.app.ui.views.rounded
import com.mediseen.app.ui.views.secondaryAction
import com.mediseen.app.ui.views.section
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    private lateinit var stageHost: FrameLayout
    private lateinit var mainShell: View
    private lateinit var screenHost: FrameLayout
    private lateinit var header: View
    private lateinit var headerCompose: ComposeView
    private lateinit var navigationCompose: ComposeView
    private lateinit var bottomNavigation: LinearLayout
    private lateinit var mainNavigationBanner: FrameLayout
    private lateinit var assistantFab: ExtendedFloatingActionButton

    private var route = "home"
    private var previousRoute = "home"
    private var welcomeScheduled = false
    private var welcomeAdvanceRunnable: Runnable? = null
    private val uiHandler = Handler(Looper.getMainLooper())
    private var languageActivationRunnable: Runnable? = null
    private var languageCompletionInFlight = false
    private var onboardingPage = 0
    private var selectedLanguage = "en"
    private var adsSessionStarted = false
    private var initialStartHandled = false
    private var rendering = false
    private var renderPending = false
    private var renderedStage: AppStage? = null
    private var returningFromProfileEdit = false

    private var authEmail = ""
    private var authPassword = ""
    private var authConfirm = ""
    private var createAccount = false
    private var authAttempted = false
    private var profileName = ""
    private var profileAge = ""
    private var profileGender = "prefer_not_to_say"
    private var profileDraftInitialized = false
    private var profileExpanded = false
    private var chatDraft by mutableStateOf(TextFieldValue())
    private var chatHost: ComposeView? = null
    private var libraryQuery by mutableStateOf("")
    private var libraryHost: ComposeView? = null
    private var diagnoseImage: Uri? = null
    private var cameraImage: Uri? = null
    private var diagnoseSymptoms by mutableStateOf("")
    private var showHistory = false
    private var scanHistoryItemId: String? = null
    private var scanPhotoName = "Report photo"
    private var scanDraftOwner: String? = null
    private var scanHost: ComposeView? = null
    private var diagnoseStep = 1
    private var pendingScanConsumption = false
    private var scanNotice: String? = null
    private var assistantRewardMessage: String? = null
    private var dietDraft by mutableStateOf(MealPlannerDraft())
    private var mealPlannerHost: ComposeView? = null
    private val healthSteps by lazy { HealthSteps(this) }
    private var healthSyncJob: Job? = null
    private var healthMessage: String? = null
    private val healthPermission = registerForActivityResult(PermissionController.createRequestPermissionResultContract()) {
        healthMessage = if (it.containsAll(healthSteps.permissions)) null else "Health Connect access wasn't granted. Phone tracking still works."
        beginHealthSync()
    }
    private val stepStore by lazy { StepStore(this) }
    private var homeActivity by mutableStateOf(HomeActivitySnapshot())
    private var healthActivity by mutableStateOf(HealthActivitySnapshot())
    private var healthConnected = false
    private val stepChanges = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key in setOf("daily_steps", "step_date", "tracking_paused", "health_date", "health_steps", "health_local_anchor", "step_goal", "step_history")) {
            runOnUiThread { updateStepDisplay() }
        } else if (key in setOf("water", "water_date", "water_history")) {
            runOnUiThread { refreshWaterActivity() }
        }
    }

    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }
    private val activityPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            stepStore.prefs.edit().putBoolean("tracking_paused", false).apply()
            startStepTracking()
            if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        renderApp()
    }
    private val cameraPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) launchCamera()
        else {
            scanNotice = "Camera access is off. You can still choose a photo."
            renderApp()
        }
    }
    private val galleryPicker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let { selectScanPhoto(it) }
    }
    private val cameraCapture = registerForActivityResult(ActivityResultContracts.TakePicture()) { captured ->
        val photo = cameraImage
        cameraImage = null
        if (captured && photo != null) selectScanPhoto(photo, "Camera photo")
    }
    private val googleSignIn = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode != Activity.RESULT_OK || isFinishing || isDestroyed) return@registerForActivityResult
        val account = runCatching { GoogleSignIn.getSignedInAccountFromIntent(result.data).result }.getOrNull() ?: return@registerForActivityResult
        val idToken = account.idToken ?: return@registerForActivityResult
        vm.signInWithGoogle(idToken)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = true
            isAppearanceLightNavigationBars = true
        }
        setContentView(R.layout.activity_main)
        bindShell()
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.app_root)) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(0, bars.top, 0, bars.bottom)
            insets
        }
        if (savedInstanceState == null) selectedLanguage = vm.locale else restoreUiState(savedInstanceState)
        setupNavigation()
        vm.changes.observe(this) { renderApp() }
        AdsRuntime.adsReadyChanges.observe(this) { ready ->
            if (ready && vm.stage == AppStage.MAIN && !adsSessionStarted) {
                adsSessionStarted = true
                AppOpenAds.beginMainSession(this)
                TimedNavigationInterstitial.beginSession(this)
            }
            renderApp()
        }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = handleBack()
        })
        AdsRuntime.start(this)
        renderApp()
    }

    override fun onStart() {
        super.onStart()
        if (initialStartHandled && vm.stage == AppStage.MAIN) {
            AppOpenAds.onForeground(this)
            TimedNavigationInterstitial.resumeSession(this)
        }
        initialStartHandled = true
    }

    override fun onStop() {
        super.onStop()
        if (vm.stage == AppStage.MAIN) {
            AppOpenAds.onBackground(this)
            TimedNavigationInterstitial.pauseSession()
        }
        welcomeAdvanceRunnable?.let { Handler(Looper.getMainLooper()).removeCallbacks(it) }
        welcomeAdvanceRunnable = null
    }

    override fun onDestroy() {
        super.onDestroy()
        welcomeAdvanceRunnable?.let { Handler(Looper.getMainLooper()).removeCallbacks(it) }
        welcomeAdvanceRunnable = null
        languageActivationRunnable?.let(uiHandler::removeCallbacks)
        languageActivationRunnable = null
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("route", route)
        outState.putString("previousRoute", previousRoute)
        outState.putInt("onboardingPage", onboardingPage)
        outState.putString("selectedLanguage", selectedLanguage)
        outState.putString("authEmail", authEmail)
        outState.putString("authPassword", authPassword)
        outState.putString("authConfirm", authConfirm)
        outState.putBoolean("createAccount", createAccount)
        outState.putString("profileName", profileName)
        outState.putString("profileAge", profileAge)
        outState.putString("profileGender", profileGender)
        outState.putBoolean("profileDraftInitialized", profileDraftInitialized)
        outState.putString("chatDraft", chatDraft.text)
        outState.putString("libraryQuery", libraryQuery)
        outState.putString("diagnoseImage", diagnoseImage?.toString())
        outState.putString("cameraImage", cameraImage?.toString())
        outState.putString("diagnoseSymptoms", diagnoseSymptoms)
        outState.putBoolean("showHistory", showHistory)
        outState.putString("scanHistoryItemId", scanHistoryItemId)
        outState.putString("scanPhotoName", scanPhotoName)
        outState.putString("scanDraftOwner", scanDraftOwner)
        outState.putBoolean("pendingScanConsumption", pendingScanConsumption)
        outState.putInt("diagnoseStep", diagnoseStep)
        outState.putString("dietDisease", dietDraft.condition)
        outState.putString("dietWeight", dietDraft.weight)
        outState.putString("dietHeight", dietDraft.height)
        outState.putString("dietAge", dietDraft.age)
        outState.putString("dietGender", dietDraft.gender)
        outState.putString("dietGoal", dietDraft.goal)
        outState.putString("dietType", dietDraft.dietType)
        outState.putString("dietBudget", dietDraft.budget)
    }

    private fun restoreUiState(state: Bundle) {
        route = state.getString("route", route)
        previousRoute = state.getString("previousRoute", previousRoute)
        onboardingPage = state.getInt("onboardingPage", 0).coerceIn(onboardingPages.indices)
        selectedLanguage = state.getString("selectedLanguage", vm.locale)
        authEmail = state.getString("authEmail", "")
        authPassword = state.getString("authPassword", "")
        authConfirm = state.getString("authConfirm", "")
        createAccount = state.getBoolean("createAccount", false)
        profileName = state.getString("profileName", "")
        profileAge = state.getString("profileAge", "")
        profileGender = state.getString("profileGender", "prefer_not_to_say")
        profileDraftInitialized = state.getBoolean("profileDraftInitialized", false)
        val restoredChat = state.getString("chatDraft", "")
        chatDraft = TextFieldValue(restoredChat, TextRange(restoredChat.length))
        libraryQuery = state.getString("libraryQuery", "")
        diagnoseImage = state.getString("diagnoseImage")?.toUri()
        cameraImage = state.getString("cameraImage")?.toUri()
        diagnoseSymptoms = state.getString("diagnoseSymptoms", "")
        showHistory = state.getBoolean("showHistory", false) || state.getString("diagnoseTab") == "activity"
        scanHistoryItemId = state.getString("scanHistoryItemId")
        scanPhotoName = state.getString("scanPhotoName", "Report photo")
        scanDraftOwner = state.getString("scanDraftOwner")
        pendingScanConsumption = state.getBoolean("pendingScanConsumption") && vm.diagnosisState != LoadState.Idle
        diagnoseStep = state.getInt("diagnoseStep", 1).coerceIn(1, 3)
        dietDraft = MealPlannerDraft(
            condition = state.getString("dietDisease", ""), weight = state.getString("dietWeight", ""),
            height = state.getString("dietHeight", ""), age = state.getString("dietAge", ""),
            gender = state.getString("dietGender", "male"), goal = state.getString("dietGoal", "maintenance"),
            dietType = state.getString("dietType", "veg"), budget = state.getString("dietBudget", "medium"),
        )
    }

    override fun onPause() {
        super.onPause()
        stepStore.prefs.unregisterOnSharedPreferenceChangeListener(stepChanges)
        healthSyncJob?.cancel()
    }

    override fun onResume() {
        super.onResume()
        stepStore.prefs.registerOnSharedPreferenceChangeListener(stepChanges)
        if (vm.stage == AppStage.MAIN) {
            renderApp()
            startStepTracking()
        }
    }

    private fun bindShell() {
        stageHost = findViewById(R.id.stage_host)
        mainShell = findViewById(R.id.main_shell)
        screenHost = findViewById(R.id.screen_host)
        header = findViewById(R.id.app_header)
        bottomNavigation = findViewById(R.id.bottom_navigation)
        mainNavigationBanner = findViewById(R.id.main_navigation_banner)
        headerCompose = attachComposeToShell(header as LinearLayout)
        navigationCompose = attachComposeToShell(bottomNavigation)
        assistantFab = findViewById(R.id.assistant_fab)
    }

    private fun setupNavigation() {
        assistantFab.setOnClickListener { navigate("chat") }
    }

    private fun attachComposeToShell(container: LinearLayout): ComposeView {
        container.removeAllViews()
        container.setPadding(0, 0, 0, 0)
        return ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindowOrReleasedFromPool)
            container.addView(this, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
            ))
        }
    }

    private fun mountComposeScreen(host: FrameLayout, existing: ComposeView? = null, content: @Composable () -> Unit): ComposeView {
        val view = existing?.takeIf { it.parent === host } ?: ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindowOrReleasedFromPool)
            host.removeAllViews()
            host.addView(this, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        }
        view.setContent { MaterialTheme { content() } }
        return view
    }

    private fun navigate(next: String) {
        if (next == route) return
        previousRoute = route
        route = next
        renderApp()
    }

    private fun navigateFromCompose(next: String) {
        uiHandler.post {
            if (!isFinishing && !isDestroyed && vm.stage == AppStage.MAIN) {
                navigate(next)
            }
        }
    }

    private fun renderApp() {
        if (isFinishing || isDestroyed) return
        if (rendering) {
            renderPending = true
            return
        }
        rendering = true
        try {
            if (vm.stage == AppStage.MAIN) {
                findViewById<View>(R.id.app_root).setBackgroundColor(Color.WHITE)
                if (renderedStage != null && renderedStage != AppStage.MAIN) {
                    route = if (returningFromProfileEdit) "profile" else "home"
                    previousRoute = "home"
                    returningFromProfileEdit = false
                }
                stageHost.visibility = View.GONE
                mainShell.visibility = View.VISIBLE
                AdsRuntime.start(this)
                if (AdsRuntime.adsReady && !adsSessionStarted) {
                    adsSessionStarted = true
                    AppOpenAds.beginMainSession(this)
                    TimedNavigationInterstitial.beginSession(this)
                }
                renderMain()
            } else {
                findViewById<View>(R.id.app_root).setBackgroundResource(R.drawable.app_canvas)
                mainShell.visibility = View.GONE
                assistantFab.visibility = View.GONE
                stageHost.visibility = View.VISIBLE
                renderStage()
                if (vm.stage in setOf(AppStage.ONBOARDING, AppStage.AUTH, AppStage.PROFILE)) AdsRuntime.start(this)
            }
        } finally {
            renderedStage = vm.stage
            rendering = false
            if (renderPending) {
                renderPending = false
                stageHost.post { renderApp() }
            }
        }
    }

    private fun renderStage() {
        stageHost.removeAllViews()
        when (vm.stage) {
            AppStage.WELCOME -> renderWelcome()
            AppStage.LANGUAGE -> renderLanguage()
            AppStage.ONBOARDING -> renderOnboarding()
            AppStage.AUTH -> renderAuth()
            AppStage.PROFILE -> renderProfileForm()
            AppStage.MAIN -> Unit
        }
    }

    private fun renderWelcome() {
        val root = LayoutInflater.from(this).inflate(R.layout.screen_welcome, stageHost, false) as LinearLayout
        stageHost.addView(root)
        if (AdsRuntime.adsReady) {
            root.addView(FrameLayout(this).also { loadBannerAd(this, it, BannerAdPlacement.Splash) },
                LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = dp(24)
                })
        }
        if (!welcomeScheduled) {
            welcomeScheduled = true
            welcomeAdvanceRunnable = Runnable {
                if (isFinishing || isDestroyed) return@Runnable
                if (vm.stage == AppStage.WELCOME) vm.finishWelcome()
            }
            Handler(Looper.getMainLooper()).postDelayed(welcomeAdvanceRunnable!!, 1450)
        }
    }

    private fun scrollScreen(host: ViewGroup = stageHost): LinearLayout {
        host.removeAllViews()
        val root = LayoutInflater.from(this).inflate(R.layout.screen_scroll, host, false)
        host.addView(root)
        return root.findViewById(R.id.screen_content)
    }

    private fun contentScreen(layout: Int, contentId: Int, host: ViewGroup = stageHost): LinearLayout {
        host.removeAllViews()
        val root = LayoutInflater.from(this).inflate(layout, host, false)
        host.addView(root)
        return root.findViewById(contentId)
    }

    private fun renderLanguage() {
        val adFactory: ((android.content.Context) -> View)? = if (AdsRuntime.adsReady) {
            { context -> FrameLayout(context).also { loadNativeAd(context, it, NativeAdPlacement.Language) } }
        } else null
        mountComposeScreen(stageHost) {
            MediSeenLanguageSelection(
                selectedLanguage = selectedLanguage,
                flagForLanguage = ::flagForLanguage,
                createAd = adFactory,
                onSelect = { code ->
                    selectedLanguage = code
                    scheduleLanguageActivation(code)
                },
                onConfirm = ::completeLanguageSelection,
            )
        }
    }

    private fun scheduleLanguageActivation(code: String) {
        languageActivationRunnable?.let(uiHandler::removeCallbacks)
        languageActivationRunnable = Runnable { completeLanguageSelection(code) }.also {
            uiHandler.postDelayed(it, 2_000)
        }
    }

    private fun completeLanguageSelection(code: String) {
        if (languageCompletionInFlight || vm.stage != AppStage.LANGUAGE) return
        languageCompletionInFlight = true
        languageActivationRunnable?.let(uiHandler::removeCallbacks)
        languageActivationRunnable = null
        vm.selectLanguage(code)
        stageHost.post {
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private data class OnboardingPage(val title: String, val description: String, val animation: Int)

    private val onboardingPages by lazy {
        listOf(
            OnboardingPage("Understand health scans", "Upload a scan or report and get a clear, plain-language summary in seconds.", R.raw.onboarding_insights),
            OnboardingPage("Eat with more confidence", "Get practical meal guidance shaped around your condition, goals, and preferences.", R.raw.onboarding_nutrition),
            OnboardingPage("Keep health in one place", "Track everyday activity and keep useful health reports ready to review or share.", R.raw.onboarding_reports),
            OnboardingPage("Ask. Learn. Feel informed.", "Ask follow-up health questions and get simple answers in your chosen language.", R.raw.onboarding_assistant),
        )
    }

    private fun renderOnboarding() {
        stageHost.removeAllViews()
        val root = LayoutInflater.from(this).inflate(R.layout.screen_onboarding, stageHost, false)
        stageHost.addView(root)
        val content = root.findViewById<LinearLayout>(R.id.onboarding_content)
        val page = onboardingPages[onboardingPage]
        val lastPage = onboardingPage == onboardingPages.lastIndex
        with(root.findViewById<LinearLayout>(R.id.onboarding_controls)) {
            addView(TextView(context).apply {
                text = "MediSeen"
                textSize = 18f
                setSingleLine(true)
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(ContextCompat.getColor(context, R.color.ink))
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            if (!lastPage) addView(topAction("Skip") { vm.finishOnboarding() }.apply {
                setTextColor(ContextCompat.getColor(context, R.color.muted_ink))
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(48)))
        }
        with(root.findViewById<LinearLayout>(R.id.onboarding_footer)) {
            addView(LinearLayout(context).apply {
                gravity = Gravity.CENTER
                contentDescription = "Onboarding page ${onboardingPage + 1} of ${onboardingPages.size}"
                onboardingPages.indices.forEach { index ->
                    addView(View(context).apply {
                        background = context.rounded(ContextCompat.getColor(context, if (index == onboardingPage) R.color.brand_violet else R.color.hairline), 8)
                    }, LinearLayout.LayoutParams(dp(if (index == onboardingPage) 24 else 8), dp(8)).apply {
                        marginStart = dp(3); marginEnd = dp(3)
                    })
                }
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(8)))
            gap(20)
            action(if (lastPage) "Get started" else "Next") {
                if (lastPage) vm.finishOnboarding() else {
                    onboardingPage++
                    renderApp()
                }
            }.margin(bottom = 0)
        }
        with(content) {
        addView(LottieAnimationView(context).apply {
            setAnimation(page.animation)
            setRenderMode(com.airbnb.lottie.RenderMode.SOFTWARE)
            progress = 0.35f
            repeatCount = -1
            playAnimation()
            setPadding(dp(8), dp(8), dp(8), dp(8))
            val illustrationHeight = (resources.configuration.screenHeightDp * 0.3f).toInt().coerceIn(140, 260)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(illustrationHeight)).apply {
                bottomMargin = dp(16)
            }
            contentDescription = page.title
        })
        heading(page.title, 27f).apply {
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        gap(8)
        body(page.description).apply {
            gravity = Gravity.CENTER
            textSize = 15f
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        }
        if (AdsRuntime.adsReady) {
            root.findViewById<FrameLayout>(R.id.onboarding_ad_host).apply {
                visibility = View.VISIBLE
                loadNativeAd(this@MainActivity, this, NativeAdPlacement.Onboarding) {
                    loadBannerAd(this@MainActivity, this, BannerAdPlacement.Onboarding, maxHeightDp = 90)
                }
            }
        }
    }

    private fun renderAuth() = with(contentScreen(R.layout.screen_auth, R.id.auth_content)) {
        image(R.mipmap.ic_launcher_foreground, "MediSeen logo", 48)
        heading(if (createAccount) "Create your account" else "Welcome", 24f).apply {
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        body(if (createAccount) "Save your health history and continue across devices." else "Login to access the AI health insights platform").apply { gravity = Gravity.CENTER }
        gap(18)
        input("Email address", authEmail, InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS) { authEmail = it; vm.clearAuthError() }
        input("Password", authPassword, InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD) { authPassword = it; vm.clearAuthError() }
        if (createAccount) input("Confirm password", authConfirm, InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD) { authConfirm = it; vm.clearAuthError() }
        val validEmail = Patterns.EMAIL_ADDRESS.matcher(authEmail.trim()).matches()
        val validPassword = if (createAccount) authPassword.length >= 6 else authPassword.isNotBlank()
        val passwordsMatch = !createAccount || authPassword == authConfirm
        if (authAttempted && !validEmail) error("Enter a valid email address")
        if (authAttempted && !validPassword) error(if (createAccount) "Use at least 6 characters" else "Enter your password")
        if (authAttempted && !passwordsMatch) error("Passwords do not match")
        vm.authError?.let(::error)
        if (vm.authBusy) loading("Signing you in…")
        action(if (createAccount) "Create account" else "Sign in") {
            authAttempted = true
            if (validEmail && validPassword && passwordsMatch) {
                if (createAccount) vm.signUp(authEmail.trim(), authPassword) else vm.signIn(authEmail.trim(), authPassword)
            } else renderApp()
        }.isEnabled = !vm.authBusy
        addView(LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(View(context).apply { setBackgroundColor(ContextCompat.getColor(context, R.color.hairline)) }, LinearLayout.LayoutParams(0, dp(1), 1f))
            addView(TextView(context).apply { text = "OR"; textSize = 11f; setTextColor(ContextCompat.getColor(context, R.color.quiet_ink)); setPadding(dp(12), 0, dp(12), 0) })
            addView(View(context).apply { setBackgroundColor(ContextCompat.getColor(context, R.color.hairline)) }, LinearLayout.LayoutParams(0, dp(1), 1f))
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(36)))
        secondaryAction("G   Continue with Google") {
            val options = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN).requestIdToken(getString(R.string.default_web_client_id)).requestEmail().build()
            googleSignIn.launch(GoogleSignIn.getClient(this@MainActivity, options).signInIntent)
        }.isEnabled = !vm.authBusy
        secondaryAction("Cancel") { vm.cancelLogin() }
        addView(topAction(if (createAccount) "Already have an account? Sign in" else "New to MediSeen?  Create Account") {
            createAccount = !createAccount
            authAttempted = false
            vm.clearAuthError()
            renderApp()
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)))
        addView(topAction("PRIVACY POLICY") {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://sites.google.com/view/sapappsolutionmediseenpolicy/home")))
        }.apply { textSize = 10f; letterSpacing = 0.12f; setTextColor(ContextCompat.getColor(context, R.color.quiet_ink)) }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(40)))
    }

    private fun renderProfileForm() = with(contentScreen(R.layout.screen_profile_form, R.id.profile_form_content)) {
        if (!profileDraftInitialized) {
            profileName = vm.profile?.name.orEmpty()
            profileAge = vm.profile?.age.orEmpty()
            profileGender = vm.profile?.gender ?: "prefer_not_to_say"
            profileDraftInitialized = true
        }
        body("ONE LAST STEP", muted = false).apply { setTextColor(ContextCompat.getColor(context, R.color.brand_violet)); setTypeface(typeface, Typeface.BOLD) }
        heading("Complete your profile")
        body("These details help tailor your recommendations. You can update them later.")
        gap(24)
        input("Name", profileName) { profileName = it; vm.clearAuthError() }
        input("Age", profileAge, InputType.TYPE_CLASS_NUMBER) { profileAge = it.filter(Char::isDigit).take(3); vm.clearAuthError() }
        choices("Gender", listOf("male", "female", "other", "prefer_not_to_say"), profileGender) { profileGender = it }
        vm.authError?.let(::error)
        if (vm.authBusy) loading("Saving profile…")
        action("Save and continue") {
            val age = profileAge.toIntOrNull()
            if (profileName.isNotBlank() && age != null && age in 1..120) vm.saveProfile(UserProfile(name = profileName.trim(), age = profileAge, gender = profileGender, language = vm.locale))
            else error("Enter a name and an age from 1 to 120")
        }.isEnabled = !vm.authBusy
        if (returningFromProfileEdit) secondaryAction("Cancel") {
            profileDraftInitialized = false
            vm.cancelProfileEdit()
        }
    }

    private fun renderMain() {
        val account = vm.profile?.uid
        if (scanDraftOwner != null && account != null && scanDraftOwner != account) resetScanDraft()
        if (account != null) scanDraftOwner = account
        if (pendingScanConsumption && vm.diagnosisState !is LoadState.Loading) {
            pendingScanConsumption = false
            if (vm.diagnosisState is LoadState.Success) ScanAccess.consumeScan(this)
        }
        if (route == "diagnose" && !showHistory && vm.diagnosisState is LoadState.Success) route = "scan_result"
        if (route == "library" && vm.libraryState is LoadState.Success) route = "library_result"
        if (route == "diet" && vm.dietState is LoadState.Success) route = "diet_result"

        val legalDetail = route in setOf("privacy", "terms")
        header.visibility = if (legalDetail) View.GONE else View.VISIBLE
        bottomNavigation.visibility = if (legalDetail) View.GONE else View.VISIBLE
        findViewById<View>(R.id.bottom_navigation_divider).visibility = bottomNavigation.visibility
        val showMainNavigationBanner = !legalDetail && route != "home" && AdsRuntime.adsReady
        mainNavigationBanner.visibility = if (showMainNavigationBanner) View.VISIBLE else View.GONE
        if (showMainNavigationBanner && mainNavigationBanner.childCount == 0) {
            loadBannerAd(this, mainNavigationBanner, BannerAdPlacement.MainNavigation, maxHeightDp = 66)
        }
        assistantFab.visibility = View.GONE
        findViewById<View>(R.id.app_root).layoutDirection = if (vm.locale == "ar") View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        val selectedRoute = when (route) {
            "home", "health", "chat" -> route
            "diet", "diet_result" -> "health"
            "diagnose", "scan_result" -> "diagnose"
            "library", "library_result" -> "library"
            else -> null
        }
        headerCompose.setContent {
            MaterialTheme {
                MediSeenAppHeader(
                    vm.locale,
                    onProfile = { navigateFromCompose("profile") },
                    onLanguage = { uiHandler.post { if (!isFinishing && !isDestroyed) showLanguageDialog() } },
                )
            }
        }
        navigationCompose.setContent {
            MaterialTheme {
                MediSeenBottomNavigation(vm.locale, selectedRoute, onNavigate = ::navigateFromCompose)
            }
        }

        renderRoute()
    }

    private fun renderRoute() {
        if (route != "diet" && route != "diet_result") mealPlannerHost = null
        if (route != "diagnose" && route != "scan_result") scanHost = null
        if (route != "library") libraryHost = null
        if (route != "chat") chatHost = null
        when (route) {
            "home" -> renderHome(); "health" -> renderHealth(); "diet", "diet_result" -> renderDiet(); "diagnose", "scan_result" -> renderScan(); "library" -> renderLibrary()
            "library_result" -> renderLibraryResultPage()
            "chat" -> renderChat(); "profile" -> renderProfile(); "privacy" -> renderPrivacy(); "terms" -> renderTerms()
            else -> { route = "home"; renderHome() }
        }
    }

    private fun renderHome() {
        updateStepDisplay()
        startStepTracking()
        beginHealthSync()
        val adFactory: ((android.content.Context) -> View)? = if (AdsRuntime.adsReady) {
            { context ->
                FrameLayout(context).also { host ->
                    loadNativeAd(context, host, NativeAdPlacement.Home) {
                        loadBannerAd(context, host, BannerAdPlacement.HomeFallback)
                    }
                }
            }
        } else null

        mountComposeScreen(screenHost) {
            MediSeenHome(
                activity = homeActivity,
                createAd = adFactory,
                onScan = {
                    uiHandler.post {
                        if (!isFinishing && !isDestroyed && route == "home" && vm.stage == AppStage.MAIN) {
                            if (vm.diagnosisState is LoadState.Success) startNewScan()
                            else {
                                showHistory = false
                                scanHistoryItemId = null
                                navigate("diagnose")
                            }
                        }
                    }
                },
                onPlanMeals = { navigateFromCompose("diet") },
                onAskAssistant = { navigateFromCompose("chat") },
                onOpenActivity = { navigateFromCompose("health") },
                onStepAction = ::enableHomeSteps,
                onEditGoal = ::showStepGoalDialog,
                onAddWater = { changeWater(1) },
                onUndoWater = { changeWater(-1) },
            )
        }
    }

    private fun enableHomeSteps() {
        val available = (getSystemService(SENSOR_SERVICE) as SensorManager)
            .getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null
        if (!available) {
            navigate("health")
        } else if (Build.VERSION.SDK_INT >= 29 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION) != PackageManager.PERMISSION_GRANTED
        ) {
            activityPermission.launch(Manifest.permission.ACTIVITY_RECOGNITION)
        } else {
            stepStore.prefs.edit().putBoolean("tracking_paused", false).apply()
            startStepTracking()
            updateStepDisplay()
        }
    }

    private fun renderHealth() {
        updateStepDisplay()
        startStepTracking()
        beginHealthSync()
        mountComposeScreen(screenHost) {
            MediSeenHealthEntry(
                snapshot = healthActivity,
                onPlanMeals = { navigateFromCompose("diet") },
                onEnableSteps = ::enableHomeSteps,
                onEditGoal = ::showStepGoalDialog,
                onConnect = ::connectHealthSteps,
                onPause = ::pauseStepTracking,
                onAddWater = { changeWater(1) },
                onUndoWater = { changeWater(-1) },
            )
        }
    }

    private fun renderChat() {
        val assistantAvailable = !BuildConfig.ADS_ENABLED || !AdsRuntime.adsReady || AssistantAccess.hasAvailableQuestion(this)
        if (!assistantAvailable) RewardedAssistantAd.preload(this)
        val messages = vm.chatMessages.toList()
        val busy = vm.chatBusy
        val error = vm.chatError
        val rewardMessage = assistantRewardMessage
        chatHost = mountComposeScreen(screenHost, chatHost) {
            MediSeenAssistant(
                messages = messages, draft = chatDraft, busy = busy, error = error,
                questionAvailable = assistantAvailable, rewardMessage = rewardMessage,
                onDraftChange = { chatDraft = it }, onSend = ::submitChatMessage,
                onUnlockQuestions = {
                    RewardedAssistantAd.show(
                        this,
                        onClosed = { earned ->
                            assistantRewardMessage = if (earned) "Five assistant questions unlocked." else "Finish the rewarded ad to unlock questions."
                            renderApp()
                        },
                        onUnavailable = {
                            assistantRewardMessage = "A reward ad is not ready yet. Please try again shortly."
                            renderApp()
                        },
                    )
                },
                onClose = { navigate(previousRoute.takeIf { it != "chat" } ?: "home") },
            )
        }
    }

    private fun submitChatMessage() {
        val text = chatDraft.text.trim()
        if (text.isBlank() || vm.chatBusy) return
        if (BuildConfig.ADS_ENABLED && AdsRuntime.adsReady && !AssistantAccess.consumeQuestion(this)) {
            assistantRewardMessage = "Watch an optional ad to unlock 5 more assistant questions."
            renderApp()
            return
        }
        chatDraft = TextFieldValue()
        assistantRewardMessage = null
        vm.sendChat(text)
    }

    private fun renderDiet() {
        if (mealPlannerHost?.parent !== screenHost && dietDraft.age.isBlank()) {
            vm.profile?.age?.takeIf { it.toIntOrNull()?.let { age -> age in 1..120 } == true }?.let {
                dietDraft = dietDraft.copy(age = it)
            }
        }
        val state = vm.dietState
        if (route == "diet_result" && state !is LoadState.Success) route = "diet"
        val groceries = vm.groceryState
        val showAds = AdsRuntime.adsReady
        val currentRoute = route
        val onBack: () -> Unit = {
            uiHandler.post {
                if (!isFinishing && !isDestroyed && route == currentRoute) handleBack()
            }
        }
        mealPlannerHost = mountComposeScreen(screenHost, mealPlannerHost) {
            if (state is LoadState.Success) {
                MediSeenMealResult(
                    plan = state.value,
                    condition = dietDraft.condition,
                    groceries = groceries,
                    onEdit = onBack,
                    onLoadGroceries = { vm.loadGroceryList(state.value) },
                    createPlanAd = if (showAds) { context ->
                        FrameLayout(context).also { host ->
                            loadNativeAd(context, host, NativeAdPlacement.DietPlan) {
                                loadBannerAd(context, host, BannerAdPlacement.MainNavigation)
                            }
                        }
                    } else null,
                    createGroceryAd = if (showAds) { context ->
                        FrameLayout(context).also { loadBannerAd(context, it, BannerAdPlacement.GroceryList) }
                    } else null,
                )
            } else {
                MediSeenMealSetup(
                    draft = dietDraft,
                    state = state,
                    onDraftChange = { dietDraft = it },
                    onBack = onBack,
                    onGenerate = vm::generateDiet,
                    createAd = if (showAds) { context ->
                        FrameLayout(context).also { loadBannerAd(context, it, BannerAdPlacement.DietInput) }
                    } else null,
                )
            }
        }
    }

    private fun renderLibrary() {
        val state = vm.libraryState
        val createAd: ((android.content.Context) -> View)? = if (AdsRuntime.adsReady) {
            { context ->
                FrameLayout(context).also { host ->
                    loadNativeAd(context, host, NativeAdPlacement.LibraryFeed) {
                        loadBannerAd(context, host, BannerAdPlacement.MainNavigation)
                    }
                }
            }
        } else null
        libraryHost = mountComposeScreen(screenHost, libraryHost) {
            MediSeenLibrary(
                locale = vm.locale, query = libraryQuery, state = state, onQueryChange = { libraryQuery = it },
                onSearch = {
                    if (vm.libraryState !is LoadState.Loading) {
                        libraryQuery = it
                        vm.searchLibrary(it)
                    }
                },
                createAd = createAd,
            )
        }
        libraryHost?.id = R.id.library_scroll
    }

    private fun renderLibraryResultPage() = with(contentScreen(R.layout.screen_library, R.id.library_content, screenHost)) {
        val medical = (vm.libraryState as? LoadState.Success)?.value
        if (medical == null) {
            route = "library"
            renderLibrary()
            return@with
        }
        resultTopBar("Back to health library") {
            completeLibraryArticle { route = "library"; renderApp() }
        }
        renderMedicalContext(this, medical)
    }

    private fun renderMedicalContext(content: LinearLayout, medical: MedicalContext) = with(content) {
        if (AdsRuntime.adsReady) LibraryCompletionInterstitial.preload(this@MainActivity)
        val definition = libraryDefinition(medical.name, medical.overview)
        addLibraryCard {
            LibraryDefinitionCard(medical.name, definition) { url ->
                openExternalLink(url, "This source couldn’t be opened.")
            }
        }
        if (medical.symptoms.isNotEmpty()) panel {
            section("Common symptoms")
            body("Symptoms can vary between people.")
            gap(12)
            medical.symptoms.forEach { item ->
                body("•   $item", muted = false).apply {
                    background = rounded(ContextCompat.getColor(context, R.color.warning_soft), 12)
                    setPadding(dp(14), dp(12), dp(14), dp(12))
                }
                gap(8)
            }
        }
        if (medical.precautions.isNotEmpty()) panel {
            section("Helpful precautions")
            body("Small, consistent actions can make care easier.")
            gap(10)
            medical.precautions.forEach { item ->
                body("✓   $item", muted = false).apply {
                    setTextColor(ContextCompat.getColor(context, R.color.positive_ink))
                    background = rounded(ContextCompat.getColor(context, R.color.positive_soft), 12)
                    setPadding(dp(14), dp(12), dp(14), dp(12))
                }
                gap(8)
            }
        }
        val recommended = medical.recommended.filter(String::isNotBlank)
        val toLimit = medical.avoid.filter(String::isNotBlank)
        if (recommended.isNotEmpty() || toLimit.isNotEmpty()) {
            addLibraryCard {
                LibraryNutritionCard(recommended, toLimit) {
                    dietDraft = dietDraft.copy(condition = medical.name)
                    vm.clearDiet()
                    navigate("diet")
                }
            }
        }
        secondaryAction("Search another condition") {
            completeLibraryArticle { route = "library"; renderApp() }
        }
        if (AdsRuntime.adsReady) {
            gap(14)
            addView(FrameLayout(context).also { host ->
                loadNativeAd(context, host, NativeAdPlacement.LibraryDetail) {
                    loadBannerAd(context, host, BannerAdPlacement.MainNavigation)
                }
            })
        }
    }

    private fun LinearLayout.addLibraryCard(content: @Composable () -> Unit) {
        addView(ComposeView(context).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindowOrReleasedFromPool)
            setContent { MaterialTheme { content() } }
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(12)
        })
    }

    private fun completeLibraryArticle(after: (() -> Unit)? = null) {
        val completed: () -> Unit = {
            vm.clearLibrary()
            after?.invoke()
            Unit
        }
        if (BuildConfig.ADS_ENABLED) {
            LibraryCompletionInterstitial.onArticleCompleted(this, completed)
        } else {
            completed()
        }
    }

    private fun renderScan() {
        val state = vm.diagnosisState
        val result = (state as? LoadState.Success)?.value
        if (route == "scan_result" && result == null) route = "diagnose"
        if (diagnoseImage == null) diagnoseStep = ScanStep.PHOTO.number
        if (result != null && !showHistory && vm.diagnosisContextState == LoadState.Idle) vm.loadDiagnosisContext(result.disease)
        if (showHistory && vm.diagnosisHistory == LoadState.Idle && vm.profile != null) vm.loadHistory()

        val history = vm.diagnosisHistory
        val saved = (history as? LoadState.Success)?.value?.firstOrNull { it.id == scanHistoryItemId }
        val medical = (vm.diagnosisContextState as? LoadState.Success)?.value
        val step = ScanStep.entries[diagnoseStep - 1]
        val scanAvailable = !BuildConfig.ADS_ENABLED || ScanAccess.hasAvailableScan(this)
        if (!showHistory && result == null && step == ScanStep.REVIEW && BuildConfig.ADS_ENABLED && AdsRuntime.adsReady) {
            RewardedScanAd.preload(this)
        }

        scanHost = mountComposeScreen(screenHost, scanHost) {
            when {
                showHistory -> MediSeenScanHistory(
                    state = history,
                    selected = saved,
                    onScan = { showScanHistory(false) },
                    onOpen = {
                        scanHistoryItemId = it.id
                        renderApp()
                    },
                    onBack = {
                        scanHistoryItemId = null
                        renderApp()
                    },
                    onReload = vm::loadHistory,
                    onOpenReport = ::openScanReport,
                    locale = vm.locale,
                )
                result != null -> MediSeenScanResult(
                    result = result,
                    photoName = scanPhotoName,
                    medical = medical,
                    onHistory = { showScanHistory(true) },
                    onNewScan = ::startNewScan,
                    onOpenReport = ::openScanReport,
                    locale = vm.locale,
                )
                else -> MediSeenScanWizard(
                    step = step,
                    photo = diagnoseImage,
                    photoName = scanPhotoName,
                    symptoms = diagnoseSymptoms,
                    analyzing = state is LoadState.Loading,
                    analysisError = (state as? LoadState.Error)?.message,
                    notice = scanNotice,
                    scanAvailable = scanAvailable,
                    onHistory = { showScanHistory(true) },
                    onChoosePhoto = { galleryPicker.launch("image/*") },
                    onCamera = {
                        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) launchCamera()
                        else cameraPermission.launch(Manifest.permission.CAMERA)
                    },
                    onSymptomsChange = { diagnoseSymptoms = it },
                    onStep = ::moveToScanStep,
                    onAnalyze = ::analyzeScan,
                    locale = vm.locale,
                )
            }
        }
    }

    private fun showScanHistory(visible: Boolean) {
        if (showHistory == visible) return
        showHistory = visible
        scanHistoryItemId = null
        route = "diagnose"
        if (visible) vm.loadHistory()
        renderApp()
    }

    private fun moveToScanStep(step: ScanStep) {
        if (vm.diagnosisState is LoadState.Loading || (step != ScanStep.PHOTO && diagnoseImage == null)) return
        diagnoseStep = step.number
        scanNotice = null
        renderApp()
    }

    private fun selectScanPhoto(uri: Uri, name: String? = null) {
        diagnoseImage = uri
        scanPhotoName = name ?: "Report photo"
        scanNotice = null
        vm.clearDiagnosis()
        if (name == null) lifecycleScope.launch {
            val displayName = withContext(Dispatchers.IO) {
                runCatching {
                    contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                        if (cursor.moveToFirst()) cursor.getString(0)?.takeIf { it.isNotBlank() } else null
                    }
                }.getOrNull()
            }
            if (diagnoseImage == uri && displayName != null) {
                scanPhotoName = displayName
                renderApp()
            }
        }
    }

    private fun analyzeScan() {
        val photo = diagnoseImage ?: return
        if (showHistory || diagnoseStep != ScanStep.REVIEW.number || vm.diagnosisState is LoadState.Loading) return
        if (BuildConfig.ADS_ENABLED && !ScanAccess.hasAvailableScan(this)) {
            RewardedScanAd.show(
                this,
                onClosed = { earned ->
                    scanNotice = if (earned) "One scan unlocked. Tap Explain my report when you’re ready."
                    else "Finish the rewarded ad to unlock a scan."
                    renderApp()
                },
                onUnavailable = {
                    scanNotice = "A reward ad isn’t ready yet. Try again shortly."
                    renderApp()
                },
            )
            return
        }
        scanNotice = null
        pendingScanConsumption = BuildConfig.ADS_ENABLED
        vm.diagnose(DiagnoseInput(photo, diagnoseSymptoms, vm.locale))
    }

    private fun startNewScan() {
        route = "diagnose"
        resetScanDraft()
        vm.clearDiagnosis()
    }

    private fun resetScanDraft() {
        showHistory = false
        scanHistoryItemId = null
        diagnoseStep = ScanStep.PHOTO.number
        diagnoseImage = null
        diagnoseSymptoms = ""
        scanPhotoName = "Report photo"
        scanNotice = null
    }

    private fun openScanReport(url: String) = openExternalLink(url, "This report link couldn’t be opened.")

    private fun openExternalLink(url: String, unavailableMessage: String) {
        val uri = Uri.parse(url)
        val opened = uri.scheme in setOf("http", "https") &&
            runCatching { startActivity(Intent(Intent.ACTION_VIEW, uri)) }.isSuccess
        if (!opened) MaterialAlertDialogBuilder(this).setMessage(unavailableMessage)
            .setPositiveButton("OK", null).show()
    }

    private fun LinearLayout.settingsLink(title: String, subtitle: String, onClick: () -> Unit) {
        addView(LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(64)
            isClickable = true
            isFocusable = true
            val ripple = android.util.TypedValue()
            context.theme.resolveAttribute(android.R.attr.selectableItemBackground, ripple, true)
            setBackgroundResource(ripple.resourceId)
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                section(title).textSize = 15f
                gap(4)
                body(subtitle).textSize = 13f
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(ImageView(context).apply {
                setImageResource(R.drawable.ic_arrow_back)
                rotation = 180f
                imageTintList = ContextCompat.getColorStateList(context, R.color.muted_ink)
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }, LinearLayout.LayoutParams(dp(20), dp(20)))
            setOnClickListener { onClick() }
        })
    }

    private fun renderProfile() = with(contentScreen(R.layout.screen_profile, R.id.profile_content, screenHost)) {
        body("Manage your profile, language, privacy, and account.").textSize = 14f
        gap(14)
        panel {
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                addView(ImageView(context).apply {
                    setImageResource(R.drawable.ic_profile)
                    imageTintList = ContextCompat.getColorStateList(context, R.color.brand_violet)
                    background = rounded(ContextCompat.getColor(context, R.color.brand_violet_soft), 28)
                    setPadding(dp(14), dp(14), dp(14), dp(14))
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                }, LinearLayout.LayoutParams(dp(56), dp(56)))
                addView(LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(14), 0, 0, 0)
                    section(vm.profile?.name?.ifBlank { "Guest" } ?: "Guest").textSize = 20f
                    gap(4)
                    body("Your personal profile").textSize = 13f
                }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            })
            gap(16)
            if (!profileExpanded) {
                secondaryAction("Edit profile") { profileExpanded = true; profileDraftInitialized = false; renderApp() }.margin(bottom = 0)
            } else {
                if (!profileDraftInitialized) { profileName = vm.profile?.name ?: "Guest"; profileAge = vm.profile?.age.orEmpty(); profileGender = vm.profile?.gender ?: "prefer_not_to_say"; profileDraftInitialized = true }
                input("FULL NAME", profileName) { profileName = it }
                input("AGE", profileAge, InputType.TYPE_CLASS_NUMBER) { profileAge = it.filter(Char::isDigit).take(3) }
                choices("GENDER", listOf("male", "female", "other", "prefer_not_to_say"), profileGender) { profileGender = it }
                action("Save profile") {
                    val age = profileAge.toIntOrNull()
                    if (profileName.isNotBlank() && age != null && age in 1..120) { vm.saveProfile(UserProfile(name = profileName.trim(), age = profileAge, gender = profileGender, language = vm.locale)); profileExpanded = false }
                }
            }
        }
        panel {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            addView(ImageView(context).apply { setImageResource(R.drawable.ic_language); imageTintList = ContextCompat.getColorStateList(context, R.color.brand_violet); background = rounded(ContextCompat.getColor(context, R.color.brand_violet_soft), 12); setPadding(dp(9), dp(9), dp(9), dp(9)) }, LinearLayout.LayoutParams(dp(38), dp(38)))
            addView(LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(12), 0, 0, 0); section(tr(vm.locale, "language")).apply { textSize = 15f }; body(supportedLanguages.firstOrNull { it.code == vm.locale }?.name ?: vm.locale).apply { textSize = 12f } }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(TextView(context).apply { text = "›"; textSize = 24f; setTextColor(ContextCompat.getColor(context, R.color.quiet_ink)) })
            setOnClickListener { showLanguageDialog() }
        }
        panel {
            section("Legal & Support")
            gap(12)
            settingsLink("Terms and Conditions", "Read our service agreement") { navigate("terms") }
            gap(10)
            settingsLink("Privacy Policy", "How we handle your data") { navigate("privacy") }
        }
        if (AdsRuntime.privacyOptionsRequired) panel { section("Ad privacy choices"); body("Review advertising consent choices"); setOnClickListener { AdsRuntime.showPrivacyOptions(this@MainActivity) } }
        section(tr(vm.locale, "account"))
        if (vm.profile?.uid?.startsWith("guest_") == true) secondaryAction("Login") { vm.beginLogin() }
        else {
            secondaryAction("Sign out") { vm.logout() }
            secondaryAction("Delete account") {
                MaterialAlertDialogBuilder(this@MainActivity).setTitle("Delete account?").setMessage("This permanently removes your account and stored health data. This action cannot be undone.").setNegativeButton("Cancel", null).setPositiveButton("Delete permanently") { _, _ -> vm.deleteAccount() }.show()
            }
        }
    }

    private fun renderPrivacy() = with(contentScreen(R.layout.screen_legal, R.id.legal_content, screenHost)) {
        secondaryAction("‹ Back") { navigate("profile") }
        heading(tr(vm.locale, "privacy")); body("Your health information deserves careful handling."); gap(16)
        panel { section("What the app accesses"); body("Camera and photos are accessed only when you choose an image. Activity access is used for the on-device step counter. Notification access is optional.") }
        panel { section("How analysis works"); body("Selected images and the symptoms you enter are sent securely to the Mediseen Python API for analysis. Signed-in results may be stored in your account history.") }
        panel { section("Your control"); body("You can use guest mode, deny optional permissions, sign out, or permanently delete your account and stored cloud records from the profile screen.") }
        panel { section("Medical disclaimer"); body("Mediseen provides educational information and AI-assisted observations. It does not replace diagnosis, treatment, or emergency services from qualified professionals.") }
        secondaryAction("View full privacy policy") { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://sites.google.com/view/sapappsolutionmediseenpolicy/home"))) }
    }

    private fun renderTerms() = with(contentScreen(R.layout.screen_legal, R.id.legal_content, screenHost)) {
        secondaryAction("‹ Back") { navigate("profile") }
        heading(tr(vm.locale, "terms"))
        body("The terms for using MediSeen's educational health tools.")
        gap(16)
        panel { section("Educational use"); body("MediSeen provides AI-assisted educational information and does not diagnose, prescribe, or replace professional medical care.") }
        panel { section("Your responsibility"); body("Use clear, lawful images that you are permitted to upload. Seek emergency services for urgent symptoms and qualified clinical advice before changing treatment.") }
        panel { section("Account and data"); body("You are responsible for keeping your sign-in details secure. You may use guest mode, sign out, or delete your signed-in account from Profile.") }
        panel { section("Service availability"); body("Network services and AI results may occasionally be delayed or unavailable. Retry later if a request cannot be completed.") }
        secondaryAction("View complete terms online") { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://sites.google.com/view/sapappsolutionmediseenpolicy/home"))) }
    }



    private fun flagForLanguage(code: String): Int = when (code) {
        "en" -> R.drawable.flag_en
        "hi" -> R.drawable.flag_hi
        "es" -> R.drawable.flag_es
        "fr" -> R.drawable.flag_fr
        "ar" -> R.drawable.flag_ar
        "te" -> R.drawable.flag_te
        else -> 0
    }

    private fun topAction(label: String, onClick: () -> Unit): TextView = TextView(this).apply {
        text = label
        textSize = 15f
        gravity = Gravity.CENTER
        setTextColor(ContextCompat.getColor(context, R.color.brand_violet))
        setTypeface(typeface, Typeface.BOLD)
        setPadding(dp(14), 0, dp(14), 0)
        minHeight = dp(48)
        minWidth = dp(64)
        background = ContextCompat.getDrawable(context, android.R.drawable.list_selector_background)
        setOnClickListener { onClick() }
    }

    private fun LinearLayout.sectionHeader(title: String, trailing: String?) {
        addView(LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(TextView(context).apply {
                text = title
                textSize = 19f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(ContextCompat.getColor(context, R.color.ink))
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            if (trailing != null) addView(TextView(context).apply {
                text = trailing
                textSize = 13f
                setTextColor(ContextCompat.getColor(context, R.color.muted_ink))
            })
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            topMargin = dp(8); bottomMargin = dp(12)
        })
    }

    /** A compact, tappable list row: icon tile, title and subtitle, chevron. */
    private fun LinearLayout.toolRow(icon: Int, title: String, subtitle: String, onClick: () -> Unit) {
        panel {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(14), dp(14), dp(14))
            addView(ImageView(context).apply {
                setImageResource(icon)
                imageTintList = ContextCompat.getColorStateList(context, R.color.brand_violet)
                background = ContextCompat.getDrawable(context, R.drawable.icon_tile_violet)
                setPadding(dp(10), dp(10), dp(10), dp(10))
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }, LinearLayout.LayoutParams(dp(44), dp(44)))
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), 0, dp(8), 0)
                section(title).textSize = 16f
                body(subtitle).textSize = 13f
            }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            addView(ImageView(context).apply {
                setImageResource(R.drawable.ic_arrow_back)
                rotation = 180f
                imageTintList = ContextCompat.getColorStateList(context, R.color.quiet_ink)
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }, LinearLayout.LayoutParams(dp(20), dp(20)))
            contentDescription = "$title. $subtitle"
            setOnClickListener { onClick() }
        }.margin(bottom = 10)
    }

    private fun LinearLayout.resultTopBar(label: String, onBack: () -> Unit) {
        addView(topAction("‹  $label", onBack), LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(48)).apply {
            gravity = Gravity.START
        })
        gap(10)
    }

    private fun showLanguageDialog() {
        MaterialAlertDialogBuilder(this).setTitle("Choose language").setItems(supportedLanguages.map { it.nativeName }.toTypedArray()) { _, which -> vm.updateLanguage(supportedLanguages[which].code) }.show()
    }

    private fun launchCamera() {
        runCatching {
            val file = File.createTempFile("mediseen_", ".jpg", File(cacheDir, "camera").apply { mkdirs() })
            val output = androidx.core.content.FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
            cameraImage = output
            cameraCapture.launch(output)
        }.onFailure {
            cameraImage = null
            scanNotice = "The camera couldn’t open. You can still choose a photo."
            renderApp()
        }
    }

    private fun handleBack() {
        when {
            vm.stage == AppStage.ONBOARDING && onboardingPage > 0 -> { onboardingPage--; renderApp() }
            vm.stage == AppStage.PROFILE && returningFromProfileEdit -> {
                profileDraftInitialized = false
                vm.cancelProfileEdit()
            }
            vm.stage == AppStage.AUTH -> vm.cancelLogin()
            vm.stage != AppStage.MAIN -> finish()
            route in setOf("privacy", "terms") -> navigate("profile")
            route == "library_result" -> completeLibraryArticle { route = "library"; renderApp() }
            route == "diet_result" -> { route = "diet"; vm.clearDiet() }
            route == "scan_result" -> startNewScan()
            route == "library" && vm.libraryState is LoadState.Success -> completeLibraryArticle()
            route == "diet" && vm.dietState is LoadState.Success -> vm.clearDiet()
            route == "diet" -> navigate(previousRoute.takeIf { it in setOf("home", "health", "library_result") } ?: "health")
            route == "diagnose" && showHistory && scanHistoryItemId != null -> { scanHistoryItemId = null; renderApp() }
            route == "diagnose" && showHistory -> showScanHistory(false)
            route == "diagnose" && diagnoseStep > 1 && vm.diagnosisState !is LoadState.Loading -> moveToScanStep(ScanStep.entries[diagnoseStep - 2])
            route == "chat" -> navigate(previousRoute.takeIf { it != "chat" } ?: "home")
            route == "profile" && profileExpanded -> { profileExpanded = false; renderApp() }
            route != "home" -> navigate("home")
            else -> finish()
        }
    }

    private fun startStepTracking() {
        if (Build.VERSION.SDK_INT >= 29 && ContextCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION) != PackageManager.PERMISSION_GRANTED) return
        if (stepStore.prefs.getBoolean("tracking_paused", false)) return
        if ((getSystemService(SENSOR_SERVICE) as SensorManager).getDefaultSensor(Sensor.TYPE_STEP_COUNTER) == null) return
        try { ContextCompat.startForegroundService(this, Intent(this, StepTrackingService::class.java)) }
        catch (_: IllegalStateException) { healthMessage = "Reopen the app to resume step tracking."; updateStepDisplay() }
        catch (_: SecurityException) { healthMessage = "Allow physical activity access to track steps."; updateStepDisplay() }
    }

    private fun beginHealthSync() {
        healthSyncJob?.cancel()
        healthSyncJob = lifecycleScope.launch {
            while (true) {
                try {
                    healthConnected = healthSteps.sync(stepStore)
                    if (healthConnected) healthMessage = null
                } catch (e: CancellationException) { throw e }
                catch (_: SecurityException) { healthConnected = false; stepStore.clearHealth(); healthMessage = "Reconnect Health Connect to read existing steps." }
                catch (_: Exception) { healthMessage = "Couldn't refresh Health Connect. Showing saved steps." }
                updateStepDisplay()
                delay(30_000)
            }
        }
    }

    private fun updateStepDisplay() {
        val currentSteps = stepStore.display()
        val allowed = Build.VERSION.SDK_INT < 29 || ContextCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED
        val available = (getSystemService(SENSOR_SERVICE) as SensorManager).getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null
        val paused = stepStore.prefs.getBoolean("tracking_paused", false)
        val showCount = allowed && available || stepStore.hasHealthTotal() || currentSteps > 0
        if (showCount) stepStore.logToday()
        val goal = stepStore.goal()
        homeActivity = HomeActivitySnapshot(
            steps = if (showCount) currentSteps else null,
            stepGoal = goal,
            stepAction = when {
                !available && !showCount -> "Connect"
                available && !allowed -> "Enable"
                available && paused -> "Resume"
                else -> null
            },
            waterGlasses = waterGlasses(),
        )
        val history = stepStore.history()
        val trackingStatus = healthMessage ?: when {
            paused -> "Phone tracking paused. Saved steps are kept."
            stepStore.hasHealthTotal() && allowed && available -> "Health Connect total with new phone steps."
            stepStore.hasHealthTotal() -> "Today's steps from Health Connect."
            !available -> "No phone step sensor. Connect Health Connect for existing steps."
            !allowed -> "Allow physical activity access to count your steps."
            else -> "Tracking automatically"
        }
        healthActivity = HealthActivitySnapshot(
            activity = homeActivity,
            date = LocalDate.now(),
            stepHistory = history,
            waterHistory = stepStore.waterHistory(),
            trackingStatus = trackingStatus,
            canPause = available && allowed && !paused,
            canConnect = healthSteps.status() != HealthConnectClient.SDK_UNAVAILABLE,
            connected = healthConnected,
        )
    }

    private fun connectHealthSteps() {
        if (healthSteps.status() == HealthConnectClient.SDK_AVAILABLE) lifecycleScope.launch {
            val client = HealthConnectClient.getOrCreate(this@MainActivity)
            try {
                if (client.permissionController.getGrantedPermissions().containsAll(healthSteps.permissions)) beginHealthSync()
                else healthPermission.launch(healthSteps.permissions)
            } catch (_: Exception) {
                healthMessage = "Couldn't open Health Connect. Please try again."
                updateStepDisplay()
            }
        }
        else MaterialAlertDialogBuilder(this).setTitle("Health Connect needed")
            .setMessage("Install or update Health Connect to read steps shared by your other apps and watches.")
            .setNegativeButton("Cancel", null).setPositiveButton("Open Play Store") { _, _ ->
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=com.google.android.apps.healthdata")))
            }.show()
    }

    private fun pauseStepTracking() {
        stepStore.prefs.edit().putBoolean("tracking_paused", true).apply()
        stopService(Intent(this, StepTrackingService::class.java))
        updateStepDisplay()
    }

    private fun showStepGoalDialog() {
        val current = stepStore.goal()
        val options = StepStreaks.presets.map { "%,d steps".format(it) + if (it == current) "   ✓" else "" } +
            (if (current in StepStreaks.presets) "Custom…" else "Custom: %,d steps   ✓".format(current))
        val checked = StepStreaks.presets.indexOf(current).let { if (it < 0) options.lastIndex else it }
        MaterialAlertDialogBuilder(this)
            .setTitle("Daily step goal")
            .setSingleChoiceItems(options.toTypedArray(), checked) { dialog, which ->
                dialog.dismiss()
                if (which < StepStreaks.presets.size) stepStore.setGoal(StepStreaks.presets[which]) else showCustomStepGoalDialog(current)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showCustomStepGoalDialog(current: Int) {
        val field = com.google.android.material.textfield.TextInputEditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            setText(current.toString())
            setSelection(text?.length ?: 0)
        }
        val layout = com.google.android.material.textfield.TextInputLayout(this).apply {
            hint = "Steps per day"
            helperText = "Between ${"%,d".format(StepStreaks.MIN_GOAL)} and ${"%,d".format(StepStreaks.MAX_GOAL)}"
            addView(field)
            setPadding(dp(24), dp(8), dp(24), 0)
        }
        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle("Custom step goal")
            .setView(layout)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save", null)
            .show()
        dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE).setOnClickListener {
            val value = field.text?.toString()?.toIntOrNull()
            if (value == null || value !in StepStreaks.MIN_GOAL..StepStreaks.MAX_GOAL) layout.error = "Enter a number in this range"
            else { stepStore.setGoal(value); dialog.dismiss() }
        }
    }

    private fun waterGlasses(): Int = stepStore.waterGlasses()

    private fun refreshWaterActivity() {
        homeActivity = homeActivity.copy(waterGlasses = waterGlasses())
        healthActivity = healthActivity.copy(activity = homeActivity, date = LocalDate.now(), waterHistory = stepStore.waterHistory())
    }

    private fun changeWater(delta: Int) {
        stepStore.changeWater(delta)
        refreshWaterActivity()
    }

}
