package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ADMIN_EMAIL
import com.example.data.AquaMeezanRepository
import com.example.data.CatalogProduct
import com.example.data.ConciergeMessage
import com.example.data.DEFAULT_CATALOG_PRODUCTS
import com.example.data.DataUiState
import com.example.data.HalaAiService
import com.example.data.MessageSender
import com.example.data.OrderStatus
import com.example.data.PlanCadence
import com.example.data.PlantSettings
import com.example.data.ProductImageKey
import com.example.data.SubscriptionPlan
import com.example.data.UserProfile
import com.example.data.WaterOrder
import com.example.data.normalizePakistaniPhone
import com.example.ui.components.HalaStageState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "AquaMeezanVM"
private const val STOP_TIMEOUT_MILLIS = 5000L

class AquaMeezanViewModel(
    private val repository: AquaMeezanRepository,
    private val halaAiService: HalaAiService,
    val currentUserId: String,
    val userEmail: String?
) : ViewModel() {

    val isAdmin: Boolean = userEmail.equals(ADMIN_EMAIL, ignoreCase = true)

    private var didAttemptSeed = false

    private fun <T> Flow<T>.toDataUiState(label: String): StateFlow<DataUiState<T>> =
        map<T, DataUiState<T>> { DataUiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(DataUiState.Error(rootError.message ?: "Failed to load $label."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = DataUiState.Loading
            )

    val productsState: StateFlow<DataUiState<List<CatalogProduct>>> =
        repository.observeProducts(currentUserId).toDataUiState("catalog")

    val plantSettingsState: StateFlow<DataUiState<PlantSettings>> =
        repository.observePlantSettings(currentUserId)
            .map<PlantSettings, DataUiState<PlantSettings>> { DataUiState.Success(it) }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.w(TAG, "Using default plant settings", error)
                emit(DataUiState.Success(PlantSettings()))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = DataUiState.Success(PlantSettings())
            )

    val allOrdersState: StateFlow<DataUiState<List<WaterOrder>>> =
        if (isAdmin) {
            repository.observeAllOrders(currentUserId).toDataUiState("all orders")
        } else {
            flowOf<DataUiState<List<WaterOrder>>>(DataUiState.Success(emptyList()))
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                    initialValue = DataUiState.Success(emptyList())
                )
        }

    val profileState: StateFlow<DataUiState<UserProfile?>> =
        repository.observeProfile(currentUserId).toDataUiState("profile")

    val ordersState: StateFlow<DataUiState<List<WaterOrder>>> =
        repository.observeOrders(currentUserId).toDataUiState("orders")

    val subscriptionsState: StateFlow<DataUiState<List<SubscriptionPlan>>> =
        repository.observeSubscriptions(currentUserId).toDataUiState("refill plans")

    val messagesState: StateFlow<DataUiState<List<ConciergeMessage>>> =
        repository.observeMessages(currentUserId).toDataUiState("messages")

    private val _halaStreamingText = MutableStateFlow<String?>(null)
    val halaStreamingText: StateFlow<String?> = _halaStreamingText.asStateFlow()

    private val _halaStageState = MutableStateFlow(HalaStageState.IDLE)
    val halaStageState: StateFlow<HalaStageState> = _halaStageState.asStateFlow()

    private val _halaError = MutableStateFlow<String?>(null)
    val halaError: StateFlow<String?> = _halaError.asStateFlow()

    private val _feedbackBanner = MutableStateFlow<String?>(null)
    val feedbackBanner: StateFlow<String?> = _feedbackBanner.asStateFlow()

    private val _latestSpokenReply = MutableStateFlow<Pair<Long, String>?>(null)
    val latestSpokenReply: StateFlow<Pair<Long, String>?> = _latestSpokenReply.asStateFlow()

    private val _orderError = MutableStateFlow<String?>(null)
    val orderError: StateFlow<String?> = _orderError.asStateFlow()

    private val _adminError = MutableStateFlow<String?>(null)
    val adminError: StateFlow<String?> = _adminError.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    fun clearFeedback() {
        _feedbackBanner.value = null
    }

    fun clearOrderError() {
        _orderError.value = null
    }

    fun clearAdminError() {
        _adminError.value = null
    }

    fun clearHalaError() {
        _halaError.value = null
    }

    fun setSpeaking(speaking: Boolean) {
        if (_halaStageState.value != HalaStageState.THINKING) {
            _halaStageState.value = if (speaking) HalaStageState.SPEAKING else HalaStageState.IDLE
        }
    }

    fun currentPlantSettings(): PlantSettings =
        (plantSettingsState.value as? DataUiState.Success)?.data ?: PlantSettings()

    fun effectiveCatalog(state: DataUiState<List<CatalogProduct>> = productsState.value): List<CatalogProduct> {
        val loaded = (state as? DataUiState.Success)?.data.orEmpty()
        return if (loaded.isNotEmpty()) loaded else DEFAULT_CATALOG_PRODUCTS
    }

    fun activeCatalog(state: DataUiState<List<CatalogProduct>> = productsState.value): List<CatalogProduct> {
        val loaded = (state as? DataUiState.Success)?.data
        return if (loaded != null && loaded.isNotEmpty()) {
            loaded.filter { it.active }
        } else {
            DEFAULT_CATALOG_PRODUCTS
        }
    }

    // --- Admin Product Catalog Management ---
    fun seedCatalogIfNeeded(force: Boolean = false) {
        if (!isAdmin) return
        if (didAttemptSeed && !force) return
        didAttemptSeed = true
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val result = repository.seedDefaultProductsIfEmpty()
                result.onSuccess {
                    if (force) {
                        _feedbackBanner.value = "Default products synced to cloud."
                    }
                }.onFailure { err ->
                    Log.w(TAG, "Failed seeding default products", err)
                    if (force) {
                        _adminError.value = err.message ?: "Could not load default products."
                    }
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun saveProduct(
        productId: String?,
        title: String,
        subtitle: String,
        unitLabel: String,
        unitPrice: Double,
        imageKey: ProductImageKey,
        returnable: Boolean,
        active: Boolean,
        sortOrder: Long,
        onSuccess: () -> Unit = {}
    ) {
        if (!isAdmin) {
            _adminError.value = "Only the Aqua Meezan admin account can modify products."
            return
        }
        viewModelScope.launch {
            _adminError.value = null
            _isBusy.value = true
            try {
                val result = repository.saveProduct(
                    productId = productId,
                    title = title,
                    subtitle = subtitle,
                    unitLabel = unitLabel,
                    unitPrice = unitPrice,
                    imageKey = imageKey,
                    returnable = returnable,
                    active = active,
                    sortOrder = sortOrder
                )
                result.onSuccess {
                    _feedbackBanner.value = if (productId == null) {
                        "Product added to catalog."
                    } else {
                        "Product updated."
                    }
                    onSuccess()
                }.onFailure { err ->
                    Log.e(TAG, "Saving product failed", err)
                    val msg = err.message ?: "Failed to save product."
                    _adminError.value = msg
                    _feedbackBanner.value = msg
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun toggleProductActive(product: CatalogProduct, active: Boolean) {
        if (!isAdmin) return
        viewModelScope.launch {
            val result = repository.toggleProductActive(product.id, active)
            result.onSuccess {
                _feedbackBanner.value = if (active) {
                    "${product.title} is now visible."
                } else {
                    "${product.title} is now hidden."
                }
            }.onFailure { err ->
                _feedbackBanner.value = err.message ?: "Could not update visibility."
            }
        }
    }

    fun deleteProduct(productId: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            val result = repository.deleteProduct(productId)
            result.onSuccess {
                _feedbackBanner.value = "Product deleted from catalog."
            }.onFailure { err ->
                _feedbackBanner.value = err.message ?: "Could not delete product."
            }
        }
    }

    // --- Admin Plant Settings ---
    fun savePlantSettings(settings: PlantSettings, onSuccess: () -> Unit = {}) {
        if (!isAdmin) {
            _adminError.value = "Admin access required."
            return
        }
        viewModelScope.launch {
            _adminError.value = null
            _isBusy.value = true
            try {
                val result = repository.savePlantSettings(settings)
                result.onSuccess {
                    _feedbackBanner.value = "Plant settings saved live."
                    onSuccess()
                }.onFailure { err ->
                    val msg = err.message ?: "Could not save plant settings."
                    _adminError.value = msg
                    _feedbackBanner.value = msg
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun toggleAcceptingOrders(accepting: Boolean) {
        val updated = currentPlantSettings().copy(acceptingOrders = accepting)
        savePlantSettings(updated)
    }

    // --- Admin Order Tracing ---
    fun updateOrderAsAdmin(
        order: WaterOrder,
        nextStatus: OrderStatus,
        emptyJarsReturned: Long = order.emptyJarsReturned,
        assignedDriver: String? = order.assignedDriver,
        adminNote: String? = order.adminNote,
        onSuccess: () -> Unit = {}
    ) {
        if (!isAdmin) return
        viewModelScope.launch {
            _adminError.value = null
            _isBusy.value = true
            try {
                val result = repository.updateOrderAsAdmin(
                    order = order,
                    nextStatus = nextStatus,
                    emptyJarsReturned = emptyJarsReturned,
                    assignedDriver = assignedDriver,
                    adminNote = adminNote
                )
                result.onSuccess {
                    _feedbackBanner.value = "Order #${order.shortCode} updated (${nextStatus.label})."
                    onSuccess()
                }.onFailure { err ->
                    val msg = err.message ?: "Could not update order."
                    _adminError.value = msg
                    _feedbackBanner.value = msg
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun deleteOrderAsAdmin(order: WaterOrder) {
        if (!isAdmin) return
        viewModelScope.launch {
            val result = repository.deleteOrderAsAdmin(order)
            result.onSuccess {
                _feedbackBanner.value = "Order #${order.shortCode} deleted."
            }.onFailure { err ->
                _feedbackBanner.value = err.message ?: "Could not delete order."
            }
        }
    }

    // --- Profile ---
    fun saveProfile(
        displayName: String,
        address: String?,
        phone: String?,
        dailyBottleGoal: Long
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val normalizedPhone = phone?.takeIf { it.isNotBlank() }?.let { raw ->
                    normalizePakistaniPhone(raw)
                }
                if (!phone.isNullOrBlank() && normalizedPhone == null) {
                    _feedbackBanner.value = "Enter a valid Pakistani phone number (e.g. 03001234567)."
                    return@launch
                }
                val exists = (profileState.value as? DataUiState.Success)?.data != null
                val result = repository.saveProfile(
                    userId = currentUserId,
                    displayName = displayName,
                    address = address,
                    phone = normalizedPhone,
                    dailyBottleGoal = dailyBottleGoal,
                    existsAlready = exists
                )
                result.onSuccess {
                    _feedbackBanner.value = "Profile saved to Aqua Meezan cloud."
                }.onFailure { err ->
                    _feedbackBanner.value = err.message ?: "Could not save profile."
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    // --- Orders ---
    fun placeOrder(
        customerName: String,
        customerPhone: String,
        product: CatalogProduct,
        quantity: Long,
        deliveryAddress: String,
        deliverySlot: String,
        emptyJarsReturned: Long,
        notes: String?,
        onSuccess: () -> Unit = {}
    ) {
        val settings = currentPlantSettings()
        if (!settings.acceptingOrders) {
            val msg = settings.announcement.ifBlank {
                "Orders are temporarily paused by Aqua Meezan plant. Please try again shortly."
            }
            _orderError.value = msg
            return
        }
        val normalizedPhone = normalizePakistaniPhone(customerPhone)
        if (normalizedPhone == null) {
            _orderError.value = "Please enter a valid Pakistani mobile number (e.g. 03001234567)."
            return
        }
        val subtotal = product.unitPrice * quantity
        val deliveryFee = settings.calculateDeliveryFee(subtotal, deliverySlot)

        viewModelScope.launch {
            _orderError.value = null
            _isBusy.value = true
            try {
                val result = repository.createOrder(
                    userId = currentUserId,
                    customerName = customerName,
                    customerPhone = normalizedPhone,
                    product = product,
                    quantity = quantity,
                    deliveryAddress = deliveryAddress,
                    deliverySlot = deliverySlot,
                    emptyJarsReturned = emptyJarsReturned,
                    deliveryFee = deliveryFee,
                    notes = notes
                )
                result.onSuccess {
                    _feedbackBanner.value = "Order scheduled for $deliverySlot."
                    onSuccess()
                }.onFailure { err ->
                    Log.e(TAG, "Order creation failed", err)
                    val message = err.message ?: "Failed to place order."
                    _orderError.value = message
                    _feedbackBanner.value = message
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun advanceOrderStatus(order: WaterOrder, nextStatus: OrderStatus) {
        viewModelScope.launch {
            val result = repository.advanceOrderStatus(
                userId = currentUserId,
                orderId = order.id,
                nextStatus = nextStatus,
                emptyJarsReturned = if (nextStatus == OrderStatus.DELIVERED) order.emptyJarsReturned else null
            )
            result.onSuccess {
                _feedbackBanner.value = "Order marked ${nextStatus.label}."
            }.onFailure { err ->
                _feedbackBanner.value = err.message ?: "Could not update order status."
            }
        }
    }

    fun deleteOrder(orderId: String) {
        viewModelScope.launch {
            val result = repository.deleteOrder(currentUserId, orderId)
            result.onSuccess {
                _feedbackBanner.value = "Order removed."
            }.onFailure { err ->
                _feedbackBanner.value = err.message ?: "Could not delete order."
            }
        }
    }

    // --- Subscriptions ---
    fun createPlan(
        planName: String,
        product: CatalogProduct,
        quantity: Long,
        cadence: PlanCadence,
        deliveryDay: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val result = repository.createSubscription(
                    userId = currentUserId,
                    planName = planName,
                    product = product,
                    quantity = quantity,
                    cadence = cadence,
                    deliveryDay = deliveryDay
                )
                result.onSuccess {
                    _feedbackBanner.value = "Refill plan activated."
                    onSuccess()
                }.onFailure { err ->
                    _feedbackBanner.value = err.message ?: "Failed to create plan."
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun togglePlan(plan: SubscriptionPlan, active: Boolean) {
        viewModelScope.launch {
            val result = repository.toggleSubscription(currentUserId, plan.id, active)
            result.onFailure { err ->
                _feedbackBanner.value = err.message ?: "Could not update plan."
            }
        }
    }

    fun deletePlan(planId: String) {
        viewModelScope.launch {
            val result = repository.deleteSubscription(currentUserId, planId)
            result.onSuccess {
                _feedbackBanner.value = "Refill plan removed."
            }.onFailure { err ->
                _feedbackBanner.value = err.message ?: "Could not delete plan."
            }
        }
    }

    // --- Hala AI Concierge ---
    fun askHala(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty() || _halaStageState.value == HalaStageState.THINKING) return

        viewModelScope.launch {
            _halaError.value = null
            _halaStageState.value = HalaStageState.THINKING
            _halaStreamingText.value = null

            val historySnapshot = (messagesState.value as? DataUiState.Success)?.data.orEmpty()
            val saveUserResult = repository.addMessage(currentUserId, MessageSender.USER, prompt)
            if (saveUserResult.isFailure) {
                Log.w(TAG, "Failed saving user message to Firestore", saveUserResult.exceptionOrNull())
            }

            val contextSummary = buildLiveContextSummary()

            try {
                val reply = halaAiService.streamReply(
                    userMessage = prompt,
                    recentHistory = historySnapshot,
                    liveContextSummary = contextSummary,
                    onPartialText = { partial ->
                        _halaStreamingText.value = partial
                        if (_halaStageState.value != HalaStageState.SPEAKING) {
                            _halaStageState.value = HalaStageState.SPEAKING
                        }
                    }
                )
                _halaStreamingText.value = null
                if (reply.isNotBlank()) {
                    repository.addMessage(currentUserId, MessageSender.HALA, reply)
                    _latestSpokenReply.value = System.currentTimeMillis() to reply
                    _halaStageState.value = HalaStageState.IDLE
                } else {
                    _halaStageState.value = HalaStageState.IDLE
                    _halaError.value = "Hala did not return a response. Please try again."
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Hala AI response timed out", e)
                _halaStreamingText.value = null
                _halaStageState.value = HalaStageState.IDLE
                _halaError.value = "Hala took too long to respond. Please try again."
            } catch (e: CancellationException) {
                _halaStreamingText.value = null
                _halaStageState.value = HalaStageState.IDLE
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Hala AI request failed", e)
                _halaStreamingText.value = null
                _halaStageState.value = HalaStageState.IDLE
                _halaError.value = e.localizedMessage ?: "Hala could not respond right now."
            }
        }
    }

    fun clearConversation() {
        viewModelScope.launch {
            val result = repository.clearMessages(currentUserId)
            result.onSuccess {
                _feedbackBanner.value = "Conversation cleared."
            }.onFailure { err ->
                _feedbackBanner.value = err.message ?: "Failed to clear conversation."
            }
        }
    }

    private fun buildLiveContextSummary(): String {
        val sb = StringBuilder()
        val settings = currentPlantSettings()
        sb.appendLine("Plant status: ${if (settings.acceptingOrders) "OPEN accepting orders" else "PAUSED"}")
        sb.appendLine("Water telemetry: TDS ${settings.tdsPpm} ppm, pH ${settings.phLevel}, Flow ${settings.flowLph}")
        sb.appendLine("Delivery fee: PKR ${settings.deliveryFee.toInt()} (Free above PKR ${settings.freeDeliveryThreshold.toInt()}; Express surcharge PKR ${settings.expressFee.toInt()})")
        if (settings.helplinePhone.isNotBlank()) sb.appendLine("Plant helpline: ${settings.helplinePhone}")
        if (settings.announcement.isNotBlank()) sb.appendLine("Announcement: ${settings.announcement}")

        val catalog = activeCatalog()
        sb.appendLine("Current live catalog & pricing (PKR):")
        catalog.forEach { prod ->
            val retLabel = if (prod.returnable) "returnable jar" else "non-returnable"
            sb.appendLine("- ${prod.title}: PKR ${prod.unitPrice.toInt()} per ${prod.unitLabel} ($retLabel) — ${prod.subtitle}")
        }
        val profile = (profileState.value as? DataUiState.Success)?.data
        if (profile != null) {
            sb.appendLine("Customer name: ${profile.displayName}")
            if (!profile.address.isNullOrBlank()) sb.appendLine("Saved address: ${profile.address}")
            if (!profile.phone.isNullOrBlank()) sb.appendLine("Saved phone: ${profile.phone}")
            sb.appendLine("Weekly bottle goal: ${profile.dailyBottleGoal}")
        }
        val orders = (ordersState.value as? DataUiState.Success)?.data.orEmpty()
        val activeOrders = orders.filter { !it.parsedStatus.isTerminal }
        if (activeOrders.isNotEmpty()) {
            sb.appendLine("Active orders (${activeOrders.size}):")
            activeOrders.take(5).forEach {
                sb.appendLine("- #${it.shortCode}: ${it.quantity}x ${it.productTitle} | ${it.parsedStatus.label} | ${it.deliverySlot} | ${it.deliveryAddress}")
            }
        } else {
            sb.appendLine("Active orders: none")
        }
        val allCatalog = effectiveCatalog()
        val plans = (subscriptionsState.value as? DataUiState.Success)?.data.orEmpty()
        val activePlans = plans.filter { it.active }
        if (activePlans.isNotEmpty()) {
            sb.appendLine("Active refill plans:")
            activePlans.take(4).forEach { plan ->
                val prodName = allCatalog.firstOrNull { it.id == plan.productType }?.title ?: plan.productType
                sb.appendLine("- ${plan.planName}: ${plan.quantity}x $prodName (${plan.parsedCadence.label}, ${plan.deliveryDay})")
            }
        }
        return sb.toString().trim()
    }
}
