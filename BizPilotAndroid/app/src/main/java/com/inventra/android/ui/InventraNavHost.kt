package com.inventra.android.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.inventra.android.ui.auth.AuthViewModel
import com.inventra.android.ui.auth.LoginScreen
import com.inventra.android.ui.hub.HubShellScreen
import com.inventra.android.ui.store.StoreWorkspaceShell

sealed class Screen(val route: String) {
    data object Login : Screen("login")
    data object Hub : Screen("hub")
    data object StoreWorkspace : Screen("store_workspace")
}

@Composable
fun InventraNavHost(
    authViewModel: AuthViewModel = hiltViewModel()
) {
    val navController = rememberNavController()
    val isLoggedIn by authViewModel.isLoggedIn.collectAsState()

    val startDestination = if (isLoggedIn) Screen.Hub.route else Screen.Login.route

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Screen.Login.route) {
            LoginScreen(
                onLoginSuccess = {
                    navController.navigate(Screen.Hub.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Hub.route) {
            HubShellScreen(
                onOpenStoreWorkspace = {
                    navController.navigate(Screen.StoreWorkspace.route)
                },
                onLogout = {
                    authViewModel.logout()
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.StoreWorkspace.route) {
            StoreWorkspaceShell(
                onExitToHub = {
                    navController.popBackStack()
                }
            )
        }
    }
}
