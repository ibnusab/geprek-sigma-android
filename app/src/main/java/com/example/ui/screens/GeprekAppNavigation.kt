package com.example.ui.screens

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.viewmodel.GeprekViewModel

@Composable
fun GeprekAppNavigation(viewModel: GeprekViewModel) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = "splash") {
        composable("splash") {
            SplashScreen(onNavigateToOnboarding = {
                navController.navigate("onboarding") {
                    popUpTo("splash") { inclusive = true }
                }
            })
        }
        composable("onboarding") {
            OnboardingScreen(onNavigateToLogin = {
                navController.navigate("login") {
                    popUpTo("onboarding") { inclusive = true }
                }
            })
        }
        composable("login") {
            LoginScreen(
                viewModel = viewModel,
                onNavigateToRegister = { navController.navigate("register") },
                onNavigateToForgotPassword = { navController.navigate("forgot_password") },
                onLoginSuccess = { role ->
                    if (role == "ADMIN") {
                        navController.navigate("admin_main") {
                            popUpTo("login") { inclusive = true }
                        }
                    } else {
                        navController.navigate("customer_main") {
                            popUpTo("login") { inclusive = true }
                        }
                    }
                }
            )
        }
        composable("register") {
            RegisterScreen(
                viewModel = viewModel,
                onNavigateToLogin = { navController.navigate("login") },
                onRegisterSuccess = {
                    navController.navigate("login") {
                        popUpTo("register") { inclusive = true }
                    }
                }
            )
        }
        composable("forgot_password") {
            ForgotPasswordScreen(
                viewModel = viewModel,
                onNavigateToLogin = {
                    navController.navigate("login") {
                        popUpTo("forgot_password") { inclusive = true }
                    }
                }
            )
        }
        composable("customer_main") {
            CustomerMainScreen(
                viewModel = viewModel,
                onNavigateToProductDetail = { id ->
                    navController.navigate("product_detail/$id")
                },
                onNavigateToTracking = { id ->
                    navController.navigate("tracking/$id")
                },
                onLogout = {
                    navController.navigate("login") {
                        popUpTo("customer_main") { inclusive = true }
                    }
                }
            )
        }
        composable("admin_main") {
            AdminMainScreen(
                viewModel = viewModel,
                onLogout = {
                    navController.navigate("login") {
                        popUpTo("admin_main") { inclusive = true }
                    }
                }
            )
        }
        composable(
            route = "product_detail/{id}",
            arguments = listOf(navArgument("id") { type = NavType.IntType })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getInt("id") ?: 0
            ProductDetailScreen(
                viewModel = viewModel,
                productId = id,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        composable(
            route = "tracking/{id}",
            arguments = listOf(navArgument("id") { type = NavType.IntType })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getInt("id") ?: 0
            OrderTrackingScreen(
                viewModel = viewModel,
                orderId = id,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
