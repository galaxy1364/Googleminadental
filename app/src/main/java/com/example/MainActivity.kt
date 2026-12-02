package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.ClinicRepository
import com.example.firebase.configureAppCheck
import com.example.model.AppModule
import com.example.model.DockTab
import com.example.model.Patient
import com.example.ui.auth.MinaAuthScreen
import com.example.ui.auth.performSignOut
import com.example.ui.screens.*
import com.example.ui.theme.MinaDentalTheme
import com.example.viewmodel.AiViewModel
import com.example.viewmodel.ClinicViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Step 1: Configure Firebase App Check with launch intent before any UI, ViewModel, or Firebase call
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            MinaDentalTheme {
                MinaDentalRoot()
            }
        }
    }
}

@Composable
private fun MinaDentalRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        MinaAuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        val uid = currentUser!!.uid
        val email = currentUser!!.email.orEmpty()
        key(uid) {
            MinaClinicShell(
                currentUserId = uid,
                userEmail = email
            )
        }
    }
}

@Composable
private fun MinaClinicShell(
    currentUserId: String,
    userEmail: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val clinicViewModel: ClinicViewModel = viewModel(
        key = "clinic_$currentUserId",
        factory = viewModelFactory {
            initializer {
                ClinicViewModel(
                    repository = ClinicRepository(context.applicationContext),
                    userEmail = userEmail
                )
            }
        }
    )
    val aiViewModel: AiViewModel = viewModel(key = "ai_$currentUserId")

    var selectedTab by remember { mutableStateOf(DockTab.HOME) }
    var activeModule by remember { mutableStateOf<AppModule?>(null) }
    var settingsInitialTab by remember { mutableIntStateOf(0) }
    var showNotificationDrawer by remember { mutableStateOf(false) }
    var showAccountSheet by remember { mutableStateOf(false) }

    // Smart Caller Lookup handoff into Appointments
    var callerPhonePrefill by remember { mutableStateOf("") }
    var callerPatientPrefill by remember { mutableStateOf<Patient?>(null) }

    val alerts by clinicViewModel.smartAlerts.collectAsState()
    val activeStaff by clinicViewModel.activeStaff.collectAsState()
    val staffList by clinicViewModel.staff.collectAsState()
    val feedback by clinicViewModel.feedbackMessage.collectAsState()
    val errorBanner by clinicViewModel.errorBanner.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(feedback) {
        if (!feedback.isNullOrBlank()) {
            snackbarHostState.showSnackbar(feedback!!)
            clinicViewModel.clearFeedback()
        }
    }

    LaunchedEffect(errorBanner) {
        if (!errorBanner.isNullOrBlank()) {
            snackbarHostState.showSnackbar(errorBanner!!)
            clinicViewModel.clearError()
        }
    }

    fun navigateToModule(module: AppModule) {
        when (module) {
            AppModule.DASHBOARD -> {
                activeModule = null
                selectedTab = DockTab.HOME
            }
            AppModule.CALENDAR -> {
                activeModule = null
                selectedTab = DockTab.CALENDAR
            }
            AppModule.PATIENTS -> {
                activeModule = null
                selectedTab = DockTab.PATIENTS
            }
            AppModule.FINANCIALS -> {
                activeModule = null
                selectedTab = DockTab.FINANCIALS
            }
            AppModule.MORE -> {
                activeModule = null
                selectedTab = DockTab.MORE
            }
            else -> {
                activeModule = module
            }
        }
    }

    // Proper BackHandler for secondary modules, drawer, and non-home tabs
    BackHandler(enabled = showNotificationDrawer || activeModule != null || selectedTab != DockTab.HOME) {
        when {
            showNotificationDrawer -> showNotificationDrawer = false
            activeModule != null -> activeModule = null
            selectedTab != DockTab.HOME -> selectedTab = DockTab.HOME
        }
    }

    Scaffold(
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(bottom = 86.dp)
            )
        }
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            // Active Screen Content with iOS-style spring push/pop & tab cross-fade
            val navTarget: Pair<DockTab, AppModule?> = selectedTab to activeModule
            AnimatedContent(
                targetState = navTarget,
                transitionSpec = {
                    val openingSubModule = targetState.second != null && initialState.second == null
                    val closingSubModule = targetState.second == null && initialState.second != null
                    when {
                        openingSubModule -> {
                            (slideInHorizontally(
                                animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f),
                                initialOffsetX = { -it / 3 }
                            ) + fadeIn(spring(stiffness = 500f))) togetherWith
                                (scaleOut(targetScale = 0.96f) + fadeOut())
                        }
                        closingSubModule -> {
                            (scaleIn(initialScale = 0.96f) + fadeIn()) togetherWith
                                (slideOutHorizontally(
                                    animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f),
                                    targetOffsetX = { -it / 3 }
                                ) + fadeOut())
                        }
                        else -> {
                            (fadeIn(spring(stiffness = 460f)) + scaleIn(initialScale = 0.985f)) togetherWith
                                fadeOut(spring(stiffness = 460f))
                        }
                    }
                },
                label = "ios_clinic_nav"
            ) { (tab, mod) ->
                if (mod != null) {
                    when (mod) {
                        AppModule.APPOINTMENTS -> AppointmentsScreen(
                            viewModel = clinicViewModel,
                            prefillPhone = callerPhonePrefill,
                            prefillPatient = callerPatientPrefill,
                            onConsumedPrefill = {
                                callerPhonePrefill = ""
                                callerPatientPrefill = null
                            },
                            onBack = { activeModule = null }
                        )
                        AppModule.TREATMENTS -> TreatmentsScreen(
                            viewModel = clinicViewModel,
                            onBack = { activeModule = null }
                        )
                        AppModule.QBANK -> QBankTemplatesScreen(
                            viewModel = clinicViewModel,
                            onBack = { activeModule = null },
                            onOpenPatients = { navigateToModule(AppModule.PATIENTS) }
                        )
                        AppModule.LAB -> LabScreen(
                            viewModel = clinicViewModel,
                            onBack = { activeModule = null }
                        )
                        AppModule.IMPLANTS -> ImplantScreen(
                            viewModel = clinicViewModel,
                            onBack = { activeModule = null }
                        )
                        AppModule.REMINDERS -> RemindersScreen(
                            viewModel = clinicViewModel,
                            onBack = { activeModule = null }
                        )
                        AppModule.INVENTORY -> InventoryScreen(
                            viewModel = clinicViewModel,
                            onBack = { activeModule = null }
                        )
                        AppModule.MESSAGES -> MessagesAndMarketingScreen(
                            module = AppModule.MESSAGES,
                            viewModel = clinicViewModel,
                            onBack = { activeModule = null }
                        )
                        AppModule.MARKETING -> MessagesAndMarketingScreen(
                            module = AppModule.MARKETING,
                            viewModel = clinicViewModel,
                            onBack = { activeModule = null }
                        )
                        AppModule.AI_ASSISTANT -> AiAssistantScreen(
                            clinicViewModel = clinicViewModel,
                            aiViewModel = aiViewModel,
                            onBack = { activeModule = null }
                        )
                        AppModule.SETTINGS -> SettingsScreen(
                            viewModel = clinicViewModel,
                            initialSectionIndex = settingsInitialTab,
                            onBack = {
                                settingsInitialTab = 0
                                activeModule = null
                            }
                        )
                        else -> activeModule = null
                    }
                } else {
                    when (tab) {
                        DockTab.HOME -> DashboardScreen(
                            viewModel = clinicViewModel,
                            onOpenModule = { navigateToModule(it) },
                            onOpenNotifications = { showNotificationDrawer = true },
                            onOpenAccountSheet = { showAccountSheet = true },
                            onQuickCallAppointment = { phone, existing ->
                                callerPhonePrefill = phone
                                callerPatientPrefill = existing
                                activeModule = AppModule.APPOINTMENTS
                            }
                        )
                        DockTab.CALENDAR -> PersianCalendarScreen(
                            viewModel = clinicViewModel,
                            onOpenModule = { navigateToModule(it) }
                        )
                        DockTab.PATIENTS -> PatientsScreen(
                            viewModel = clinicViewModel,
                            onJumpToModule = { navigateToModule(it) }
                        )
                        DockTab.FINANCIALS -> FinancialsScreen(
                            viewModel = clinicViewModel
                        )
                        DockTab.MORE -> MoreModulesScreen(
                            viewModel = clinicViewModel,
                            onOpenModule = { navigateToModule(it) }
                        )
                    }
                }
            }

            // Floating Tactile QBank Bottom Dock
            QBankBottomDock(
                selectedTab = selectedTab,
                onSelectTab = { tab ->
                    activeModule = null
                    selectedTab = tab
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )

            // Side-Sliding Smart Notification Drawer
            NotificationSideDrawer(
                visible = showNotificationDrawer,
                alerts = alerts,
                onDismiss = { showNotificationDrawer = false },
                onSelectAlert = { target -> navigateToModule(target) }
            )
        }
    }

    if (showAccountSheet) {
        UserAccountSheet(
            userEmail = userEmail,
            activeStaff = activeStaff,
            staffList = staffList,
            onSwitchStaff = { clinicViewModel.switchActiveStaff(it) },
            onOpenStaffSettings = {
                settingsInitialTab = 1
                activeModule = AppModule.SETTINGS
            },
            onSignOut = {
                performSignOut(
                    credentialManager = credentialManager,
                    scope = scope
                )
            },
            onDismiss = { showAccountSheet = false }
        )
    }
}
