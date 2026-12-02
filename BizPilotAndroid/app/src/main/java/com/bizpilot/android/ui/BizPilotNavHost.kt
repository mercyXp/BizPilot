package com.bizpilot.android.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.bizpilot.android.ui.auth.AuthViewModel
import com.bizpilot.android.ui.auth.LoginScreen
import com.bizpilot.android.ui.home.HomeScreen
import com.bizpilot.android.ui.inventory.InventoryScreen
import com.bizpilot.android.ui.sales.SalesScreen

sealed class Screen(val route: String) {
    data object Login : Screen("login")
    data object Home : Screen("home")
    data object Inventory : Screen("inventory")
    data object Sales : Screen("sales")
}

@Composable
fun BizPilotNavHost(
    authViewModel: AuthViewModel = hiltViewModel()
) {
    val navController = rememberNavController()
    val isLoggedIn by authViewModel.isLoggedIn.collectAsState()

    val startDestination = if (isLoggedIn) Screen.Home.route else Screen.Login.route

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Screen.Login.route) {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Home.route) {
            HomeScreen(
                onNavigateToInventory = { navController.navigate(Screen.Inventory.route) },
                onNavigateToSales = { navController.navigate(Screen.Sales.route) },
                onLogout = {
                    authViewModel.logout()
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Inventory.route) {
            InventoryScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Sales.route) {
            SalesScreen(
                onBack = { navController.popBackStack() }
            )
        }
    }
}
