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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.WaterDrop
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CatalogProduct
import com.example.data.DEFAULT_CATALOG_PRODUCTS
import com.example.data.DELIVERY_DAYS
import com.example.data.DataUiState
import com.example.data.PlanCadence
import com.example.data.SubscriptionPlan
import com.example.data.UserProfile
import com.example.ui.components.GlassCard
import com.example.ui.theme.AbyssNavy
import com.example.ui.theme.AquaCyan
import com.example.ui.theme.DeepOcean
import com.example.ui.theme.GlacialMint
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.StatusCoral

@Composable
fun PlansScreen(
    displayName: String,
    email: String?,
    isAdmin: Boolean,
    catalog: List<CatalogProduct>,
    allProducts: List<CatalogProduct>,
    profileState: DataUiState<UserProfile?>,
    plansState: DataUiState<List<SubscriptionPlan>>,
    isBusy: Boolean,
    onOpenAdmin: () -> Unit,
    onCreatePlan: (String, CatalogProduct, Long, PlanCadence, String, () -> Unit) -> Unit,
    onTogglePlan: (SubscriptionPlan, Boolean) -> Unit,
    onDeletePlan: (String) -> Unit,
    onSaveProfile: (String, String?, String?, Long) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val safeCatalog = if (catalog.isNotEmpty()) catalog else DEFAULT_CATALOG_PRODUCTS
    var showCreatePlanSheet by remember { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }
    val profile = (profileState as? DataUiState.Success)?.data

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.plans_title),
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.plans_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { showCreatePlanSheet = true },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AquaCyan,
                        contentColor = AbyssNavy
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("new_plan_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(R.string.plans_new_button))
                }
            }
        }

        // Profile Summary Card
        item {
            GlassCard(
                onClick = { showProfileSheet = true },
                borderColor = AquaCyan.copy(alpha = 0.4f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_summary_card")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        shape = CircleShape,
                        color = AquaCyan.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, AquaCyan.copy(alpha = 0.55f)),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = "Customer profile",
                                tint = AquaCyan
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile?.displayName ?: displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = profile?.address ?: email ?: "Tap to set default delivery address",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit profile",
                        tint = GlacialMint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        if (isAdmin) {
            item {
                GlassCard(
                    onClick = onOpenAdmin,
                    borderColor = GlacialMint.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("plans_open_admin_card")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = GlacialMint.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, GlacialMint.copy(alpha = 0.6f)),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.AdminPanelSettings,
                                    contentDescription = "Open Admin Panel",
                                    tint = GlacialMint
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Admin Command Center",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Trace all orders, assign riders, edit prices & settings",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Open Admin Panel",
                            tint = GlacialMint
                        )
                    }
                }
            }
        }

        when (plansState) {
            DataUiState.Loading -> {
                item {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp)
                    ) {
                        CircularProgressIndicator(color = AquaCyan)
                    }
                }
            }
            is DataUiState.Error -> {
                item {
                    GlassCard(borderColor = StatusCoral.copy(alpha = 0.5f)) {
                        Text(
                            text = plansState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = StatusCoral
                        )
                    }
                }
            }
            is DataUiState.Success -> {
                if (plansState.data.isEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 20.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = null,
                                    tint = AquaCyan.copy(alpha = 0.65f),
                                    modifier = Modifier.size(44.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = stringResource(R.string.plans_empty_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.plans_empty_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(plansState.data, key = { it.id }) { plan ->
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("plan_card_${plan.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (plan.active) GlacialMint.copy(alpha = 0.16f) else GlassSurface,
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.WaterDrop,
                                            contentDescription = null,
                                            tint = if (plan.active) GlacialMint else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = plan.planName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    val prodTitle = allProducts.firstOrNull { it.id == plan.productType }?.title
                                        ?: plan.productType
                                    Text(
                                        text = "${plan.quantity}× $prodTitle",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = AquaCyan
                                    )
                                    Text(
                                        text = "${plan.parsedCadence.label} · ${plan.deliveryDay}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = plan.active,
                                    onCheckedChange = { onTogglePlan(plan, it) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = AbyssNavy,
                                        checkedTrackColor = GlacialMint
                                    ),
                                    modifier = Modifier.testTag("plan_switch_${plan.id}")
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.End,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                IconButton(
                                    onClick = { onDeletePlan(plan.id) },
                                    modifier = Modifier.testTag("plan_delete_${plan.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete refill plan",
                                        tint = StatusCoral,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Sign Out Action
        item {
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, StatusCoral.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = null,
                    tint = StatusCoral,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.sign_out_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = StatusCoral
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showCreatePlanSheet) {
        CreatePlanSheet(
            catalog = safeCatalog,
            isBusy = isBusy,
            onDismiss = { showCreatePlanSheet = false },
            onConfirm = { name, product, qty, cadence, day ->
                onCreatePlan(name, product, qty, cadence, day) {
                    showCreatePlanSheet = false
                }
            }
        )
    }

    if (showProfileSheet) {
        ProfileEditSheet(
            initialName = profile?.displayName ?: displayName,
            initialAddress = profile?.address.orEmpty(),
            initialPhone = profile?.phone.orEmpty(),
            initialGoal = profile?.dailyBottleGoal ?: 6L,
            onDismiss = { showProfileSheet = false },
            onSave = { name, address, phone, goal ->
                onSaveProfile(name, address, phone, goal)
                showProfileSheet = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreatePlanSheet(
    catalog: List<CatalogProduct>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String, CatalogProduct, Long, PlanCadence, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf("Home Weekly Refill") }
    var product by remember(catalog) { mutableStateOf(catalog.first()) }
    var qty by remember { mutableLongStateOf(4L) }
    var cadence by remember { mutableStateOf(PlanCadence.WEEKLY) }
    var day by remember { mutableStateOf(DELIVERY_DAYS.first()) }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DeepOcean
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            Text(
                text = stringResource(R.string.plan_sheet_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    error = null
                },
                label = { Text(stringResource(R.string.plan_field_name)) },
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
            Spacer(modifier = Modifier.height(12.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(catalog, key = { it.id }) { candidate ->
                    FilterChip(
                        selected = product.id == candidate.id,
                        onClick = { product = candidate },
                        label = { Text(candidate.title.substringBefore(" (")) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AquaCyan,
                            selectedLabelColor = AbyssNavy
                        )
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(PlanCadence.entries) { candidate ->
                    FilterChip(
                        selected = cadence == candidate,
                        onClick = { cadence = candidate },
                        label = { Text(candidate.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GlacialMint,
                            selectedLabelColor = AbyssNavy
                        )
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(DELIVERY_DAYS) { candidate ->
                    FilterChip(
                        selected = day == candidate,
                        onClick = { day = candidate },
                        label = { Text(candidate) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AquaCyan,
                            selectedLabelColor = AbyssNavy
                        )
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Units per delivery", style = MaterialTheme.typography.bodyMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { if (qty > 1L) qty-- }) {
                        Text("−", style = MaterialTheme.typography.titleLarge, color = AquaCyan)
                    }
                    Text(qty.toString(), style = MaterialTheme.typography.titleMedium, color = GlacialMint)
                    IconButton(onClick = { if (qty < 100L) qty++ }) {
                        Text("+", style = MaterialTheme.typography.titleLarge, color = AquaCyan)
                    }
                }
            }

            if (error != null) {
                Text(error.orEmpty(), color = StatusCoral, style = MaterialTheme.typography.bodySmall)
            }
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = {
                    if (name.trim().length < 2) {
                        error = "Plan name must be at least 2 characters."
                    } else {
                        onConfirm(name.trim(), product, qty, cadence, day)
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AquaCyan,
                    contentColor = AbyssNavy
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(if (isBusy) "Saving…" else stringResource(R.string.plan_confirm_cta))
            }
            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileEditSheet(
    initialName: String,
    initialAddress: String,
    initialPhone: String,
    initialGoal: Long,
    onDismiss: () -> Unit,
    onSave: (String, String?, String?, Long) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(initialName) { mutableStateOf(initialName) }
    var address by remember(initialAddress) { mutableStateOf(initialAddress) }
    var phone by remember(initialPhone) { mutableStateOf(initialPhone) }
    var goal by remember(initialGoal) { mutableLongStateOf(initialGoal) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DeepOcean
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            Text(
                text = stringResource(R.string.profile_sheet_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.profile_field_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text(stringResource(R.string.profile_field_phone)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text(stringResource(R.string.profile_field_address)) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.profile_field_goal), style = MaterialTheme.typography.bodyMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { if (goal > 1L) goal-- }) {
                        Text("−", style = MaterialTheme.typography.titleLarge, color = AquaCyan)
                    }
                    Text(goal.toString(), style = MaterialTheme.typography.titleMedium, color = GlacialMint)
                    IconButton(onClick = { if (goal < 200L) goal++ }) {
                        Text("+", style = MaterialTheme.typography.titleLarge, color = AquaCyan)
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = {
                    onSave(
                        name.trim().ifEmpty { "Aqua Customer" },
                        address.trim().takeIf { it.isNotEmpty() },
                        phone.trim().takeIf { it.isNotEmpty() },
                        goal
                    )
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AquaCyan,
                    contentColor = AbyssNavy
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(stringResource(R.string.profile_save_cta))
            }
            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}
