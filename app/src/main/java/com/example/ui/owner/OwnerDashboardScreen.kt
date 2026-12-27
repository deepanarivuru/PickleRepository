package com.example.ui.owner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.CustomerOrder
import com.example.data.model.OrderStatus
import com.example.data.model.PickleCategory
import com.example.data.model.PickleProduct
import com.example.data.model.UiState
import com.example.ui.components.DietaryBadge
import com.example.ui.components.PickleImage
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.components.formatOrderDate
import com.example.ui.theme.ChiliCrimson
import com.example.ui.theme.CurryLeafGreen
import com.example.ui.theme.TurmericGold
import com.example.viewmodel.OwnerAdminViewModel
import com.example.viewmodel.OwnerMetrics

@Composable
fun OwnerDashboardScreen(
    viewModel: OwnerAdminViewModel,
    modifier: Modifier = Modifier
) {
    val metrics by viewModel.metrics.collectAsStateWithLifecycle()
    val inventoryState by viewModel.inventoryState.collectAsStateWithLifecycle()
    val ordersState by viewModel.allOrdersState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var orderStatusFilter by remember { mutableStateOf<OrderStatus?>(null) }
    var editingPickle by remember { mutableStateOf<PickleProduct?>(null) }
    var showAddSheet by remember { mutableStateOf(false) }

    val tabLabels = listOf("Overview", "Orders", "Inventory")

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
        ) {
            item {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text(
                            text = "Owner Backend",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Track sales, orders & jar inventory",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { showAddSheet = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("owner_add_pickle_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Jar")
                    }
                }
            }

            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    tabLabels.forEachIndexed { index, label ->
                        SegmentedButton(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            shape = SegmentedButtonDefaults.itemShape(index, tabLabels.size),
                            modifier = Modifier.testTag("owner_tab_${label.lowercase()}")
                        ) {
                            Text(label, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            when (selectedTab) {
                0 -> {
                    item { MetricsGrid(metrics = metrics) }
                    item { RevenueSplitCard(metrics = metrics) }

                    val products = (inventoryState as? UiState.Success)?.data.orEmpty()
                    if (inventoryState is UiState.Success && products.isEmpty()) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(16.dp)
                                ) {
                                    Text(
                                        text = "Start with 8 Ready Pickles",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        text = "Populate Chicken, Prawn, Gongura Mutton, Mango Avakai, Garlic Avakai, and Gift Trio jars with curated photography and INR pricing.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Button(
                                        onClick = { viewModel.seedStarterCatalog() },
                                        enabled = !isBusy,
                                        modifier = Modifier.testTag("seed_catalog_button_owner")
                                    ) {
                                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(if (isBusy) "Seeding..." else "Seed Starter Catalog")
                                    }
                                }
                            }
                        }
                    }

                    val lowStock = products.filter { it.stockQty <= 8L }
                    if (lowStock.isNotEmpty()) {
                        item {
                            Text(
                                text = "Low Stock Alerts (${lowStock.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        items(lowStock, key = { "low_${it.id}" }) { product ->
                            InventoryRowCard(
                                product = product,
                                onAdjustStock = { viewModel.adjustStock(product.id, it) },
                                onEdit = { editingPickle = product }
                            )
                        }
                    }
                }

                1 -> {
                    item {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            FilterChip(
                                selected = orderStatusFilter == null,
                                onClick = { orderStatusFilter = null },
                                label = { Text("All") }
                            )
                            OrderStatus.entries.forEach { status ->
                                FilterChip(
                                    selected = orderStatusFilter == status,
                                    onClick = { orderStatusFilter = status },
                                    label = { Text(status.label) }
                                )
                            }
                        }
                    }

                    when (val state = ordersState) {
                        is UiState.Loading -> item {
                            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }
                        is UiState.Error -> item {
                            Text(state.message, color = MaterialTheme.colorScheme.error)
                        }
                        is UiState.Success -> {
                            val filtered = if (orderStatusFilter == null) state.data
                            else state.data.filter { it.statusEnum == orderStatusFilter }
                            if (filtered.isEmpty()) {
                                item {
                                    Text(
                                        text = "No orders in this status yet.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(24.dp)
                                    )
                                }
                            } else {
                                items(filtered, key = { it.id }) { order ->
                                    OwnerOrderCard(
                                        order = order,
                                        onUpdateStatus = { newStatus -> viewModel.updateOrderStatus(order, newStatus) }
                                    )
                                }
                            }
                        }
                    }
                }

                2 -> {
                    when (val state = inventoryState) {
                        is UiState.Loading -> item {
                            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }
                        is UiState.Error -> item {
                            Text(state.message, color = MaterialTheme.colorScheme.error)
                        }
                        is UiState.Success -> {
                            if (state.data.isEmpty()) {
                                item {
                                    OutlinedButton(
                                        onClick = { viewModel.seedStarterCatalog() },
                                        enabled = !isBusy,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Seed 8 Starter Pickles")
                                    }
                                }
                            } else {
                                items(state.data, key = { it.id }) { product ->
                                    InventoryRowCard(
                                        product = product,
                                        onAdjustStock = { viewModel.adjustStock(product.id, it) },
                                        onEdit = { editingPickle = product }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet || editingPickle != null) {
        PickleEditorSheet(
            existing = editingPickle,
            isSaving = isBusy,
            onDismiss = {
                showAddSheet = false
                editingPickle = null
            },
            onSave = { product, isNew ->
                viewModel.saveProduct(product, isNew) {
                    showAddSheet = false
                    editingPickle = null
                }
            },
            onDelete = { toDelete ->
                viewModel.deleteProduct(toDelete)
                editingPickle = null
            }
        )
    }
}

@Composable
private fun MetricsGrid(metrics: OwnerMetrics) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            KpiCard(
                title = "Total Revenue",
                value = formatInr(metrics.totalRevenueInr),
                icon = Icons.Filled.CurrencyRupee,
                accent = ChiliCrimson,
                modifier = Modifier.weight(1f)
            )
            KpiCard(
                title = "Active Orders",
                value = metrics.activeOrdersCount.toString(),
                icon = Icons.Filled.LocalShipping,
                accent = TurmericGold,
                modifier = Modifier.weight(1f)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            KpiCard(
                title = "Jars Sold",
                value = metrics.totalJarsSold.toString(),
                icon = Icons.Filled.Inventory2,
                accent = CurryLeafGreen,
                modifier = Modifier.weight(1f)
            )
            KpiCard(
                title = "Low Stock",
                value = metrics.lowStockCount.toString(),
                icon = Icons.Filled.WarningAmber,
                accent = if (metrics.lowStockCount > 0) MaterialTheme.colorScheme.error else CurryLeafGreen,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun RevenueSplitCard(metrics: OwnerMetrics) {
    val total = (metrics.vegRevenueInr + metrics.nonVegRevenueInr).coerceAtLeast(1L)
    val vegFraction = (metrics.vegRevenueInr.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    val nonVegFraction = if (metrics.vegRevenueInr + metrics.nonVegRevenueInr == 0L) 0f else 1f - vegFraction

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Text("Veg vs Non-Veg Sales Split", style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
            ) {
                if (vegFraction > 0f) {
                    Box(
                        modifier = Modifier
                            .weight(vegFraction)
                            .fillMaxHeight()
                            .background(CurryLeafGreen)
                    )
                }
                if (nonVegFraction > 0f) {
                    Box(
                        modifier = Modifier
                            .weight(nonVegFraction)
                            .fillMaxHeight()
                            .background(ChiliCrimson)
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Veg: ${formatInr(metrics.vegRevenueInr)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = CurryLeafGreen
                )
                Text(
                    text = "Non-Veg: ${formatInr(metrics.nonVegRevenueInr)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = ChiliCrimson
                )
            }
        }
    }
}

@Composable
private fun OwnerOrderCard(
    order: CustomerOrder,
    onUpdateStatus: (OrderStatus) -> Unit
) {
    val nextStatus = when (order.statusEnum) {
        OrderStatus.PLACED -> OrderStatus.PACKING
        OrderStatus.PACKING -> OrderStatus.OUT_FOR_DELIVERY
        OrderStatus.OUT_FOR_DELIVERY -> OrderStatus.DELIVERED
        else -> null
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        text = "#${order.id.takeLast(6).uppercase()} · ${order.customerName}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${order.phone} · ${formatOrderDate(order.createdAt?.seconds)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(status = order.statusEnum)
            }
            Text(
                text = order.deliveryAddress,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!order.notes.isNullOrBlank()) {
                Text(
                    text = "Note: ${order.notes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            order.items.forEach { item ->
                val weight = if (item.weightGrams == 1000L) "1 kg" else "${item.weightGrams}g"
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DietaryBadge(category = PickleCategory.fromWire(item.category))
                        Text("${item.pickleName} ($weight) × ${item.quantity}", style = MaterialTheme.typography.bodySmall)
                    }
                    Text(formatInr(item.unitPriceInr * item.quantity), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                }
            }
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Text(
                        text = formatInr(order.totalInr),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (order.stockDeducted) "Stock deducted" else "Stock pending",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (order.statusEnum == OrderStatus.PLACED) {
                        OutlinedButton(onClick = { onUpdateStatus(OrderStatus.CANCELLED) }) {
                            Text("Cancel")
                        }
                    }
                    if (nextStatus != null) {
                        Button(onClick = { onUpdateStatus(nextStatus) }) {
                            Text(
                                text = if (nextStatus == OrderStatus.PACKING && !order.stockDeducted) "Pack & Deduct"
                                else "Mark ${nextStatus.label}"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InventoryRowCard(
    product: PickleProduct,
    onAdjustStock: (Long) -> Unit,
    onEdit: () -> Unit
) {
    val isLow = product.stockQty <= 8L
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (isLow) MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            PickleImage(
                imageKey = product.imageKey,
                contentDescription = product.name,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DietaryBadge(category = product.categoryEnum)
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1
                    )
                }
                Text(
                    text = "${formatInr(product.price250g)} / ${formatInr(product.price500g)} / ${formatInr(product.price1kg)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (isLow) "Low stock: ${product.stockQty} jars" else "${product.stockQty} jars in stock",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isLow) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onAdjustStock((product.stockQty - 1L).coerceAtLeast(0L)) }) {
                    Icon(Icons.Filled.Remove, contentDescription = "Decrease stock")
                }
                IconButton(onClick = { onAdjustStock(product.stockQty + 5L) }) {
                    Icon(Icons.Filled.Add, contentDescription = "Restock +5 jars")
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit ${product.name}")
                }
            }
        }
    }
}
