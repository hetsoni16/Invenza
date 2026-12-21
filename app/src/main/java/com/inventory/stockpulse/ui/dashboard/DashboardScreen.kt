package com.inventory.stockpulse.ui.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.inventory.stockpulse.data.model.MovementType
import com.inventory.stockpulse.data.model.StockMovement
import com.inventory.stockpulse.ui.components.CategoryValueBarCard
import com.inventory.stockpulse.ui.components.ErrorBanner
import com.inventory.stockpulse.ui.components.LoadingScreen
import com.inventory.stockpulse.ui.components.StatCard
import com.inventory.stockpulse.ui.components.StockHealthDonutCard
import com.inventory.stockpulse.ui.theme.AmberContainer
import com.inventory.stockpulse.ui.theme.AmberWarning
import com.inventory.stockpulse.ui.theme.EmeraldContainer
import com.inventory.stockpulse.ui.theme.EmeraldSuccess
import com.inventory.stockpulse.ui.theme.IndigoContainer
import com.inventory.stockpulse.ui.theme.IndigoPrimary
import com.inventory.stockpulse.ui.theme.RoseContainer
import com.inventory.stockpulse.ui.theme.RoseDanger
import com.inventory.stockpulse.ui.theme.TealContainer
import com.inventory.stockpulse.ui.theme.TealSecondary
import com.inventory.stockpulse.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onOpenProducts: () -> Unit,
    onOpenAddProduct: () -> Unit,
    onOpenScanner: () -> Unit,
    onOpenAlerts: () -> Unit,
    onOpenPurchaseOrders: () -> Unit,
    onOpenMovements: () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val profile by viewModel.currentProfile.collectAsStateWithLifecycle()
    val summary = state.summary

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("StockPulse", fontWeight = FontWeight.Bold)
                        val roleTag = profile?.let { "${it.fullName.ifBlank { it.email }} • ${it.role.displayName}" }
                            ?: "Real-time Inventory"
                        Text(
                            text = roleTag,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.refresh() }) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Refresh dashboard")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (state.isLoading) {
            Box(Modifier.padding(innerPadding)) {
                LoadingScreen("Loading inventory summary…")
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            state.error?.let { err ->
                item { ErrorBanner(message = err, onRetry = { viewModel.refresh() }) }
            }

            // Low-stock alert banner
            val alertCount = summary.lowStockCount + summary.outOfStockCount
            if (alertCount > 0) {
                item {
                    Surface(
                        color = AmberContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenAlerts)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = AmberWarning
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = "$alertCount items need attention",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color(0xFF78350F)
                                )
                                Text(
                                    text = "${summary.outOfStockCount} out of stock • ${summary.lowStockCount} low stock",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color(0xFF92400E)
                                )
                            }
                            Text(
                                text = "View",
                                style = MaterialTheme.typography.labelMedium,
                                color = AmberWarning,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // KPI Grid (2x2)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatCard(
                        title = "Total SKUs",
                        value = summary.totalProducts.toString(),
                        subtitle = "${summary.totalUnits} units",
                        icon = Icons.Outlined.Inventory2,
                        tint = IndigoPrimary,
                        containerColor = IndigoContainer,
                        onClick = onOpenProducts,
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = "Inventory Value",
                        value = Formatters.compactCurrency(summary.totalRetailValue),
                        subtitle = "Cost ${Formatters.compactCurrency(summary.totalCostValue)}",
                        icon = Icons.Outlined.TrendingUp,
                        tint = TealSecondary,
                        containerColor = TealContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatCard(
                        title = "Low / Out Stock",
                        value = alertCount.toString(),
                        subtitle = "${summary.outOfStockCount} zero",
                        icon = Icons.Outlined.WarningAmber,
                        tint = if (alertCount > 0) RoseDanger else EmeraldSuccess,
                        containerColor = if (alertCount > 0) RoseContainer else EmeraldContainer,
                        onClick = onOpenAlerts,
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = "Open Orders",
                        value = summary.openPoCount.toString(),
                        subtitle = "Pending POs",
                        icon = Icons.Outlined.ReceiptLong,
                        tint = AmberWarning,
                        containerColor = AmberContainer,
                        onClick = onOpenPurchaseOrders,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Quick Actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = onOpenScanner,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Scan")
                    }
                    if (profile?.role?.canManageCatalog != false) {
                        FilledTonalButton(
                            onClick = onOpenAddProduct,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Product")
                        }
                    }
                    FilledTonalButton(
                        onClick = onOpenPurchaseOrders,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("POs")
                    }
                }
            }

            // Charts
            item {
                StockHealthDonutCard(
                    inStock = summary.inStockCount,
                    lowStock = summary.lowStockCount,
                    outOfStock = summary.outOfStockCount
                )
            }

            item {
                CategoryValueBarCard(valuations = summary.categoryValuations)
            }

            // Recent Activity Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Recent Stock Movements", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = onOpenMovements) {
                        Text("See all")
                    }
                }
            }

            if (summary.recentMovements.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Text(
                            text = "No stock movements recorded yet. Adjust a product's stock to see live audit logs.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(summary.recentMovements, key = { it.id.ifBlank { "${it.productId}-${it.createdAt}" } }) { mov ->
                    MovementRowCard(
                        movement = mov,
                        productName = summary.productNameMap[mov.productId] ?: "Product"
                    )
                }
            }
        }
    }
}

@Composable
fun MovementRowCard(
    movement: StockMovement,
    productName: String,
    modifier: Modifier = Modifier
) {
    val (icon, tint, bg) = when (movement.movementType) {
        MovementType.STOCK_IN, MovementType.PO_RECEIVE ->
            Triple(Icons.Outlined.ArrowDownward, EmeraldSuccess, EmeraldContainer)
        MovementType.STOCK_OUT ->
            Triple(Icons.Outlined.ArrowUpward, RoseDanger, RoseContainer)
        MovementType.ADJUSTMENT ->
            Triple(Icons.Outlined.SwapVert, IndigoPrimary, IndigoContainer)
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = productName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${movement.movementType.label} • ${movement.reason.ifBlank { "No note" }}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${movement.previousQty} → ${movement.newQty}  •  ${Formatters.formatDateTime(movement.createdAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(8.dp))
            val sign = if (movement.quantityDelta > 0) "+" else ""
            Text(
                text = "$sign${movement.quantityDelta}",
                style = MaterialTheme.typography.titleMedium,
                color = tint,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
