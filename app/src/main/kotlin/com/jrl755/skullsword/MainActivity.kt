package com.jrl755.skullsword

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.annotation.StringRes
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.jrl755.skullsword.ui.AdventureViewModel
import com.jrl755.skullsword.ui.GeneratorScreen
import com.jrl755.skullsword.ui.HistoryScreen
import com.jrl755.skullsword.ui.theme.SkullswordTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: AdventureViewModel by viewModels {
        AdventureViewModel.factory(applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SkullswordTheme {
                SkullswordApp(viewModel = viewModel)
            }
        }
    }
}

private sealed class Destination(
    val route: String,
    @get:StringRes val labelRes: Int,
    @get:StringRes val titleRes: Int,
    val icon: ImageVector,
) {
    data object Generator : Destination(
        route = "generator",
        labelRes = R.string.nav_generate,
        titleRes = R.string.title_generate,
        icon = Icons.Filled.Edit,
    )

    data object History : Destination(
        route = "history",
        labelRes = R.string.nav_history,
        titleRes = R.string.title_history,
        icon = Icons.AutoMirrored.Filled.List,
    )
}

private val destinations = listOf(Destination.Generator, Destination.History)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SkullswordApp(viewModel: AdventureViewModel) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val savedHistory by viewModel.savedHistory.collectAsStateWithLifecycle()
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStackEntry?.destination?.route
    val activeDestination = destinations.find { it.route == currentRoute } ?: Destination.Generator

    val showSnackbar: (String, String?, (() -> Unit)?) -> Unit = { message, actionLabel, onAction ->
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = actionLabel,
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                onAction?.invoke()
            }
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    if (activeDestination == Destination.Generator) {
                        Image(
                            painter = painterResource(R.drawable.skullsword_banner),
                            contentDescription = stringResource(R.string.app_name),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .padding(horizontal = 12.dp)
                                .testTag("skullsword_banner"),
                        )
                    } else {
                        Text(
                            text = stringResource(activeDestination.titleRes),
                            style = MaterialTheme.typography.titleLarge,
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                ),
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                destinations.forEach { destination ->
                    val label = stringResource(destination.labelRes)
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
                        icon = {
                            if (destination == Destination.History && savedHistory.isNotEmpty()) {
                                BadgedBox(
                                    badge = {
                                        Badge {
                                            val countText = if (savedHistory.size > 99) {
                                                "99+"
                                            } else {
                                                savedHistory.size.toString()
                                            }
                                            Text(countText)
                                        }
                                    },
                                ) {
                                    Icon(destination.icon, contentDescription = label)
                                }
                            } else {
                                Icon(destination.icon, contentDescription = label)
                            }
                        },
                        label = { Text(label) },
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
                GeneratorScreen(
                    viewModel = viewModel,
                    onShowMessage = { message -> showSnackbar(message, null, null) },
                )
            }
            composable(Destination.History.route) {
                HistoryScreen(
                    viewModel = viewModel,
                    onShowSnackbar = showSnackbar,
                )
            }
        }
    }
}
