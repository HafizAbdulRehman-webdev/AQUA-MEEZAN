package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CatalogProduct
import com.example.data.DataUiState
import com.example.data.PlantSettings
import com.example.data.WaterOrder
import com.example.data.resolveProductImageRes
import com.example.ui.components.AnimatedWaterWaveStrip
import com.example.ui.components.GlassCard
import com.example.ui.components.HalaMiniOrb
import com.example.ui.components.LocalAsyncImage
import com.example.ui.components.MetricPill
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatPkr
import com.example.ui.theme.AbyssNavy
import com.example.ui.theme.AquaCyan
import com.example.ui.theme.CrystalSky
import com.example.ui.theme.GlacialMint
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface

@Composable
fun HomeScreen(
    displayName: String,
    catalog: List<CatalogProduct>,
    plantSettings: PlantSettings,
    ordersState: DataUiState<List<WaterOrder>>,
    onOpenHala: () -> Unit,
    onQuickOrder: (CatalogProduct) -> Unit,
    onOpenOrders: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeOrders = (ordersState as? DataUiState.Success)?.data
        ?.filter { !it.parsedStatus.isTerminal }
        .orEmpty()

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // Header Brand Greeting
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${stringResource(R.string.home_greeting_morning)}, ${displayName.substringBefore(" ")}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = GlacialMint
                    )
                    Text(
                        text = "AQUA MEEZAN",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = GlassSurface.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, AquaCyan.copy(alpha = 0.45f)),
                    onClick = onOpenOrders,
                    modifier = Modifier.testTag("home_active_badge")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalShipping,
                            contentDescription = "Active deliveries count",
                            tint = AquaCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${activeOrders.size} live",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }
        }

        // Interactive 3D Plant Hero Banner
        item {
            Plant3DHeroCard()
        }

        // Live Admin Announcement / Paused Banner
        if (!plantSettings.acceptingOrders || plantSettings.announcement.isNotBlank()) {
            item {
                val isPaused = !plantSettings.acceptingOrders
                GlassCard(
                    borderColor = if (isPaused) {
                        com.example.ui.theme.StatusCoral.copy(alpha = 0.6f)
                    } else {
                        GlacialMint.copy(alpha = 0.5f)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isPaused) {
                            "Orders Paused · ${plantSettings.announcement.ifBlank { "Plant maintenance in progress." }}"
                        } else {
                            plantSettings.announcement
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isPaused) com.example.ui.theme.StatusCoral else GlacialMint
                    )
                }
            }
        }

        // Purity Telemetry Strip (live plant settings)
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                MetricPill(
                    label = stringResource(R.string.home_metric_tds),
                    value = "${plantSettings.tdsPpm} ppm",
                    icon = Icons.Rounded.Science,
                    accent = AquaCyan,
                    modifier = Modifier.weight(1f)
                )
                MetricPill(
                    label = stringResource(R.string.home_metric_ph),
                    value = "${plantSettings.phLevel} pH",
                    icon = Icons.Rounded.WaterDrop,
                    accent = GlacialMint,
                    modifier = Modifier.weight(1f)
                )
                MetricPill(
                    label = stringResource(R.string.home_metric_flow),
                    value = plantSettings.flowLph,
                    icon = Icons.Rounded.Speed,
                    accent = CrystalSky,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Animated 3D Hala AI Concierge Spotlight Card
        item {
            GlassCard(
                onClick = onOpenHala,
                borderColor = AquaCyan.copy(alpha = 0.5f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_talk_hala_card")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    HalaMiniOrb(size = 70.dp)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = GlacialMint,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "AI FEMALE HOST · LIVE",
                                style = MaterialTheme.typography.labelSmall,
                                color = GlacialMint
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.home_ask_hala_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = stringResource(R.string.home_ask_hala_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = AquaCyan,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = stringResource(R.string.home_ask_hala_cta),
                                tint = AbyssNavy,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // Distribution Catalog
        item {
            Column {
                Text(
                    text = stringResource(R.string.home_catalog_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = stringResource(R.string.home_catalog_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(catalog, key = { it.id }) { product ->
                        Product3DCard(
                            product = product,
                            onOrderClick = { onQuickOrder(product) }
                        )
                    }
                }
            }
        }

        // Active Deliveries Preview
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.home_recent_orders_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (activeOrders.isNotEmpty()) {
                    Surface(
                        onClick = onOpenOrders,
                        shape = CircleShape,
                        color = Color.Transparent,
                        modifier = Modifier.testTag("home_see_all_orders")
                    ) {
                        Text(
                            text = "View all",
                            style = MaterialTheme.typography.labelLarge,
                            color = AquaCyan,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        if (activeOrders.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.WaterDrop,
                            contentDescription = null,
                            tint = AquaCyan,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.home_empty_orders),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(activeOrders.take(3), key = { it.id }) { order ->
                GlassCard(
                    onClick = onOpenOrders,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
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
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${order.deliverySlot} · ${order.deliveryAddress}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        StatusBadge(status = order.parsedStatus)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun Plant3DHeroCard() {
    var tiltX by remember { mutableFloatStateOf(0f) }
    var tiltY by remember { mutableFloatStateOf(0f) }

    val transition = rememberInfiniteTransition(label = "plant_hero")
    val gentleFloat by transition.animateFloat(
        initialValue = -2f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hero_float"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9.8f)
            .graphicsLayer {
                cameraDistance = 16f * density
                rotationX = tiltX
                rotationY = tiltY
                translationY = gentleFloat * density
            }
            .clip(RoundedCornerShape(26.dp))
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        tiltX = 0f
                        tiltY = 0f
                    },
                    onDragCancel = {
                        tiltX = 0f
                        tiltY = 0f
                    }
                ) { change, drag ->
                    change.consume()
                    tiltY = (tiltY + drag.x * 0.05f).coerceIn(-10f, 10f)
                    tiltX = (tiltX - drag.y * 0.05f).coerceIn(-8f, 8f)
                }
            }
    ) {
        LocalAsyncImage(
            resId = R.drawable.img_water_plant_hero_1798219941943,
            contentDescription = "Aqua Meezan 3D RO and UV water bottling plant",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Subtle vignette gradient for high-contrast typography
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.45f to AbyssNavy.copy(alpha = 0.25f),
                        1f to AbyssNavy.copy(alpha = 0.9f)
                    )
                )
        )
        AnimatedWaterWaveStrip(
            color = AquaCyan,
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .align(Alignment.BottomCenter)
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(16.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = AquaCyan.copy(alpha = 0.2f),
                border = BorderStroke(1.dp, AquaCyan.copy(alpha = 0.65f))
            ) {
                Text(
                    text = stringResource(R.string.home_hero_badge),
                    style = MaterialTheme.typography.labelSmall,
                    color = AquaCyan,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.home_hero_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = stringResource(R.string.home_hero_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun Product3DCard(
    product: CatalogProduct,
    onOrderClick: () -> Unit
) {
    val safeTag = product.id.lowercase()
    GlassCard(
        borderColor = GlassBorder.copy(alpha = 0.7f),
        modifier = Modifier
            .width(196.dp)
            .testTag("product_card_$safeTag")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.1f)
                .clip(RoundedCornerShape(16.dp))
                .background(AbyssNavy.copy(alpha = 0.65f))
        ) {
            LocalAsyncImage(
                resId = product.imageRes,
                contentDescription = product.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Surface(
                shape = CircleShape,
                color = AbyssNavy.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, AquaCyan.copy(alpha = 0.5f)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
            ) {
                Text(
                    text = formatPkr(product.unitPrice),
                    style = MaterialTheme.typography.labelSmall,
                    color = GlacialMint,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = product.title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = product.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = onOrderClick,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = AquaCyan,
                contentColor = AbyssNavy
            ),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("order_btn_$safeTag")
        ) {
            Icon(
                imageVector = Icons.Rounded.AddShoppingCart,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Order Now",
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}
