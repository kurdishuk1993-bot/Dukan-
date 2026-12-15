package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraFront
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.ui.theme.AmberDeep
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.NavyRoyal
import com.example.ui.theme.RoseAlert
import com.example.util.IntruderCaptureEntry
import com.example.util.PinManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun IntruderLogDialog(
    pinManager: PinManager,
    onCameraStateChanged: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var captures by remember { mutableStateOf(pinManager.getIntruderCaptures()) }
    var cameraEnabled by remember { mutableStateOf(pinManager.isCameraCaptureEnabled()) }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var zoomedEntry by remember { mutableStateOf<IntruderCaptureEntry?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
        if (granted) {
            cameraEnabled = true
            pinManager.setCameraCaptureEnabled(true)
        }
        onCameraStateChanged()
    }

    val dateFormatter = remember {
        SimpleDateFormat("yyyy-MM-dd  •  HH:mm:ss", Locale.US)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 22.dp)
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .heightIn(max = 620.dp)
                .testTag("intruder_log_dialog"),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(NavyRoyal)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = Color.White,
                        )
                        Column {
                            Text(
                                text = "تۆماری هەوڵە هەڵەکان",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                            )
                            Text(
                                text = "${captures.size} وێنەی تۆمارکراو",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFBFDBFE),
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "داخستن",
                            tint = Color.White,
                        )
                    }
                }

                // Camera auto-capture control card
                Surface(
                    color = if (hasCameraPermission && cameraEnabled) {
                        EmeraldDeep.copy(alpha = 0.08f)
                    } else {
                        AmberDeep.copy(alpha = 0.1f)
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        if (hasCameraPermission && cameraEnabled) {
                            EmeraldDeep.copy(alpha = 0.3f)
                        } else {
                            AmberDeep.copy(alpha = 0.35f)
                        },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "وێنەگرتنی خودکار لە کاتی PINـی هەڵە",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Text(
                                    text = when {
                                        !hasCameraPermission -> "پێویستی بە ڕێگەپێدانی کامێرایە"
                                        cameraEnabled -> "چالاکە • دیقەی 4K (بەرزترین کوالیتی کامێرا)"
                                        else -> "ناچالاککراوە"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = cameraEnabled && hasCameraPermission,
                                onCheckedChange = { wantEnable ->
                                    if (wantEnable && !hasCameraPermission) {
                                        permissionLauncher.launch(Manifest.permission.CAMERA)
                                    } else {
                                        cameraEnabled = wantEnable
                                        pinManager.setCameraCaptureEnabled(wantEnable)
                                        onCameraStateChanged()
                                    }
                                },
                                modifier = Modifier.testTag("intruder_camera_switch"),
                            )
                        }

                        if (!hasCameraPermission) {
                            Button(
                                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                colors = ButtonDefaults.buttonColors(containerColor = NavyRoyal),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(Icons.Rounded.CameraFront, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("ڕێگەپێدانی کامێرا", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                HorizontalDivider()

                if (captures.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraFront,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(36.dp),
                            )
                            Text(
                                text = "هیچ هەوڵێکی هەڵە تۆمارنەکراوە",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "ئەگەر کەسێک کۆدی ٤ ژمارەیی هەڵە بنووسێت، وێنەکەی لێرە دەردەکەوێت.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(
                            items = captures,
                            key = { it.id },
                        ) { entry ->
                            val photoFile = remember(entry.fileName) {
                                pinManager.getIntruderPhotoFile(entry.fileName)
                            }
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { zoomedEntry = entry }
                                    .testTag("intruder_entry_${entry.id}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    IntruderPhotoView(
                                        file = photoFile,
                                        sampleSize = 2,
                                        contentDescription = "وێنەی هەوڵی هەڵە",
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(RoundedCornerShape(12.dp)),
                                    )

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = dateFormatter.format(Date(entry.timestampMillis)),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "کۆدی هەوڵدراو: ${entry.attemptedPin}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = RoseAlert,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = "پەنجە بنێ بۆ گەورەکردنی وێنەکە",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            pinManager.deleteIntruderCapture(entry.id)
                                            captures = pinManager.getIntruderCaptures()
                                            onCameraStateChanged()
                                        },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Delete,
                                            contentDescription = "سڕینەوەی وێنە",
                                            tint = RoseAlert,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (captures.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                pinManager.clearAllIntruderCaptures()
                                captures = emptyList()
                                onCameraStateChanged()
                            },
                        ) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = RoseAlert, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("سڕینەوەی هەمووی", color = RoseAlert, fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Spacer(modifier = Modifier.size(1.dp))
                    }
                    TextButton(onClick = onDismiss) {
                        Text("داخستن", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }

    if (zoomedEntry != null) {
        val current = zoomedEntry!!
        val fullFile = remember(current.fileName) {
            pinManager.getIntruderPhotoFile(current.fileName)
        }
        var resolutionText by remember(current.fileName) { mutableStateOf<String?>(null) }
        var zoomScale by remember(current.fileName) { mutableFloatStateOf(1f) }
        var panOffset by remember(current.fileName) { mutableStateOf(Offset.Zero) }

        Dialog(
            onDismissRequest = { zoomedEntry = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                color = Color.Black,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .padding(14.dp)
                    .widthIn(max = 560.dp)
                    .fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = dateFormatter.format(Date(current.timestampMillis)),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = buildString {
                                    append("کۆدی هەوڵدراو: ${current.attemptedPin}")
                                    if (!resolutionText.isNullOrBlank()) {
                                        append("  •  $resolutionText")
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFDA4AF),
                            )
                        }
                        IconButton(onClick = { zoomedEntry = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "داخستن", tint = Color.White)
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(0.75f)
                            .clip(RoundedCornerShape(12.dp))
                            .pointerInput(current.fileName) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        if (zoomScale > 1.05f) {
                                            zoomScale = 1f
                                            panOffset = Offset.Zero
                                        } else {
                                            zoomScale = 2.5f
                                        }
                                    },
                                )
                            }
                            .pointerInput(current.fileName) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val newScale = (zoomScale * zoom).coerceIn(1f, 5f)
                                    zoomScale = newScale
                                    panOffset = if (newScale > 1f) panOffset + pan else Offset.Zero
                                }
                            },
                    ) {
                        IntruderPhotoView(
                            file = fullFile,
                            sampleSize = 1,
                            contentDescription = "وێنەی گەورەکراو",
                            contentScale = ContentScale.Fit,
                            onLoadedDimensions = { w, h ->
                                val tag = if (maxOf(w, h) >= 2160) "4K UHD" else "HD"
                                resolutionText = "$w × $h ($tag)"
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = zoomScale
                                    scaleY = zoomScale
                                    translationX = panOffset.x
                                    translationY = panOffset.y
                                },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IntruderPhotoView(
    file: File,
    sampleSize: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    onLoadedDimensions: ((Int, Int) -> Unit)? = null,
) {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = file.absolutePath, key2 = sampleSize) {
        value = withContext(Dispatchers.IO) {
            if (!file.exists()) return@withContext null
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val source = ImageDecoder.createSource(file)
                    ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                        decoder.isMutableRequired = false
                        if (sampleSize > 1) {
                            decoder.setTargetSampleSize(sampleSize)
                        }
                    }.asImageBitmap()
                } else {
                    val opts = BitmapFactory.Options().apply {
                        inSampleSize = sampleSize
                        inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
                    }
                    BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
                }
            }.getOrNull()
        }
    }

    if (bitmap != null) {
        val loaded = bitmap!!
        androidx.compose.runtime.LaunchedEffect(loaded) {
            onLoadedDimensions?.invoke(loaded.width, loaded.height)
        }
        Image(
            bitmap = loaded,
            contentDescription = contentDescription,
            contentScale = contentScale,
            filterQuality = FilterQuality.High,
            modifier = modifier,
        )
    } else {
        Box(
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.CameraFront,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
