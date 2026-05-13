package com.jrl755.skullsword

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.jrl755.skullsword.data.AppDatabase
import com.jrl755.skullsword.data.HistoryRepository
import com.jrl755.skullsword.data.LoreRepository
import com.jrl755.skullsword.ui.AdventureViewModel
import com.jrl755.skullsword.ui.GeneratorScreen
import com.jrl755.skullsword.ui.HistoryScreen

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: AdventureViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val lore = LoreRepository(this).load()
        val history = HistoryRepository(AppDatabase.get(this).historyDao())
        viewModel = AdventureViewModel(lore = lore, history = history)
        setContent {
            MaterialTheme {
                SkullswordApp(viewModel = viewModel)
            }
        }
    }
}

private sealed class Destination(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    data object Generator : Destination("generator", "Generate", Icons.Filled.Edit)
    data object History : Destination("history", "History", Icons.Filled.List)
}

private val destinations = listOf(Destination.Generator, Destination.History)

@Composable
private fun SkullswordApp(viewModel: AdventureViewModel) {
    val navController = rememberNavController()
    Scaffold(
        bottomBar = {
            val currentBackStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = currentBackStackEntry?.destination?.route
            NavigationBar {
                destinations.forEach { destination ->
                    NavigationBarItem(
                        selected = currentRoute == destination.route,
                        onClick = {
                            navController.navigate(destination.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(destination.icon, contentDescription = destination.label) },
                        label = { Text(destination.label) },
                    )
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Destination.Generator.route,
            modifier = Modifier.fillMaxSize().padding(innerPadding),
        ) {
            composable(Destination.Generator.route) {
                GeneratorScreen(viewModel = viewModel)
            }
            composable(Destination.History.route) {
                HistoryScreen(viewModel = viewModel)
            }
        }
    }
}
