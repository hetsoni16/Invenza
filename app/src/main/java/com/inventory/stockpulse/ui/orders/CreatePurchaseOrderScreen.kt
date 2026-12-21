package com.inventory.stockpulse.ui.orders

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.inventory.stockpulse.ui.components.ErrorBanner
import com.inventory.stockpulse.util.Formatters
import java.time.LocalDate

private data class DraftPoLine(
    val productId: String,
    val productName: String,
    val qty: Int,
    val unitCost: Double
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePurchaseOrderScreen(
    onBack: () -> Unit,
    onCreated: () -> Unit,
    viewModel: PurchaseOrdersViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    var poNumber by remember { mutableStateOf("PO-${LocalDate.now().year}-${(100..999).random()}") }
    var selectedSupplierId by remember { mutableStateOf<String?>(null) }
    var expectedDate by remember { mutableStateOf(LocalDate.now().plusDays(5).toString()) }
    var notes by remember { mutableStateOf("") }

    var supExpanded by remember { mutableStateOf(false) }
    var prodExpanded by remember { mutableStateOf(false) }
    var pickedProductId by remember { mutableStateOf<String?>(null) }
    var pickedQty by remember { mutableStateOf("10") }

    val lineItems = remember { mutableStateListOf<DraftPoLine>() }
    val totalAmount = lineItems.sumOf { it.qty * it.unitCost }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Create Purchase Order") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            state.error?.let { ErrorBanner(it) }

            OutlinedTextField(
                value = poNumber,
                onValueChange = { poNumber = it.uppercase() },
                label = { Text("PO Number *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            ExposedDropdownMenuBox(
                expanded = supExpanded,
                onExpandedChange = { supExpanded = !supExpanded }
            ) {
                val supName = state.suppliers.find { it.id == selectedSupplierId }?.name ?: "Select Supplier *"
                OutlinedTextField(
                    value = supName,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Supplier") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(supExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(
                    expanded = supExpanded,
                    onDismissRequest = { supExpanded = false }
                ) {
                    state.suppliers.forEach { sup ->
                        DropdownMenuItem(
                            text = { Text(sup.name) },
                            onClick = { selectedSupplierId = sup.id; supExpanded = false }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = expectedDate,
                onValueChange = { expectedDate = it },
                label = { Text("Expected Delivery (YYYY-MM-DD)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Add line item card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Add Line Item", style = MaterialTheme.typography.titleMedium)
                    ExposedDropdownMenuBox(
                        expanded = prodExpanded,
                        onExpandedChange = { prodExpanded = !prodExpanded }
                    ) {
                        val prodName = state.products.find { it.id == pickedProductId }?.name ?: "Select Product"
                        OutlinedTextField(
                            value = prodName,
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(prodExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = prodExpanded,
                            onDismissRequest = { prodExpanded = false }
                        ) {
                            state.products.forEach { p ->
                                DropdownMenuItem(
                                    text = { Text("${p.name} (Stock: ${p.quantity})") },
                                    onClick = { pickedProductId = p.id; prodExpanded = false }
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = pickedQty,
                            onValueChange = { pickedQty = it.filter(Char::isDigit) },
                            label = { Text("Order Qty") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = {
                                val product = state.products.find { it.id == pickedProductId } ?: return@OutlinedButton
                                val qty = pickedQty.toIntOrNull()?.takeIf { it > 0 } ?: return@OutlinedButton
                                lineItems.add(DraftPoLine(product.id, product.name, qty, product.costPrice))
                                pickedProductId = null
                                pickedQty = "10"
                            },
                            enabled = pickedProductId != null
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null)
                            Text("Add")
                        }
                    }
                }
            }

            lineItems.forEachIndexed { index, line ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(line.productName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${line.qty} × ${Formatters.currency(line.unitCost)} = ${Formatters.currency(line.qty * line.unitCost)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { lineItems.removeAt(index) }) {
                            Icon(Icons.Outlined.Delete, contentDescription = "Remove", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(4.dp))

            Text(
                text = "Order Total: ${Formatters.currency(totalAmount)}",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )

            Button(
                onClick = {
                    val supplierId = selectedSupplierId ?: return@Button
                    viewModel.createOrder(
                        poNumber = poNumber,
                        supplierId = supplierId,
                        expectedDate = expectedDate.ifBlank { null },
                        notes = notes.ifBlank { null },
                        lineItems = lineItems.map { Triple(it.productId, it.qty, it.unitCost) },
                        onCreated = onCreated
                    )
                },
                enabled = poNumber.isNotBlank() && selectedSupplierId != null && lineItems.isNotEmpty() && !state.isSaving,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Place Purchase Order", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
