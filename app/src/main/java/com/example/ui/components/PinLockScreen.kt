package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.CameraFront
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.AmberGold
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyMid
import com.example.ui.theme.NavyRoyal
import com.example.util.FrontCameraCapturer
import kotlinx.coroutines.delay
import java.io.File

enum class PinScreenMode {
    SETUP,
    UNLOCK,
    CHANGE,
}

private enum class PinStage {
    VERIFY_CURRENT,
    ENTER_NEW,
    CONFIRM_NEW,
}

@Composable
fun PinLockScreen(
    mode: PinScreenMode,
    cameraCaptureEnabled: Boolean,
    onSetCameraCaptureEnabled: (Boolean) -> Unit,
    onCreateIntruderPhotoFile: () -> File,
    onIntruderPhotoCaptured: (fileName: String, attemptedPin: String) -> Unit,
    onVerifyCurrentPin: (String) -> Boolean,
    onSaveNewPin: (String) -> Unit,
    onUnlockSuccess: () -> Unit,
    onCancel: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
        if (granted) {
            onSetCameraCaptureEnabled(true)
        }
    }

    val capturer = remember(context) { FrontCameraCapturer(context) }

    val shouldBindCamera = hasCameraPermission &&
        cameraCaptureEnabled &&
        (mode == PinScreenMode.UNLOCK || mode == PinScreenMode.CHANGE)

    DisposableEffect(capturer) {
        onDispose {
            capturer.release()
        }
    }

    DisposableEffect(lifecycleOwner, shouldBindCamera) {
        if (shouldBindCamera) {
            capturer.bind(lifecycleOwner)
        } else {
            capturer.unbind()
        }
        onDispose {
            capturer.unbind()
        }
    }

    var stage by remember(mode) {
        mutableStateOf(
            when (mode) {
                PinScreenMode.SETUP -> PinStage.ENTER_NEW
                PinScreenMode.UNLOCK -> PinStage.VERIFY_CURRENT
                PinScreenMode.CHANGE -> PinStage.VERIFY_CURRENT
            }
        )
    }
    var enteredDigits by remember(mode) { mutableStateOf("") }
    var pendingNewPin by remember(mode) { mutableStateOf("") }
    var errorMessage by remember(mode) { mutableStateOf<String?>(null) }
    var failedAttempts by remember(mode) { mutableIntStateOf(0) }
    var cooldownSeconds by remember(mode) { mutableIntStateOf(0) }

    LaunchedEffect(cooldownSeconds) {
        if (cooldownSeconds > 0) {
            delay(1000L)
            cooldownSeconds -= 1
        }
    }

    fun handleDigitPress(digit: String) {
        if (cooldownSeconds > 0 || enteredDigits.length >= 4) return
        errorMessage = null
        val updated = enteredDigits + digit
        enteredDigits = updated

        if (updated.length == 4) {
            when (stage) {
                PinStage.VERIFY_CURRENT -> {
                    if (onVerifyCurrentPin(updated)) {
                        failedAttempts = 0
                        if (mode == PinScreenMode.UNLOCK) {
                            onUnlockSuccess()
                        } else {
                            enteredDigits = ""
                            stage = PinStage.ENTER_NEW
                        }
                    } else {
                        failedAttempts += 1
                        enteredDigits = ""
                        if (hasCameraPermission && cameraCaptureEnabled) {
                            val file = onCreateIntruderPhotoFile()
                            capturer.captureToFile(
                                outputFile = file,
                                onSaved = { saved ->
                                    onIntruderPhotoCaptured(saved.name, updated)
                                },
                            )
                        }
                        if (failedAttempts >= 5) {
                            cooldownSeconds = 10
                            errorMessage = "٥ جار هەڵەت کرد، ١٠ چرکە چاوەڕێ بکە"
                        } else {
                            errorMessage = "کۆدەکە هەڵەیە، دووبارە هەوڵبدەرەوە"
                        }
                    }
                }

                PinStage.ENTER_NEW -> {
                    pendingNewPin = updated
                    enteredDigits = ""
                    stage = PinStage.CONFIRM_NEW
                }

                PinStage.CONFIRM_NEW -> {
                    if (updated == pendingNewPin) {
                        onSaveNewPin(updated)
                        onUnlockSuccess()
                    } else {
                        enteredDigits = ""
                        errorMessage = "کۆدەکان یەک ناگرنەوە، هەمان ٤ ژمارە بنووسەرەوە"
                    }
                }
            }
        }
    }

    val titleText = when (mode) {
        PinScreenMode.SETUP -> "پاراستنی ئەپ بە کۆدی نهێنی"
        PinScreenMode.UNLOCK -> "حساباتی دوکان"
        PinScreenMode.CHANGE -> "گۆڕینی کۆدی ٤ ژمارەیی"
    }

    val subtitleText = when (stage) {
        PinStage.VERIFY_CURRENT -> if (mode == PinScreenMode.UNLOCK) {
            "کۆدی ٤ ژمارەیی بنووسە بۆ کردنەوە"
        } else {
            "سەرەتا کۆدە کۆنەکە بنووسە"
        }
        PinStage.ENTER_NEW -> "کۆدێکی ٤ ژمارەیی نوێ بنووسە"
        PinStage.CONFIRM_NEW -> "دڵنیاکردنەوە: کۆدەکە دووبارە بنووسەرەوە"
    }

    val badgeIcon = when (stage) {
        PinStage.VERIFY_CURRENT -> Icons.Rounded.Lock
        PinStage.ENTER_NEW -> Icons.Rounded.Shield
        PinStage.CONFIRM_NEW -> Icons.Rounded.LockOpen
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(NavyDeep, NavyMid, NavyRoyal)))
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("pin_lock_screen"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 380.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Surface(
                color = AmberGold.copy(alpha = 0.16f),
                shape = CircleShape,
                border = BorderStroke(1.5.dp, AmberGold.copy(alpha = 0.55f)),
                modifier = Modifier.size(66.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = badgeIcon,
                        contentDescription = titleText,
                        tint = AmberGold,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = titleText,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFBFDBFE),
                    textAlign = TextAlign.Center,
                )
            }

            // 4-Digit Dot Indicator (always LTR left-to-right fill)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 2.dp),
                ) {
                    repeat(4) { index ->
                        val filled = index < enteredDigits.length
                        val hasError = errorMessage != null
                        val dotColor by animateColorAsState(
                            targetValue = when {
                                hasError -> Color(0xFFFB7185)
                                filled && stage == PinStage.CONFIRM_NEW -> EmeraldBright
                                filled -> AmberGold
                                else -> Color.White.copy(alpha = 0.14f)
                            },
                            animationSpec = tween(durationMillis = 150),
                            label = "pin_dot_$index",
                        )
                        val borderColor = when {
                            hasError -> Color(0xFFFB7185)
                            filled -> dotColor
                            else -> Color.White.copy(alpha = 0.45f)
                        }
                        Surface(
                            color = dotColor,
                            shape = CircleShape,
                            border = BorderStroke(1.5.dp, borderColor),
                            modifier = Modifier.size(20.dp),
                        ) {}
                    }
                }
            }

            // Fixed-height feedback line so keypad does not jump
            Box(
                modifier = Modifier.height(22.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (errorMessage != null) {
                    Text(
                        text = if (cooldownSeconds > 0) {
                            "کاتی چاوەڕوانی: $cooldownSeconds چرکە"
                        } else {
                            errorMessage!!
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFDA4AF),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("pin_error_text"),
                    )
                }
            }

            // 3x4 Numeric Keypad in standard LTR phone layout
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    val rows = listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9"),
                    )
                    rows.forEach { rowDigits ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            rowDigits.forEach { digit ->
                                PinDigitKey(
                                    digit = digit,
                                    enabled = cooldownSeconds == 0,
                                    onClick = { handleDigitPress(digit) },
                                )
                            }
                        }
                    }

                    // Bottom row: Clear | 0 | Backspace
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PinActionKey(
                            enabled = enteredDigits.isNotEmpty() || stage == PinStage.CONFIRM_NEW,
                            testTag = "pin_key_clear",
                            onClick = {
                                enteredDigits = ""
                                errorMessage = null
                                if (stage == PinStage.CONFIRM_NEW) {
                                    pendingNewPin = ""
                                    stage = PinStage.ENTER_NEW
                                }
                            },
                        ) {
                            Text(
                                text = "C",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFBFDBFE),
                            )
                        }

                        PinDigitKey(
                            digit = "0",
                            enabled = cooldownSeconds == 0,
                            onClick = { handleDigitPress("0") },
                        )

                        PinActionKey(
                            enabled = enteredDigits.isNotEmpty(),
                            testTag = "pin_key_backspace",
                            onClick = {
                                if (enteredDigits.isNotEmpty()) {
                                    enteredDigits = enteredDigits.dropLast(1)
                                    errorMessage = null
                                }
                            },
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                contentDescription = "سڕینەوەی ژمارە",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }

            // Only show camera permission prompt during initial PIN setup if not yet granted.
            // On UNLOCK/CHANGE or once enabled, keep wrong-PIN camera capture completely discreet.
            if (mode == PinScreenMode.SETUP && !hasCameraPermission) {
                Surface(
                    color = AmberGold.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                        .testTag("pin_camera_protection_pill"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CameraFront,
                            contentDescription = null,
                            tint = AmberGold,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = "چالاککردنی کامێرا بۆ وێنەگرتنی هەوڵی هەڵە",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFDE68A),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            if (onCancel != null) {
                TextButton(
                    onClick = onCancel,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("pin_cancel_button"),
                ) {
                    Text(
                        text = "پاشگەزبوونەوە",
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFBFDBFE),
                    )
                }
            }
        }
    }
}

@Composable
private fun PinDigitKey(
    digit: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        color = Color.White.copy(alpha = if (enabled) 0.12f else 0.05f),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
        modifier = Modifier
            .size(68.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag("pin_key_$digit"),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = digit,
                fontSize = 25.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (enabled) Color.White else Color.White.copy(alpha = 0.4f),
            )
        }
    }
}

@Composable
private fun PinActionKey(
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Surface(
        color = Color.White.copy(alpha = if (enabled) 0.08f else 0.03f),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
        modifier = Modifier
            .size(68.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag),
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}
