package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.MainViewModel

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Home : Screen("home", "Launcher", Icons.Default.SportsEsports)
    object TouchEditor : Screen("touch", "Touch", Icons.Default.TouchApp)
    object Graphics : Screen("graphics", "Graphics", Icons.Default.HighQuality)
    object ModHub : Screen("mods", "Mods", Icons.Default.Extension)
    object Gamepad : Screen("gamepad", "Gamepad", Icons.Default.Gamepad)
    object Saves : Screen("saves", "Saves", Icons.Default.Save)
    object AiAssistant : Screen("ai", "AI Assist", Icons.Default.AutoAwesome)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                val navController = rememberNavController()
                val viewModel: MainViewModel = viewModel()

                val items = listOf(
                    Screen.Home,
                    Screen.TouchEditor,
                    Screen.Graphics,
                    Screen.ModHub,
                    Screen.Gamepad,
                    Screen.Saves,
                    Screen.AiAssistant
                )

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        NavigationBar {
                            val navBackStackEntry by navController.currentBackStackEntryAsState()
                            val currentRoute = navBackStackEntry?.destination?.route

                            items.forEach { screen ->
                                NavigationBarItem(
                                    icon = { Icon(screen.icon, contentDescription = screen.title) },
                                    label = { Text(screen.title, fontSize = 10.sp) },
                                    selected = currentRoute == screen.route,
                                    onClick = {
                                        if (currentRoute != screen.route) {
                                            navController.navigate(screen.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        }
                                    },
                                    modifier = Modifier.testTag("nav_${screen.route}")
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = Screen.Home.route,
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        composable(Screen.Home.route) { HomeScreen(viewModel) }
                        composable(Screen.TouchEditor.route) { TouchEditorScreen(viewModel) }
                        composable(Screen.Graphics.route) { GraphicsScreen(viewModel) }
                        composable(Screen.ModHub.route) { ModHubScreen(viewModel) }
                        composable(Screen.Gamepad.route) { GamepadScreen(viewModel) }
                        composable(Screen.Saves.route) { SaveManagerScreen(viewModel) }
                        composable(Screen.AiAssistant.route) { AiAssistantScreen(viewModel) }
                    }
                }
            }
        }
    }
}
