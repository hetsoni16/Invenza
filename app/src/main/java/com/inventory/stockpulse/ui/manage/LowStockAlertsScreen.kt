package com.inventory.stockpulse.ui.manage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.inventory.stockpulse.data.model.StockStatus
import com.inventory.stockpulse.ui.components.EmptyState
import com.inventory.stockpulse.ui.components.ErrorBanner
import com.inventory.stockpulse.ui.components.LoadingScreen
import com.inventory.stockpulse.ui.products.ProductListCard
import com.inventory.stockpulse.ui.products.ProductsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LowStockAlertsScreen(
    onBack: () -> Unit,
    onProductClick: (String) -> Unit,
    onCreatePo: () -> Unit,
    viewModel: ProductsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val profile by viewModel.currentProfile.collectAsStateWithLifecycle()
    val alertProducts = state.products
        .filter { it.stockStatus != StockStatus.IN_STOCK }
        .sortedBy { it.quantity }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Low Stock Alerts (${alertProducts.size})") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            if (alertProducts.isNotEmpty() && profile?.role?.canManageCatalog != false) {
                ExtendedFloatingActionButton(
                    onClick = onCreatePo,
                    icon = { Icon(Icons.Outlined.ReceiptLong, contentDescription = null) },
                    text = { Text("Create PO") }
                )
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            state.error?.let { ErrorBanner(it, onRetry = { viewModel.refresh() }) }
            when {
                state.isLoading -> LoadingScreen("Checking stock thresholds…")
                alertProducts.isEmpty() -> EmptyState(
                    title = "All stock levels healthy!",
                    message = "Every active product is above its minimum reorder threshold.",
                    icon = Icons.Outlined.CheckCircle
                )
                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(alertProducts, key = { it.id }) { product ->
                        ProductListCard(
                            product = product,
                            categoryName = state.categoryNameMap[product.categoryId] ?: "Uncategorized",
                            onClick = { onProductClick(product.id) }
                        )
                    }
                }
            }
        }
    }
}
