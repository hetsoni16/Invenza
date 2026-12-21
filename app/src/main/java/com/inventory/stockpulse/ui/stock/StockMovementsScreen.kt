package com.inventory.stockpulse.ui.stock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.inventory.stockpulse.data.model.MovementType
import com.inventory.stockpulse.ui.components.EmptyState
import com.inventory.stockpulse.ui.components.ErrorBanner
import com.inventory.stockpulse.ui.components.LoadingScreen
import com.inventory.stockpulse.ui.dashboard.MovementRowCard
import com.inventory.stockpulse.util.CsvExporter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockMovementsScreen(
    viewModel: StockMovementsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Stock History", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = {
                        val file = CsvExporter.exportMovementsCsv(
                            context,
                            state.filtered,
                            state.productNames
                        )
                        CsvExporter.shareFile(context, file, "text/csv", "Share Movement History CSV")
                    }) {
                        Icon(Icons.Outlined.Download, contentDescription = "Export CSV")
                    }
                    IconButton(onClick = { viewModel.refresh() }) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Refresh")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = state.filterType == null,
                        onClick = { viewModel.setFilter(null) },
                        label = { Text("All") }
                    )
                }
                items(MovementType.entries) { type ->
                    FilterChip(
                        selected = state.filterType == type,
                        onClick = {
                            viewModel.setFilter(if (state.filterType == type) null else type)
                        },
                        label = { Text(type.label) }
                    )
                }
            }

            state.error?.let { ErrorBanner(message = it, onRetry = { viewModel.refresh() }) }

            if (state.isLoading) {
                LoadingScreen("Loading audit log…")
            } else if (state.filtered.isEmpty()) {
                EmptyState(
                    title = "No movements yet",
                    message = "Stock-in, stock-out, adjustments, and received POs appear here automatically.",
                    icon = Icons.Outlined.History
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.filtered, key = { it.id }) { mov ->
                        MovementRowCard(
                            movement = mov,
                            productName = state.productNames[mov.productId] ?: "Product"
                        )
                    }
                }
            }
        }
    }
}
