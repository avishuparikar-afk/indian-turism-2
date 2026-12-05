package com.example.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.core.AppContainer
import com.example.ui.screens.AiPlannerScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.MapScreen
import com.example.ui.screens.PlaceDetailScreen
import com.example.ui.screens.SavedScreen
import com.example.ui.viewmodel.AiPlannerViewModel
import com.example.ui.viewmodel.AiWorkspaceTab
import com.example.ui.viewmodel.ExplorerViewModel
import com.example.ui.viewmodel.PlaceDetailViewModel

object AppRoutes {
    const val ROUTE_MAP = "map"
    const val ROUTE_DISCOVER = "discover"
    const val ROUTE_AI_PLANNER = "ai_planner"
    const val ROUTE_SAVED = "saved"
    const val ROUTE_PLACE_DETAIL = "place_detail/{placeId}"

    fun placeDetail(placeId: String): String = "place_detail/$placeId"
}

private data class TopLevelDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val TOP_LEVEL_DESTINATIONS = listOf(
    TopLevelDestination(
        route = AppRoutes.ROUTE_DISCOVER,
        labelRes = R.string.nav_discover,
        selectedIcon = Icons.Filled.Explore,
        unselectedIcon = Icons.Outlined.Explore,
        testTag = "nav_tab_discover"
    ),
    TopLevelDestination(
        route = AppRoutes.ROUTE_MAP,
        labelRes = R.string.nav_map,
        selectedIcon = Icons.Filled.Map,
        unselectedIcon = Icons.Outlined.Map,
        testTag = "nav_tab_map"
    ),
    TopLevelDestination(
        route = AppRoutes.ROUTE_AI_PLANNER,
        labelRes = R.string.nav_ai_planner,
        selectedIcon = Icons.Filled.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome,
        testTag = "nav_tab_ai_planner"
    ),
    TopLevelDestination(
        route = AppRoutes.ROUTE_SAVED,
        labelRes = R.string.nav_saved,
        selectedIcon = Icons.Filled.Bookmark,
        unselectedIcon = Icons.Outlined.BookmarkBorder,
        testTag = "nav_tab_saved"
    )
)

@Composable
fun IndiaExplorerApp(container: AppContainer) {
    val navController = rememberNavController()
    val explorerViewModel: ExplorerViewModel = viewModel(
        factory = ExplorerViewModel.Factory(container.tourismRepository)
    )
    val aiPlannerViewModel: AiPlannerViewModel = viewModel(
        factory = AiPlannerViewModel.Factory(
            tourismRepository = container.tourismRepository,
            aiRepository = container.aiTourismRepository
        )
    )

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val isTopLevel = TOP_LEVEL_DESTINATIONS.any { it.route == currentRoute }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        if (useNavRail) {
            Row(modifier = Modifier.fillMaxSize()) {
                if (isTopLevel) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        TOP_LEVEL_DESTINATIONS.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
                AppNavHost(
                    navController = navController,
                    container = container,
                    explorerViewModel = explorerViewModel,
                    aiPlannerViewModel = aiPlannerViewModel,
                    navigateTopLevel = ::navigateTopLevel,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            Scaffold(
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (isTopLevel) {
                        NavigationBar(
                            windowInsets = WindowInsets.navigationBars,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ) {
                            TOP_LEVEL_DESTINATIONS.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTopLevel(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(dest.labelRes)) },
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                AppNavHost(
                    navController = navController,
                    container = container,
                    explorerViewModel = explorerViewModel,
                    aiPlannerViewModel = aiPlannerViewModel,
                    navigateTopLevel = ::navigateTopLevel,
                    modifier = Modifier.padding(innerPadding)
                )
            }
        }
    }
}

@Composable
private fun AppNavHost(
    navController: NavHostController,
    container: AppContainer,
    explorerViewModel: ExplorerViewModel,
    aiPlannerViewModel: AiPlannerViewModel,
    navigateTopLevel: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = AppRoutes.ROUTE_DISCOVER,
        modifier = modifier.fillMaxSize()
    ) {
        composable(AppRoutes.ROUTE_DISCOVER) {
            DiscoverScreen(
                viewModel = explorerViewModel,
                onOpenPlaceDetail = { placeId ->
                    navController.navigate(AppRoutes.placeDetail(placeId))
                },
                onShowOnMap = { place ->
                    explorerViewModel.selectPlaceOnMap(place)
                    navigateTopLevel(AppRoutes.ROUTE_MAP)
                },
                onOpenAiRecommendations = {
                    aiPlannerViewModel.selectTab(AiWorkspaceTab.RECOMMENDATIONS)
                    navigateTopLevel(AppRoutes.ROUTE_AI_PLANNER)
                }
            )
        }

        composable(AppRoutes.ROUTE_MAP) {
            MapScreen(
                viewModel = explorerViewModel,
                onOpenPlaceDetail = { placeId ->
                    navController.navigate(AppRoutes.placeDetail(placeId))
                }
            )
        }

        composable(AppRoutes.ROUTE_AI_PLANNER) {
            AiPlannerScreen(
                viewModel = aiPlannerViewModel,
                onOpenPlaceDetail = { placeId ->
                    navController.navigate(AppRoutes.placeDetail(placeId))
                }
            )
        }

        composable(AppRoutes.ROUTE_SAVED) {
            SavedScreen(
                viewModel = explorerViewModel,
                onOpenPlaceDetail = { placeId ->
                    navController.navigate(AppRoutes.placeDetail(placeId))
                },
                onShowOnMap = { place ->
                    explorerViewModel.selectPlaceOnMap(place)
                    navigateTopLevel(AppRoutes.ROUTE_MAP)
                },
                onGoToPlanner = {
                    aiPlannerViewModel.selectTab(AiWorkspaceTab.ITINERARY)
                    navigateTopLevel(AppRoutes.ROUTE_AI_PLANNER)
                },
                onGoToAiChat = {
                    aiPlannerViewModel.selectTab(AiWorkspaceTab.CHAT)
                    navigateTopLevel(AppRoutes.ROUTE_AI_PLANNER)
                },
                onGoToDiscover = {
                    navigateTopLevel(AppRoutes.ROUTE_DISCOVER)
                }
            )
        }

        composable(
            route = AppRoutes.ROUTE_PLACE_DETAIL,
            arguments = listOf(navArgument("placeId") { type = NavType.StringType })
        ) { entry ->
            val placeId = entry.arguments?.getString("placeId").orEmpty()
            val detailViewModel: PlaceDetailViewModel = viewModel(
                key = "place_detail_$placeId",
                factory = PlaceDetailViewModel.Factory(placeId, container.tourismRepository)
            )
            PlaceDetailScreen(
                viewModel = detailViewModel,
                onBack = { navController.popBackStack() },
                onShowDirections = { place ->
                    explorerViewModel.requestDirectionsTo(place)
                    navController.popBackStack()
                    navigateTopLevel(AppRoutes.ROUTE_MAP)
                },
                onAskAi = { place, weather ->
                    aiPlannerViewModel.attachPlaceContext(place, weather)
                    navigateTopLevel(AppRoutes.ROUTE_AI_PLANNER)
                },
                onOpenNearbyPlace = { nearbyId ->
                    navController.navigate(AppRoutes.placeDetail(nearbyId))
                }
            )
        }
    }
}
