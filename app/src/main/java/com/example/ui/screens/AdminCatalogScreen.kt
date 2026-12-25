package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CatalogProduct
import com.example.data.DataUiState
import com.example.data.OrderStatus
import com.example.data.PlantSettings
import com.example.data.ProductImageKey
import com.example.data.WaterOrder
import com.example.ui.components.GlassCard
import com.example.ui.components.LocalAsyncImage
import com.example.ui.components.formatPkr
import com.example.ui.theme.AbyssNavy
import com.example.ui.theme.AquaCyan
import com.example.ui.theme.DeepOcean
import com.example.ui.theme.GlacialMint
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCoral

private val COMMON_UNITS = listOf("jar", "pack", "case", "bottle", "set")

private enum class AdminSection(val label: String, val icon: ImageVector, val tag: String) {
    OVERVIEW("Overview", Icons.Rounded.Dashboard, "admin_tab_overview"),
    ORDERS("Orders", Icons.Rounded.LocalShipping, "admin_tab_orders"),
    PRODUCTS("Products", Icons.Rounded.Inventory2, "admin_tab_products"),
    SETTINGS("Settings", Icons.Rounded.Settings, "admin_tab_settings")
}

@Composable
fun AdminCatalogScreen(
    productsState: DataUiState<List<CatalogProduct>>,
    allOrdersState: DataUiState<List<WaterOrder>>,
    plantSettings: PlantSettings,
    isBusy: Boolean,
    adminError: String?,
    onClearAdminError: () -> Unit,
    onSeedDefaults: () -> Unit,
    onSaveProduct: (
        productId: String?,
        title: String,
        subtitle: String,
        unitLabel: String,
        unitPrice: Double,
        imageKey: ProductImageKey,
        returnable: Boolean,
        active: Boolean,
        sortOrder: Long,
        onSuccess: () -> Unit
    ) -> Unit,
    onToggleActive: (CatalogProduct, Boolean) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onUpdateOrder: (WaterOrder, OrderStatus, Long, String?, String?, () -> Unit) -> Unit,
    onDeleteOrder: (WaterOrder) -> Unit,
    onToggleAcceptingOrders: (Boolean) -> Unit,
    onSaveSettings: (PlantSettings) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var activeSection by remember { mutableStateOf(AdminSection.OVERVIEW) }
    var editingProduct by remember { mutableStateOf<CatalogProduct?>(null) }
    var showNewSheet by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<CatalogProduct?>(null) }

    val loadedProducts = (productsState as? DataUiState.Success)?.data.orEmpty()
    val loadedOrders = (allOrdersState as? DataUiState.Success)?.data.orEmpty()
    val pendingOrdersCount = loadedOrders.count { it.parsedStatus == OrderStatus.SCHEDULED }
    val editorOpen = showNewSheet || editingProduct != null

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = AquaCyan.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, AquaCyan.copy(alpha = 0.55f)),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = "Admin panel",
                                tint = AquaCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Text(
                        text = "ADMIN COMMAND CENTER",
                        style = MaterialTheme.typography.labelSmall,
                        color = GlacialMint
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = plantSettings.plantName,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(10.dp))
                // Section Switcher Pills
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AdminSection.entries) { section ->
                        val selected = activeSection == section
                        val label = if (section == AdminSection.ORDERS && pendingOrdersCount > 0) {
                            "${section.label} ($pendingOrdersCount)"
                        } else {
                            section.label
                        }
                        Surface(
                            onClick = {
                                activeSection = section
                                onClearAdminError()
                            },
                            shape = CircleShape,
                            color = if (selected) AquaCyan else GlassSurface.copy(alpha = 0.8f),
                            border = BorderStroke(
                                1.dp,
                                when {
                                    selected -> AquaCyan
                                    section == AdminSection.ORDERS && pendingOrdersCount > 0 -> StatusAmber.copy(alpha = 0.7f)
                                    else -> GlassBorder.copy(alpha = 0.5f)
                                }
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag(section.tag)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            ) {
                                Icon(
                                    imageVector = section.icon,
                                    contentDescription = null,
                                    tint = if (selected) AbyssNavy else AquaCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) AbyssNavy else MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                    }
                }
            }

            when (activeSection) {
                AdminSection.OVERVIEW -> AdminOverviewTab(
                    ordersState = allOrdersState,
                    products = loadedProducts,
                    settings = plantSettings,
                    onToggleAcceptingOrders = onToggleAcceptingOrders,
                    onJumpToOrders = { activeSection = AdminSection.ORDERS },
                    onJumpToProducts = { activeSection = AdminSection.PRODUCTS }
                )
                AdminSection.ORDERS -> AdminOrdersTab(
                    ordersState = allOrdersState,
                    catalog = loadedProducts,
                    isBusy = isBusy,
                    adminError = adminError,
                    onClearAdminError = onClearAdminError,
                    onUpdateOrder = onUpdateOrder,
                    onDeleteOrder = onDeleteOrder
                )
                AdminSection.PRODUCTS -> AdminProductsTabContent(
                    productsState = productsState,
                    loadedProducts = loadedProducts,
                    isBusy = isBusy,
                    onSeedDefaults = onSeedDefaults,
                    onEdit = { product ->
                        onClearAdminError()
                        editingProduct = product
                    },
                    onToggleActive = onToggleActive,
                    onDelete = { pendingDelete = it }
                )
                AdminSection.SETTINGS -> AdminSettingsTab(
                    settings = plantSettings,
                    isBusy = isBusy,
                    adminError = adminError,
                    onClearAdminError = onClearAdminError,
                    onSaveSettings = onSaveSettings
                )
            }
        }

        if (activeSection == AdminSection.PRODUCTS) {
            FloatingActionButton(
                onClick = {
                    onClearAdminError()
                    showNewSheet = true
                },
                containerColor = AquaCyan,
                contentColor = AbyssNavy,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(18.dp)
                    .testTag("admin_add_product_fab")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Add Product",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }

    if (editorOpen) {
        ProductEditorSheet(
            existing = editingProduct,
            nextSortOrder = (loadedProducts.maxOfOrNull { it.sortOrder } ?: -1L) + 1L,
            isBusy = isBusy,
            serverError = adminError,
            onClearError = onClearAdminError,
            onDismiss = {
                showNewSheet = false
                editingProduct = null
                onClearAdminError()
            },
            onSave = { title, subtitle, unitLabel, price, imageKey, returnable, active, sortOrder ->
                onSaveProduct(
                    editingProduct?.id,
                    title,
                    subtitle,
                    unitLabel,
                    price,
                    imageKey,
                    returnable,
                    active,
                    sortOrder
                ) {
                    showNewSheet = false
                    editingProduct = null
                    onClearAdminError()
                }
            }
        )
    }

    val toDelete = pendingDelete
    if (toDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            containerColor = DeepOcean,
            title = { Text("Delete Product?", color = MaterialTheme.colorScheme.onBackground) },
            text = {
                Text(
                    "Remove \"${toDelete.title}\" from the catalog? Existing past orders will keep their recorded title and price.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProduct(toDelete.id)
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StatusCoral,
                        contentColor = AbyssNavy
                    ),
                    modifier = Modifier.testTag("admin_confirm_delete_btn")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel", color = AquaCyan)
                }
            }
        )
    }
}

@Composable
private fun AdminProductsTabContent(
    productsState: DataUiState<List<CatalogProduct>>,
    loadedProducts: List<CatalogProduct>,
    isBusy: Boolean,
    onSeedDefaults: () -> Unit,
    onEdit: (CatalogProduct) -> Unit,
    onToggleActive: (CatalogProduct, Boolean) -> Unit,
    onDelete: (CatalogProduct) -> Unit
) {
    when (productsState) {
        DataUiState.Loading -> {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                CircularProgressIndicator(color = AquaCyan)
            }
        }
        is DataUiState.Error -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp)
            ) {
                GlassCard(borderColor = StatusCoral.copy(alpha = 0.5f)) {
                    Text(
                        text = productsState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = StatusCoral
                    )
                }
            }
        }
        is DataUiState.Success -> {
            if (loadedProducts.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(28.dp)
                ) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WaterDrop,
                                contentDescription = null,
                                tint = AquaCyan,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "No cloud products yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Load the starter Aqua Meezan products or add your own custom jar.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = onSeedDefaults,
                                enabled = !isBusy,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AquaCyan,
                                    contentColor = AbyssNavy
                                ),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("admin_seed_defaults_btn")
                            ) {
                                Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Seed Default Products")
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(loadedProducts, key = { it.id }) { product ->
                        AdminProductCard(
                            product = product,
                            onEdit = { onEdit(product) },
                            onToggleActive = { active -> onToggleActive(product, active) },
                            onDelete = { onDelete(product) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminProductCard(
    product: CatalogProduct,
    onEdit: () -> Unit,
    onToggleActive: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    GlassCard(
        borderColor = if (product.active) AquaCyan.copy(alpha = 0.42f) else GlassBorder.copy(alpha = 0.4f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_product_card_${product.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .size(66.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(AbyssNavy.copy(alpha = 0.65f))
            ) {
                LocalAsyncImage(
                    resId = product.imageRes,
                    contentDescription = product.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = product.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (product.active) {
                        MaterialTheme.colorScheme.onBackground
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${formatPkr(product.unitPrice)} / ${product.unitLabel}",
                    style = MaterialTheme.typography.labelMedium,
                    color = GlacialMint
                )
                Text(
                    text = product.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = if (product.returnable) AquaCyan.copy(alpha = 0.14f) else GlassSurface
                    ) {
                        Text(
                            text = if (product.returnable) "Returnable" else "One-way",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (product.returnable) AquaCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Surface(shape = CircleShape, color = GlassSurface) {
                        Text(
                            text = "#${product.sortOrder}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Switch(
                checked = product.active,
                onCheckedChange = onToggleActive,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = AbyssNavy,
                    checkedTrackColor = GlacialMint
                ),
                modifier = Modifier.testTag("admin_active_switch_${product.id}")
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (product.active) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                    contentDescription = null,
                    tint = if (product.active) GlacialMint else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (product.active) "Visible to customers" else "Hidden from catalog",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (product.active) GlacialMint else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedButton(
                onClick = onEdit,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, AquaCyan.copy(alpha = 0.55f)),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("admin_edit_btn_${product.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = null,
                    tint = AquaCyan,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Edit", color = AquaCyan)
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("admin_delete_btn_${product.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete ${product.title}",
                    tint = StatusCoral,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductEditorSheet(
    existing: CatalogProduct?,
    nextSortOrder: Long,
    isBusy: Boolean,
    serverError: String?,
    onClearError: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        subtitle: String,
        unitLabel: String,
        unitPrice: Double,
        imageKey: ProductImageKey,
        returnable: Boolean,
        active: Boolean,
        sortOrder: Long
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val focusManager = LocalFocusManager.current

    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var subtitle by remember(existing) { mutableStateOf(existing?.subtitle.orEmpty()) }
    var priceText by remember(existing) {
        mutableStateOf(
            if (existing != null) {
                val p = existing.unitPrice
                if (p % 1.0 == 0.0) p.toInt().toString() else p.toString()
            } else ""
        )
    }
    var unitLabel by remember(existing) { mutableStateOf(existing?.unitLabel ?: "jar") }
    var imageKey by remember(existing) { mutableStateOf(existing?.parsedImageKey ?: ProductImageKey.JAR) }
    var returnable by remember(existing) { mutableStateOf(existing?.returnable ?: true) }
    var active by remember(existing) { mutableStateOf(existing?.active ?: true) }
    var sortOrder by remember(existing) { mutableLongStateOf(existing?.sortOrder ?: nextSortOrder) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = AquaCyan,
        unfocusedBorderColor = GlassBorder,
        errorBorderColor = StatusCoral,
        focusedContainerColor = GlassSurface,
        unfocusedContainerColor = GlassSurface,
        errorContainerColor = GlassSurface
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DeepOcean
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            Text(
                text = if (existing == null) "Add New Product" else "Edit Product",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = if (existing == null) {
                    "Example: 12L Slim Dispenser Jar"
                } else {
                    "Update title, price, or visibility in real time."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = title,
                onValueChange = { title = it; validationError = null; onClearError() },
                label = { Text("Product Name") },
                placeholder = { Text("e.g. 12L Slim Dispenser Jar") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = textFieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_title_input")
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = priceText,
                onValueChange = { priceText = it; validationError = null; onClearError() },
                label = { Text("Unit Price (PKR)") },
                placeholder = { Text("e.g. 180") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(14.dp),
                colors = textFieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_price_input")
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = subtitle,
                onValueChange = { subtitle = it; onClearError() },
                label = { Text("Subtitle / Description") },
                placeholder = { Text("e.g. Compact RO + UV mineral jar") },
                singleLine = false,
                maxLines = 2,
                shape = RoundedCornerShape(14.dp),
                colors = textFieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_subtitle_input")
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text("Unit Label", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(COMMON_UNITS) { unit ->
                    FilterChip(
                        selected = unitLabel.equals(unit, ignoreCase = true),
                        onClick = { unitLabel = unit },
                        label = { Text(unit) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AquaCyan,
                            selectedLabelColor = AbyssNavy
                        )
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text("Image Template", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ProductImageKey.entries.forEach { key ->
                    val selected = imageKey == key
                    Surface(
                        onClick = { imageKey = key },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) AquaCyan.copy(alpha = 0.2f) else GlassSurface,
                        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) AquaCyan else GlassBorder),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("admin_image_${key.name.lowercase()}")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(10.dp)) {
                            LocalAsyncImage(
                                resId = key.resId,
                                contentDescription = key.label,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = key.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) AquaCyan else MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = GlassSurfaceElevated.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, GlassBorder.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Returnable Jar", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = returnable,
                            onCheckedChange = { returnable = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = AbyssNavy, checkedTrackColor = AquaCyan),
                            modifier = Modifier.testTag("admin_returnable_switch")
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Visible to Customers", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = active,
                            onCheckedChange = { active = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = AbyssNavy, checkedTrackColor = GlacialMint),
                            modifier = Modifier.testTag("admin_visible_switch")
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Display Order", style = MaterialTheme.typography.bodyMedium)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { if (sortOrder > 0L) sortOrder-- }, enabled = sortOrder > 0L) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Move earlier", tint = AquaCyan)
                            }
                            Text(
                                text = sortOrder.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                color = GlacialMint,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                            IconButton(onClick = { if (sortOrder < 999L) sortOrder++ }, enabled = sortOrder < 999L) {
                                Icon(Icons.Rounded.Add, contentDescription = "Move later", tint = AquaCyan)
                            }
                        }
                    }
                }
            }
            val displayedError = serverError ?: validationError
            if (displayedError != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StatusCoral.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, StatusCoral.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = StatusCoral, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(displayedError, style = MaterialTheme.typography.bodySmall, color = StatusCoral)
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = {
                    focusManager.clearFocus()
                    val cleanTitle = title.trim()
                    val parsedPrice = priceText.trim().toDoubleOrNull()
                    when {
                        cleanTitle.length < 2 -> validationError = "Please enter a product name (at least 2 characters)."
                        parsedPrice == null || parsedPrice < 0.0 || parsedPrice > 500000.0 ->
                            validationError = "Enter a valid PKR price between 0 and 500,000."
                        else -> {
                            validationError = null
                            onSave(
                                cleanTitle,
                                subtitle.trim().ifEmpty { "Aqua Meezan purified mineral water" },
                                unitLabel.trim().ifEmpty { "jar" },
                                parsedPrice,
                                imageKey,
                                returnable,
                                active,
                                sortOrder
                            )
                        }
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AquaCyan, contentColor = AbyssNavy),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("admin_save_product_btn")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = AbyssNavy, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Saving…", style = MaterialTheme.typography.labelLarge)
                } else {
                    Text(
                        text = if (existing == null) "Save Product" else "Save Changes",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}
