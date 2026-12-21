package com.inventory.stockpulse.ui.manage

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.inventory.stockpulse.data.model.UserRole
import com.inventory.stockpulse.ui.auth.AuthViewModel
import com.inventory.stockpulse.ui.products.ProductsViewModel
import com.inventory.stockpulse.util.CsvExporter
import com.inventory.stockpulse.util.PdfExporter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreScreen(
    authViewModel: AuthViewModel,
    onOpenCategories: () -> Unit,
    onOpenSuppliers: () -> Unit,
    onOpenAlerts: () -> Unit,
    onOpenPurchaseOrders: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    productsViewModel: ProductsViewModel = hiltViewModel()
) {
    val profile by authViewModel.currentProfile.collectAsStateWithLifecycle()
    val productState by productsViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("More & Settings", fontWeight = FontWeight.Bold) })
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Profile Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val initials = (profile?.fullName?.ifBlank { profile?.email ?: "U" } ?: "U")
                            .take(1).uppercase()
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                initials,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                profile?.fullName?.ifBlank { "Team Member" } ?: "Signed In",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                profile?.email.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = profile?.role?.displayName ?: "Staff",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Admin-only section
            if (profile?.role == UserRole.ADMIN) {
                item {
                    Text(
                        "Administration",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        MenuRow(
                            "Admin Panel",
                            "Manage team roles, activity & archived SKUs",
                            Icons.Outlined.AdminPanelSettings,
                            onOpenAdminPanel
                        )
                    }
                }
            }

            // Management Hub
            item {
                Text("Inventory Management", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column {
                        MenuRow("Categories", "Organize SKUs and chart colors", Icons.Outlined.Category, onOpenCategories)
                        HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                        MenuRow("Suppliers", "Vendor directory & contacts", Icons.Outlined.LocalShipping, onOpenSuppliers)
                        HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                        MenuRow("Purchase Orders", "Create and receive stock orders", Icons.Outlined.ReceiptLong, onOpenPurchaseOrders)
                        HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                        MenuRow("Low Stock Alerts", "Items below reorder threshold", Icons.Outlined.WarningAmber, onOpenAlerts)
                    }
                }
            }

            // Reports & Exports
            item {
                Text("Reports & Export", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column {
                        MenuRow(
                            "Export Inventory CSV",
                            "Spreadsheet compatible with Excel / Sheets",
                            Icons.Outlined.Download
                        ) {
                            val file = CsvExporter.exportProductsCsv(
                                context,
                                productState.products,
                                productState.categoryNameMap,
                                productState.supplierNameMap
                            )
                            CsvExporter.shareFile(context, file, "text/csv", "Share Inventory CSV")
                        }
                        HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                        MenuRow(
                            "Export Valuation PDF Report",
                            "Formatted A4 report with totals",
                            Icons.Outlined.PictureAsPdf
                        ) {
                            val file = PdfExporter.exportInventoryPdf(
                                context,
                                productState.products,
                                productState.categoryNameMap
                            )
                            CsvExporter.shareFile(context, file, "application/pdf", "Share Inventory PDF")
                        }
                    }
                }
            }

            // Sign Out
            item {
                OutlinedButton(
                    onClick = { authViewModel.signOut() },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Sign Out")
                }
            }
        }
    }
}

@Composable
private fun MenuRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Surface(onClick = onClick) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
                Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
