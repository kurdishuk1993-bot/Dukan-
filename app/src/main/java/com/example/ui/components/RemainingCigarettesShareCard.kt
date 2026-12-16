package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ComputedCigaretteRow
import com.example.data.model.MonthSpec
import com.example.ui.theme.AmberGold
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyMid
import com.example.ui.theme.NavyRoyal
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate900
import com.example.util.RemainingCigarettesExporter
import com.example.util.formatNumber
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val TableSurfaceDark = Color(0xFF0F1D3A)
private val TableHeaderBand = Color(0xFF1E3A5F)
private val TableFooterBand = Color(0xFF064E3B)
private val MintText = Color(0xFF6EE7B7)
private val MintSoft = Color(0xFFA7F3D0)

@Composable
fun RemainingCigarettesShareCard(
    activeMonth: MonthSpec,
    cigarettes: List<ComputedCigaretteRow>,
    modifier: Modifier = Modifier,
    onItemClick: ((ComputedCigaretteRow) -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val namedRows = remember(cigarettes) {
        cigarettes
            .filter { it.item.name.isNotBlank() || it.item.rem > 0.0 || it.totalBrought > 0.0 }
            .sortedBy { it.item.sortOrder }
    }
    val remainingOnlyRows = remember(namedRows) {
        namedRows.filter { it.item.rem > 0.0 }
    }

    // Default to only-remaining when any stock remains; otherwise show all named items so the list isn't blank.
    var showOnlyRemaining by remember(remainingOnlyRows.isNotEmpty()) {
        mutableStateOf(remainingOnlyRows.isNotEmpty())
    }
    val displayedRows = if (showOnlyRemaining) remainingOnlyRows else namedRows
    val totalRemaining = remember(displayedRows) { displayedRows.sumOf { it.item.rem } }
    val dateLabel = remember {
        SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date())
    }

    var isExporting by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isErrorStatus by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("remaining_cig_share_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Filter toggle + Share/Save controls (kept outside the clean screenshot frame below)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilterChip(
                        selected = showOnlyRemaining,
                        onClick = {
                            showOnlyRemaining = true
                            statusMessage = null
                        },
                        label = {
                            Text(
                                text = "تەنیا ماوەکان (${remainingOnlyRows.size})",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldDeep.copy(alpha = 0.16f),
                            selectedLabelColor = EmeraldDeep,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("remaining_cig_filter_remaining"),
                    )
                    FilterChip(
                        selected = !showOnlyRemaining,
                        onClick = {
                            showOnlyRemaining = false
                            statusMessage = null
                        },
                        label = {
                            Text(
                                text = "هەموو ناوەکان (${namedRows.size})",
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NavyRoyal.copy(alpha = 0.14f),
                            selectedLabelColor = NavyRoyal,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("remaining_cig_filter_all"),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            if (isExporting) return@OutlinedButton
                            isExporting = true
                            statusMessage = null
                            scope.launch {
                                val result = RemainingCigarettesExporter.saveToGallery(
                                    context = context,
                                    activeMonth = activeMonth,
                                    rows = displayedRows,
                                )
                                isExporting = false
                                result.onSuccess { res ->
                                    if (res.savedToGallery) {
                                        isErrorStatus = false
                                        statusMessage = "وێنەکە لە گەلەری پاشەکەوت کرا"
                                    } else if (res.fileForShare != null) {
                                        val shared = RemainingCigarettesExporter.shareImage(
                                            context,
                                            res.fileForShare,
                                        )
                                        isErrorStatus = !shared
                                        statusMessage = if (shared) {
                                            "وێنەکە ئامادەی ناردنە"
                                        } else {
                                            "نەتوانرا وێنەکە هاوبەش بکرێت"
                                        }
                                    }
                                }.onFailure { err ->
                                    isErrorStatus = true
                                    statusMessage = err.message ?: "هەڵە لە پاشەکەوتکردنی وێنە"
                                }
                            }
                        },
                        enabled = !isExporting,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("remaining_cig_save_button"),
                    ) {
                        if (isExporting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = "پاشەکەوتکردنی وێنە",
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "پاشەکەوت",
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                        )
                    }

                    Button(
                        onClick = {
                            if (isExporting) return@Button
                            isExporting = true
                            statusMessage = null
                            scope.launch {
                                val result = RemainingCigarettesExporter.createShareFile(
                                    context = context,
                                    activeMonth = activeMonth,
                                    rows = displayedRows,
                                )
                                isExporting = false
                                result.onSuccess { file ->
                                    val shared = RemainingCigarettesExporter.shareImage(context, file)
                                    isErrorStatus = !shared
                                    statusMessage = if (shared) {
                                        "وێنەکە ئامادەی ناردنە"
                                    } else {
                                        "نەتوانرا وێنەکە هاوبەش بکرێت"
                                    }
                                }.onFailure { err ->
                                    isErrorStatus = true
                                    statusMessage = err.message ?: "هەڵە لە دروستکردنی وێنە"
                                }
                            }
                        },
                        enabled = !isExporting,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldDeep,
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("remaining_cig_share_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "هاوبەشکردنی وێنە",
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "هاوبەشکردن",
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                        )
                    }
                }

                if (statusMessage != null) {
                    val accent = if (isErrorStatus) RoseAlert else EmeraldDeep
                    Surface(
                        color = accent.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = if (isErrorStatus) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = statusMessage!!,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                            )
                        }
                    }
                }
            }
        }

        // Screenshot-ready crisp dark-navy table (matches exported PNG 1:1)
        Surface(
            color = NavyDeep,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, EmeraldBright.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("remaining_cig_screenshot_frame"),
        ) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(NavyDeep, NavyMid),
                        )
                    )
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Header banner
                Surface(
                    color = Color.Transparent,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MintText.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color(0xFF065F46), EmeraldDark),
                                )
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FactCheck,
                                contentDescription = null,
                                tint = AmberGold,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "لیستی جگەرە ماوەکان (${activeMonth.shortLabel})",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "$dateLabel  •  ${displayedRows.size} جۆر  •  کۆی ماوە: ${formatNumber(totalRemaining)}",
                                color = MintSoft,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // Clean 3-column table: # | ناوی جگەرە | ماوە
                Surface(
                    color = TableSurfaceDark,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Column Header Band
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(TableHeaderBand)
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "#",
                                color = AmberGold,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(34.dp),
                            )
                            Text(
                                text = "ناوی جگەرە",
                                color = Color.White,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 6.dp),
                            )
                            Text(
                                text = "ماوە",
                                color = MintText,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(72.dp),
                            )
                        }

                        if (displayedRows.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 20.dp, horizontal = 12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "هیچ جگەرەیەکی ماوە تۆمار نەکراوە",
                                    color = Slate300,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        } else {
                            displayedRows.forEachIndexed { idx, row ->
                                val itemName = row.item.name.ifBlank { "جگەرە #${row.item.sortOrder}" }
                                val rowBg = if (idx % 2 == 1) Color.White.copy(alpha = 0.05f) else Color.Transparent
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(rowBg)
                                        .then(
                                            if (onItemClick != null) {
                                                Modifier.clickable { onItemClick(row) }
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                        .testTag("remaining_cig_row_${idx + 1}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${idx + 1}",
                                        color = Slate300,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.width(34.dp),
                                    )
                                    Text(
                                        text = itemName,
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 6.dp),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(72.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (row.item.rem > 0.0) {
                                                    EmeraldBright.copy(alpha = 0.16f)
                                                } else {
                                                    Slate900.copy(alpha = 0.45f)
                                                }
                                            )
                                            .padding(vertical = 3.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = formatNumber(row.item.rem),
                                            color = if (row.item.rem > 0.0) MintText else Slate300,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Black,
                                            maxLines = 1,
                                        )
                                    }
                                }
                                if (idx < displayedRows.lastIndex) {
                                    HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                                }
                            }
                        }

                        // Footer Total Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(TableFooterBand)
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "کۆی گشتی ماوە:",
                                color = AmberGold,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 6.dp),
                            )
                            Text(
                                text = formatNumber(totalRemaining),
                                color = MintText,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(72.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(1.dp))
            }
        }
    }
}
