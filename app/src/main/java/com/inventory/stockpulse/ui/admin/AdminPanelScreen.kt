package com.inventory.stockpulse.ui.admin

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.inventory.stockpulse.data.model.Product
import com.inventory.stockpulse.data.model.Profile
import com.inventory.stockpulse.data.model.StockMovement
import com.inventory.stockpulse.data.model.UserRole
import com.inventory.stockpulse.ui.components.ConfirmDialog
import com.inventory.stockpulse.ui.components.EmptyState
import com.inventory.stockpulse.ui.components.ErrorBanner
import com.inventory.stockpulse.ui.components.LoadingScreen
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
fun AdminPanelScreen(
    onBack: () -> Unit,
    viewModel: AdminPanelViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currentProfile by viewModel.currentProfile.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedTab by remember { mutableIntStateOf(0) }
    var editingRoleUser by remember { mutableStateOf<Profile?>(null) }
    var deleteCandidate by remember { mutableStateOf<Product?>(null) }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Admin Panel", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.refresh() }) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Refresh")
                    }
                }
            )
        }
    ) { innerPadding ->
        // Safety guard: even if someone navigated here directly, block non-admins
        if (currentProfile != null && currentProfile?.role != UserRole.ADMIN) {
            Box(Modifier.fillMaxSize().padding(innerPadding)) {
                EmptyState(
                    title = "Admin access required",
                    message = "Only Admin users can manage team roles, audit activity, and archived SKUs.",
                    icon = Icons.Outlined.AdminPanelSettings
                )
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Quick Admin Stats Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MiniStatCard(
                    label = "Users",
                    value = state.profiles.size.toString(),
                    color = IndigoPrimary,
                    bg = IndigoContainer,
                    modifier = Modifier.weight(1f)
                )
                MiniStatCard(
                    label = "Others' Actions",
                    value = state.otherUsersActivityCount.toString(),
                    color = TealSecondary,
                    bg = TealContainer,
                    modifier = Modifier.weight(1f)
                )
                MiniStatCard(
                    label = "Archived",
                    value = state.archivedProducts.size.toString(),
                    color = AmberWarning,
                    bg = AmberContainer,
                    modifier = Modifier.weight(1f)
                )
            }

            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Team") },
                    icon = { Icon(Icons.Outlined.Group, null, modifier = Modifier.size(18.dp)) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Activity") },
                    icon = { Icon(Icons.Outlined.History, null, modifier = Modifier.size(18.dp)) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Archived") },
                    icon = { Icon(Icons.Outlined.Archive, null, modifier = Modifier.size(18.dp)) }
                )
            }

            state.error?.let {
                ErrorBanner(message = it, onRetry = { viewModel.refresh() })
            }

            if (state.isLoading) {
                LoadingScreen("Loading admin data…")
            } else {
                when (selectedTab) {
                    0 -> TeamRolesTab(
                        profiles = state.profiles,
                        currentUserId = state.currentUserId,
                        onChangeRole = { editingRoleUser = it }
                    )
                    1 -> TeamActivityTab(
                        movements = state.displayedActivity,
                        othersOnly = state.othersOnly,
                        profileMap = state.profileMap,
                        productNames = state.productNames,
                        currentUserId = state.currentUserId,
                        onToggleOthersOnly = viewModel::setOthersOnly
                    )
                    2 -> ArchivedProductsTab(
                        products = state.archivedProducts,
                        isBusy = state.isBusy,
                        onRestore = viewModel::restoreProduct,
                        onDeleteForever = { deleteCandidate = it }
                    )
                }
            }
        }
    }

    editingRoleUser?.let { target ->
        ChangeRoleDialog(
            user = target,
            onDismiss = { editingRoleUser = null },
            onSelect = { newRole ->
                editingRoleUser = null
                viewModel.updateUserRole(target, newRole)
            }
        )
    }

    deleteCandidate?.let { product ->
        ConfirmDialog(
            title = "Delete Permanently?",
            message = "Remove ${product.name} (${product.sku}) and its history permanently? This cannot be undone.",
            confirmLabel = "Delete Forever",
            isDestructive = true,
            onConfirm = {
                deleteCandidate = null
                viewModel.deletePermanently(product)
            },
            onDismiss = { deleteCandidate = null }
        )
    }
}

@Composable
private fun MiniStatCard(
    label: String,
    value: String,
    color: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TeamRolesTab(
    profiles: List<Profile>,
    currentUserId: String?,
    onChangeRole: (Profile) -> Unit
) {
    if (profiles.isEmpty()) {
        EmptyState(
            title = "No team members yet",
            message = "Registered users will appear here so you can manage their roles.",
            icon = Icons.Outlined.Group
        )
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(profiles, key = { it.id }) { user ->
            val isSelf = user.id == currentUserId
            val displayName = user.fullName.ifBlank { user.email.substringBefore("@") }
            val (roleBg, roleFg) = roleBadgeColors(user.role)

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(roleBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = displayName.take(1).uppercase(),
                            style = MaterialTheme.typography.titleMedium,
                            color = roleFg,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = if (isSelf) "$displayName (You)" else displayName,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = user.email,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(color = roleBg, shape = RoundedCornerShape(50)) {
                                Text(
                                    text = user.role.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = roleFg,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            user.createdAt?.let {
                                Text(
                                    text = "Joined ${Formatters.formatDateOnly(it)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    if (!isSelf) {
                        OutlinedButton(onClick = { onChangeRole(user) }) {
                            Text("Role")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TeamActivityTab(
    movements: List<StockMovement>,
    othersOnly: Boolean,
    profileMap: Map<String, Profile>,
    productNames: Map<String, String>,
    currentUserId: String?,
    onToggleOthersOnly: (Boolean) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = othersOnly,
                onClick = { onToggleOthersOnly(true) },
                label = { Text("Other Users Only") }
            )
            FilterChip(
                selected = !othersOnly,
                onClick = { onToggleOthersOnly(false) },
                label = { Text("All Users") }
            )
        }

        if (movements.isEmpty()) {
            EmptyState(
                title = if (othersOnly) "No activity from other users yet" else "No activity recorded",
                message = if (othersOnly) {
                    "When Managers or Staff update stock or receive POs, their actions will appear here with their name and role."
                } else {
                    "Stock changes and PO receipts across your team appear here."
                },
                icon = Icons.Outlined.History
            )
            return
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(movements, key = { it.id }) { mov ->
                val actor = mov.performedBy?.let { profileMap[it] }
                val actorName = when {
                    actor != null && actor.id == currentUserId -> "${actor.fullName.ifBlank { actor.email }} (You)"
                    actor != null -> actor.fullName.ifBlank { actor.email }
                    else -> "Unknown User"
                }
                val productName = productNames[mov.productId] ?: "Product"

                TeamActivityRowCard(
                    movement = mov,
                    actorName = actorName,
                    actorRole = actor?.role,
                    productName = productName
                )
            }
        }
    }
}

@Composable
private fun TeamActivityRowCard(
    movement: StockMovement,
    actorName: String,
    actorRole: UserRole?,
    productName: String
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
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top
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
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = actorName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    actorRole?.let { role ->
                        val (rBg, rFg) = roleBadgeColors(role)
                        Surface(color = rBg, shape = RoundedCornerShape(50)) {
                            Text(
                                text = role.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = rFg,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "${movement.movementType.label}: $productName",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "${movement.previousQty} → ${movement.newQty}" +
                        if (movement.reason.isNotBlank()) " • ${movement.reason}" else "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = Formatters.formatDateTime(movement.createdAt),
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

@Composable
private fun ArchivedProductsTab(
    products: List<Product>,
    isBusy: Boolean,
    onRestore: (Product) -> Unit,
    onDeleteForever: (Product) -> Unit
) {
    if (products.isEmpty()) {
        EmptyState(
            title = "No archived products",
            message = "Products you archive appear here so you can restore or permanently delete them.",
            icon = Icons.Outlined.Archive
        )
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(products, key = { it.id }) { product ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(product.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "${product.sku} • Qty: ${product.quantity} ${product.unit}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onRestore(product) }, enabled = !isBusy) {
                        Icon(
                            Icons.Outlined.RestoreFromTrash,
                            contentDescription = "Restore product",
                            tint = EmeraldSuccess
                        )
                    }
                    IconButton(onClick = { onDeleteForever(product) }, enabled = !isBusy) {
                        Icon(
                            Icons.Outlined.DeleteForever,
                            contentDescription = "Delete permanently",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChangeRoleDialog(
    user: Profile,
    onDismiss: () -> Unit,
    onSelect: (UserRole) -> Unit
) {
    var picked by remember { mutableStateOf(user.role) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Change Role") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = user.fullName.ifBlank { user.email },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                UserRole.entries.forEach { role ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        RadioButton(
                            selected = picked == role,
                            onClick = { picked = role }
                        )
                        Column {
                            Text(role.displayName, style = MaterialTheme.typography.titleMedium)
                            val desc = when (role) {
                                UserRole.ADMIN -> "Full control + roles & deletes"
                                UserRole.MANAGER -> "Manage catalog & POs, no deletes"
                                UserRole.STAFF -> "View + stock in/out/adjust"
                            }
                            Text(
                                desc,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSelect(picked) }) {
                Text("Save Role")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

private fun roleBadgeColors(role: UserRole): Pair<Color, Color> = when (role) {
    UserRole.ADMIN -> IndigoContainer to IndigoPrimary
    UserRole.MANAGER -> TealContainer to TealSecondary
    UserRole.STAFF -> AmberContainer to AmberWarning
}
