package id.bri.mitrapemberdaya.feature.home

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import id.bri.mitrapemberdaya.feature.incentive.IncentiveDashboardScreen
import id.bri.mitrapemberdaya.feature.profile.ProfileScreen
import id.bri.mitrapemberdaya.feature.signal.SignalListScreen
import id.bri.mitrapemberdaya.navigation.HomeTab

/**
 * Home dengan bottom navigation (docs/05 §2): Beranda · Sinyal · Insentif · Profil.
 * Tab dikelola dengan state lokal; detail & aksi lintas-layar lewat outer NavHost.
 */
@Composable
fun HomeScreen(
    onOpenDebtor: (Long) -> Unit,
    onOpenLeaderboard: () -> Unit,
    onLogout: () -> Unit,
    showMessage: (String) -> Unit,
) {
    var selectedTab by rememberSaveable { mutableStateOf(HomeTab.BERANDA) }
    val tabs = remember { HomeTab.entries.toList() }

    Scaffold(
        bottomBar = {
            NavigationBar {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = { Icon(tab.icon(), contentDescription = tab.label) },
                        label = { Text(tab.label) },
                    )
                }
            }
        },
    ) { padding ->
        val contentModifier = Modifier.padding(padding)
        when (selectedTab) {
            HomeTab.BERANDA -> BerandaScreen(modifier = contentModifier, onOpenDebtor = onOpenDebtor)
            HomeTab.SINYAL -> SignalListScreen(modifier = contentModifier, onOpenDebtor = onOpenDebtor)
            HomeTab.INSENTIF -> IncentiveDashboardScreen(modifier = contentModifier)
            HomeTab.PROFIL -> ProfileScreen(
                modifier = contentModifier,
                onOpenLeaderboard = onOpenLeaderboard,
                onLogout = onLogout,
                showMessage = showMessage,
            )
        }
    }
}

private fun HomeTab.icon(): ImageVector = when (this) {
    HomeTab.BERANDA -> Icons.Filled.Home
    HomeTab.SINYAL -> Icons.Filled.Warning
    HomeTab.INSENTIF -> Icons.Filled.Payments
    HomeTab.PROFIL -> Icons.Filled.Person
}
