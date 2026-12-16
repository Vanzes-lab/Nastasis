package com.nastasis.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.nastasis.data.sync.SessionState
import com.nastasis.data.sync.UserRole
import com.nastasis.data.sync.UserSessionManager
import com.nastasis.ui.auth.*
import com.nastasis.ui.booking.ClientRequestBookingScreen
import com.nastasis.ui.booking.CreateBookingScreen
import com.nastasis.ui.calendar.ClientCalendarScreen
import com.nastasis.ui.calendar.MasterCalendarScreen
import com.nastasis.ui.chat.ChatScreen
import com.nastasis.ui.client.ClientsListScreen
import com.nastasis.ui.client.CreateClientScreen
import com.nastasis.ui.procedure.ProceduresScreen
import com.nastasis.ui.requests.ClientRequestsScreen
import com.nastasis.ui.requests.MasterRequestsScreen
import com.nastasis.ui.schedule.MasterExceptionsScreen
import com.nastasis.ui.schedule.MasterScheduleSettingsScreen
import com.nastasis.ui.settings.SettingsScreen

@Composable
fun AppNavGraph(
    navController: NavHostController = rememberNavController(),
    sessionManager: UserSessionManager,
    authViewModel: AuthViewModel = hiltViewModel()
) {
    val sessionState by sessionManager.sessionState.collectAsStateWithLifecycle(initialValue = SessionState.Loading)

    NavHost(
        navController = navController,
        startDestination = NavRoutes.SPLASH
    ) {
        composable(NavRoutes.SPLASH) {
            LaunchedEffect(sessionState) {
                when (val state = sessionState) {
                    is SessionState.Authenticated -> {
                        val destination = if (state.session.userRole == UserRole.MASTER) {
                            NavRoutes.MASTER_CALENDAR
                        } else {
                            NavRoutes.CLIENT_CALENDAR
                        }
                        navController.navigate(destination) {
                            popUpTo(NavRoutes.SPLASH) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                    is SessionState.Unauthenticated -> {
                        navController.navigate(NavRoutes.WELCOME) {
                            popUpTo(NavRoutes.SPLASH) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                    is SessionState.Loading -> {
                        // Ждем завершения чтения DataStore
                    }
                }
            }

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }

        composable(NavRoutes.WELCOME) {
            WelcomeScreen(
                onLoginSuccessMaster = {
                    navController.navigate(NavRoutes.MASTER_CALENDAR) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onLoginSuccessClient = {
                    navController.navigate(NavRoutes.CLIENT_CALENDAR) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onClientNotLinked = {
                    navController.navigate(NavRoutes.CLIENT_NOT_LINKED) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onRegisterMaster = {
                    navController.navigate(NavRoutes.REGISTER_MASTER)
                }
            )
        }

        composable(NavRoutes.REGISTER_MASTER) {
            RegisterMasterScreen(
                onRegisterSuccess = {
                    navController.navigate(NavRoutes.MASTER_CALENDAR) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(NavRoutes.CLIENT_NOT_LINKED) {
            ClientNotLinkedScreen(
                onLoggedOut = {
                    navController.navigate(NavRoutes.WELCOME) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(NavRoutes.MASTER_CALENDAR) {
            MasterCalendarScreen(
                onLogoutClick = {
                    authViewModel.logout()
                    navController.navigate(NavRoutes.WELCOME) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onNavigateToCreateBooking = { date, time ->
                    navController.navigate(NavRoutes.createBooking(date, time))
                },
                onNavigateToRequests = {
                    navController.navigate(NavRoutes.MASTER_REQUESTS)
                },
                onNavigateToClients = {
                    navController.navigate(NavRoutes.CLIENTS_LIST)
                },
                onNavigateToProcedures = {
                    navController.navigate(NavRoutes.PROCEDURES_LIST)
                },
                onNavigateToScheduleSettings = {
                    navController.navigate(NavRoutes.MASTER_SCHEDULE_SETTINGS)
                },
                onNavigateToExceptions = {
                    navController.navigate(NavRoutes.MASTER_EXCEPTIONS)
                }
            )
        }

        composable(NavRoutes.CLIENTS_LIST) {
            ClientsListScreen(
                onNavigateToAddClient = {
                    navController.navigate(NavRoutes.CREATE_CLIENT)
                },
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(NavRoutes.PROCEDURES_LIST) {
            ProceduresScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(NavRoutes.MASTER_SCHEDULE_SETTINGS) {
            MasterScheduleSettingsScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(NavRoutes.MASTER_EXCEPTIONS) {
            MasterExceptionsScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(NavRoutes.SETTINGS) {
            SettingsScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(NavRoutes.CREATE_CLIENT) {
            CreateClientScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(NavRoutes.MASTER_REQUESTS) {
            MasterRequestsScreen(
                onNavigateToChat = { requestUuid ->
                    navController.navigate(NavRoutes.chat(requestUuid))
                },
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = NavRoutes.CHAT,
            arguments = listOf(
                navArgument("requestUuid") { type = NavType.StringType }
            )
        ) {
            ChatScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = NavRoutes.CREATE_BOOKING,
            arguments = listOf(
                navArgument("date") { type = NavType.StringType },
                navArgument("time") { type = NavType.StringType }
            )
        ) {
            CreateBookingScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(NavRoutes.CLIENT_CALENDAR) {
            ClientCalendarScreen(
                onLogoutClick = {
                    authViewModel.logout()
                    navController.navigate(NavRoutes.WELCOME) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                },
                onNavigateToRequestBooking = { date, time ->
                    navController.navigate(NavRoutes.clientRequestBooking(date, time))
                },
                onNavigateToRequests = {
                    navController.navigate(NavRoutes.CLIENT_REQUESTS)
                }
            )
        }

        composable(
            route = NavRoutes.CLIENT_REQUEST_BOOKING,
            arguments = listOf(
                navArgument("date") { type = NavType.StringType },
                navArgument("time") { type = NavType.StringType }
            )
        ) {
            ClientRequestBookingScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(NavRoutes.CLIENT_REQUESTS) {
            ClientRequestsScreen(
                onNavigateToChat = { requestUuid ->
                    navController.navigate(NavRoutes.chat(requestUuid))
                },
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}
