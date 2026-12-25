package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.WaterDrop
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CatalogProduct
import com.example.data.DEFAULT_CATALOG_PRODUCTS
import com.example.data.DELIVERY_SLOTS
import com.example.data.DataUiState
import com.example.data.OrderStatus
import com.example.data.PlantSettings
import com.example.data.WaterOrder
import com.example.data.formatPakistaniPhoneDisplay
import com.example.data.normalizePakistaniPhone
import com.example.data.resolveProductImageRes
import com.example.ui.components.GlassCard
import com.example.ui.components.LocalAsyncImage
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatPkr
import com.example.ui.theme.AbyssNavy
import com.example.ui.theme.AquaCyan
import com.example.ui.theme.DeepOcean
import com.example.ui.theme.GlacialMint
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.StatusCoral
import com.example.ui.theme.StatusEmerald

@Composable
fun OrdersScreen(
    catalog: List<CatalogProduct>,
    plantSettings: PlantSettings,
    ordersState: DataUiState<List<WaterOrder>>,
    customerName: String,
    defaultAddress: String,
    defaultPhone: String,
    preselectedProduct: CatalogProduct?,
    isBusy: Boolean,
    orderError: String?,
    onClearOrderError: () -> Unit,
    onClearPreselectedProduct: () -> Unit,
    onPlaceOrder: (String, String, CatalogProduct, Long, String, String, Long, String?, () -> Unit) -> Unit,
    onAdvanceStatus: (WaterOrder, OrderStatus) -> Unit,
    onDeleteOrder: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val safeCatalog = if (catalog.isNotEmpty()) catalog else DEFAULT_CATALOG_PRODUCTS
    var selectedFilter by remember { mutableStateOf<OrderStatus?>(null) }
    var showCreateSheet by remember { mutableStateOf(false) }

    val sheetOpen = showCreateSheet || preselectedProduct != null

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                Text(
                    text = stringResource(R.string.orders_title),
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedFilter == null,
                            onClick = { selectedFilter = null },
                            label = { Text("All") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AquaCyan,
                                selectedLabelColor = AbyssNavy
                            ),
                            modifier = Modifier.testTag("filter_all")
                        )
                    }
                    items(OrderStatus.entries) { status ->
                        FilterChip(
                            selected = selectedFilter == status,
                            onClick = {
                                selectedFilter = if (selectedFilter == status) null else status
                            },
                            label = { Text(status.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AquaCyan,
                                selectedLabelColor = AbyssNavy
                            ),
                            modifier = Modifier.testTag("filter_${status.name.lowercase()}")
                        )
                    }
                }
            }

            when (ordersState) {
                DataUiState.Loading -> {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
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
                                text = ordersState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = StatusCoral
                            )
                        }
                    }
                }
                is DataUiState.Success -> {
                    val filtered = ordersState.data.filter { order ->
                        selectedFilter == null || order.parsedStatus == selectedFilter
                    }
                    if (filtered.isEmpty()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Rounded.WaterDrop,
                                    contentDescription = null,
                                    tint = AquaCyan.copy(alpha = 0.6f),
                                    modifier = Modifier.size(56.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = stringResource(R.string.orders_empty_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.orders_empty_subtitle),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(
                                start = 18.dp,
                                end = 18.dp,
                                top = 4.dp,
                                bottom = 96.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(filtered, key = { it.id }) { order ->
                                OrderItemCard(
                                    order = order,
                                    catalog = safeCatalog,
                                    onAdvanceStatus = { next -> onAdvanceStatus(order, next) },
                                    onDelete = { onDeleteOrder(order.id) }
                                )
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreateSheet = true },
            containerColor = AquaCyan,
            contentColor = AbyssNavy,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(18.dp)
                .testTag("new_order_fab")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.orders_new_button),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }

    if (sheetOpen) {
        CreateOrderSheet(
            catalog = safeCatalog,
            plantSettings = plantSettings,
            initialProduct = preselectedProduct ?: safeCatalog.first(),
            customerName = customerName,
            defaultAddress = defaultAddress,
            defaultPhone = defaultPhone,
            isBusy = isBusy,
            serverError = orderError,
            onClearError = onClearOrderError,
            onDismiss = {
                showCreateSheet = false
                onClearOrderError()
                onClearPreselectedProduct()
            },
            onConfirm = { name, phone, product, qty, addr, slot, returns, notes ->
                onPlaceOrder(name, phone, product, qty, addr, slot, returns, notes) {
                    showCreateSheet = false
                    onClearOrderError()
                    onClearPreselectedProduct()
                }
            }
        )
    }
}

@Composable
private fun OrderItemCard(
    order: WaterOrder,
    catalog: List<CatalogProduct>,
    onAdvanceStatus: (OrderStatus) -> Unit,
    onDelete: () -> Unit
) {
    val status = order.parsedStatus
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("order_card_${order.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            LocalAsyncImage(
                resId = resolveProductImageRes(order.productType, catalog),
                contentDescription = order.productTitle,
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${order.quantity}× ${order.productTitle}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formatPkr(order.totalPrice),
                    style = MaterialTheme.typography.labelMedium,
                    color = GlacialMint
                )
                Text(
                    text = "${order.deliverySlot} · ${order.deliveryAddress}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            StatusBadge(status = status)
        }

        if (order.emptyJarsReturned > 0L || !order.notes.isNullOrBlank() || order.customerPhone.isNotBlank() || !order.assignedDriver.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = buildString {
                        append("Order #${order.shortCode}")
                        if (order.customerPhone.isNotBlank()) {
                            append(" · ${formatPakistaniPhoneDisplay(order.customerPhone)}")
                        }
                        if (order.emptyJarsReturned > 0L) {
                            append(" · Return jars: ${order.emptyJarsReturned}")
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!order.assignedDriver.isNullOrBlank()) {
                    Text(
                        text = "Rider: ${order.assignedDriver}",
                        style = MaterialTheme.typography.labelSmall,
                        color = AquaCyan
                    )
                }
                if (!order.notes.isNullOrBlank()) {
                    Text(
                        text = "Note: ${order.notes}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            when (status) {
                OrderStatus.SCHEDULED -> {
                    Button(
                        onClick = { onAdvanceStatus(OrderStatus.DISPATCHED) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AquaCyan,
                            contentColor = AbyssNavy
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dispatch_btn_${order.id}")
                    ) {
                        Icon(
                            Icons.Rounded.LocalShipping,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.order_action_dispatch))
                    }
                    OutlinedButton(
                        onClick = { onAdvanceStatus(OrderStatus.CANCELLED) },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, StatusCoral.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("cancel_btn_${order.id}")
                    ) {
                        Text("Cancel", color = StatusCoral)
                    }
                }
                OrderStatus.DISPATCHED -> {
                    Button(
                        onClick = { onAdvanceStatus(OrderStatus.DELIVERED) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StatusEmerald,
                            contentColor = AbyssNavy
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("deliver_btn_${order.id}")
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.order_action_deliver))
                    }
                }
                OrderStatus.DELIVERED, OrderStatus.CANCELLED -> {
                    Text(
                        text = if (status == OrderStatus.DELIVERED) "Completed & sealed" else "Cancelled",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_order_${order.id}")
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = StatusCoral,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            stringResource(R.string.order_action_delete),
                            color = StatusCoral
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateOrderSheet(
    catalog: List<CatalogProduct>,
    plantSettings: PlantSettings,
    initialProduct: CatalogProduct,
    customerName: String,
    defaultAddress: String,
    defaultPhone: String,
    isBusy: Boolean,
    serverError: String?,
    onClearError: () -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (String, String, CatalogProduct, Long, String, String, Long, String?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val focusManager = LocalFocusManager.current
    var selectedProduct by remember(initialProduct.id) { mutableStateOf(initialProduct) }
    var quantity by remember { mutableLongStateOf(2L) }
    var emptyReturns by remember(initialProduct.id) { mutableLongStateOf(if (initialProduct.returnable) 2L else 0L) }
    var phone by remember { mutableStateOf(defaultPhone) }
    var address by remember { mutableStateOf(defaultAddress) }
    var slot by remember { mutableStateOf(DELIVERY_SLOTS.first()) }
    var notes by remember { mutableStateOf("") }
    var phoneError by remember { mutableStateOf<String?>(null) }
    var addressError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(defaultAddress) {
        if (address.isBlank() && defaultAddress.isNotBlank()) {
            address = defaultAddress
        }
    }
    LaunchedEffect(defaultPhone) {
        if (phone.isBlank() && defaultPhone.isNotBlank()) {
            phone = defaultPhone
        }
    }

    val subtotal = selectedProduct.unitPrice * quantity
    val deliveryFee = plantSettings.calculateDeliveryFee(subtotal, slot)
    val grandTotal = subtotal + deliveryFee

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
                text = stringResource(R.string.order_sheet_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (!plantSettings.acceptingOrders) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StatusCoral.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, StatusCoral.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = plantSettings.announcement.ifBlank {
                            "Orders are temporarily paused by Aqua Meezan plant."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusCoral,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))

            // Product Picker
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(catalog, key = { it.id }) { product ->
                    FilterChip(
                        selected = selectedProduct.id == product.id,
                        onClick = {
                            selectedProduct = product
                            if (!product.returnable) {
                                emptyReturns = 0L
                            }
                            onClearError()
                        },
                        label = {
                            Text(
                                text = "${product.title.substringBefore(" (")} · ${formatPkr(product.unitPrice)}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AquaCyan,
                            selectedLabelColor = AbyssNavy
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Quantity & Return Jars Steppers
            StepperRow(
                label = stringResource(R.string.order_field_quantity),
                value = quantity,
                min = 1L,
                max = 100L,
                onValueChange = { quantity = it }
            )
            Spacer(modifier = Modifier.height(8.dp))
            StepperRow(
                label = stringResource(R.string.order_field_return_jars),
                value = emptyReturns,
                min = 0L,
                max = 100L,
                onValueChange = { emptyReturns = it }
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Mandatory Pakistani Contact Number
            OutlinedTextField(
                value = phone,
                onValueChange = {
                    phone = it
                    phoneError = null
                    onClearError()
                },
                label = { Text("Contact Number (Pakistan) *") },
                placeholder = { Text("0300-1234567 or +923001234567") },
                leadingIcon = {
                    Icon(Icons.Rounded.Phone, contentDescription = null, tint = AquaCyan, modifier = Modifier.size(18.dp))
                },
                isError = phoneError != null,
                supportingText = if (phoneError != null) {
                    { Text(phoneError.orEmpty(), color = StatusCoral) }
                } else {
                    { Text("Required · valid Pakistani mobile number (03XXXXXXXXX)") }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AquaCyan,
                    unfocusedBorderColor = GlassBorder,
                    errorBorderColor = StatusCoral,
                    focusedContainerColor = GlassSurface,
                    unfocusedContainerColor = GlassSurface,
                    errorContainerColor = GlassSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("order_phone_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = address,
                onValueChange = {
                    address = it
                    addressError = null
                    onClearError()
                },
                label = { Text(stringResource(R.string.order_field_address)) },
                placeholder = { Text("House / Flat, Street, Area") },
                isError = addressError != null,
                supportingText = if (addressError != null) {
                    { Text(addressError.orEmpty(), color = StatusCoral) }
                } else {
                    { Text("Required · minimum 3 characters") }
                },
                singleLine = false,
                maxLines = 2,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AquaCyan,
                    unfocusedBorderColor = GlassBorder,
                    errorBorderColor = StatusCoral,
                    focusedContainerColor = GlassSurface,
                    unfocusedContainerColor = GlassSurface,
                    errorContainerColor = GlassSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("order_address_input")
            )

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.order_field_slot),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(DELIVERY_SLOTS) { candidate ->
                    FilterChip(
                        selected = slot == candidate,
                        onClick = { slot = candidate },
                        label = { Text(candidate) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AquaCyan,
                            selectedLabelColor = AbyssNavy
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text(stringResource(R.string.order_field_notes)) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AquaCyan,
                    unfocusedBorderColor = GlassBorder,
                    focusedContainerColor = GlassSurface,
                    unfocusedContainerColor = GlassSurface
                ),
                modifier = Modifier.fillMaxWidth()
            )

            val displayedError = serverError ?: phoneError ?: addressError
            if (displayedError != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StatusCoral.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, StatusCoral.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = StatusCoral,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = displayedError,
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusCoral
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        text = if (deliveryFee > 0.0) {
                            "Total (incl. ${formatPkr(deliveryFee)} delivery)"
                        } else {
                            "Estimated Total · Free delivery"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatPkr(grandTotal),
                        style = MaterialTheme.typography.titleLarge,
                        color = GlacialMint
                    )
                }
                Button(
                    onClick = {
                        focusManager.clearFocus()
                        val normalizedPhone = normalizePakistaniPhone(phone)
                        val cleanAddr = address.trim()
                        if (normalizedPhone == null) {
                            phoneError = "Enter a valid Pakistani mobile number (e.g. 03001234567)."
                        }
                        if (cleanAddr.length < 3) {
                            addressError = "Please enter your delivery address (at least 3 characters)."
                        }
                        if (normalizedPhone != null && cleanAddr.length >= 3) {
                            phoneError = null
                            addressError = null
                            onConfirm(
                                customerName,
                                normalizedPhone,
                                selectedProduct,
                                quantity,
                                cleanAddr,
                                slot,
                                emptyReturns,
                                notes.trim().takeIf { it.isNotEmpty() }
                            )
                        }
                    },
                    enabled = !isBusy && plantSettings.acceptingOrders,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AquaCyan,
                        contentColor = AbyssNavy
                    ),
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("confirm_order_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = AbyssNavy,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Saving…", style = MaterialTheme.typography.labelLarge)
                    } else {
                        Text(
                            text = stringResource(R.string.order_confirm_cta),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@Composable
private fun StepperRow(
    label: String,
    value: Long,
    min: Long,
    max: Long,
    onValueChange: (Long) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = GlassSurfaceElevated.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, GlassBorder.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { if (value > min) onValueChange(value - 1L) },
                    enabled = value > min
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Decrease $label",
                        tint = AquaCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = value.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    color = GlacialMint,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
                IconButton(
                    onClick = { if (value < max) onValueChange(value + 1L) },
                    enabled = value < max
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Increase $label",
                        tint = AquaCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
