package mx.trekko.app.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import mx.trekko.app.feature.catalog.CatalogScreen
import mx.trekko.app.feature.catalog.PoiDetailScreen
import mx.trekko.app.feature.home.HomeScreen
import mx.trekko.app.feature.itineraries.GenerateItineraryScreen
import mx.trekko.app.feature.itineraries.ItinerariesScreen
import mx.trekko.app.feature.itineraries.ItineraryDetailScreen
import mx.trekko.app.feature.map.MapScreen
import mx.trekko.app.feature.profile.ProfileEditScreen
import mx.trekko.app.feature.profile.ProfileScreen

private val topLevelRoutes: Set<NavKey> = setOf(
    HomeRoute,
    CatalogRoute,
    ItinerariesRoute,
    ProfileRoute
)

private enum class TopLevelDestination(
    val route: NavKey,
    val label: String,
    val icon: ImageVector
) {
    HOME(HomeRoute, "Inicio", Icons.Default.Home),
    CATALOG(CatalogRoute, "Directorio", Icons.AutoMirrored.Filled.List),
    ITINERARIES(ItinerariesRoute, "Itinerarios", Icons.Default.Star),
    PROFILE(ProfileRoute, "Cuenta", Icons.Default.Person)
}

@Composable
fun MainNavHost(session: SessionState.LoggedIn) {
    val homeBackStack = rememberNavBackStack(HomeRoute)
    val catalogBackStack = rememberNavBackStack(CatalogRoute)
    val itinerariesBackStack = rememberNavBackStack(ItinerariesRoute)
    val profileBackStack = rememberNavBackStack(ProfileRoute)
    val backStacks = listOf(
        homeBackStack,
        catalogBackStack,
        itinerariesBackStack,
        profileBackStack
    )

    var currentTab by rememberSaveable {
        mutableIntStateOf(TopLevelDestination.HOME.ordinal)
    }
    val backStack = backStacks[currentTab]
    val currentRoute = backStack.lastOrNull()

    Scaffold(
        bottomBar = {
            if (currentRoute in topLevelRoutes) {
                NavigationBar {
                    TopLevelDestination.entries.forEach { destination ->
                        NavigationBarItem(
                            selected = currentTab == destination.ordinal,
                            onClick = { currentTab = destination.ordinal },
                            icon = {
                                Icon(
                                    imageVector = destination.icon,
                                    contentDescription = destination.label
                                )
                            },
                            label = { Text(destination.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavDisplay(
            backStack = backStack,
            modifier = Modifier.padding(innerPadding),
            onBack = { backStack.removeLastOrNull() },
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator()
            ),
            entryProvider = entryProvider {
                entry<HomeRoute> {
                    HomeScreen(
                        session = session,
                        onCatalog = { currentTab = TopLevelDestination.CATALOG.ordinal },
                        onItineraries = { currentTab = TopLevelDestination.ITINERARIES.ordinal },
                        onProfile = { currentTab = TopLevelDestination.PROFILE.ordinal },
                        onPoiClick = { poiId -> backStack.add(PoiDetailRoute(poiId)) },
                        onRouteClick = { currentTab = TopLevelDestination.ITINERARIES.ordinal }
                    )
                }
                entry<CatalogRoute> {
                    CatalogScreen(
                        onPoiClick = { poiId -> backStack.add(PoiDetailRoute(poiId)) },
                        onOpenMap = { backStack.add(MapRoute) }
                    )
                }
                entry<PoiDetailRoute> { route ->
                    PoiDetailScreen(
                        poiId = route.poiId,
                        onBack = { backStack.removeLastOrNull() },
                        onPoiClick = { nextPoiId -> backStack.add(PoiDetailRoute(nextPoiId)) },
                        onOpenMap = { backStack.add(MapRoute) }
                    )
                }
                entry<MapRoute> {
                    MapScreen(
                        onBack = { backStack.removeLastOrNull() },
                        onPoiClick = { poiId -> backStack.add(PoiDetailRoute(poiId)) }
                    )
                }
                entry<ItinerariesRoute> {
                    ItinerariesScreen(
                        onGenerate = { backStack.add(GenerateRoute) },
                        onOpen = { itineraryId ->
                            backStack.add(ItineraryResultRoute(itineraryId))
                        }
                    )
                }
                entry<GenerateRoute> {
                    GenerateItineraryScreen(
                        userId = session.userId,
                        onGenerated = { itineraryId ->
                            backStack.removeLastOrNull()
                            backStack.add(ItineraryResultRoute(itineraryId))
                        },
                        onBack = { backStack.removeLastOrNull() }
                    )
                }
                entry<ItineraryResultRoute> { route ->
                    ItineraryDetailScreen(
                        itineraryId = route.itineraryId,
                        onBack = { backStack.removeLastOrNull() }
                    )
                }
                entry<ProfileRoute> {
                    ProfileScreen(
                        session = session,
                        onEditProfile = { backStack.add(ProfileEditRoute) },
                        onPoiClick = { poiId -> backStack.add(PoiDetailRoute(poiId)) },
                        onRouteClick = { currentTab = TopLevelDestination.ITINERARIES.ordinal }
                    )
                }
                entry<ProfileEditRoute> {
                    ProfileEditScreen(
                        session = session,
                        onBack = { backStack.removeLastOrNull() }
                    )
                }
                entry<HostPoiRoute> { route ->
                    HostPlaceholderScreen(
                        poiId = route.poiId,
                        onBack = { backStack.removeLastOrNull() }
                    )
                }
            }
        )
    }
}