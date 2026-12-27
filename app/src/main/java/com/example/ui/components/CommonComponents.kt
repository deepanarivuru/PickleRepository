package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.OrderStatus
import com.example.data.model.PickleCategory
import com.example.data.model.PickleImagePreset
import com.example.data.model.SpiceLevel
import com.example.ui.theme.ChiliCrimson
import com.example.ui.theme.CurryLeafGreen
import com.example.ui.theme.StatusCancelledColor
import com.example.ui.theme.StatusDeliveredColor
import com.example.ui.theme.StatusOutColor
import com.example.ui.theme.StatusPackingColor
import com.example.ui.theme.StatusPlacedColor
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val indianCurrencyLocale = Locale("en", "IN")

fun formatInr(amount: Number): String {
    val formatter = NumberFormat.getNumberInstance(indianCurrencyLocale)
    formatter.maximumFractionDigits = 0
    return "₹${formatter.format(amount.toLong())}"
}

fun formatOrderDate(epochSeconds: Long?): String {
    if (epochSeconds == null) return "Just now"
    val formatter = SimpleDateFormat("dd MMM yyyy, hh:mm a", indianCurrencyLocale)
    return formatter.format(Date(epochSeconds * 1000L))
}

@Composable
fun PickleImage(
    imageKey: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val resId = PickleImagePreset.resolveResId(imageKey)
    val previewPainter = if (LocalInspectionMode.current) painterResource(resId) else null
    AsyncImage(
        model = resId,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = contentScale,
        modifier = modifier
    )
}

@Composable
fun DietaryBadge(
    category: PickleCategory,
    showLabel: Boolean = false,
    modifier: Modifier = Modifier
) {
    val badgeColor = if (category == PickleCategory.VEG) CurryLeafGreen else ChiliCrimson
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = if (showLabel) 8.dp else 4.dp, vertical = 4.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(14.dp)
                    .border(1.5.dp, badgeColor, RoundedCornerShape(3.dp))
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(badgeColor)
                )
            }
            if (showLabel) {
                Spacer(Modifier.width(5.dp))
                Text(
                    text = category.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = badgeColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun SpiceMeter(
    spiceLevel: SpiceLevel,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier
    ) {
        repeat(3) { index ->
            val active = index < spiceLevel.flames
            Icon(
                imageVector = Icons.Filled.LocalFireDepartment,
                contentDescription = if (index == 0) "Spice level ${spiceLevel.label}" else null,
                tint = if (active) ChiliCrimson else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                modifier = Modifier.size(14.dp)
            )
        }
        Spacer(Modifier.width(3.dp))
        Text(
            text = spiceLevel.label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

fun orderStatusColor(status: OrderStatus): Color = when (status) {
    OrderStatus.PLACED -> StatusPlacedColor
    OrderStatus.PACKING -> StatusPackingColor
    OrderStatus.OUT_FOR_DELIVERY -> StatusOutColor
    OrderStatus.DELIVERED -> StatusDeliveredColor
    OrderStatus.CANCELLED -> StatusCancelledColor
}

@Composable
fun StatusPill(status: OrderStatus, modifier: Modifier = Modifier) {
    val color = orderStatusColor(status)
    Surface(
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun OrderStatusTimeline(status: OrderStatus, modifier: Modifier = Modifier) {
    if (status == OrderStatus.CANCELLED) {
        Surface(
            color = StatusCancelledColor.copy(alpha = 0.1f),
            shape = RoundedCornerShape(12.dp),
            modifier = modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.ErrorOutline,
                    contentDescription = "Order cancelled",
                    tint = StatusCancelledColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "This order has been cancelled.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = StatusCancelledColor,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        return
    }

    val steps = listOf(
        OrderStatus.PLACED,
        OrderStatus.PACKING,
        OrderStatus.OUT_FOR_DELIVERY,
        OrderStatus.DELIVERED
    )
    val currentStep = status.stepIndex

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            steps.forEachIndexed { index, step ->
                val completed = index <= currentStep
                val activeColor = orderStatusColor(status)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(
                            if (completed) activeColor
                            else MaterialTheme.colorScheme.outlineVariant
                        )
                ) {
                    if (completed) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "${step.label} completed",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    } else {
                        Text(
                            text = "${index + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (index < steps.lastIndex) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .background(
                                if (index < currentStep) activeColor
                                else MaterialTheme.colorScheme.outlineVariant
                            )
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            steps.forEach { step ->
                val active = step.stepIndex <= currentStep
                Text(
                    text = step.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (active) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    fontWeight = if (step.stepIndex == currentStep) FontWeight.Bold else FontWeight.Normal,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
