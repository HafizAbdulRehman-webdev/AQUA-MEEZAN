package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

class AquaMeezanRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (expectedUserId != null && uid != expectedUserId) {
            throw IllegalStateException("Signed-in user changed; refusing cross-user operation.")
        }
        return uid
    }

    private fun <T> Flow<T>.logAndRethrow(
        uid: String,
        operationType: OperationType,
        path: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    // --- Live Product Catalog (/products) ---
    fun observeProducts(userId: String): Flow<List<CatalogProduct>> = flow {
        val uid = requireUserId(userId)
        val path = "products"
        emitAll(
            db.collection("products")
                .orderBy("sortOrder", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CatalogProduct::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    suspend fun saveProduct(
        productId: String?,
        title: String,
        subtitle: String,
        unitLabel: String,
        unitPrice: Double,
        imageKey: ProductImageKey,
        returnable: Boolean,
        active: Boolean,
        sortOrder: Long
    ): Result<String> {
        val safeId = productId?.takeIf { it.isNotBlank() }
        var docPath = "products/${safeId ?: "new"}"
        return try {
            requireUserId()
            val cleanTitle = title.trim().take(80)
            require(cleanTitle.length >= 2) { "Product name must be at least 2 characters." }
            val cleanSubtitle = subtitle.trim().take(160).ifEmpty { "Aqua Meezan purified mineral water" }
            val cleanUnit = unitLabel.trim().take(24).ifEmpty { "jar" }
            require(unitPrice in 0.0..500000.0) { "Price must be between 0 and 500,000 PKR." }
            val cleanSort = sortOrder.coerceIn(0L, 1000L)

            val docRef = if (safeId != null) {
                db.collection("products").document(safeId)
            } else {
                val slug = cleanTitle.lowercase()
                    .replace(Regex("[^a-z0-9]+"), "_")
                    .trim('_')
                    .take(36)
                    .ifEmpty { "product" }
                val uniqueId = "${slug}_${System.currentTimeMillis() % 100000}"
                db.collection("products").document(uniqueId)
            }
            docPath = docRef.path

            val existingDoc = if (safeId != null) {
                withTimeout(10_000L) { docRef.get().await() }
            } else null

            withTimeout(15_000L) {
                if (existingDoc != null && existingDoc.exists()) {
                    docRef.update(
                        mapOf(
                            "title" to cleanTitle,
                            "subtitle" to cleanSubtitle,
                            "unitLabel" to cleanUnit,
                            "unitPrice" to unitPrice,
                            "imageKey" to imageKey.name,
                            "returnable" to returnable,
                            "active" to active,
                            "sortOrder" to cleanSort,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    docRef.set(
                        mapOf(
                            "title" to cleanTitle,
                            "subtitle" to cleanSubtitle,
                            "unitLabel" to cleanUnit,
                            "unitPrice" to unitPrice,
                            "imageKey" to imageKey.name,
                            "returnable" to returnable,
                            "active" to active,
                            "sortOrder" to cleanSort,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(docRef.id)
        } catch (e: TimeoutCancellationException) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(IllegalStateException("Request timed out while saving product."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            val msg = when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    "Admin access required. Please sign in with the verified admin account."
                FirebaseFirestoreException.Code.UNAVAILABLE ->
                    "No connection to server. Please check internet and try again."
                else -> e.localizedMessage ?: "Failed to save product."
            }
            Result.failure(IllegalStateException(msg, e))
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleProductActive(productId: String, active: Boolean): Result<Unit> {
        val docPath = "products/$productId"
        return try {
            requireUserId()
            require(productId.isNotBlank()) { "Product ID is required." }
            withTimeout(12_000L) {
                db.collection("products").document(productId)
                    .update(
                        mapOf(
                            "active" to active,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    .await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(productId: String): Result<Unit> {
        val docPath = "products/$productId"
        return try {
            requireUserId()
            require(productId.isNotBlank()) { "Product ID is required." }
            withTimeout(12_000L) {
                db.collection("products").document(productId).delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun seedDefaultProductsIfEmpty(): Result<Unit> {
        return try {
            requireUserId()
            val snapshot = withTimeout(10_000L) {
                db.collection("products").limit(1).get().await()
            }
            if (!snapshot.isEmpty) return Result.success(Unit)

            val batch = db.batch()
            DEFAULT_CATALOG_PRODUCTS.forEach { prod ->
                val ref = db.collection("products").document(prod.id)
                batch.set(
                    ref,
                    mapOf(
                        "title" to prod.title,
                        "subtitle" to prod.subtitle,
                        "unitLabel" to prod.unitLabel,
                        "unitPrice" to prod.unitPrice,
                        "imageKey" to prod.imageKey,
                        "returnable" to prod.returnable,
                        "active" to prod.active,
                        "sortOrder" to prod.sortOrder,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            withTimeout(15_000L) { batch.commit().await() }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "products")
            Result.failure(e)
        }
    }

    // --- Live Plant Settings (/settings/plant) ---
    fun observePlantSettings(userId: String): Flow<PlantSettings> = flow {
        val uid = requireUserId(userId)
        val path = "settings/plant"
        emitAll(
            db.collection("settings").document("plant")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            PlantSettings::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ) ?: PlantSettings()
                    } else {
                        PlantSettings()
                    }
                }
                .logAndRethrow(uid, OperationType.GET, path)
        )
    }

    suspend fun savePlantSettings(settings: PlantSettings): Result<Unit> {
        val path = "settings/plant"
        return try {
            requireUserId()
            val cleanName = settings.plantName.trim().take(60)
            require(cleanName.length >= 2) { "Plant name must be at least 2 characters." }
            val rawHelpline = settings.helplinePhone.trim()
            val normalizedHelpline = if (rawHelpline.isEmpty()) {
                ""
            } else {
                normalizePakistaniPhone(rawHelpline)
                    ?: throw IllegalArgumentException("Helpline must be a valid Pakistani mobile number (e.g. 03001234567).")
            }
            val cleanAnnouncement = settings.announcement.trim().take(240)
            require(settings.deliveryFee in 0.0..50000.0) { "Delivery fee must be 0–50,000 PKR." }
            require(settings.freeDeliveryThreshold in 0.0..500000.0) { "Free delivery threshold must be 0–500,000 PKR." }
            require(settings.expressFee in 0.0..50000.0) { "Express surcharge must be 0–50,000 PKR." }
            require(settings.tdsPpm in 0L..2000L) { "TDS must be 0–2000 ppm." }
            require(settings.phLevel in 0.0..14.0) { "pH must be between 0 and 14." }
            val cleanFlow = settings.flowLph.trim().take(32).ifEmpty { "1.4k L/h" }

            withTimeout(15_000L) {
                db.collection("settings").document("plant").set(
                    mapOf(
                        "plantName" to cleanName,
                        "helplinePhone" to normalizedHelpline,
                        "acceptingOrders" to settings.acceptingOrders,
                        "announcement" to cleanAnnouncement,
                        "deliveryFee" to settings.deliveryFee,
                        "freeDeliveryThreshold" to settings.freeDeliveryThreshold,
                        "expressFee" to settings.expressFee,
                        "tdsPpm" to settings.tdsPpm,
                        "phLevel" to settings.phLevel,
                        "flowLph" to cleanFlow,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: TimeoutCancellationException) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(IllegalStateException("Request timed out while saving settings."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            handleFirestoreError(e, OperationType.WRITE, path)
            val msg = if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                "Admin access required to change plant settings."
            } else e.localizedMessage ?: "Failed to save plant settings."
            Result.failure(IllegalStateException(msg, e))
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Global Admin Order Tracing (/all_orders) ---
    fun observeAllOrders(userId: String): Flow<List<WaterOrder>> = flow {
        val uid = requireUserId(userId)
        val path = "all_orders"
        emitAll(
            db.collection("all_orders")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WaterOrder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    suspend fun updateOrderAsAdmin(
        order: WaterOrder,
        nextStatus: OrderStatus,
        emptyJarsReturned: Long = order.emptyJarsReturned,
        assignedDriver: String? = order.assignedDriver,
        adminNote: String? = order.adminNote
    ): Result<Unit> {
        val path = "all_orders/${order.id}"
        return try {
            requireUserId()
            require(order.id.isNotBlank()) { "Order ID is required." }
            require(order.userId.isNotBlank()) { "Order customer UID is missing." }

            val updates = mutableMapOf<String, Any>(
                "status" to nextStatus.name,
                "emptyJarsReturned" to emptyJarsReturned.coerceIn(0L, 100L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val cleanDriver = assignedDriver?.trim()?.take(80)
            if (!cleanDriver.isNullOrEmpty()) updates["assignedDriver"] = cleanDriver
            val cleanAdminNote = adminNote?.trim()?.take(300)
            if (!cleanAdminNote.isNullOrEmpty()) updates["adminNote"] = cleanAdminNote

            val batch = db.batch()
            val mirrorRef = db.collection("all_orders").document(order.id)
            batch.update(mirrorRef, updates)
            val userOrderRef = db.collection("users").document(order.userId)
                .collection("orders").document(order.id)
            batch.update(userOrderRef, updates)

            withTimeout(15_000L) { batch.commit().await() }
            Result.success(Unit)
        } catch (e: TimeoutCancellationException) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(IllegalStateException("Timed out updating order. Please retry."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteOrderAsAdmin(order: WaterOrder): Result<Unit> {
        val path = "all_orders/${order.id}"
        return try {
            requireUserId()
            require(order.id.isNotBlank()) { "Order ID is required." }
            val batch = db.batch()
            batch.delete(db.collection("all_orders").document(order.id))
            if (order.userId.isNotBlank()) {
                batch.delete(
                    db.collection("users").document(order.userId)
                        .collection("orders").document(order.id)
                )
            }
            withTimeout(15_000L) { batch.commit().await() }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Profile ---
    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logAndRethrow(uid, OperationType.GET, path)
        )
    }

    suspend fun saveProfile(
        userId: String,
        displayName: String,
        address: String?,
        phone: String?,
        dailyBottleGoal: Long,
        existsAlready: Boolean
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val cleanName = displayName.trim().take(80).ifEmpty { "Aqua Customer" }
            val cleanGoal = dailyBottleGoal.coerceIn(1L, 200L)
            val cleanAddress = address?.trim()?.take(240)?.takeIf { it.isNotEmpty() }
            val cleanPhone = phone?.trim()?.take(30)?.takeIf { it.isNotEmpty() }
            val docRef = db.collection("users").document(uid)

            if (existsAlready) {
                val updates = mutableMapOf<String, Any>(
                    "displayName" to cleanName,
                    "dailyBottleGoal" to cleanGoal,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanAddress != null) updates["address"] = cleanAddress
                if (cleanPhone != null) updates["phone"] = cleanPhone
                docRef.update(updates).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "address" to cleanAddress,
                    "phone" to cleanPhone,
                    "dailyBottleGoal" to cleanGoal,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Water Orders ---
    fun observeOrders(userId: String): Flow<List<WaterOrder>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/orders"
        emitAll(
            db.collection("users").document(uid).collection("orders")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(WaterOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    suspend fun createOrder(
        userId: String,
        customerName: String,
        customerPhone: String,
        product: CatalogProduct,
        quantity: Long,
        deliveryAddress: String,
        deliverySlot: String,
        emptyJarsReturned: Long,
        deliveryFee: Double,
        notes: String?
    ): Result<String> {
        var docPath = "users/$userId/orders"
        return try {
            val uid = requireUserId(userId)
            val normalizedPhone = normalizePakistaniPhone(customerPhone)
                ?: throw IllegalArgumentException("Please enter a valid Pakistani mobile number (e.g. 03001234567).")
            val cleanCustomerName = customerName.trim().take(80).ifEmpty { "Aqua Customer" }
            val cleanQty = quantity.coerceIn(1L, 100L)
            val cleanReturns = emptyJarsReturned.coerceIn(0L, 100L)
            val cleanAddress = deliveryAddress.trim().take(240)
            require(cleanAddress.length >= 3) { "Please enter a delivery address (at least 3 characters)." }
            val cleanSlot = deliverySlot.trim().take(60).ifEmpty { DELIVERY_SLOTS.first() }
            val cleanNotes = notes?.trim()?.take(300)?.takeIf { it.isNotEmpty() }
            val cleanProductId = product.id.ifBlank { ProductType.JAR_19L.name }.take(64)
            val cleanTitle = product.title.trim().take(80).ifEmpty { ProductType.JAR_19L.displayTitle }
            val safeFee = deliveryFee.coerceIn(0.0, 50000.0)
            val total = (product.unitPrice * cleanQty) + safeFee

            val userOrderRef = db.collection("users").document(uid).collection("orders").document()
            val mirrorRef = db.collection("all_orders").document(userOrderRef.id)
            docPath = userOrderRef.path

            val payload = mapOf(
                "userId" to uid,
                "customerName" to cleanCustomerName,
                "customerPhone" to normalizedPhone,
                "productType" to cleanProductId,
                "productTitle" to cleanTitle,
                "quantity" to cleanQty,
                "unitPrice" to product.unitPrice,
                "deliveryFee" to safeFee,
                "totalPrice" to total,
                "deliveryAddress" to cleanAddress,
                "deliverySlot" to cleanSlot,
                "status" to OrderStatus.SCHEDULED.name,
                "emptyJarsReturned" to cleanReturns,
                "notes" to cleanNotes,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            val batch = db.batch()
            batch.set(userOrderRef, payload)
            batch.set(mirrorRef, payload)

            withTimeout(15_000L) {
                batch.commit().await()
            }
            Result.success(userOrderRef.id)
        } catch (e: TimeoutCancellationException) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(IllegalStateException("Server response timed out. Please check your connection and try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            val friendly = when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    "Order blocked by security rules. Please verify your Pakistani mobile number (03XXXXXXXXX) and sign in again."
                FirebaseFirestoreException.Code.UNAVAILABLE ->
                    "No connection to Aqua Meezan servers. Please check internet and try again."
                FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                    "Your session expired. Please sign in with Google again."
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                    "Order request timed out. Please try again."
                else -> e.localizedMessage ?: "Could not save order (${e.code})."
            }
            Result.failure(IllegalStateException(friendly, e))
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun advanceOrderStatus(
        userId: String,
        orderId: String,
        nextStatus: OrderStatus,
        emptyJarsReturned: Long? = null
    ): Result<Unit> {
        val docPath = "users/$userId/orders/$orderId"
        return try {
            val uid = requireUserId(userId)
            require(orderId.isNotBlank()) { "Order ID is required." }
            val updates = mutableMapOf<String, Any>(
                "status" to nextStatus.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (nextStatus == OrderStatus.DELIVERED && emptyJarsReturned != null) {
                updates["emptyJarsReturned"] = emptyJarsReturned.coerceIn(0L, 100L)
            }
            val userOrderRef = db.collection("users").document(uid).collection("orders").document(orderId)
            val mirrorRef = db.collection("all_orders").document(orderId)
            val mirrorExists = try {
                withTimeout(6_000L) { mirrorRef.get().await().exists() }
            } catch (_: Exception) {
                false
            }
            val batch = db.batch()
            batch.update(userOrderRef, updates)
            if (mirrorExists) {
                batch.update(mirrorRef, updates)
            }
            withTimeout(15_000L) { batch.commit().await() }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteOrder(userId: String, orderId: String): Result<Unit> {
        val docPath = "users/$userId/orders/$orderId"
        return try {
            val uid = requireUserId(userId)
            require(orderId.isNotBlank()) { "Order ID is required." }
            val userOrderRef = db.collection("users").document(uid).collection("orders").document(orderId)
            val mirrorRef = db.collection("all_orders").document(orderId)
            val mirrorExists = try {
                withTimeout(6_000L) { mirrorRef.get().await().exists() }
            } catch (_: Exception) {
                false
            }
            val batch = db.batch()
            batch.delete(userOrderRef)
            if (mirrorExists) {
                batch.delete(mirrorRef)
            }
            withTimeout(15_000L) { batch.commit().await() }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Subscriptions ---
    fun observeSubscriptions(userId: String): Flow<List<SubscriptionPlan>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/subscriptions"
        emitAll(
            db.collection("users").document(uid).collection("subscriptions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SubscriptionPlan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    suspend fun createSubscription(
        userId: String,
        planName: String,
        product: CatalogProduct,
        quantity: Long,
        cadence: PlanCadence,
        deliveryDay: String
    ): Result<Unit> {
        var docPath = "users/$userId/subscriptions"
        return try {
            val uid = requireUserId(userId)
            val cleanName = planName.trim().take(80)
            require(cleanName.length >= 2) { "Plan name must be at least 2 characters." }
            val cleanQty = quantity.coerceIn(1L, 100L)
            val cleanDay = deliveryDay.trim().take(40).ifEmpty { "Monday" }
            val cleanProductId = product.id.ifBlank { ProductType.JAR_19L.name }.take(64)

            val docRef = db.collection("users").document(uid).collection("subscriptions").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "planName" to cleanName,
                "productType" to cleanProductId,
                "quantity" to cleanQty,
                "cadence" to cadence.name,
                "deliveryDay" to cleanDay,
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleSubscription(
        userId: String,
        subscriptionId: String,
        active: Boolean
    ): Result<Unit> {
        val docPath = "users/$userId/subscriptions/$subscriptionId"
        return try {
            val uid = requireUserId(userId)
            require(subscriptionId.isNotBlank()) { "Subscription ID is required." }
            db.collection("users").document(uid).collection("subscriptions").document(subscriptionId)
                .update(
                    mapOf(
                        "active" to active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSubscription(userId: String, subscriptionId: String): Result<Unit> {
        val docPath = "users/$userId/subscriptions/$subscriptionId"
        return try {
            val uid = requireUserId(userId)
            require(subscriptionId.isNotBlank()) { "Subscription ID is required." }
            db.collection("users").document(uid).collection("subscriptions").document(subscriptionId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Hala Concierge Messages ---
    fun observeMessages(userId: String): Flow<List<ConciergeMessage>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/concierge_messages"
        emitAll(
            db.collection("users").document(uid).collection("concierge_messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ConciergeMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    suspend fun addMessage(
        userId: String,
        sender: MessageSender,
        content: String
    ): Result<Unit> {
        var docPath = "users/$userId/concierge_messages"
        return try {
            val uid = requireUserId(userId)
            val cleanContent = content.trim().take(4000)
            require(cleanContent.isNotEmpty()) { "Message cannot be empty." }
            val docRef = db.collection("users").document(uid).collection("concierge_messages").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "sender" to sender.name,
                "content" to cleanContent,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearMessages(userId: String): Result<Unit> {
        val path = "users/$userId/concierge_messages"
        return try {
            val uid = requireUserId(userId)
            val docs = db.collection("users").document(uid).collection("concierge_messages")
                .get()
                .await()
            val batch = db.batch()
            docs.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
