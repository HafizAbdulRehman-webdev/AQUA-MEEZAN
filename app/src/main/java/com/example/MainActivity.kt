package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AquaMeezanRepository
import com.example.data.CatalogProduct
import com.example.data.DataUiState
import com.example.data.HalaAiService
import com.example.data.configureAppCheck
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutFromAquaMeezan
import com.example.ui.components.AquaAtmosphereBackground
import com.example.ui.screens.AdminCatalogScreen
import com.example.ui.screens.HalaConciergeScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.PlansScreen
import com.example.ui.theme.AbyssNavy
import com.example.ui.theme.AquaCyan
import com.example.ui.theme.AquaMeezanTheme
import com.example.ui.theme.DeepOcean
import com.example.ui.theme.GlassSurfaceElevated
import com.example.ui.theme.MistText
import com.example.ui.viewmodel.AquaMeezanViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class AppDestination(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME(
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Rounded.WaterDrop,
        unselectedIcon = Icons.Outlined.WaterDrop,
        testTag = "nav_home"
    ),
    ORDERS(
        labelRes = R.string.nav_orders,
        selectedIcon = Icons.Rounded.LocalShipping,
        unselectedIcon = Icons.Outlined.LocalShipping,
        testTag = "nav_orders"
    ),
    HALA(
        labelRes = R.string.nav_hala,
        selectedIcon = Icons.Rounded.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome,
        testTag = "nav_hala"
    ),
    PLANS(
        labelRes = R.string.nav_plans,
        selectedIcon = Icons.Rounded.CalendarMonth,
        unselectedIcon = Icons.Outlined.CalendarMonth,
        testTag = "nav_plans"
    ),
    ADMIN(
        labelRes = R.string.nav_admin,
        selectedIcon = Icons.Rounded.AdminPanelSettings,
        unselectedIcon = Icons.Outlined.AdminPanelSettings,
        testTag = "nav_admin"
    )
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent BEFORE Compose UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        // STEP 2: Enable edge-to-edge full-bleed layout
        enableEdgeToEdge()

        setContent {
            AquaMeezanTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
private fun AppNavigation() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AquaMeezanShell(
                currentUserId = user.uid,
                userDisplayName = user.displayName ?: "Aqua Guest",
                userEmail = user.email
            )
        }
    }
}

@Composable
private fun AquaMeezanShell(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String?
) {
    val vm: AquaMeezanViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                AquaMeezanViewModel(
                    repository = AquaMeezanRepository(db),
                    halaAiService = HalaAiService(),
                    currentUserId = currentUserId,
                    userEmail = userEmail
                )
            }
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val productsState by vm.productsState.collectAsStateWithLifecycle()
    val plantSettingsState by vm.plantSettingsState.collectAsStateWithLifecycle()
    val allOrdersState by vm.allOrdersState.collectAsStateWithLifecycle()
    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val ordersState by vm.ordersState.collectAsStateWithLifecycle()
    val plansState by vm.subscriptionsState.collectAsStateWithLifecycle()
    val messagesState by vm.messagesState.collectAsStateWithLifecycle()
    val streamingText by vm.halaStreamingText.collectAsStateWithLifecycle()
    val stageState by vm.halaStageState.collectAsStateWithLifecycle()
    val halaError by vm.halaError.collectAsStateWithLifecycle()
    val latestSpokenReply by vm.latestSpokenReply.collectAsStateWithLifecycle()
    val feedbackBanner by vm.feedbackBanner.collectAsStateWithLifecycle()
    val orderError by vm.orderError.collectAsStateWithLifecycle()
    val adminError by vm.adminError.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()

    val isAdmin = vm.isAdmin
    val visibleDestinations = remember(isAdmin) {
        if (isAdmin) AppDestination.entries else AppDestination.entries.filter { it != AppDestination.ADMIN }
    }
    val activeCatalog = remember(productsState) { vm.activeCatalog(productsState) }
    val allCatalog = remember(productsState) { vm.effectiveCatalog(productsState) }

    var currentTab by remember { mutableStateOf(AppDestination.HOME) }
    var preselectedOrderProduct by remember { mutableStateOf<CatalogProduct?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(isAdmin, productsState) {
        if (isAdmin && productsState is DataUiState.Success && (productsState as DataUiState.Success).data.isEmpty()) {
            vm.seedCatalogIfNeeded()
        }
    }

    LaunchedEffect(feedbackBanner) {
        val message = feedbackBanner ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        vm.clearFeedback()
    }

    if (currentTab != AppDestination.HOME && currentTab != AppDestination.ADMIN) {
        BackHandler {
            currentTab = AppDestination.HOME
        }
    }

    val effectiveName = (profileState as? DataUiState.Success)?.data?.displayName ?: userDisplayName
    val defaultAddress = (profileState as? DataUiState.Success)?.data?.address.orEmpty()
    val defaultPhone = (profileState as? DataUiState.Success)?.data?.phone.orEmpty()
    val plantSettings = (plantSettingsState as? DataUiState.Success)?.data ?: com.example.data.PlantSettings()

    Box(modifier = Modifier.fillMaxSize()) {
        AquaAtmosphereBackground()

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = GlassSurfaceElevated,
                            contentColor = AquaCyan
                        )
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = DeepOcean.copy(alpha = 0.94f),
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            visibleDestinations.forEach { dest ->
                                val selected = currentTab == dest
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = dest },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(dest.labelRes),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = AbyssNavy,
                                        selectedTextColor = AquaCyan,
                                        indicatorColor = AquaCyan,
                                        unselectedIconColor = MistText,
                                        unselectedTextColor = MistText
                                    ),
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = DeepOcean.copy(alpha = 0.9f),
                            modifier = Modifier
                                .statusBarsPadding()
                                .windowInsetsPadding(WindowInsets.navigationBars)
                        ) {
                            Spacer(modifier = Modifier.height(16.dp))
                            visibleDestinations.forEach { dest ->
                                val selected = currentTab == dest
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = dest },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(dest.labelRes),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = AbyssNavy,
                                        selectedTextColor = AquaCyan,
                                        indicatorColor = AquaCyan,
                                        unselectedIconColor = MistText,
                                        unselectedTextColor = MistText
                                    ),
                                    modifier = Modifier.testTag(dest.testTag)
                                )
                            }
                        }
                    }

                    Crossfade(
                        targetState = currentTab,
                        label = "tab_crossfade",
                        modifier = Modifier.weight(1f)
                    ) { destination ->
                        when (destination) {
                            AppDestination.HOME -> HomeScreen(
                                displayName = effectiveName,
                                catalog = activeCatalog,
                                plantSettings = plantSettings,
                                ordersState = ordersState,
                                onOpenHala = { currentTab = AppDestination.HALA },
                                onQuickOrder = { product ->
                                    preselectedOrderProduct = product
                                    currentTab = AppDestination.ORDERS
                                },
                                onOpenOrders = { currentTab = AppDestination.ORDERS }
                            )
                            AppDestination.ORDERS -> OrdersScreen(
                                catalog = activeCatalog,
                                plantSettings = plantSettings,
                                ordersState = ordersState,
                                customerName = effectiveName,
                                defaultAddress = defaultAddress,
                                defaultPhone = defaultPhone,
                                preselectedProduct = preselectedOrderProduct,
                                isBusy = isBusy,
                                orderError = orderError,
                                onClearOrderError = vm::clearOrderError,
                                onClearPreselectedProduct = { preselectedOrderProduct = null },
                                onPlaceOrder = { name, phone, product, qty, addr, slot, returns, notes, onSuccess ->
                                    vm.placeOrder(name, phone, product, qty, addr, slot, returns, notes, onSuccess)
                                },
                                onAdvanceStatus = vm::advanceOrderStatus,
                                onDeleteOrder = vm::deleteOrder
                            )
                            AppDestination.HALA -> HalaConciergeScreen(
                                messagesState = messagesState,
                                streamingText = streamingText,
                                stageState = stageState,
                                errorMessage = halaError,
                                latestSpokenReply = latestSpokenReply,
                                onSendPrompt = vm::askHala,
                                onSpeakingChanged = vm::setSpeaking,
                                onClearConversation = vm::clearConversation,
                                onDismissError = vm::clearHalaError
                            )
                            AppDestination.PLANS -> PlansScreen(
                                displayName = effectiveName,
                                email = userEmail,
                                isAdmin = isAdmin,
                                catalog = activeCatalog,
                                allProducts = allCatalog,
                                profileState = profileState,
                                plansState = plansState,
                                isBusy = isBusy,
                                onOpenAdmin = { currentTab = AppDestination.ADMIN },
                                onCreatePlan = { name, product, qty, cadence, day, onSuccess ->
                                    vm.createPlan(name, product, qty, cadence, day, onSuccess)
                                },
                                onTogglePlan = vm::togglePlan,
                                onDeletePlan = vm::deletePlan,
                                onSaveProfile = vm::saveProfile,
                                onSignOut = {
                                    signOutFromAquaMeezan(credentialManager, scope)
                                }
                            )
                            AppDestination.ADMIN -> AdminCatalogScreen(
                                productsState = productsState,
                                allOrdersState = allOrdersState,
                                plantSettings = plantSettings,
                                isBusy = isBusy,
                                adminError = adminError,
                                onClearAdminError = vm::clearAdminError,
                                onSeedDefaults = { vm.seedCatalogIfNeeded(force = true) },
                                onSaveProduct = { id, title, subtitle, unit, price, imageKey, returnable, active, sortOrder, onSuccess ->
                                    vm.saveProduct(
                                        productId = id,
                                        title = title,
                                        subtitle = subtitle,
                                        unitLabel = unit,
                                        unitPrice = price,
                                        imageKey = imageKey,
                                        returnable = returnable,
                                        active = active,
                                        sortOrder = sortOrder,
                                        onSuccess = onSuccess
                                    )
                                },
                                onToggleActive = vm::toggleProductActive,
                                onDeleteProduct = vm::deleteProduct,
                                onUpdateOrder = { order, status, returns, driver, note, onSuccess ->
                                    vm.updateOrderAsAdmin(order, status, returns, driver, note, onSuccess)
                                },
                                onDeleteOrder = vm::deleteOrderAsAdmin,
                                onToggleAcceptingOrders = vm::toggleAcceptingOrders,
                                onSaveSettings = { settings -> vm.savePlantSettings(settings) },
                                onBack = { currentTab = AppDestination.HOME }
                            )
                        }
                    }
                }
            }
        }
    }
}
