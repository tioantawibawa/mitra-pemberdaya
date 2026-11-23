package id.bri.mitrapemberdaya.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import kotlinx.coroutines.launch
import id.bri.mitrapemberdaya.feature.business.BusinessUpdateScreen
import id.bri.mitrapemberdaya.feature.debtor.DebtorDetailScreen
import id.bri.mitrapemberdaya.feature.home.HomeScreen
import id.bri.mitrapemberdaya.feature.login.LoginScreen
import id.bri.mitrapemberdaya.feature.login.RegisterScreen
import id.bri.mitrapemberdaya.feature.module.ModuleChecklistScreen
import id.bri.mitrapemberdaya.feature.supervisor.SupervisorLeaderboardScreen
import id.bri.mitrapemberdaya.feature.visit.VisitCheckInScreen

@Composable
fun MitraNavHost(
    navController: NavHostController,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val showMessage: (String) -> Unit = { msg ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = Screen.Login.route,
        ) {
        composable(Screen.Login.route) {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                onRegister = { navController.navigate(Screen.Register.route) },
            )
        }

        composable(Screen.Register.route) {
            RegisterScreen(
                onRegistered = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                onBack = { navController.popBackStack() },
            )
        }

        composable(Screen.Home.route) {
            HomeScreen(
                onOpenDebtor = { id -> navController.navigate(Screen.DebtorDetail.createRoute(id)) },
                onOpenLeaderboard = { navController.navigate(Screen.Leaderboard.route) },
                onLogout = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Home.route) { inclusive = true }
                    }
                },
                showMessage = showMessage,
            )
        }

        composable(
            route = Screen.DebtorDetail.route,
            arguments = listOf(navArgument(Screen.ARG_DEBTOR_ID) { type = NavType.LongType }),
        ) { entry ->
            val debtorId = entry.arguments?.getLong(Screen.ARG_DEBTOR_ID) ?: 0L
            DebtorDetailScreen(
                onBack = { navController.popBackStack() },
                onCheckIn = { navController.navigate(Screen.VisitCheckIn.createRoute(debtorId)) },
                onUpdateBusiness = { navController.navigate(Screen.BusinessUpdate.createRoute(debtorId)) },
                onOpenModules = { navController.navigate(Screen.ModuleChecklist.createRoute(debtorId)) },
                showMessage = showMessage,
            )
        }

        composable(
            route = Screen.VisitCheckIn.route,
            arguments = listOf(navArgument(Screen.ARG_DEBTOR_ID) { type = NavType.LongType }),
        ) {
            VisitCheckInScreen(
                onBack = { navController.popBackStack() },
                onSaved = {
                    showMessage("Kunjungan tersimpan")
                    navController.popBackStack()
                },
            )
        }

        composable(
            route = Screen.BusinessUpdate.route,
            arguments = listOf(navArgument(Screen.ARG_DEBTOR_ID) { type = NavType.LongType }),
        ) {
            BusinessUpdateScreen(
                onBack = { navController.popBackStack() },
                onSaved = {
                    showMessage("Perkembangan usaha tersimpan")
                    navController.popBackStack()
                },
            )
        }

        composable(
            route = Screen.ModuleChecklist.route,
            arguments = listOf(navArgument(Screen.ARG_DEBTOR_ID) { type = NavType.LongType }),
        ) { entry ->
            ModuleChecklistScreen(
                debtorId = entry.arguments?.getLong(Screen.ARG_DEBTOR_ID) ?: 0L,
                onBack = { navController.popBackStack() },
            )
        }

            composable(Screen.Leaderboard.route) {
                SupervisorLeaderboardScreen(onBack = { navController.popBackStack() })
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}
