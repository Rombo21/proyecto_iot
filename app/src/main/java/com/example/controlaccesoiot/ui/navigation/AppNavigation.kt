package com.example.controlaccesoiot.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Nfc
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.controlaccesoiot.data.local.SessionManager
import com.example.controlaccesoiot.data.repository.AccesoRepository
import com.example.controlaccesoiot.ui.history.HistoryScreen
import com.example.controlaccesoiot.ui.history.HistoryViewModel
import com.example.controlaccesoiot.ui.home.HomeScreen
import com.example.controlaccesoiot.ui.home.HomeViewModel
import com.example.controlaccesoiot.ui.login.LoginScreen
import com.example.controlaccesoiot.ui.login.LoginViewModel
import com.example.controlaccesoiot.ui.sensors.SensorsScreen
import com.example.controlaccesoiot.ui.sensors.SensorsViewModel
import com.example.controlaccesoiot.ui.splash.SplashScreen
import com.example.controlaccesoiot.ui.users.UsersScreen
import com.example.controlaccesoiot.ui.users.UsersViewModel

private enum class MainTab(
    val label: String,
    val icon: ImageVector,
    val adminOnly: Boolean = false
) {
    HOME("Inicio", Icons.Default.Home),
    HISTORY("Historial", Icons.Default.History),
    SENSORS("Sensores", Icons.Default.Nfc, adminOnly = true),
    USERS("Usuarios", Icons.Default.Group, adminOnly = true)
}

@Composable
fun AppNavigation(
    sessionManager: SessionManager,
    repository: AccesoRepository
) {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "splash"
    ) {
        composable("splash") {
            SplashScreen(
                onFinished = {
                    val target = if (sessionManager.isLoggedIn()) "main" else "login"
                    navController.navigate(target) {
                        popUpTo("splash") { inclusive = true }
                    }
                }
            )
        }

        composable("login") {
            val loginViewModel: LoginViewModel = viewModel(
                factory = LoginViewModel.Factory(repository)
            )
            LoginScreen(
                viewModel = loginViewModel,
                onLoginSuccess = {
                    navController.navigate("main") {
                        popUpTo("login") { inclusive = true }
                    }
                }
            )
        }

        composable("main") {
            MainShell(
                sessionManager = sessionManager,
                repository = repository,
                onLogout = {
                    sessionManager.clearSession()
                    navController.navigate("login") {
                        popUpTo("main") { inclusive = true }
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainShell(
    sessionManager: SessionManager,
    repository: AccesoRepository,
    onLogout: () -> Unit
) {
    val homeViewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.Factory(repository)
    )
    val historyViewModel: HistoryViewModel = viewModel(
        factory = HistoryViewModel.Factory(repository)
    )
    val isAdmin = sessionManager.isAdmin()
    val sensorsViewModel: SensorsViewModel? = if (isAdmin) {
        viewModel(factory = SensorsViewModel.Factory(repository))
    } else {
        null
    }
    val usersViewModel: UsersViewModel? = if (isAdmin) {
        viewModel(factory = UsersViewModel.Factory(repository))
    } else {
        null
    }
    val availableTabs = remember(isAdmin) {
        MainTab.entries.filter { !it.adminOnly || isAdmin }
    }
    var selectedTab by remember(isAdmin) { mutableStateOf(MainTab.HOME) }

    val deptoLabel = sessionManager.getDepartamentoLabel().ifBlank { "Control Acceso IoT" }
    val userName = sessionManager.getUserName()
    val userRole = sessionManager.getUserRole()

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                title = {
                    Column {
                        Text(
                            text = deptoLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "$userName • Rol: $userRole",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onLogout) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Cerrar sesión"
                        )
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                availableTabs.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = {
                            Text(
                                text = tab.label,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (selectedTab) {
                MainTab.HOME -> HomeScreen(
                    viewModel = homeViewModel,
                    userName = userName,
                    userRole = userRole
                )
                MainTab.HISTORY -> HistoryScreen(viewModel = historyViewModel)
                MainTab.SENSORS -> if (isAdmin && sensorsViewModel != null) {
                    SensorsScreen(viewModel = sensorsViewModel)
                }
                MainTab.USERS -> if (isAdmin && usersViewModel != null) {
                    UsersScreen(viewModel = usersViewModel)
                }
            }
        }
    }
}
