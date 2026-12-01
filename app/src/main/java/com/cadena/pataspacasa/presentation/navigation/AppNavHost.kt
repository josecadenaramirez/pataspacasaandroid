package com.cadena.pataspacasa.presentation.navigation

import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.navigation.NavDestination.Companion.hasRoute
import com.cadena.pataspacasa.presentation.common.BlockingLoadingHost
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.cadena.pataspacasa.presentation.auth.ForgotPasswordScreen
import com.cadena.pataspacasa.presentation.auth.LoginScreen
import com.cadena.pataspacasa.presentation.auth.RegisterScreen
import com.cadena.pataspacasa.presentation.auth.SplashScreen
import com.cadena.pataspacasa.presentation.emailverification.EmailVerificationScreen
import com.cadena.pataspacasa.presentation.home.HomeScreen
import com.cadena.pataspacasa.presentation.pet.AddPetScreen
import com.cadena.pataspacasa.presentation.pet.EditPetScreen
import com.cadena.pataspacasa.presentation.pet.LinkTagScreen
import com.cadena.pataspacasa.presentation.pet.PetDetailScreen
import com.cadena.pataspacasa.presentation.pet.lostmode.LostModeScreen
import com.cadena.pataspacasa.presentation.pet.lostmode.LostPetScanDetailScreen
import com.cadena.pataspacasa.presentation.pet.lostmode.LostPetScanHistoryScreen
import com.cadena.pataspacasa.presentation.user.ChangePasswordScreen
import com.cadena.pataspacasa.presentation.user.ProfileScreen
import androidx.hilt.navigation.compose.hiltViewModel
import com.cadena.pataspacasa.domain.repository.SessionState

@Composable
fun AppNavHost(
    navController: NavHostController = rememberNavController(),
    startDestination: Any = SplashRoute,
    pendingLaunchIntent: LaunchIntent? = null,
    onLaunchIntentConsumed: () -> Unit = {},
    onHomeReady: () -> Unit = {}
) {
    val sessionViewModel: SessionViewModel = hiltViewModel()
    val latestPendingIntent by rememberUpdatedState(pendingLaunchIntent)
    val latestHomeReady by rememberUpdatedState(onHomeReady)
    val sessionState by sessionViewModel.state.collectAsStateWithLifecycle()
    var authenticatedUserId by rememberSaveable { mutableStateOf<String?>(null) }
    var checkVerificationAfterLogin by rememberSaveable { mutableStateOf(false) }
    var registrationSucceeded by rememberSaveable { mutableStateOf(false) }
    var verificationEmailHint by remember { mutableStateOf<String?>(null) }
    var unverifiedEmail by remember { mutableStateOf<String?>(null) }
    val currentEntry by navController.currentBackStackEntryAsState()
    val currentDestination = currentEntry?.destination
    val onHome = currentDestination?.hasRoute<HomeRoute>() == true
    val onSplash = currentDestination?.hasRoute<SplashRoute>() == true
    val onPublicRoute = onSplash || currentDestination?.hasRoute<LoginRoute>() == true ||
        currentDestination?.hasRoute<RegisterRoute>() == true ||
        currentDestination?.hasRoute<ForgotPasswordRoute>() == true
    val onVerification = currentDestination?.hasRoute<EmailVerificationRoute>() == true

    fun openHome() {
        navController.navigate(HomeRoute) {
            popUpTo(navController.graph.id) { inclusive = true }
            launchSingleTop = true
        }
    }

    LaunchedEffect(sessionState, currentDestination) {
        if (currentDestination == null) return@LaunchedEffect
        when (val session = sessionState) {
            is SessionState.Authenticated -> {
                val changedUser = authenticatedUserId?.let { it != session.user.id } == true
                authenticatedUserId = session.user.id
                if (changedUser) {
                    onLaunchIntentConsumed()
                    checkVerificationAfterLogin = false
                    unverifiedEmail = null
                    verificationEmailHint = null
                    registrationSucceeded = false
                }
                if (onSplash || changedUser) openHome()
            }
            SessionState.Unauthenticated -> {
                if (authenticatedUserId != null) onLaunchIntentConsumed()
                authenticatedUserId = null
                checkVerificationAfterLogin = false
                unverifiedEmail = null
                verificationEmailHint = null
                registrationSucceeded = false
                if (onSplash || !onPublicRoute) {
                    navController.navigate(LoginRoute) {
                        popUpTo(navController.graph.id) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
            null -> Unit
        }
    }

    LaunchedEffect(pendingLaunchIntent, currentEntry, sessionState) {
        val pending = pendingLaunchIntent ?: return@LaunchedEffect
        val session = sessionState as? SessionState.Authenticated ?: return@LaunchedEffect
        if (currentDestination == null || onPublicRoute || onVerification ||
            authenticatedUserId != session.user.id) return@LaunchedEffect

        val route: Any = when (pending) {
            is LaunchIntent.LinkTag -> LinkTagRoute(pending.tagCode)
            is LaunchIntent.LostPetScan -> LostPetScanDetailRoute(pending.eventId, pending.petId)
            is LaunchIntent.PetDetail -> PetDetailRoute(pending.petId)
            LaunchIntent.Profile -> ProfileRoute
        }
        val existing = runCatching { navController.getBackStackEntry(route) }.getOrNull()
        when {
            existing == null -> navController.navigate(route)
            existing != currentEntry -> navController.popBackStack(route, inclusive = false)
        }
        onLaunchIntentConsumed()
    }

    val sessionUserId = (sessionState as? SessionState.Authenticated)?.user?.id
    LaunchedEffect(checkVerificationAfterLogin, sessionUserId) {
        if (checkVerificationAfterLogin && sessionUserId != null) {
            if (navController.currentDestination?.hasRoute<LoginRoute>() == true) openHome()
            unverifiedEmail = sessionViewModel.unverifiedEmail()
            checkVerificationAfterLogin = false
        }
    }

    LaunchedEffect(registrationSucceeded, sessionUserId) {
        if (registrationSucceeded && sessionUserId != null) {
            registrationSucceeded = false
            navController.navigate(EmailVerificationRoute(canSkip = false)) {
                popUpTo(navController.graph.id) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    LaunchedEffect(unverifiedEmail, onHome, pendingLaunchIntent) {
        if (unverifiedEmail != null && onHome && pendingLaunchIntent == null) {
            verificationEmailHint = unverifiedEmail
            unverifiedEmail = null
            navController.navigate(EmailVerificationRoute(canSkip = true, returnToPrevious = true)) {
                launchSingleTop = true
            }
        }
    }

    BlockingLoadingHost(activeOwner = currentEntry.takeIf { sessionState != SessionState.Unauthenticated || onPublicRoute }) {
        NavHost(
            navController = navController,
            startDestination = startDestination,
            enterTransition = { fadeIn(tween(200)) },
            exitTransition = {
                if (targetState.destination.hasRoute<LoginRoute>()) ExitTransition.None
                else fadeOut(tween(150))
            },
            popEnterTransition = { fadeIn(tween(180)) },
            popExitTransition = { fadeOut(tween(140)) }
        ) {
            composable<SplashRoute> { SplashScreen() }

            composable<LoginRoute> {
                LoginScreen(
                    onLoginSuccess = { checkVerificationAfterLogin = true },
                    onNavigateToRegister = { navController.navigate(RegisterRoute) { launchSingleTop = true } },
                    onNavigateToForgotPassword = { email ->
                        navController.navigate(ForgotPasswordRoute(email)) { launchSingleTop = true }
                    }
                )
            }

            composable<RegisterRoute> {
                RegisterScreen(
                    onRegisterSuccess = { registrationSucceeded = true },
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable<ForgotPasswordRoute> { backStackEntry ->
                val route = backStackEntry.toRoute<ForgotPasswordRoute>()
                ForgotPasswordScreen(
                    initialEmail = route.email ?: "",
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable<EmailVerificationRoute> { backStackEntry ->
                val route = backStackEntry.toRoute<EmailVerificationRoute>()
                fun finishVerification() {
                    verificationEmailHint = null
                    if (route.returnToPrevious) navController.popBackStack() else openHome()
                }
                val initialEmail = verificationEmailHint
                DisposableEffect(backStackEntry) {
                    onDispose { if (initialEmail != null) verificationEmailHint = null }
                }
                EmailVerificationScreen(
                    canSkip = route.canSkip,
                    initialUnverifiedEmail = initialEmail,
                    onVerified = ::finishVerification,
                    onSkip = ::finishVerification
                )
            }

            composable<HomeRoute> {
                val canRequestNotifications = latestPendingIntent == null &&
                    !checkVerificationAfterLogin && unverifiedEmail == null && verificationEmailHint == null
                LifecycleResumeEffect(canRequestNotifications) {
                    if (canRequestNotifications) latestHomeReady()
                    onPauseOrDispose {}
                }
                HomeScreen(
                    onNavigateToPetDetail = { petId -> navController.navigate(PetDetailRoute(petId)) { launchSingleTop = true } },
                    onNavigateToAddPet = { navController.navigate(AddPetRoute) { launchSingleTop = true } },
                    onNavigateToProfile = { navController.navigate(ProfileRoute) { launchSingleTop = true } }
                )
            }

            composable<PetDetailRoute> { backStackEntry ->
                val route = backStackEntry.toRoute<PetDetailRoute>()
                PetDetailScreen(
                    petId = route.petId,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToEditPet = { petId -> navController.navigate(EditPetRoute(petId)) { launchSingleTop = true } },
                    onNavigateToLostMode = { petId -> navController.navigate(LostModeRoute(petId)) { launchSingleTop = true } },
                    onNavigateToLinkTag = { tagCode -> navController.navigate(LinkTagRoute(tagCode)) { launchSingleTop = true } },
                    onNavigateToScanHistory = { petId, petName ->
                        navController.navigate(LostPetScanHistoryRoute(petId, petName)) { launchSingleTop = true }
                    }
                )
            }

            composable<EditPetRoute> { backStackEntry ->
                val route = backStackEntry.toRoute<EditPetRoute>()
                EditPetScreen(
                    petId = route.petId,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable<AddPetRoute> {
                AddPetScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToPetDetail = { petId ->
                        navController.navigate(PetDetailRoute(petId)) {
                            popUpTo(AddPetRoute) { inclusive = true }
                        }
                    }
                )
            }

            composable<LinkTagRoute> { backStackEntry ->
                val route = backStackEntry.toRoute<LinkTagRoute>()
                LinkTagScreen(
                    initialTagCode = route.tagCode,
                    onNavigateBack = { navController.popBackStack() },
                    onClaimSuccess = {
                        if (!navController.popBackStack(HomeRoute, inclusive = false)) openHome()
                    }
                )
            }

            composable<LostModeRoute> { backStackEntry ->
                val route = backStackEntry.toRoute<LostModeRoute>()
                LostModeScreen(
                    petId = route.petId,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable<LostPetScanDetailRoute> { backStackEntry ->
                val route = backStackEntry.toRoute<LostPetScanDetailRoute>()
                LostPetScanDetailScreen(
                    eventId = route.eventId,
                    petId = route.petId,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable<LostPetScanHistoryRoute> { backStackEntry ->
                val route = backStackEntry.toRoute<LostPetScanHistoryRoute>()
                LostPetScanHistoryScreen(
                    petId = route.petId,
                    petName = route.petName,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToScanDetail = { eventId ->
                        navController.navigate(LostPetScanDetailRoute(eventId, route.petId)) { launchSingleTop = true }
                    }
                )
            }

            composable<ProfileRoute> {
                ProfileScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToEmailVerification = {
                        navController.navigate(EmailVerificationRoute(canSkip = true, returnToPrevious = true)) { launchSingleTop = true }
                    },
                    onNavigateToChangePassword = {
                        navController.navigate(ChangePasswordRoute) { launchSingleTop = true }
                    }
                )
            }

            composable<ChangePasswordRoute> {
                ChangePasswordScreen(
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }
    }
}
