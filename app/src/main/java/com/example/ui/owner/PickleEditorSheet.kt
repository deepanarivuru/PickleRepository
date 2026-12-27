package com.example.ui.owner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.PickleCategory
import com.example.data.model.PickleImagePreset
import com.example.data.model.PickleProduct
import com.example.data.model.SpiceLevel
import com.example.ui.components.PickleImage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickleEditorSheet(
    existing: PickleProduct?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (PickleProduct, Boolean) -> Unit,
    onDelete: ((PickleProduct) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isNew = existing == null

    var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
    var description by remember(existing) { mutableStateOf(existing?.description.orEmpty()) }
    var category by remember(existing) { mutableStateOf(existing?.categoryEnum ?: PickleCategory.NON_VEG) }
    var spiceLevel by remember(existing) { mutableStateOf(existing?.spiceEnum ?: SpiceLevel.MEDIUM) }
    var imageKey by remember(existing) { mutableStateOf(existing?.imageKey ?: PickleImagePreset.CHICKEN.key) }
    var price250 by remember(existing) { mutableStateOf(existing?.price250g?.toString() ?: "280") }
    var price500 by remember(existing) { mutableStateOf(existing?.price500g?.toString() ?: "540") }
    var price1k by remember(existing) { mutableStateOf(existing?.price1kg?.toString() ?: "1040") }
    var stockQty by remember(existing) { mutableStateOf(existing?.stockQty?.toString() ?: "20") }
    var shelfLife by remember(existing) { mutableStateOf(existing?.shelfLifeDays?.toString() ?: "90") }
    var oilType by remember(existing) { mutableStateOf(existing?.oilType ?: "Cold-pressed Sesame Oil") }
    var featured by remember(existing) { mutableStateOf(existing?.featured ?: false) }
    var available by remember(existing) { mutableStateOf(existing?.available ?: true) }
    var validationError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isNew) "Add New Pickle" else "Edit Pickle",
                    style = MaterialTheme.typography.headlineSmall
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close editor")
                }
            }

            Text("Choose Jar Photo", style = MaterialTheme.typography.labelLarge)
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                PickleImagePreset.entries.forEach { preset ->
                    val selected = imageKey == preset.key
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { imageKey = preset.key }
                            .padding(6.dp)
                    ) {
                        PickleImage(
                            imageKey = preset.key,
                            contentDescription = preset.label,
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = preset.label.substringBefore(" "),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(80); validationError = null },
                label = { Text("Pickle Name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("editor_name_input")
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it.take(600); validationError = null },
                label = { Text("Ingredients & Tasting Notes") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PickleCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.label) }
                    )
                }
                Spacer(Modifier.width(8.dp))
                SpiceLevel.entries.forEach { spice ->
                    FilterChip(
                        selected = spiceLevel == spice,
                        onClick = { spiceLevel = spice },
                        label = { Text(spice.label) }
                    )
                }
            }

            Text("Pricing in INR (₹)", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = price250,
                    onValueChange = { price250 = it.filter(Char::isDigit).take(5) },
                    label = { Text("250g ₹") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = price500,
                    onValueChange = { price500 = it.filter(Char::isDigit).take(6) },
                    label = { Text("500g ₹") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = price1k,
                    onValueChange = { price1k = it.filter(Char::isDigit).take(6) },
                    label = { Text("1kg ₹") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = stockQty,
                    onValueChange = { stockQty = it.filter(Char::isDigit).take(5) },
                    label = { Text("Stock (Jars)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = shelfLife,
                    onValueChange = { shelfLife = it.filter(Char::isDigit).take(3) },
                    label = { Text("Shelf Life (Days)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = oilType,
                onValueChange = { oilType = it.take(80) },
                label = { Text("Oil Used") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Highlight as Bestseller", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = featured, onCheckedChange = { featured = it })
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Visible on Storefront", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = available, onCheckedChange = { available = it })
                    }
                }
            }

            if (validationError != null) {
                Text(
                    text = validationError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                if (existing != null && onDelete != null) {
                    OutlinedButton(
                        onClick = { onDelete(existing) },
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        modifier = Modifier.height(50.dp)
                    ) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                }
                Button(
                    onClick = {
                        val p250 = price250.toLongOrNull() ?: 0L
                        val p500 = price500.toLongOrNull() ?: 0L
                        val p1k = price1k.toLongOrNull() ?: 0L
                        val stock = stockQty.toLongOrNull() ?: -1L
                        val shelf = shelfLife.toLongOrNull() ?: 0L
                        when {
                            name.trim().length < 2 -> validationError = "Enter a name (2+ characters)."
                            description.trim().isEmpty() -> validationError = "Enter a short description."
                            p250 <= 0 || p500 <= 0 || p1k <= 0 -> validationError = "Enter valid INR prices."
                            stock < 0 -> validationError = "Enter a valid stock quantity."
                            shelf !in 1..730 -> validationError = "Shelf life must be 1–730 days."
                            oilType.trim().length < 2 -> validationError = "Specify oil type."
                            else -> {
                                onSave(
                                    PickleProduct(
                                        id = existing?.id.orEmpty(),
                                        name = name.trim(),
                                        category = category.wireValue,
                                        description = description.trim(),
                                        spiceLevel = spiceLevel.wireValue,
                                        imageKey = imageKey,
                                        price250g = p250,
                                        price500g = p500,
                                        price1kg = p1k,
                                        stockQty = stock,
                                        shelfLifeDays = shelf,
                                        oilType = oilType.trim(),
                                        featured = featured,
                                        available = available,
                                        createdAt = existing?.createdAt
                                    ),
                                    isNew
                                )
                            }
                        }
                    },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("editor_save_button")
                ) {
                    Text(if (isSaving) "Saving..." else if (isNew) "Add Pickle" else "Save Changes")
                }
            }
        }
    }
}
