package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.cart.CartScreen
import com.example.ui.orders.OrdersScreen
import com.example.ui.owner.OwnerDashboardScreen
import com.example.ui.shop.ShopScreen
import com.example.viewmodel.OrdersViewModel
import com.example.viewmodel.OwnerAdminViewModel
import com.example.viewmodel.ShopViewModel
import kotlinx.coroutines.launch

private data class NavDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private const val ROUTE_SHOP = "shop"
private const val ROUTE_CART = "cart"
private const val ROUTE_ORDERS = "orders"
private const val ROUTE_OWNER = "owner"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeepaPicklesApp(
    userEmail: String,
    userDisplayName: String,
    isOwner: Boolean,
    shopViewModel: ShopViewModel,
    ordersViewModel: OrdersViewModel,
    ownerViewModel: OwnerAdminViewModel?,
    onSignOut: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_SHOP
    val cartCount by shopViewModel.cartCount.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showAccountMenu by remember { mutableStateOf(false) }

    val orderFeedback by ordersViewModel.feedbackMessage.collectAsStateWithLifecycle()
    val ownerFeedback = ownerViewModel?.message?.collectAsStateWithLifecycle()?.value

    LaunchedEffect(orderFeedback) {
        orderFeedback?.let {
            snackbarHostState.showSnackbar(it)
            ordersViewModel.clearFeedback()
        }
    }
    LaunchedEffect(ownerFeedback) {
        ownerFeedback?.let {
            snackbarHostState.showSnackbar(it)
            ownerViewModel?.clearMessage()
        }
    }

    val destinations = remember(isOwner) {
        buildList {
            add(NavDestination(ROUTE_SHOP, "Shop", Icons.Filled.Storefront, Icons.Outlined.Storefront))
            add(NavDestination(ROUTE_CART, "Cart", Icons.Filled.ShoppingBag, Icons.Outlined.ShoppingBag))
            add(NavDestination(ROUTE_ORDERS, "Orders", Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong))
            if (isOwner) {
                add(NavDestination(ROUTE_OWNER, "Owner", Icons.Filled.Dashboard, Icons.Outlined.Dashboard))
            }
        }
    }

    val navigateTo: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(ROUTE_SHOP) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    ),
                    title = {
                        Text(
                            text = "Deepa Pickles",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    },
                    actions = {
                        Box {
                            IconButton(
                                onClick = { showAccountMenu = true },
                                modifier = Modifier.testTag("account_menu_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AccountCircle,
                                    contentDescription = "Account menu",
                                    tint = MaterialTheme.colorScheme.onBackground
                                )
                            }
                            DropdownMenu(
                                expanded = showAccountMenu,
                                onDismissRequest = { showAccountMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = userDisplayName.ifBlank { userEmail } +
                                                if (isOwner) " (Owner)" else "",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    },
                                    enabled = false,
                                    onClick = {}
                                )
                                DropdownMenuItem(
                                    text = { Text("Sign out") },
                                    leadingIcon = {
                                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                                    },
                                    onClick = {
                                        showAccountMenu = false
                                        onSignOut()
                                    }
                                )
                            }
                        }
                    }
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        destinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = {
                                    NavIcon(dest, selected, cartCount)
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        destinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(dest.route) },
                                icon = { NavIcon(dest, selected, cartCount) },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag("rail_${dest.route}")
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_SHOP,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(ROUTE_SHOP) {
                        val scope = androidx.compose.runtime.rememberCoroutineScope()
                        ShopScreen(
                            viewModel = shopViewModel,
                            isOwner = isOwner,
                            onSeedCatalog = { ownerViewModel?.seedStarterCatalog() },
                            onAddedToCart = { msg ->
                                scope.launch {
                                    snackbarHostState.showSnackbar(msg)
                                }
                            }
                        )
                    }
                    composable(ROUTE_CART) {
                        CartScreen(
                            viewModel = shopViewModel,
                            onBrowseShop = { navigateTo(ROUTE_SHOP) },
                            onOrderPlaced = { navigateTo(ROUTE_ORDERS) }
                        )
                    }
                    composable(ROUTE_ORDERS) {
                        OrdersScreen(
                            viewModel = ordersViewModel,
                            onBrowseShop = { navigateTo(ROUTE_SHOP) }
                        )
                    }
                    if (isOwner && ownerViewModel != null) {
                        composable(ROUTE_OWNER) {
                            OwnerDashboardScreen(viewModel = ownerViewModel)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NavIcon(dest: NavDestination, selected: Boolean, cartCount: Int) {
    val iconVector = if (selected) dest.selectedIcon else dest.unselectedIcon
    if (dest.route == ROUTE_CART && cartCount > 0) {
        BadgedBox(badge = { Badge { Text(cartCount.coerceAtMost(99).toString()) } }) {
            Icon(iconVector, contentDescription = dest.label)
        }
    } else {
        Icon(iconVector, contentDescription = dest.label)
    }
}
