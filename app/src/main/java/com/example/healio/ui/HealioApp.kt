package com.example.healio.ui

import androidx.annotation.StringRes
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.healio.AppContainer
import com.example.healio.R
import com.example.healio.data.AuthState
import com.example.healio.data.KB_AUTO_SYNC_INTERVAL_MS
import com.example.healio.ui.auth.AuthFlow
import com.example.healio.ui.auth.ConsentScreen
import com.example.healio.ui.components.LocalBottomDockClearance
import com.example.healio.ui.components.ScrenaBottomBar
import com.example.healio.ui.components.ScrenaNavTab
import com.example.healio.ui.components.ScrenaStatusBarIcons
import com.example.healio.ui.components.ScrenaTopStatusBlurOverlay
import com.example.healio.ui.theme.ScrenaTheme
import com.example.healio.ui.theme.rememberReducedMotion
import com.example.healio.ui.theme.responsiveContentWidth
import com.example.healio.ui.education.EducationDetailScreen
import com.example.healio.ui.education.EducationListScreen
import com.example.healio.ui.education.EducationViewModel
import com.example.healio.ui.facilities.FacilityEvent
import com.example.healio.ui.facilities.FacilityScreen
import com.example.healio.ui.facilities.FacilityViewModel
import com.example.healio.ui.history.HistoryDetailEvent
import com.example.healio.ui.history.HistoryDetailScreen
import com.example.healio.ui.history.HistoryDetailViewModel
import com.example.healio.ui.history.HistoryListViewModel
import com.example.healio.ui.history.HistoryScreen
import com.example.healio.ui.history.ShareWizardScreen
import com.example.healio.ui.history.ShareWizardViewModel
import com.example.healio.ui.home.HomeScreen
import com.example.healio.ui.home.HomeViewModel
import com.example.healio.ui.notifications.NotificationScreen
import com.example.healio.ui.notifications.NotificationViewModel
import com.example.healio.ui.screening.ScreeningConsentScreen
import com.example.healio.ui.screening.ScreeningScreen
import com.example.healio.ui.screening.ScreeningViewModel
import com.example.healio.ui.settings.AccountScreen
import com.example.healio.ui.settings.ActiveSharesScreen
import com.example.healio.ui.settings.ChangePasswordScreen
import com.example.healio.ui.settings.DeleteAccountScreen
import com.example.healio.ui.settings.EditProfileScreen
import com.example.healio.ui.settings.EmergencyContactScreen
import com.example.healio.ui.settings.NotificationSettingsScreen
import com.example.healio.ui.settings.PolicyPrivacyScreen
import com.example.healio.ui.settings.ProfileViewModel
import com.example.healio.ui.start.InitialDisclaimerScreen
import com.example.healio.ui.start.OnboardingScreen
import com.example.healio.ui.start.SplashScreen
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private data class TabSpec(
    val route: String,
    @param:StringRes val labelRes: Int,
    val iconOutlined: ImageVector,
    val iconActive: ImageVector,
)

/** 5 tab utama sesuai K14 & PRD: Beranda, Riwayat, Faskes, Edukasi, Profil. */
private val TABS = listOf(
    TabSpec("home", R.string.nav_home, Icons.Outlined.Home, Icons.Filled.Home),
    TabSpec("history", R.string.nav_history, Icons.Outlined.History, Icons.Filled.History),
    TabSpec("facilities", R.string.nav_facilities, Icons.Outlined.LocationOn, Icons.Filled.LocationOn),
    TabSpec("education", R.string.nav_education, Icons.AutoMirrored.Outlined.MenuBook, Icons.AutoMirrored.Filled.MenuBook),
    TabSpec("profile", R.string.nav_profile, Icons.Outlined.Person, Icons.Filled.Person),
)

private val ROOT_TAB_ROUTES = setOf("home", "history", "facilities", "education", "profile")

/**
 * Alur pasien sesuai diagram:
 * S1 Splash (cek koneksi + Secure Storage) → sesi valid? S3 Beranda : (pertama kali? Onboarding → Disclaimer) → S2 Masuk/Daftar.
 */
@Composable
fun HealioApp(container: AppContainer, openSessionId: Long?) {
    var booted by rememberSaveable { mutableStateOf(false) }
    var bootOnline by rememberSaveable { mutableStateOf(true) }
    val auth by container.auth.state.collectAsStateWithLifecycle(initialValue = null)
    val settings by container.settings.settings.collectAsStateWithLifecycle(initialValue = null)
    val scope = rememberCoroutineScope()
    val state = auth
    val ready = booted && state is AuthState.SignedIn && state.session.user.disclaimerDisetujui

    Box(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        val prefs = settings
        when {
            !booted -> SplashScreen(container) { _, online ->
                bootOnline = online
                booted = true
            }
            state == null || prefs == null ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            state is AuthState.SignedIn ->
                if (!state.session.user.disclaimerDisetujui) {
                    Box(Modifier.responsiveContentWidth().fillMaxHeight()) {
                        ConsentScreen(container, state.session.user.nama)
                    }
                } else {
                    MainScaffold(container, state.session.user.nama, openSessionId)
                }
            !prefs.onboardingDone -> Box(Modifier.responsiveContentWidth().fillMaxHeight()) {
                OnboardingScreen(onFinish = { scope.launch { container.settings.completeOnboarding() } })
            }
            prefs.initialDisclaimerAt == null -> Box(Modifier.responsiveContentWidth().fillMaxHeight()) {
                InitialDisclaimerScreen(container, onAccept = { scope.launch { container.settings.acceptInitialDisclaimer() } })
            }
            else -> Box(Modifier.responsiveContentWidth().fillMaxHeight()) {
                AuthFlow(container, (state as AuthState.SignedOut).message, offline = !bootOnline)
            }
        }
    }
}

@Composable
private fun MainScaffold(container: AppContainer, userName: String, openSessionId: Long?) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route
    val showBottomBar = route == null || route in ROOT_TAB_ROUTES

    val educationVm: EducationViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                EducationViewModel(
                    homeRepository = container.home,
                    loadKnowledgeBase = { container.knowledgeBase.current() },
                    knowledgeBaseFlow = container.knowledgeBase.knowledgeBaseFlow,
                )
            }
        }
    )
    val facilityVm: FacilityViewModel = viewModel(
        factory = viewModelFactory {
            initializer { FacilityViewModel(container.locationGateway) }
        }
    )
    val profileVm: ProfileViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                ProfileViewModel(
                    repository = container.profile,
                    networkMonitor = container.networkMonitor,
                    onCancelLocalReminders = { container.reminders.cancelAll() },
                )
            }
        }
    )
    val settings by container.settings.settings.collectAsStateWithLifecycle(initialValue = null)
    val scope = rememberCoroutineScope()

    // Sinkronkan KB berkala bila terakhir sinkron > 6 jam (Beranda sendiri juga menyinkronkan bila versi_kb naik).
    LaunchedEffect(Unit) {
        val last = container.settings.settings.first().lastSyncAt ?: 0L
        if (System.currentTimeMillis() - last > KB_AUTO_SYNC_INTERVAL_MS) container.syncKnowledgeBase()
    }

    LaunchedEffect(openSessionId) {
        if (openSessionId != null && openSessionId > 0) nav.navigate("history/$openSessionId")
    }

    val reducedMotion = rememberReducedMotion()
    val motion = ScrenaTheme.motion
    val navTabs = TABS.map { spec ->
        ScrenaNavTab(
            route = spec.route,
            label = stringResource(spec.labelRes),
            iconOutlined = spec.iconOutlined,
            iconActive = spec.iconActive,
        )
    }

    val openFacilitiesFromScreening: (String?) -> Unit = { triageCode ->
        facilityVm.onEvent(FacilityEvent.SetTriageHint(triageCode))
        nav.returnToHome()
        nav.navigateTab("facilities")
    }

    val backdropLayer = rememberGraphicsLayer()
    var hostOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    val bottomDockClearance = if (showBottomBar) 115.dp else 0.dp

    // Konten mengalir full-bleed di belakang kapsul Liquid Glass bawah dan top status bar blur
    // agar tidak pernah terpotong kasar saat di-scroll.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        CompositionLocalProvider(LocalBottomDockClearance provides bottomDockClearance) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .onGloballyPositioned { coords -> hostOriginInRoot = coords.positionInRoot() }
                    .drawWithContent {
                        backdropLayer.record {
                            this@drawWithContent.drawContent()
                        }
                        drawLayer(backdropLayer)
                    },
                contentAlignment = Alignment.TopCenter,
            ) {
                NavHost(
                navController = nav,
                startDestination = "home",
                enterTransition = {
                    if (reducedMotion) EnterTransition.None
                    else fadeIn(motion.standardTween(false)) +
                        slideInHorizontally(motion.standardTween(false)) { it / 16 }
                },
                exitTransition = {
                    if (reducedMotion) ExitTransition.None
                    else fadeOut(motion.fastTween(false))
                },
                popEnterTransition = {
                    if (reducedMotion) EnterTransition.None
                    else fadeIn(motion.standardTween(false)) +
                        slideInHorizontally(motion.standardTween(false)) { -it / 18 }
                },
                popExitTransition = {
                    if (reducedMotion) ExitTransition.None
                    else fadeOut(motion.fastTween(false)) +
                        slideOutHorizontally(motion.fastTween(false)) { it / 16 }
                },
                modifier = Modifier.responsiveContentWidth().fillMaxHeight(),
            ) {
            composable("home") {
                val vm: HomeViewModel = viewModel(
                    factory = viewModelFactory {
                        initializer {
                            HomeViewModel(
                                initialUserName = userName,
                                homeRepository = container.home,
                                networkMonitor = container.networkMonitor,
                            )
                        }
                    }
                )
                LaunchedEffect(userName) { vm.updateUserName(userName) }
                HomeScreen(
                    vm = vm,
                    onNavigateToConsent = { nav.navigate("screening/consent") },
                    onNavigateToResumeDraft = { draftId -> nav.navigate("screening/resume/$draftId") },
                    onNavigateToSessionDetail = { id -> nav.navigate("history/$id") },
                    onNavigateToEducationDetail = { code -> nav.navigate("education/$code") },
                    onNavigateToNotifications = { nav.navigate("notifications") },
                    onOpenFacilities = {
                        facilityVm.onEvent(FacilityEvent.SetTriageHint(null))
                        nav.navigateTab("facilities")
                    },
                    onOpenEducationTab = { nav.navigateTab("education") },
                    onOpenHistoryTab = { nav.navigateTab("history") },
                )
            }

            composable("notifications") {
                val vm: NotificationViewModel = viewModel(
                    factory = viewModelFactory { initializer { NotificationViewModel(container.home) } }
                )
                NotificationScreen(
                    vm = vm,
                    onBack = { nav.popBackStack() },
                    onOpenSessionDetail = { id -> nav.navigate("history/$id") },
                    onOpenScreening = { nav.navigate("screening/consent") },
                )
            }

            composable("screening/consent") {
                var disclaimer by remember { mutableStateOf<String?>(null) }
                LaunchedEffect(Unit) {
                    disclaimer = runCatching { container.knowledgeBase.current().disclaimer }.getOrNull()
                }
                ScreeningConsentScreen(
                    disclaimer = disclaimer,
                    onAgree = {
                        nav.navigate("screening") {
                            popUpTo("screening/consent") { inclusive = true }
                        }
                    },
                    onDecline = { nav.returnToHome() },
                )
            }

            composable("screening") {
                val vm: ScreeningViewModel = viewModel(
                    factory = viewModelFactory {
                        initializer {
                            ScreeningViewModel(
                                loadKnowledgeBase = { container.knowledgeBase.current() },
                                loadSelfProfile = { container.loadSelfSubjectProfile() },
                                sessionStore = container.screeningStore,
                                resumeDraftId = null,
                                onSyncKnowledgeBase = { container.syncKnowledgeBase() },
                                savedStateHandle = createSavedStateHandle(),
                            )
                        }
                    }
                )
                ScreeningScreen(
                    vm = vm,
                    emergencyContactName = settings?.emergencyContactName,
                    emergencyContactPhone = settings?.emergencyContactPhone,
                    onSaveEmergencyContact = { name, phone ->
                        scope.launch { container.settings.setEmergencyContact(name, phone) }
                    },
                    onOpenSaved = { id ->
                        nav.navigate("share/$id") {
                            popUpTo("home") { saveState = false }
                        }
                    },
                    onOpenFacilities = openFacilitiesFromScreening,
                    onExit = { nav.returnToHome() },
                )
            }

            composable(
                "screening/resume/{draftId}",
                arguments = listOf(navArgument("draftId") { type = NavType.StringType }),
            ) { entry ->
                val draftId = entry.arguments?.getString("draftId")
                val vm: ScreeningViewModel = viewModel(
                    factory = viewModelFactory {
                        initializer {
                            ScreeningViewModel(
                                loadKnowledgeBase = { container.knowledgeBase.current() },
                                loadSelfProfile = { container.loadSelfSubjectProfile() },
                                sessionStore = container.screeningStore,
                                resumeDraftId = draftId,
                                onSyncKnowledgeBase = { container.syncKnowledgeBase() },
                                savedStateHandle = createSavedStateHandle(),
                            )
                        }
                    }
                )
                ScreeningScreen(
                    vm = vm,
                    emergencyContactName = settings?.emergencyContactName,
                    emergencyContactPhone = settings?.emergencyContactPhone,
                    onSaveEmergencyContact = { name, phone ->
                        scope.launch { container.settings.setEmergencyContact(name, phone) }
                    },
                    onOpenSaved = { id ->
                        nav.navigate("share/$id") {
                            popUpTo("home") { saveState = false }
                        }
                    },
                    onOpenFacilities = openFacilitiesFromScreening,
                    onExit = { nav.returnToHome() },
                )
            }

            composable("history") {
                val vm: HistoryListViewModel = viewModel(
                    factory = viewModelFactory {
                        initializer { HistoryListViewModel(container.history, container.networkMonitor) }
                    }
                )
                HistoryScreen(
                    vm = vm,
                    onOpen = { nav.navigate("history/$it") },
                    onOpenLocal = { localId -> nav.navigate("history/local/$localId") },
                    onNewScreening = { nav.navigate("screening/consent") },
                )
            }

            composable(
                "history/local/{localId}",
                arguments = listOf(navArgument("localId") { type = NavType.StringType }),
            ) { entry ->
                val localId = entry.arguments?.getString("localId").orEmpty()
                val vm: HistoryDetailViewModel = viewModel(
                    key = "history_local_$localId",
                    factory = viewModelFactory {
                        initializer {
                            HistoryDetailViewModel(
                                sessionId = 0L,
                                repository = container.history,
                                loadKnowledgeBase = { container.knowledgeBase.current() },
                                localId = localId,
                            )
                        }
                    }
                )
                HistoryDetailScreen(
                    vm = vm,
                    onBack = { nav.popBackStack() },
                    onOpenShareWizard = {},
                    onDeleted = { nav.popBackStack() },
                )
            }

            composable(
                "history/{id}",
                arguments = listOf(navArgument("id") { type = NavType.LongType }),
            ) { entry ->
                val sessionId = entry.arguments?.getLong("id") ?: 0L
                val vm: HistoryDetailViewModel = viewModel(
                    key = "history_detail_$sessionId",
                    factory = viewModelFactory {
                        initializer {
                            HistoryDetailViewModel(
                                sessionId = sessionId,
                                repository = container.history,
                                loadKnowledgeBase = { container.knowledgeBase.current() },
                            )
                        }
                    }
                )
                val sharedFlag = entry.savedStateHandle.getStateFlow("share_updated", false).collectAsStateWithLifecycle()
                LaunchedEffect(sharedFlag.value) {
                    if (sharedFlag.value) {
                        entry.savedStateHandle["share_updated"] = false
                        vm.onEvent(HistoryDetailEvent.Reload)
                    }
                }
                HistoryDetailScreen(
                    vm = vm,
                    onBack = { nav.popBackStack() },
                    onOpenShareWizard = { nav.navigate("share/$sessionId") },
                    onDeleted = { nav.popBackStack() },
                )
            }

            composable(
                "share/{sessionId}",
                arguments = listOf(navArgument("sessionId") { type = NavType.LongType }),
            ) { entry ->
                val sessionId = entry.arguments?.getLong("sessionId") ?: 0L
                val vm: ShareWizardViewModel = viewModel(
                    key = "share_wizard_$sessionId",
                    factory = viewModelFactory {
                        initializer {
                            ShareWizardViewModel(
                                sessionId = sessionId,
                                repository = container.history,
                                networkMonitor = container.networkMonitor,
                            )
                        }
                    }
                )
                var kb by remember { mutableStateOf<com.example.healio.domain.model.KnowledgeBase?>(null) }
                LaunchedEffect(Unit) {
                    kb = runCatching { container.knowledgeBase.current() }.getOrNull()
                }
                ShareWizardScreen(
                    vm = vm,
                    kb = kb,
                    onCancel = { nav.popBackStack() },
                    onCompleted = {
                        nav.previousBackStackEntry?.savedStateHandle?.set("share_updated", true)
                        if (!nav.popBackStack("history/$sessionId", inclusive = false)) {
                            nav.navigate("history/$sessionId") {
                                popUpTo("share/$sessionId") { inclusive = true }
                            }
                        }
                    },
                )
            }

            composable("facilities") {
                FacilityScreen(
                    vm = facilityVm,
                    mapTileLoader = container.mapTileLoader,
                )
            }

            composable("education") {
                EducationListScreen(
                    vm = educationVm,
                    onOpenDetail = { code -> nav.navigate("education/$code") },
                )
            }

            composable(
                "education/{diseaseCode}",
                arguments = listOf(navArgument("diseaseCode") { type = NavType.StringType }),
            ) { entry ->
                val code = entry.arguments?.getString("diseaseCode").orEmpty()
                EducationDetailScreen(
                    vm = educationVm,
                    diseaseCode = code,
                    onBack = { nav.popBackStack() },
                    onStartScreening = { nav.navigate("screening/consent") },
                )
            }

            composable("profile") {
                AccountScreen(
                    container = container,
                    vm = profileVm,
                    onOpenEditProfile = { nav.navigate("profile/edit") },
                    onOpenNotificationSettings = { nav.navigate("settings/notifications") },
                    onOpenChangePassword = { nav.navigate("settings/password") },
                    onOpenEmergencyContact = { nav.navigate("settings/emergency_contact") },
                    onOpenActiveShares = { nav.navigate("privacy/shares") },
                    onOpenPolicy = { nav.navigate("privacy/policy") },
                    onOpenDeleteAccount = { nav.navigate("privacy/delete_account") },
                )
            }

            composable("profile/edit") {
                EditProfileScreen(container = container, vm = profileVm, onBack = { nav.popBackStack() })
            }

            composable("settings/notifications") {
                NotificationSettingsScreen(container = container, vm = profileVm, onBack = { nav.popBackStack() })
            }

            composable("settings/password") {
                ChangePasswordScreen(vm = profileVm, onBack = { nav.popBackStack() })
            }

            composable("settings/emergency_contact") {
                EmergencyContactScreen(container = container, onBack = { nav.popBackStack() })
            }

            composable("privacy/shares") {
                ActiveSharesScreen(vm = profileVm, onBack = { nav.popBackStack() })
            }

            composable("privacy/policy") {
                PolicyPrivacyScreen(container = container, onBack = { nav.popBackStack() })
            }

            composable("privacy/delete_account") {
                DeleteAccountScreen(vm = profileVm, onBack = { nav.popBackStack() })
            }
                }
            }
        }

        val lightSurfaceRoots = setOf("history", "facilities", "education")
        if (route in lightSurfaceRoots) {
            ScrenaStatusBarIcons(lightIcons = ScrenaTheme.colors.isDark)
            ScrenaTopStatusBlurOverlay(
                backdropLayer = backdropLayer,
                backdropOriginInRoot = hostOriginInRoot,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }

        if (showBottomBar) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .responsiveContentWidth(),
            ) {
                ScrenaBottomBar(
                    tabs = navTabs,
                    currentRoute = route ?: "home",
                    onSelect = { target -> nav.navigateTab(target) },
                    backdropLayer = backdropLayer,
                    backdropOriginInRoot = hostOriginInRoot,
                )
            }
        }
    }
}

private fun NavHostController.navigateTab(route: String) = navigate(route) {
    popUpTo("home") { saveState = true }
    launchSingleTop = true
    restoreState = true
}

/**
 * Keluar bersih dari alur skrining/consent menuju Beranda tanpa saveState/restoreState
 * agar backstack skrining dibersihkan tuntas dan tidak memicu bug Navigation Compose.
 */
private fun NavHostController.returnToHome() {
    val popped = popBackStack("home", inclusive = false)
    if (!popped) {
        navigate("home") {
            popUpTo(graph.startDestinationId) {
                inclusive = false
                saveState = false
            }
            launchSingleTop = true
            restoreState = false
        }
    }
}
