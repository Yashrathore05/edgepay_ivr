package com.edgepay.ivr.ui.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.edgepay.ivr.ui.screens.HomeScreen
import com.edgepay.ivr.ui.screens.LogScreen
import com.edgepay.ivr.ui.screens.PaymentScreen
import com.edgepay.ivr.ui.screens.SettingsScreen
import com.edgepay.ivr.viewmodel.PaymentViewModel
import com.edgepay.ivr.viewmodel.SettingsViewModel

/**
 * Top-level navigation graph.
 */
object Routes {
    const val HOME = "home"
    const val PAYMENT = "payment"
    const val SETTINGS = "settings"
    const val LOGS = "logs"
}

@Composable
fun NavGraph() {
    val navController = rememberNavController()

    // Shared ViewModels scoped to the nav graph
    val paymentViewModel: PaymentViewModel = viewModel()
    val settingsViewModel: SettingsViewModel = viewModel()

    NavHost(
        navController = navController,
        startDestination = Routes.HOME
    ) {
        composable(Routes.HOME) {
            HomeScreen(
                onNavigateToPayment = { navController.navigate(Routes.PAYMENT) },
                onNavigateToSettings = { navController.navigate(Routes.SETTINGS) },
                onNavigateToLogs = { navController.navigate(Routes.LOGS) }
            )
        }

        composable(Routes.PAYMENT) {
            PaymentScreen(
                viewModel = paymentViewModel,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToLogs = { navController.navigate(Routes.LOGS) }
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                viewModel = settingsViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Routes.LOGS) {
            LogScreen(
                engine = paymentViewModel.engine,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
