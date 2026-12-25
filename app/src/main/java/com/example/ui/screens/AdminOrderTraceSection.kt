package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PersonPinCircle
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Recycling
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CatalogProduct
import com.example.data.DataUiState
import com.example.data.OrderStatus
import com.example.data.PlantSettings
import com.example.data.WaterOrder
import com.example.data.formatPakistaniPhoneDisplay
import com.example.data.normalizePakistaniPhone
import com.example.data.pakistaniPhoneToWhatsApp
import com.example.data.resolveProductImageRes
import com.example.ui.components.GlassCard
import com.example.ui.components.LocalAsyncImage
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatPkr
import com.example.ui.theme.AbyssNavy
import com.example.ui.theme.AquaCyan
import com.example.ui.theme.CrystalSky
import com.example.ui.theme.DeepOcean
import com.example.ui.theme.GlacialMint
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusCoral
import com.example.ui.theme.StatusEmerald
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private fun formatOrderTime(millis: Long?): String {
    if (millis == null) return "Just now"
    val formatter = SimpleDateFormat("dd MMM · h:mm a", Locale.getDefault())
    return formatter.format(Date(millis))
}

private fun isToday(millis: Long?): Boolean {
    if (millis == null) return false
    val now = Calendar.getInstance()
    val then = Calendar.getInstance().apply { timeInMillis = millis }
    return now.get(Calendar.YEAR) == then.get(Calendar.YEAR) &&
        now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)
}

fun dialCustomer(context: Context, rawPhone: String) {
    val normalized = normalizePakistaniPhone(rawPhone) ?: return
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$normalized"))
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "No phone dialer found.", Toast.LENGTH_SHORT).show()
    }
}

fun openWhatsApp(context: Context, rawPhone: String, message: String) {
    val waDigits = pakistaniPhoneToWhatsApp(rawPhone) ?: return
    val url = "https://wa.me/$waDigits?text=${Uri.encode(message)}"
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "WhatsApp is not installed on this device.", Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun AdminOverviewTab(
    ordersState: DataUiState<List<WaterOrder>>,
    products: List<CatalogProduct>,
    settings: PlantSettings,
    onToggleAcceptingOrders: (Boolean) -> Unit,
    onJumpToOrders: () -> Unit,
    onJumpToProducts: () -> Unit
) {
    val allOrders = (ordersState as? DataUiState.Success)?.data.orEmpty()
    val todayOrders = remember(allOrders) { allOrders.count { isToday(it.createdAt?.toDate()?.time) } }
    val scheduledCount = remember(allOrders) { allOrders.count { it.parsedStatus == OrderStatus.SCHEDULED } }
    val dispatchedCount = remember(allOrders) { allOrders.count { it.parsedStatus == OrderStatus.DISPATCHED } }
    val deliveredCount = remember(allOrders) { allOrders.count { it.parsedStatus == OrderStatus.DELIVERED } }
    val cancelledCount = remember(allOrders) { allOrders.count { it.parsedStatus == OrderStatus.CANCELLED } }
    val totalRevenue = remember(allOrders) {
        allOrders.filter { it.parsedStatus != OrderStatus.CANCELLED }.sumOf { it.totalPrice }
    }
    val emptyJars = remember(allOrders) {
        allOrders.filter { it.parsedStatus == OrderStatus.DELIVERED }.sumOf { it.emptyJarsReturned }
    }
    val topProducts = remember(allOrders) {
        allOrders.filter { it.parsedStatus != OrderStatus.CANCELLED }
            .groupBy { it.productTitle }
            .mapValues { (_, list) -> list.sumOf { it.quantity } to list.sumOf { it.totalPrice } }
            .entries
            .sortedByDescending { it.value.first }
            .take(4)
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Plant Open/Paused Live Switch Card
        item {
            GlassCard(
                borderColor = if (settings.acceptingOrders) GlacialMint.copy(alpha = 0.55f) else StatusCoral.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (settings.acceptingOrders) "PLANT LIVE · ACCEPTING ORDERS" else "PLANT PAUSED · ORDERS CLOSED",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (settings.acceptingOrders) GlacialMint else StatusCoral
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (settings.acceptingOrders) "Customers can place orders right now" else "New orders temporarily paused",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = settings.acceptingOrders,
                        onCheckedChange = onToggleAcceptingOrders,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = AbyssNavy,
                            checkedTrackColor = GlacialMint
                        ),
                        modifier = Modifier.testTag("admin_overview_accepting_switch")
                    )
                }
            }
        }

        // KPI Grid Row 1
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                AdminKpiCard(
                    title = "Total Revenue",
                    value = formatPkr(totalRevenue),
                    subtitle = "$deliveredCount delivered",
                    icon = Icons.Rounded.Payments,
                    accent = GlacialMint,
                    modifier = Modifier.weight(1f),
                    onClick = onJumpToOrders
                )
                AdminKpiCard(
                    title = "Pending Dispatch",
                    value = "$scheduledCount",
                    subtitle = "$todayOrders today",
                    icon = Icons.Rounded.Schedule,
                    accent = StatusAmber,
                    modifier = Modifier.weight(1f),
                    onClick = onJumpToOrders
                )
            }
        }

        // KPI Grid Row 2
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                AdminKpiCard(
                    title = "In Transit",
                    value = "$dispatchedCount",
                    subtitle = "${allOrders.size} total orders",
                    icon = Icons.Rounded.LocalShipping,
                    accent = AquaCyan,
                    modifier = Modifier.weight(1f),
                    onClick = onJumpToOrders
                )
                AdminKpiCard(
                    title = "Empty Jars In",
                    value = "$emptyJars",
                    subtitle = "${products.count { it.active }} live SKUs",
                    icon = Icons.Rounded.Recycling,
                    accent = CrystalSky,
                    modifier = Modifier.weight(1f),
                    onClick = onJumpToProducts
                )
            }
        }

        // Status Distribution Chart
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Order Fulfillment Breakdown",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(10.dp))
                StatusBreakdownChart(
                    scheduled = scheduledCount,
                    dispatched = dispatchedCount,
                    delivered = deliveredCount,
                    cancelled = cancelledCount
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    LegendDot("Scheduled ($scheduledCount)", StatusAmber)
                    LegendDot("Dispatched ($dispatchedCount)", AquaCyan)
                    LegendDot("Delivered ($deliveredCount)", StatusEmerald)
                    LegendDot("Cancelled ($cancelledCount)", StatusCoral)
                }
            }
        }

        // Top Products
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Top Selling Products",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = AquaCyan, modifier = Modifier.size(18.dp))
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (topProducts.isEmpty()) {
                    Text(
                        text = "Order stats will appear here once customers place orders.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    topProducts.forEachIndexed { idx, (name, pair) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp)
                        ) {
                            Text(
                                text = "${idx + 1}. $name",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${pair.first} units · ${formatPkr(pair.second)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = GlacialMint
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminKpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        onClick = onClick,
        borderColor = accent.copy(alpha = 0.42f),
        modifier = modifier
    ) {
        Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = accent
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun StatusBreakdownChart(
    scheduled: Int,
    dispatched: Int,
    delivered: Int,
    cancelled: Int
) {
    val total = (scheduled + dispatched + delivered + cancelled).coerceAtLeast(1)
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(18.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(GlassSurface)
    ) {
        val segments = listOf(
            scheduled to StatusAmber,
            dispatched to AquaCyan,
            delivered to StatusEmerald,
            cancelled to StatusCoral
        )
        var offsetX = 0f
        segments.forEach { (count, color) ->
            if (count > 0) {
                val width = (count.toFloat() / total.toFloat()) * size.width
                drawRoundRect(
                    color = color,
                    topLeft = androidx.compose.ui.geometry.Offset(offsetX, 0f),
                    size = Size(width, size.height),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                offsetX += width
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
fun AdminOrdersTab(
    ordersState: DataUiState<List<WaterOrder>>,
    catalog: List<CatalogProduct>,
    isBusy: Boolean,
    adminError: String?,
    onClearAdminError: () -> Unit,
    onUpdateOrder: (WaterOrder, OrderStatus, Long, String?, String?, () -> Unit) -> Unit,
    onDeleteOrder: (WaterOrder) -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf<OrderStatus?>(null) }
    var editingOrder by remember { mutableStateOf<WaterOrder?>(null) }
    var deletingOrder by remember { mutableStateOf<WaterOrder?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search name, 03XX phone, address, #ID…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = AquaCyan) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AquaCyan,
                    unfocusedBorderColor = GlassBorder,
                    focusedContainerColor = GlassSurface,
                    unfocusedContainerColor = GlassSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_orders_search_input")
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = statusFilter == null,
                        onClick = { statusFilter = null },
                        label = { Text("All") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AquaCyan,
                            selectedLabelColor = AbyssNavy
                        )
                    )
                }
                items(OrderStatus.entries) { status ->
                    FilterChip(
                        selected = statusFilter == status,
                        onClick = { statusFilter = if (statusFilter == status) null else status },
                        label = { Text(status.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AquaCyan,
                            selectedLabelColor = AbyssNavy
                        )
                    )
                }
            }
        }

        when (ordersState) {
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
                        Text(ordersState.message, color = StatusCoral, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            is DataUiState.Success -> {
                val query = searchQuery.trim().lowercase()
                val filtered = ordersState.data.filter { order ->
                    val statusMatch = statusFilter == null || order.parsedStatus == statusFilter
                    val searchMatch = query.isEmpty() ||
                        order.shortCode.lowercase().contains(query) ||
                        order.customerName.lowercase().contains(query) ||
                        order.customerPhone.contains(query) ||
                        order.deliveryAddress.lowercase().contains(query) ||
                        order.productTitle.lowercase().contains(query) ||
                        order.assignedDriver.orEmpty().lowercase().contains(query)
                    statusMatch && searchMatch
                }
                if (filtered.isEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp)
                    ) {
                        Text(
                            text = if (ordersState.data.isEmpty()) {
                                "No incoming customer orders yet. New orders will appear here live."
                            } else {
                                "No orders match your filter."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 36.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filtered, key = { it.id }) { order ->
                            AdminTraceOrderCard(
                                order = order,
                                catalog = catalog,
                                onCall = { dialCustomer(context, order.customerPhone) },
                                onWhatsApp = {
                                    val msg = "Assalam-o-Alaikum ${order.customerName.ifBlank { "Customer" }}, " +
                                        "Aqua Meezan order #${order.shortCode} (${order.quantity}x ${order.productTitle}) " +
                                        "is currently ${order.parsedStatus.label}."
                                    openWhatsApp(context, order.customerPhone, msg)
                                },
                                onQuickStatus = { next ->
                                    onUpdateOrder(order, next, order.emptyJarsReturned, order.assignedDriver, order.adminNote) {}
                                },
                                onEditDispatch = {
                                    onClearAdminError()
                                    editingOrder = order
                                },
                                onDelete = { deletingOrder = order }
                            )
                        }
                    }
                }
            }
        }
    }

    val editTarget = editingOrder
    if (editTarget != null) {
        AdminOrderEditSheet(
            order = editTarget,
            isBusy = isBusy,
            serverError = adminError,
            onDismiss = {
                editingOrder = null
                onClearAdminError()
            },
            onSave = { status, returns, driver, adminNote ->
                onUpdateOrder(editTarget, status, returns, driver, adminNote) {
                    editingOrder = null
                    onClearAdminError()
                }
            }
        )
    }

    val delTarget = deletingOrder
    if (delTarget != null) {
        AlertDialog(
            onDismissRequest = { deletingOrder = null },
            containerColor = DeepOcean,
            title = { Text("Delete Order #${delTarget.shortCode}?") },
            text = {
                Text(
                    "This removes the order from both the admin feed and the customer's order history.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteOrder(delTarget)
                        deletingOrder = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusCoral, contentColor = AbyssNavy)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deletingOrder = null }) { Text("Cancel", color = AquaCyan) }
            }
        )
    }
}

@Composable
private fun AdminTraceOrderCard(
    order: WaterOrder,
    catalog: List<CatalogProduct>,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    onQuickStatus: (OrderStatus) -> Unit,
    onEditDispatch: () -> Unit,
    onDelete: () -> Unit
) {
    val status = order.parsedStatus
    GlassCard(
        borderColor = when (status) {
            OrderStatus.SCHEDULED -> StatusAmber.copy(alpha = 0.5f)
            OrderStatus.DISPATCHED -> AquaCyan.copy(alpha = 0.5f)
            OrderStatus.DELIVERED -> StatusEmerald.copy(alpha = 0.45f)
            OrderStatus.CANCELLED -> StatusCoral.copy(alpha = 0.38f)
        },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_order_card_${order.id}")
    ) {
        // Header: Order code + timestamp + Status
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ORDER #${order.shortCode} · ${formatOrderTime(order.createdAt?.toDate()?.time)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = GlacialMint
                )
                Text(
                    text = order.customerName.ifBlank { "Aqua Customer" },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            StatusBadge(status = status)
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Product & Price row
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            LocalAsyncImage(
                resId = resolveProductImageRes(order.productType, catalog),
                contentDescription = order.productTitle,
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${order.quantity}× ${order.productTitle}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                val feeLabel = if (order.deliveryFee > 0.0) " (incl. ${formatPkr(order.deliveryFee)} fee)" else ""
                Text(
                    text = "${formatPkr(order.totalPrice)}$feeLabel · ${order.deliverySlot}",
                    style = MaterialTheme.typography.labelMedium,
                    color = AquaCyan
                )
                Text(
                    text = order.deliveryAddress,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Contact Number + Call / WhatsApp Actions
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = GlassSurfaceElevated.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, GlassBorder.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Icon(Icons.Rounded.Phone, contentDescription = null, tint = GlacialMint, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (order.customerPhone.isNotBlank()) {
                        formatPakistaniPhoneDisplay(order.customerPhone)
                    } else {
                        "No phone (legacy order)"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
                if (order.customerPhone.isNotBlank()) {
                    IconButton(
                        onClick = onCall,
                        modifier = Modifier.testTag("admin_call_btn_${order.id}")
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = "Call customer", tint = AquaCyan)
                    }
                    IconButton(
                        onClick = onWhatsApp,
                        modifier = Modifier.testTag("admin_wa_btn_${order.id}")
                    ) {
                        Icon(Icons.Rounded.Chat, contentDescription = "WhatsApp customer", tint = GlacialMint)
                    }
                }
            }
        }

        // Metadata badges (return jars, driver, notes)
        val hasMeta = order.emptyJarsReturned > 0L ||
            !order.assignedDriver.isNullOrBlank() ||
            !order.notes.isNullOrBlank() ||
            !order.adminNote.isNullOrBlank()
        if (hasMeta) {
            Spacer(modifier = Modifier.height(6.dp))
            if (!order.assignedDriver.isNullOrBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.PersonPinCircle, contentDescription = null, tint = AquaCyan, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Rider: ${order.assignedDriver}",
                        style = MaterialTheme.typography.labelSmall,
                        color = AquaCyan
                    )
                }
            }
            if (order.emptyJarsReturned > 0L) {
                Text(
                    text = "Empty jars to collect: ${order.emptyJarsReturned}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!order.notes.isNullOrBlank()) {
                Text(
                    text = "Customer note: ${order.notes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!order.adminNote.isNullOrBlank()) {
                Text(
                    text = "Dispatch note: ${order.adminNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = GlacialMint
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        // Action buttons
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            when (status) {
                OrderStatus.SCHEDULED -> {
                    Button(
                        onClick = { onQuickStatus(OrderStatus.DISPATCHED) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AquaCyan, contentColor = AbyssNavy),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_dispatch_${order.id}")
                    ) {
                        Icon(Icons.Rounded.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Dispatch")
                    }
                }
                OrderStatus.DISPATCHED -> {
                    Button(
                        onClick = { onQuickStatus(OrderStatus.DELIVERED) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = StatusEmerald, contentColor = AbyssNavy),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_deliver_${order.id}")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delivered")
                    }
                }
                OrderStatus.DELIVERED, OrderStatus.CANCELLED -> {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
            OutlinedButton(
                onClick = onEditDispatch,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, AquaCyan.copy(alpha = 0.55f)),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("admin_edit_order_${order.id}")
            ) {
                Icon(Icons.Rounded.Edit, contentDescription = null, tint = AquaCyan, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Rider", color = AquaCyan)
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("admin_delete_order_${order.id}")
            ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete order", tint = StatusCoral)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminOrderEditSheet(
    order: WaterOrder,
    isBusy: Boolean,
    serverError: String?,
    onDismiss: () -> Unit,
    onSave: (OrderStatus, Long, String?, String?) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val focusManager = LocalFocusManager.current
    var selectedStatus by remember(order.id) { mutableStateOf(order.parsedStatus) }
    var emptyReturns by remember(order.id) { mutableLongStateOf(order.emptyJarsReturned) }
    var driver by remember(order.id) { mutableStateOf(order.assignedDriver.orEmpty()) }
    var adminNote by remember(order.id) { mutableStateOf(order.adminNote.orEmpty()) }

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
                text = "Dispatch Order #${order.shortCode}",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "${order.customerName.ifBlank { "Customer" }} · ${formatPakistaniPhoneDisplay(order.customerPhone)}",
                style = MaterialTheme.typography.bodySmall,
                color = GlacialMint
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text("Order Status", style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(OrderStatus.entries) { candidate ->
                    FilterChip(
                        selected = selectedStatus == candidate,
                        onClick = { selectedStatus = candidate },
                        label = { Text(candidate.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AquaCyan,
                            selectedLabelColor = AbyssNavy
                        )
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = driver,
                onValueChange = { driver = it },
                label = { Text("Assigned Rider / Driver Name") },
                placeholder = { Text("e.g. Bilal · Bike #4") },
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
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = adminNote,
                onValueChange = { adminNote = it },
                label = { Text("Internal Dispatch Note") },
                placeholder = { Text("e.g. Call customer 10 min before reaching") },
                maxLines = 2,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AquaCyan,
                    unfocusedBorderColor = GlassBorder,
                    focusedContainerColor = GlassSurface,
                    unfocusedContainerColor = GlassSurface
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Empty Jars Returned", style = MaterialTheme.typography.bodyMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { if (emptyReturns > 0L) emptyReturns-- }) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease", tint = AquaCyan)
                    }
                    Text(emptyReturns.toString(), style = MaterialTheme.typography.titleMedium, color = GlacialMint)
                    IconButton(onClick = { if (emptyReturns < 100L) emptyReturns++ }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Increase", tint = AquaCyan)
                    }
                }
            }
            if (serverError != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(serverError, color = StatusCoral, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = {
                    focusManager.clearFocus()
                    onSave(selectedStatus, emptyReturns, driver.trim().takeIf { it.isNotEmpty() }, adminNote.trim().takeIf { it.isNotEmpty() })
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AquaCyan, contentColor = AbyssNavy),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(if (isBusy) "Saving…" else "Save Dispatch Update")
            }
            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@Composable
fun AdminSettingsTab(
    settings: PlantSettings,
    isBusy: Boolean,
    adminError: String?,
    onClearAdminError: () -> Unit,
    onSaveSettings: (PlantSettings) -> Unit
) {
    val focusManager = LocalFocusManager.current
    var plantName by remember(settings.plantName) { mutableStateOf(settings.plantName) }
    var helpline by remember(settings.helplinePhone) { mutableStateOf(settings.helplinePhone) }
    var acceptingOrders by remember(settings.acceptingOrders) { mutableStateOf(settings.acceptingOrders) }
    var announcement by remember(settings.announcement) { mutableStateOf(settings.announcement) }
    var deliveryFee by remember(settings.deliveryFee) { mutableStateOf(settings.deliveryFee.toInt().toString()) }
    var freeAbove by remember(settings.freeDeliveryThreshold) { mutableStateOf(settings.freeDeliveryThreshold.toInt().toString()) }
    var expressFee by remember(settings.expressFee) { mutableStateOf(settings.expressFee.toInt().toString()) }
    var tds by remember(settings.tdsPpm) { mutableStateOf(settings.tdsPpm.toString()) }
    var ph by remember(settings.phLevel) { mutableStateOf(settings.phLevel.toString()) }
    var flow by remember(settings.flowLph) { mutableStateOf(settings.flowLph) }
    var localError by remember { mutableStateOf<String?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = AquaCyan,
        unfocusedBorderColor = GlassBorder,
        focusedContainerColor = GlassSurface,
        unfocusedContainerColor = GlassSurface
    )

    LazyColumn(
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Plant Status & Branding", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Accepting Customer Orders", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = acceptingOrders,
                        onCheckedChange = { acceptingOrders = it },
                        colors = SwitchDefaults.colors(checkedThumbColor = AbyssNavy, checkedTrackColor = GlacialMint)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = plantName,
                    onValueChange = { plantName = it; localError = null; onClearAdminError() },
                    label = { Text("Plant Brand Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = helpline,
                    onValueChange = { helpline = it; localError = null; onClearAdminError() },
                    label = { Text("Plant Helpline (PK Mobile)") },
                    placeholder = { Text("03001234567") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = announcement,
                    onValueChange = { announcement = it; onClearAdminError() },
                    label = { Text("Live Announcement Banner") },
                    placeholder = { Text("e.g. Free delivery on 5+ jars today!") },
                    maxLines = 2,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Delivery Charges (PKR)", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = deliveryFee,
                        onValueChange = { deliveryFee = it; localError = null },
                        label = { Text("Standard") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = expressFee,
                        onValueChange = { expressFee = it; localError = null },
                        label = { Text("Express 90m") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = freeAbove,
                    onValueChange = { freeAbove = it; localError = null },
                    label = { Text("Free Delivery Above (PKR, 0 = disabled)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Live Water Quality Telemetry", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Displayed on the customer Home screen.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = tds,
                        onValueChange = { tds = it },
                        label = { Text("TDS ppm") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = ph,
                        onValueChange = { ph = it },
                        label = { Text("pH") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = flow,
                        onValueChange = { flow = it },
                        label = { Text("Flow") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        val err = adminError ?: localError
        if (err != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StatusCoral.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, StatusCoral.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(12.dp)) {
                        Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = StatusCoral, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(err, style = MaterialTheme.typography.bodySmall, color = StatusCoral)
                    }
                }
            }
        }

        item {
            Button(
                onClick = {
                    focusManager.clearFocus()
                    val cleanHelpline = helpline.trim()
                    val normalizedHelpline = if (cleanHelpline.isEmpty()) "" else normalizePakistaniPhone(cleanHelpline)
                    when {
                        plantName.trim().length < 2 -> localError = "Plant name must be at least 2 characters."
                        cleanHelpline.isNotEmpty() && normalizedHelpline == null ->
                            localError = "Helpline must be a valid Pakistani mobile number (e.g. 03001234567)."
                        else -> {
                            localError = null
                            onSaveSettings(
                                PlantSettings(
                                    plantName = plantName.trim(),
                                    helplinePhone = normalizedHelpline.orEmpty(),
                                    acceptingOrders = acceptingOrders,
                                    announcement = announcement.trim(),
                                    deliveryFee = deliveryFee.trim().toDoubleOrNull()?.coerceIn(0.0, 50000.0) ?: 0.0,
                                    freeDeliveryThreshold = freeAbove.trim().toDoubleOrNull()?.coerceIn(0.0, 500000.0) ?: 0.0,
                                    expressFee = expressFee.trim().toDoubleOrNull()?.coerceIn(0.0, 50000.0) ?: 0.0,
                                    tdsPpm = tds.trim().toLongOrNull()?.coerceIn(0L, 2000L) ?: 68L,
                                    phLevel = ph.trim().toDoubleOrNull()?.coerceIn(0.0, 14.0) ?: 7.4,
                                    flowLph = flow.trim().ifEmpty { "1.4k L/h" }
                                )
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
                    .testTag("admin_save_settings_btn")
            ) {
                Text(if (isBusy) "Saving…" else "Save Plant Settings", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
