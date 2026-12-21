package com.inventory.stockpulse.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.inventory.stockpulse.ui.admin.AdminPanelScreen
import com.inventory.stockpulse.ui.auth.AuthViewModel
import com.inventory.stockpulse.ui.auth.LoginScreen
import com.inventory.stockpulse.ui.auth.SignUpScreen
import com.inventory.stockpulse.ui.components.LoadingScreen
import com.inventory.stockpulse.ui.dashboard.DashboardScreen
import com.inventory.stockpulse.ui.manage.CategoriesScreen
import com.inventory.stockpulse.ui.manage.LowStockAlertsScreen
import com.inventory.stockpulse.ui.manage.MoreScreen
import com.inventory.stockpulse.ui.manage.SuppliersScreen
import com.inventory.stockpulse.ui.orders.CreatePurchaseOrderScreen
import com.inventory.stockpulse.ui.orders.PurchaseOrdersScreen
import com.inventory.stockpulse.ui.products.AddEditProductScreen
import com.inventory.stockpulse.ui.products.ProductDetailScreen
import com.inventory.stockpulse.ui.products.ProductsListScreen
import com.inventory.stockpulse.ui.scanner.ScannerScreen
import com.inventory.stockpulse.ui.stock.StockMovementsScreen
import io.github.jan.supabase.auth.status.SessionStatus

private data class BottomTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val bottomTabs = listOf(
    BottomTab(Routes.DASHBOARD, "Home", Icons.Outlined.Dashboard),
    BottomTab(Routes.PRODUCTS, "Products", Icons.Outlined.Inventory2),
    BottomTab(Routes.SCANNER, "Scan", Icons.Outlined.QrCodeScanner),
    BottomTab(Routes.MOVEMENTS, "History", Icons.Outlined.History),
    BottomTab(Routes.MORE, "More", Icons.Outlined.MoreHoriz)
)

@Composable
fun AppNavHost(authViewModel: AuthViewModel = hiltViewModel()) {
    val sessionStatus by authViewModel.sessionStatus.collectAsStateWithLifecycle()

    when (sessionStatus) {
        SessionStatus.Initializing -> LoadingScreen("Starting StockPulse…")
        is SessionStatus.Authenticated -> MainAppNav(authViewModel = authViewModel)
        else -> AuthNav(authViewModel = authViewModel)
    }
}

@Composable
private fun AuthNav(authViewModel: AuthViewModel) {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = Routes.LOGIN) {
        composable(Routes.LOGIN) {
            LoginScreen(
                viewModel = authViewModel,
                onNavigateToSignUp = { navController.navigate(Routes.SIGN_UP) }
            )
        }
        composable(Routes.SIGN_UP) {
            SignUpScreen(
                viewModel = authViewModel,
                onBack = { navController.popBackStack() }
            )
        }
    }
}

@Composable
private fun MainAppNav(authViewModel: AuthViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in bottomTabs.map { it.route }

    fun navigateTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomTabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = { navigateTab(tab.route) },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            NavHost(
                navController = navController,
                startDestination = Routes.DASHBOARD
            ) {
                composable(Routes.DASHBOARD) {
                    DashboardScreen(
                        onOpenProducts = { navigateTab(Routes.PRODUCTS) },
                        onOpenAddProduct = { navController.navigate(Routes.addProduct()) },
                        onOpenScanner = { navigateTab(Routes.SCANNER) },
                        onOpenAlerts = { navController.navigate(Routes.ALERTS) },
                        onOpenPurchaseOrders = { navController.navigate(Routes.PURCHASE_ORDERS) },
                        onOpenMovements = { navigateTab(Routes.MOVEMENTS) }
                    )
                }

                composable(Routes.PRODUCTS) {
                    ProductsListScreen(
                        onProductClick = { navController.navigate(Routes.productDetail(it)) },
                        onAddProduct = { navController.navigate(Routes.addProduct()) },
                        onOpenScanner = { navigateTab(Routes.SCANNER) }
                    )
                }

                composable(Routes.SCANNER) {
                    ScannerScreen(
                        onProductFound = { id ->
                            navController.navigate(Routes.productDetail(id))
                        },
                        onCreateWithBarcode = { barcode ->
                            navController.navigate(Routes.addProduct(barcode))
                        }
                    )
                }

                composable(Routes.MOVEMENTS) {
                    StockMovementsScreen()
                }

                composable(Routes.MORE) {
                    MoreScreen(
                        authViewModel = authViewModel,
                        onOpenCategories = { navController.navigate(Routes.CATEGORIES) },
                        onOpenSuppliers = { navController.navigate(Routes.SUPPLIERS) },
                        onOpenAlerts = { navController.navigate(Routes.ALERTS) },
                        onOpenPurchaseOrders = { navController.navigate(Routes.PURCHASE_ORDERS) },
                        onOpenAdminPanel = { navController.navigate(Routes.ADMIN_PANEL) }
                    )
                }

                composable(
                    route = Routes.PRODUCT_DETAIL,
                    arguments = listOf(navArgument("productId") { type = NavType.StringType })
                ) { entry ->
                    val productId = entry.arguments?.getString("productId").orEmpty()
                    ProductDetailScreen(
                        productId = productId,
                        onBack = { navController.popBackStack() },
                        onEdit = { navController.navigate(Routes.editProduct(productId)) }
                    )
                }

                composable(
                    route = Routes.ADD_PRODUCT,
                    arguments = listOf(
                        navArgument("barcode") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        }
                    )
                ) { entry ->
                    AddEditProductScreen(
                        productId = null,
                        prefillBarcode = entry.arguments?.getString("barcode"),
                        onBack = { navController.popBackStack() },
                        onSaved = { navController.popBackStack() }
                    )
                }

                composable(
                    route = Routes.EDIT_PRODUCT,
                    arguments = listOf(navArgument("productId") { type = NavType.StringType })
                ) { entry ->
                    AddEditProductScreen(
                        productId = entry.arguments?.getString("productId"),
                        prefillBarcode = null,
                        onBack = { navController.popBackStack() },
                        onSaved = { navController.popBackStack() }
                    )
                }

                composable(Routes.CATEGORIES) {
                    CategoriesScreen(onBack = { navController.popBackStack() })
                }

                composable(Routes.SUPPLIERS) {
                    SuppliersScreen(onBack = { navController.popBackStack() })
                }

                composable(Routes.ALERTS) {
                    LowStockAlertsScreen(
                        onBack = { navController.popBackStack() },
                        onProductClick = { navController.navigate(Routes.productDetail(it)) },
                        onCreatePo = { navController.navigate(Routes.CREATE_PO) }
                    )
                }

                composable(Routes.PURCHASE_ORDERS) {
                    PurchaseOrdersScreen(
                        onBack = { navController.popBackStack() },
                        onCreatePo = { navController.navigate(Routes.CREATE_PO) }
                    )
                }

                composable(Routes.CREATE_PO) {
                    CreatePurchaseOrderScreen(
                        onBack = { navController.popBackStack() },
                        onCreated = { navController.popBackStack() }
                    )
                }

                composable(Routes.ADMIN_PANEL) {
                    AdminPanelScreen(onBack = { navController.popBackStack() })
                }
            }
        }
    }
}
