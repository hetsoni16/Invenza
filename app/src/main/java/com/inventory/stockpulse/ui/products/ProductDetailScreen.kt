package com.inventory.stockpulse.ui.products

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.inventory.stockpulse.data.model.MovementType
import com.inventory.stockpulse.ui.components.ConfirmDialog
import com.inventory.stockpulse.ui.components.ErrorBanner
import com.inventory.stockpulse.ui.components.LoadingScreen
import com.inventory.stockpulse.ui.components.StockStatusBadge
import com.inventory.stockpulse.ui.dashboard.MovementRowCard
import com.inventory.stockpulse.ui.theme.EmeraldSuccess
import com.inventory.stockpulse.ui.theme.RoseDanger
import com.inventory.stockpulse.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailScreen(
    productId: String,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    viewModel: ProductsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val profile by viewModel.currentProfile.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var activeAdjustType by remember { mutableStateOf<MovementType?>(null) }
    var showArchiveConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(productId) {
        viewModel.loadProductDetail(productId)
    }

    LaunchedEffect(state.actionMessage) {
        state.actionMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessages()
        }
    }

    val product = state.selectedProduct

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(product?.sku ?: "Product Detail") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (product != null && profile?.role?.canManageCatalog != false) {
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit product")
                        }
                    }
                    if (product != null && profile?.role?.canDelete == true) {
                        IconButton(onClick = { showArchiveConfirm = true }) {
                            Icon(Icons.Outlined.Archive, contentDescription = "Archive product")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (state.isLoading && product == null) {
            Box(Modifier.padding(innerPadding)) {
                LoadingScreen("Loading product…")
            }
            return@Scaffold
        }

        if (product == null) {
            Box(Modifier.padding(innerPadding)) {
                ErrorBanner(message = state.error ?: "Product not found.", onRetry = {
                    viewModel.loadProductDetail(productId)
                })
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
                item { ErrorBanner(message = err) }
            }

            // Image & headline card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        if (!product.imageUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = product.imageUrl,
                                contentDescription = product.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(190.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            Spacer(Modifier.height(14.dp))
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(110.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.Inventory2,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(44.dp)
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(product.name, style = MaterialTheme.typography.headlineMedium)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "SKU: ${product.sku}" + (product.barcode?.let { " • Barcode: $it" } ?: ""),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StockStatusBadge(product.stockStatus)
                        }

                        Spacer(Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("On Hand", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = "${product.quantity} ${product.unit}",
                                    style = MaterialTheme.typography.headlineLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Retail Value", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = Formatters.currency(product.totalRetailValue),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // Stock In / Stock Out / Adjust Actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { activeAdjustType = MovementType.STOCK_IN },
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Stock In")
                    }
                    Button(
                        onClick = { activeAdjustType = MovementType.STOCK_OUT },
                        colors = ButtonDefaults.buttonColors(containerColor = RoseDanger),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Remove, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Out")
                    }
                    FilledTonalButton(
                        onClick = { activeAdjustType = MovementType.ADJUSTMENT },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.SwapVert, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Adjust")
                    }
                }
            }

            // Specifications card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Product Details", style = MaterialTheme.typography.titleMedium)
                        DetailRow("Category", state.categoryNameMap[product.categoryId] ?: "Uncategorized")
                        DetailRow("Supplier", state.supplierNameMap[product.supplierId] ?: "Not linked")
                        DetailRow("Cost Price", Formatters.currency(product.costPrice))
                        DetailRow("Selling Price", Formatters.currency(product.unitPrice))
                        DetailRow("Reorder Level", "${product.reorderLevel} ${product.unit}")
                        DetailRow("Bin / Shelf", product.locationBin ?: "—")
                        if (!product.description.isNullOrBlank()) {
                            HorizontalDivider(Modifier.padding(vertical = 4.dp))
                            Text(product.description, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            // History header
            item {
                Text("Movement History", style = MaterialTheme.typography.titleMedium)
            }

            if (state.selectedProductMovements.isEmpty()) {
                item {
                    Text(
                        text = "No stock changes logged for this product yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(state.selectedProductMovements, key = { it.id }) { mov ->
                    MovementRowCard(movement = mov, productName = product.name)
                }
            }
        }
    }

    activeAdjustType?.let { type ->
        StockAdjustDialog(
            type = type,
            currentQty = product?.quantity ?: 0,
            unit = product?.unit ?: "pcs",
            onDismiss = { activeAdjustType = null },
            onSubmit = { qty, reason ->
                activeAdjustType = null
                viewModel.adjustStock(productId, type, qty, reason)
            }
        )
    }

    if (showArchiveConfirm) {
        ConfirmDialog(
            title = "Archive Product?",
            message = "This hides ${product?.name} from active inventory while preserving its movement history.",
            confirmLabel = "Archive",
            isDestructive = true,
            onConfirm = {
                showArchiveConfirm = false
                viewModel.archiveProduct(productId, onDone = onBack)
            },
            onDismiss = { showArchiveConfirm = false }
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun StockAdjustDialog(
    type: MovementType,
    currentQty: Int,
    unit: String,
    onDismiss: () -> Unit,
    onSubmit: (Int, String) -> Unit
) {
    var qtyText by remember { mutableStateOf(if (type == MovementType.ADJUSTMENT) currentQty.toString() else "") }
    var reason by remember { mutableStateOf("") }
    val qtyLabel = when (type) {
        MovementType.STOCK_IN -> "Quantity to add ($unit)"
        MovementType.STOCK_OUT -> "Quantity to remove ($unit)"
        else -> "New counted quantity ($unit)"
    }
    val parsed = qtyText.toIntOrNull()
    val valid = parsed != null && if (type == MovementType.ADJUSTMENT) parsed >= 0 else parsed > 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(type.label) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Current stock: $currentQty $unit",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it.filter(Char::isDigit) },
                    label = { Text(qtyLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason / Reference Note") },
                    placeholder = { Text("e.g. Sale, Restock, Damage, Audit") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(parsed!!, reason) },
                enabled = valid
            ) {
                Text("Confirm")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
