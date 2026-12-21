package com.inventory.stockpulse.ui.manage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.inventory.stockpulse.data.model.Profile
import com.inventory.stockpulse.data.model.Supplier
import com.inventory.stockpulse.data.model.SupplierUpsert
import com.inventory.stockpulse.data.repository.AuthRepository
import com.inventory.stockpulse.data.repository.InventoryRepository
import com.inventory.stockpulse.ui.components.EmptyState
import com.inventory.stockpulse.ui.components.ErrorBanner
import com.inventory.stockpulse.ui.components.LoadingScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SuppliersUiState(
    val isLoading: Boolean = true,
    val suppliers: List<Supplier> = emptyList(),
    val error: String? = null
)

@HiltViewModel
class SuppliersViewModel @Inject constructor(
    private val repository: InventoryRepository,
    authRepository: AuthRepository
) : ViewModel() {
    val currentProfile: StateFlow<Profile?> = authRepository.currentProfile
    private val _uiState = MutableStateFlow(SuppliersUiState())
    val uiState: StateFlow<SuppliersUiState> = _uiState.asStateFlow()

    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = it.suppliers.isEmpty(), error = null) }
            repository.getSuppliers()
                .onSuccess { list -> _uiState.update { it.copy(isLoading = false, suppliers = list) } }
                .onFailure { err -> _uiState.update { it.copy(isLoading = false, error = err.localizedMessage) } }
        }
    }

    fun save(id: String?, input: SupplierUpsert) {
        viewModelScope.launch {
            val res = if (id == null) repository.createSupplier(input) else repository.updateSupplier(id, input)
            res.onSuccess { refresh() }
                .onFailure { err -> _uiState.update { it.copy(error = err.localizedMessage) } }
        }
    }

    fun delete(id: String) {
        viewModelScope.launch {
            repository.deleteSupplier(id)
                .onSuccess { refresh() }
                .onFailure { err -> _uiState.update { it.copy(error = err.localizedMessage) } }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuppliersScreen(
    onBack: () -> Unit,
    viewModel: SuppliersViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val profile by viewModel.currentProfile.collectAsStateWithLifecycle()
    var dialogOpen by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Supplier?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Suppliers") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            if (profile?.role?.canManageCatalog != false) {
                FloatingActionButton(onClick = { editing = null; dialogOpen = true }) {
                    Icon(Icons.Outlined.Add, contentDescription = "Add supplier")
                }
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            state.error?.let { ErrorBanner(it, onRetry = { viewModel.refresh() }) }
            when {
                state.isLoading -> LoadingScreen("Loading suppliers…")
                state.suppliers.isEmpty() -> EmptyState(
                    title = "No suppliers yet",
                    message = "Add vendors to link products and create purchase orders.",
                    icon = Icons.Outlined.LocalShipping
                )
                else -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.suppliers, key = { it.id }) { sup ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(sup.name, style = MaterialTheme.typography.titleMedium)
                                    sup.contactName?.takeIf { it.isNotBlank() }?.let {
                                        Text("Contact: $it", style = MaterialTheme.typography.bodyMedium)
                                    }
                                    val contactLine = listOfNotNull(
                                        sup.phone?.takeIf { it.isNotBlank() },
                                        sup.email?.takeIf { it.isNotBlank() }
                                    ).joinToString(" • ")
                                    if (contactLine.isNotBlank()) {
                                        Text(
                                            contactLine,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    sup.address?.takeIf { it.isNotBlank() }?.let {
                                        Text(
                                            it,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (profile?.role?.canManageCatalog != false) {
                                    IconButton(onClick = { editing = sup; dialogOpen = true }) {
                                        Icon(Icons.Outlined.Edit, contentDescription = "Edit")
                                    }
                                }
                                if (profile?.role?.canDelete == true) {
                                    IconButton(onClick = { viewModel.delete(sup.id) }) {
                                        Icon(
                                            Icons.Outlined.Delete,
                                            contentDescription = "Delete",
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (dialogOpen) {
        var name by remember(editing) { mutableStateOf(editing?.name.orEmpty()) }
        var contact by remember(editing) { mutableStateOf(editing?.contactName.orEmpty()) }
        var phone by remember(editing) { mutableStateOf(editing?.phone.orEmpty()) }
        var email by remember(editing) { mutableStateOf(editing?.email.orEmpty()) }
        var address by remember(editing) { mutableStateOf(editing?.address.orEmpty()) }

        AlertDialog(
            onDismissRequest = { dialogOpen = false },
            title = { Text(if (editing == null) "New Supplier" else "Edit Supplier") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Company Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = contact, onValueChange = { contact = it }, label = { Text("Contact Person") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.save(
                            editing?.id,
                            SupplierUpsert(
                                name = name.trim(),
                                contactName = contact.trim().ifBlank { null },
                                phone = phone.trim().ifBlank { null },
                                email = email.trim().ifBlank { null },
                                address = address.trim().ifBlank { null }
                            )
                        )
                        dialogOpen = false
                    },
                    enabled = name.isNotBlank()
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { dialogOpen = false }) { Text("Cancel") } }
        )
    }
}
