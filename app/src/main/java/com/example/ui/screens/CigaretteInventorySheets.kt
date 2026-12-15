package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CigaretteBatch
import com.example.data.model.CigaretteItem
import com.example.data.model.ComputedCigaretteRow
import com.example.data.model.LedgerCalculator
import com.example.ui.theme.AmberDeep
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.NavyRoyal
import com.example.ui.theme.RoseAlert
import com.example.util.formatEditableNumber
import com.example.util.formatNumber
import com.example.util.parseDecimalInput

private data class EditableBatchDraft(
    val id: String,
    val label: String,
    val quantityText: String,
    val note: String,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CigaretteEditSheetContent(
    row: ComputedCigaretteRow,
    onDismiss: () -> Unit,
    onSave: (CigaretteItem, List<CigaretteBatch>) -> Unit,
) {
    val item = row.item
    var name by remember(item.id, item.sortOrder) { mutableStateOf(item.name) }
    var remText by remember(item.id, item.sortOrder) { mutableStateOf(formatEditableNumber(item.rem)) }
    var costText by remember(item.id, item.sortOrder) { mutableStateOf(formatEditableNumber(item.cost)) }
    var sellText by remember(item.id, item.sortOrder) { mutableStateOf(formatEditableNumber(item.sell)) }

    // Fast single-field input for appending a new batch directly inside the edit sheet
    var newBatchQtyText by remember(item.id, item.sortOrder) { mutableStateOf("") }
    var newBatchNoteText by remember(item.id, item.sortOrder) { mutableStateOf("") }
    var showNewBatchNote by remember(item.id, item.sortOrder) { mutableStateOf(false) }

    val batchDrafts = remember(item.id, item.sortOrder) {
        mutableStateListOf<EditableBatchDraft>().apply {
            if (row.batches.isNotEmpty()) {
                row.batches.forEachIndexed { idx, batch ->
                    add(
                        EditableBatchDraft(
                            id = batch.id,
                            label = batch.label.ifBlank { "هێنراو ${idx + 1}" },
                            quantityText = formatEditableNumber(batch.quantity),
                            note = batch.note,
                        )
                    )
                }
            } else {
                if (item.q1 > 0.0) {
                    add(
                        EditableBatchDraft(
                            id = "${item.id}_b1",
                            label = "هێنراو ١",
                            quantityText = formatEditableNumber(item.q1),
                            note = "",
                        )
                    )
                }
                if (item.q2 > 0.0) {
                    add(
                        EditableBatchDraft(
                            id = "${item.id}_b2",
                            label = "هێنراو ٢",
                            quantityText = formatEditableNumber(item.q2),
                            note = "",
                        )
                    )
                }
            }
        }
    }

    val previewBatches = batchDrafts.mapIndexed { idx, draft ->
        CigaretteBatch(
            id = draft.id,
            ledgerId = item.ledgerId,
            cigaretteId = item.id,
            sortOrder = idx + 1,
            label = draft.label.trim().ifBlank { "هێنراو ${idx + 1}" },
            quantity = parseDecimalInput(draft.quantityText).coerceAtLeast(0.0),
            note = draft.note.trim(),
        )
    }
    val previewItem = item.copy(
        name = name.trim(),
        rem = parseDecimalInput(remText).coerceAtLeast(0.0),
        cost = parseDecimalInput(costText).coerceAtLeast(0.0),
        sell = parseDecimalInput(sellText).coerceAtLeast(0.0),
    )
    val previewRow = LedgerCalculator.computeCigaretteRow(previewItem, previewBatches)

    val batchSnapshot = batchDrafts.toList()
    LaunchedEffect(
        item.id,
        name,
        remText,
        costText,
        sellText,
        batchSnapshot,
    ) {
        val cleaned = previewBatches.filter { it.quantity > 0.0 || it.note.isNotBlank() }
        val sameItem = previewItem.name == item.name &&
            kotlin.math.abs(previewItem.rem - item.rem) < 1e-6 &&
            kotlin.math.abs(previewItem.cost - item.cost) < 1e-6 &&
            kotlin.math.abs(previewItem.sell - item.sell) < 1e-6
        val sameBatches = cleaned.size == row.batches.size &&
            cleaned.zip(row.batches).all { (a, b) ->
                a.label == b.label &&
                    kotlin.math.abs(a.quantity - b.quantity) < 1e-6 &&
                    a.note == b.note
            }
        if (!sameItem || !sameBatches) {
            delay(350L)
            onSave(previewItem, cleaned)
        }
    }

    fun appendBatch(qty: Double, note: String = "") {
        if (qty <= 0.0) return
        val nextNum = batchDrafts.size + 1
        batchDrafts.add(
            EditableBatchDraft(
                id = "",
                label = "هێنراو $nextNum",
                quantityText = formatEditableNumber(qty),
                note = note.trim(),
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "جەردی جگەرە #${item.sortOrder}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
            )
            Surface(
                color = EmeraldDeep.copy(alpha = 0.12f),
                shape = RoundedCornerShape(8.dp),
            ) {
                Text(
                    text = "خودکارانە پاشەکەوت دەبێت ✓",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldDeep,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("ناوی کاڵا (جگەرە)") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("cig_edit_name_input"),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = remText,
                onValueChange = { remText = it },
                label = { Text("ماوە") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("cig_edit_rem_input"),
            )
            OutlinedTextField(
                value = costText,
                onValueChange = { costText = it },
                label = { Text("کڕین (١)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("cig_edit_cost_input"),
            )
            OutlinedTextField(
                value = sellText,
                onValueChange = { sellText = it },
                label = { Text("فرۆشتن (١)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("cig_edit_sell_input"),
            )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // Simple & Fast Brought Batches Section
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "بڕە هێنراوەکان (${batchDrafts.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                )
                Surface(
                    color = EmeraldDeep.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        text = "کۆ: ${formatNumber(previewRow.totalBrought)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = EmeraldDeep,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            // 1-line quick append input + button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = newBatchQtyText,
                    onValueChange = { newBatchQtyText = it },
                    label = { Text("بڕی هێنراوی نوێ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("sheet_new_batch_qty_input"),
                )
                FilledTonalButton(
                    enabled = parseDecimalInput(newBatchQtyText) > 0.0,
                    onClick = {
                        appendBatch(parseDecimalInput(newBatchQtyText), newBatchNoteText)
                        newBatchQtyText = ""
                        newBatchNoteText = ""
                    },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = EmeraldDeep.copy(alpha = 0.15f),
                        contentColor = EmeraldDeep,
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 52.dp)
                        .testTag("add_batch_row_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(4.dp))
                    Text("زیادبکە", fontWeight = FontWeight.ExtraBold)
                }
            }

            // 1-tap preset amounts for zero-typing entry
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf(1, 5, 10, 20, 50).forEach { preset ->
                    SuggestionChip(
                        onClick = { appendBatch(preset.toDouble()) },
                        label = { Text("+$preset", fontWeight = FontWeight.Bold) },
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = if (showNewBatchNote) "شاردنەوە" else "+ تێبینی",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clickable { showNewBatchNote = !showNewBatchNote }
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                )
            }

            AnimatedVisibility(visible = showNewBatchNote) {
                OutlinedTextField(
                    value = newBatchNoteText,
                    onValueChange = { newBatchNoteText = it },
                    label = { Text("تێبینی بۆ وەجبەی داهاتوو (دڵخواز)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Compact inline list of existing batches (only number editable + delete)
            if (batchDrafts.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    batchDrafts.forEachIndexed { idx, draft ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(0.95f)) {
                                    Text(
                                        text = draft.label.ifBlank { "هێنراو ${idx + 1}" },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    if (draft.note.isNotBlank()) {
                                        Text(
                                            text = draft.note,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = draft.quantityText,
                                    onValueChange = { batchDrafts[idx] = draft.copy(quantityText = it) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(0.8f),
                                )
                                IconButton(
                                    onClick = { batchDrafts.removeAt(idx) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("delete_batch_$idx"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "سڕینەوەی هێنراو",
                                        tint = RoseAlert,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Clean Live Calculation Summary Card
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (previewRow.isOverRemaining) {
                    Surface(
                        color = RoseAlert.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = RoseAlert, modifier = Modifier.size(18.dp))
                            Text(
                                text = "ئاگاداری: ماوە (${formatNumber(previewItem.rem)}) لە کۆی هێنراو (${formatNumber(previewRow.totalBrought)}) زیاترە!",
                                style = MaterialTheme.typography.labelMedium,
                                color = RoseAlert,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SheetPreviewCell("فرۆشراو", formatNumber(previewRow.sold), Modifier.weight(1f))
                    SheetPreviewCell("تێچوو", formatNumber(previewRow.totalCost), Modifier.weight(1f))
                    SheetPreviewCell("داهات", formatNumber(previewRow.totalRevenue), Modifier.weight(1f))
                    SheetPreviewCell("قازانج", formatNumber(previewRow.netProfit), Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "قازانجی ١ دانە: ${formatNumber(previewRow.unitProfit)} (${formatNumber(previewRow.profitMarginPercent)}%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldDeep,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "بەهای ماوە: ${formatNumber(previewRow.remainingSellValue)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberDeep,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = {
                    val pendingQty = parseDecimalInput(newBatchQtyText)
                    val combinedBatches = if (pendingQty > 0.0) {
                        val nextNum = previewBatches.size + 1
                        previewBatches + CigaretteBatch(
                            id = "",
                            ledgerId = item.ledgerId,
                            cigaretteId = item.id,
                            sortOrder = nextNum,
                            label = "هێنراو $nextNum",
                            quantity = pendingQty,
                            note = newBatchNoteText.trim(),
                        )
                    } else {
                        previewBatches
                    }
                    val cleanedBatches = combinedBatches.filter { it.quantity > 0.0 || it.note.isNotBlank() }
                    onSave(previewItem, cleanedBatches)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = NavyRoyal),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("save_cigarette_sheet_button"),
            ) {
                Text("تەواو و داخستن", fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun SheetPreviewCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun QuickAddBatchDialog(
    row: ComputedCigaretteRow,
    onDismiss: () -> Unit,
    onConfirm: (label: String, quantity: Double, note: String) -> Unit,
) {
    val defaultLabel = "هێنراو ${row.batches.size + 1}"
    var quantityText by remember(row.item.id) { mutableStateOf("") }
    var showOptionalDetails by remember(row.item.id) { mutableStateOf(false) }
    var label by remember(row.item.id) { mutableStateOf(defaultLabel) }
    var note by remember(row.item.id) { mutableStateOf("") }

    val qty = parseDecimalInput(quantityText)
    val projectedTotal = row.totalBrought + qty.coerceAtLeast(0.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = row.item.name.ifBlank { "ڕیزی #${row.item.sortOrder}" },
                fontWeight = FontWeight.ExtraBold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "هێنراوی ئێستا: ${formatNumber(row.totalBrought)} • بڕی نوێ بنووسە یان هەڵبژێرە:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                OutlinedTextField(
                    value = quantityText,
                    onValueChange = { quantityText = it },
                    label = { Text("بڕی هێنراو") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_batch_qty_input"),
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf(1, 5, 10, 20, 50).forEach { preset ->
                        SuggestionChip(
                            onClick = {
                                val next = (qty.coerceAtLeast(0.0)) + preset
                                quantityText = formatEditableNumber(next)
                            },
                            label = { Text("+$preset", fontWeight = FontWeight.Bold) },
                        )
                    }
                }

                if (qty > 0.0) {
                    Surface(
                        color = EmeraldDeep.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "کۆی گشتی دەبێتە: ${formatNumber(projectedTotal)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldDeep,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clickable { showOptionalDetails = !showOptionalDetails }
                        .padding(vertical = 4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EditNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = if (showOptionalDetails) "شاردنەوەی ناونیشان و تێبینی" else "زیادکردنی ناونیشان / تێبینی (دڵخواز)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                }

                AnimatedVisibility(visible = showOptionalDetails) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = label,
                            onValueChange = { label = it },
                            label = { Text("ناونیشان") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = note,
                            onValueChange = { note = it },
                            label = { Text("تێبینی") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = qty > 0.0,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldDeep),
                onClick = { onConfirm(label.ifBlank { defaultLabel }, qty, note) },
                modifier = Modifier.testTag("confirm_quick_batch_button"),
            ) {
                Text("زیادکردن", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("پاشگەزبوونەوە")
            }
        },
    )
}

@Composable
internal fun AddNewCigaretteDialog(
    nextSortOrder: Int,
    onDismiss: () -> Unit,
    onConfirm: (
        name: String,
        cost: Double,
        sell: Double,
        initialBatchQty: Double,
        initialBatchLabel: String,
        initialBatchNote: String,
    ) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var costText by remember { mutableStateOf("") }
    var sellText by remember { mutableStateOf("") }
    var initialQtyText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "جگەرەی نوێ #$nextSortOrder",
                fontWeight = FontWeight.ExtraBold,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("ناوی جگەرە") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("new_cig_name_input"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = costText,
                        onValueChange = { costText = it },
                        label = { Text("کڕین (١)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = sellText,
                        onValueChange = { sellText = it },
                        label = { Text("فرۆشتن (١)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                OutlinedTextField(
                    value = initialQtyText,
                    onValueChange = { initialQtyText = it },
                    label = { Text("بڕی هێنراوی سەرەتا (دڵخواز)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                enabled = name.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = NavyRoyal),
                onClick = {
                    onConfirm(
                        name.trim(),
                        parseDecimalInput(costText).coerceAtLeast(0.0),
                        parseDecimalInput(sellText).coerceAtLeast(0.0),
                        parseDecimalInput(initialQtyText).coerceAtLeast(0.0),
                        "هێنراو ١",
                        "",
                    )
                },
                modifier = Modifier.testTag("confirm_new_cigarette_button"),
            ) {
                Text("زیادکردن", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("پاشگەزبوونەوە")
            }
        },
    )
}
