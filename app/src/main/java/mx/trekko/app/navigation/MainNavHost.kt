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
import mx.trekko.app.auth.ProfileScreen
import mx.trekko.app.feature.itineraries.GenerateItineraryScreen
import mx.trekko.app.feature.itineraries.ItinerariesScreen
import mx.trekko.app.feature.itineraries.ItineraryDetailScreen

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
            entryDecorators =