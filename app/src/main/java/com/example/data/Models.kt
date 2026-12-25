package com.example.data

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val ADMIN_EMAIL = "ar7392645@gmail.com"

private val PK_LOCAL_PHONE_REGEX = Regex("^03[0-9]{9}$")

/**
 * Normalizes Pakistani mobile numbers into standard 11-digit local format (03XXXXXXXXX).
 * Accepts formats such as: 03001234567, 0300-1234567, 0300 1234567, +92 300 1234567, 00923001234567, 923001234567.
 * Returns null if the input is not a valid Pakistani mobile number.
 */
fun normalizePakistaniPhone(raw: String): String? {
    val cleaned = raw.trim().replace(Regex("[\\s\\-().]"), "")
    val candidate = when {
        cleaned.startsWith("+92") -> "0" + cleaned.removePrefix("+92")
        cleaned.startsWith("0092") -> "0" + cleaned.removePrefix("0092")
        cleaned.startsWith("92") && cleaned.length == 12 -> "0" + cleaned.removePrefix("92")
        else -> cleaned
    }
    return candidate.takeIf { PK_LOCAL_PHONE_REGEX.matches(it) }
}

fun isValidPakistaniPhone(raw: String): Boolean = normalizePakistaniPhone(raw) != null

fun formatPakistaniPhoneDisplay(raw: String): String {
    val normalized = normalizePakistaniPhone(raw) ?: return raw
    return "${normalized.substring(0, 4)}-${normalized.substring(4)}"
}

fun pakistaniPhoneToWhatsApp(raw: String): String? {
    val normalized = normalizePakistaniPhone(raw) ?: return null
    return "92" + normalized.removePrefix("0")
}

@Keep
@IgnoreExtraProperties
data class PlantSettings(
    val plantName: String = "Aqua Meezan",
    val helplinePhone: String = "",
    val acceptingOrders: Boolean = true,
    val announcement: String = "",
    val deliveryFee: Double = 0.0,
    val freeDeliveryThreshold: Double = 1000.0,
    val expressFee: Double = 100.0,
    val tdsPpm: Long = 68L,
    val phLevel: Double = 7.4,
    val flowLph: String = "1.4k L/h",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun calculateDeliveryFee(subtotal: Double, deliverySlot: String): Double {
        val isExpress = deliverySlot.contains("Express", ignoreCase = true)
        val base = if (freeDeliveryThreshold > 0.0 && subtotal >= freeDeliveryThreshold) 0.0 else deliveryFee
        return base + if (isExpress) expressFee else 0.0
    }
}

enum class ProductImageKey(@DrawableRes val resId: Int, val label: String) {
    JAR(R.drawable.img_bottle_19l_1798219943125, "Dispenser Jar"),
    PACK(R.drawable.img_bottle_pack_1798219943124, "Bottle Pack");

    companion object {
        fun fromRaw(raw: String): ProductImageKey =
            entries.firstOrNull { it.name == raw } ?: JAR
    }
}

enum class ProductType(
    val displayTitle: String,
    val unitLabel: String,
    val unitPricePkr: Double,
    val imageKey: ProductImageKey,
    val subtitle: String,
    val returnable: Boolean
) {
    JAR_19L(
        displayTitle = "19L Pure Dispenser Jar",
        unitLabel = "jar",
        unitPricePkr = 220.0,
        imageKey = ProductImageKey.JAR,
        subtitle = "RO + UV + Mineral Balanced · Returnable",
        returnable = true
    ),
    PACK_1_5L(
        displayTitle = "1.5L Mineral Pack (6x)",
        unitLabel = "pack",
        unitPricePkr = 360.0,
        imageKey = ProductImageKey.PACK,
        subtitle = "Family sealed carton · 6 × 1.5L bottles",
        returnable = false
    ),
    PACK_500ML(
        displayTitle = "500ml Event Case (12x)",
        unitLabel = "case",
        unitPricePkr = 420.0,
        imageKey = ProductImageKey.PACK,
        subtitle = "Crisp chilled-ready case · 12 × 500ml",
        returnable = false
    ),
    DISPENSER_SET(
        displayTitle = "Starter Jar + Pump Kit",
        unitLabel = "set",
        unitPricePkr = 1650.0,
        imageKey = ProductImageKey.JAR,
        subtitle = "Sealed 19L jar + hygienic manual pump",
        returnable = false
    );

    @get:DrawableRes
    val imageRes: Int get() = imageKey.resId

    companion object {
        fun fromRaw(raw: String): ProductType =
            entries.firstOrNull { it.name == raw } ?: JAR_19L
    }
}

@Keep
@IgnoreExtraProperties
data class CatalogProduct(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val unitLabel: String = "jar",
    val unitPrice: Double = 0.0,
    val imageKey: String = ProductImageKey.JAR.name,
    val returnable: Boolean = true,
    val active: Boolean = true,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedImageKey: ProductImageKey get() = ProductImageKey.fromRaw(imageKey)
    @get:DrawableRes
    val imageRes: Int get() = parsedImageKey.resId
}

val DEFAULT_CATALOG_PRODUCTS: List<CatalogProduct> = ProductType.entries.mapIndexed { idx, type ->
    CatalogProduct(
        id = type.name,
        title = type.displayTitle,
        subtitle = type.subtitle,
        unitLabel = type.unitLabel,
        unitPrice = type.unitPricePkr,
        imageKey = type.imageKey.name,
        returnable = type.returnable,
        active = true,
        sortOrder = idx.toLong()
    )
}

fun resolveProductImageRes(productTypeId: String, catalog: List<CatalogProduct> = emptyList()): Int {
    val fromCatalog = catalog.firstOrNull { it.id == productTypeId }
    if (fromCatalog != null) return fromCatalog.imageRes
    return ProductType.entries.firstOrNull { it.name == productTypeId }?.imageRes
        ?: if (productTypeId.contains("pack", ignoreCase = true) || productTypeId.contains("500", ignoreCase = true)) {
            ProductImageKey.PACK.resId
        } else {
            ProductImageKey.JAR.resId
        }
}

enum class OrderStatus(val label: String) {
    SCHEDULED("Scheduled"),
    DISPATCHED("Dispatched"),
    DELIVERED("Delivered"),
    CANCELLED("Cancelled");

    val isTerminal: Boolean get() = this == DELIVERED || this == CANCELLED

    companion object {
        fun fromRaw(raw: String): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: SCHEDULED
    }
}

enum class PlanCadence(val label: String) {
    WEEKLY("Weekly"),
    BIWEEKLY("Every 2 Weeks"),
    MONTHLY("Monthly");

    companion object {
        fun fromRaw(raw: String): PlanCadence =
            entries.firstOrNull { it.name == raw } ?: WEEKLY
    }
}

enum class MessageSender {
    USER,
    HALA;

    companion object {
        fun fromRaw(raw: String): MessageSender =
            entries.firstOrNull { it.name == raw } ?: HALA
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val address: String? = null,
    val phone: String? = null,
    val dailyBottleGoal: Long = 4L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WaterOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val productType: String = ProductType.JAR_19L.name,
    val productTitle: String = ProductType.JAR_19L.displayTitle,
    val quantity: Long = 1L,
    val unitPrice: Double = ProductType.JAR_19L.unitPricePkr,
    val deliveryFee: Double = 0.0,
    val totalPrice: Double = ProductType.JAR_19L.unitPricePkr,
    val deliveryAddress: String = "",
    val deliverySlot: String = "Morning 8-11 AM",
    val status: String = OrderStatus.SCHEDULED.name,
    val emptyJarsReturned: Long = 0L,
    val notes: String? = null,
    val assignedDriver: String? = null,
    val adminNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: OrderStatus get() = OrderStatus.fromRaw(status)
    val shortCode: String get() = id.take(6).uppercase().ifEmpty { "NEW" }
}

@Keep
@IgnoreExtraProperties
data class SubscriptionPlan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val planName: String = "",
    val productType: String = ProductType.JAR_19L.name,
    val quantity: Long = 4L,
    val cadence: String = PlanCadence.WEEKLY.name,
    val deliveryDay: String = "Monday",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedCadence: PlanCadence get() = PlanCadence.fromRaw(cadence)
}

@Keep
@IgnoreExtraProperties
data class ConciergeMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sender: String = MessageSender.HALA.name,
    val content: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val parsedSender: MessageSender get() = MessageSender.fromRaw(sender)
}

sealed interface DataUiState<out T> {
    data object Loading : DataUiState<Nothing>
    data class Success<T>(val data: T) : DataUiState<T>
    data class Error(val message: String) : DataUiState<Nothing>
}

val DELIVERY_SLOTS = listOf(
    "Morning 8-11 AM",
    "Afternoon 1-4 PM",
    "Evening 5-8 PM",
    "Express 90 Min"
)

val DELIVERY_DAYS = listOf(
    "Monday",
    "Tuesday",
    "Wednesday",
    "Thursday",
    "Friday",
    "Saturday"
)
