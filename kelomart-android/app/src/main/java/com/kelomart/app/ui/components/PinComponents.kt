package com.kelomart.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kelomart.app.ui.theme.KeloColors
import com.kelomart.app.ui.theme.KeloMotion
import com.kelomart.app.ui.theme.KeloRadius
import com.kelomart.app.ui.theme.KeloSpace
import com.kelomart.app.ui.theme.LocalReducedMotion
import kotlin.math.roundToInt

@Composable
fun PinPad(
    pin: String,
    onPinChange: (String) -> Unit,
    onComplete: (String) -> Unit,
    modifier: Modifier = Modifier,
    length: Int = 6,
    enabled: Boolean = true,
    isError: Boolean = false,
    isSuccess: Boolean = false,
    errorKey: Int = 0,
    leftActionLabel: String? = null,
    onLeftAction: (() -> Unit)? = null
) {
    val reducedMotion = LocalReducedMotion.current
    val haptic = LocalHapticFeedback.current
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(errorKey, isError) {
        if (isError && !reducedMotion) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            val offsets = listOf(-24f, 24f, -18f, 18f, -10f, 10f, 0f)
            offsets.forEach { target ->
                shakeOffset.animateTo(target, animationSpec = spring(stiffness = 1400f, dampingRatio = 0.45f))
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 6 indicator dots
        Row(
            modifier = Modifier
                .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(length) { index ->
                val filled = index < pin.length
                val scale by animateFloatAsState(
                    targetValue = if (filled) 1.15f else 1f,
                    animationSpec = if (reducedMotion) KeloMotion.screenTween(1) else KeloMotion.bouncySpring(),
                    label = "pinDot$index"
                )
                val dotColor by animateColorAsState(
                    targetValue = when {
                        isSuccess -> KeloColors.Ink
                        isError -> KeloColors.Danger
                        filled -> KeloColors.Red500
                        else -> KeloColors.Lavender
                    },
                    label = "pinColor$index"
                )
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(CircleShape)
                        .background(dotColor)
                        .border(
                            width = if (filled || isError || isSuccess) 0.dp else 1.dp,
                            color = KeloColors.Ink30.copy(alpha = 0.4f),
                            shape = CircleShape
                        )
                )
            }
        }

        AnimatedVisibility(
            visible = isSuccess,
            enter = scaleIn(KeloMotion.bouncySpring()) + fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 8.dp)
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(KeloColors.Ink),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Check, contentDescription = "PIN benar", tint = KeloColors.Paper)
            }
        }

        Spacer(Modifier.height(16.dp))

        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("LEFT", "0", "BACK")
        )

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            rows.forEach { row ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    row.forEach { key ->
                        when (key) {
                            "LEFT" -> {
                                Box(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(CircleShape)
                                        .then(
                                            if (leftActionLabel != null && onLeftAction != null)
                                                Modifier.clickable(enabled = enabled, onClick = onLeftAction)
                                            else Modifier
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (leftActionLabel != null) {
                                        Text(
                                            text = leftActionLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = KeloColors.Red600,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                            "BACK" -> {
                                Box(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(CircleShape)
                                        .background(KeloColors.Lavender50)
                                        .clickable(enabled = enabled && pin.isNotEmpty(), role = Role.Button) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onPinChange(pin.dropLast(1))
                                        }
                                        .semantics { contentDescription = "Hapus satu digit" },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                                        contentDescription = null,
                                        tint = if (pin.isNotEmpty()) KeloColors.Ink else KeloColors.Ink30,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            else -> {
                                Box(
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(CircleShape)
                                        .background(KeloColors.Lavender50)
                                        .clickable(enabled = enabled && pin.length < length, role = Role.Button) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            val next = pin + key
                                            onPinChange(next)
                                            if (next.length == length) {
                                                onComplete(next)
                                            }
                                        }
                                        .semantics { contentDescription = "Angka $key" },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = key,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = KeloColors.Ink
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PinVerificationSheet(
    title: String,
    subtitle: String,
    loading: Boolean,
    error: String?,
    onVerify: (String) -> Unit,
    onForgotPin: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var pin by remember { mutableStateOf("") }
    var errCount by remember { mutableStateOf(0) }

    LaunchedEffect(error) {
        if (error != null) {
            errCount++
            pin = ""
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = KeloRadius.SheetTop, topEnd = KeloRadius.SheetTop),
        containerColor = KeloColors.Paper
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = KeloSpace.Screen)
                .padding(bottom = KeloSpace.Lg),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(KeloColors.Red50),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = KeloColors.Red500)
            }
            Spacer(Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = KeloColors.Ink,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = KeloColors.Ink50,
                textAlign = TextAlign.Center
            )

            if (error != null) {
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(KeloRadius.Chip),
                    color = KeloColors.DangerSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.ErrorOutline,
                            contentDescription = null,
                            tint = KeloColors.Danger,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = error,
                            color = KeloColors.Danger,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            if (loading) {
                Box(
                    modifier = Modifier.height(320.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = KeloColors.Red500)
                        Spacer(Modifier.height(12.dp))
                        Text("Memverifikasi PIN...", color = KeloColors.Ink50)
                    }
                }
            } else {
                PinPad(
                    pin = pin,
                    onPinChange = { pin = it },
                    onComplete = onVerify,
                    isError = error != null,
                    errorKey = errCount
                )
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onForgotPin) {
                    Text("Lupa PIN transaksi?", color = KeloColors.Red600, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
