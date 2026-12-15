package com.kelomart.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kelomart.app.ui.common.rupiah
import com.kelomart.app.ui.theme.KeloColors
import com.kelomart.app.ui.theme.KeloMotion
import com.kelomart.app.ui.theme.KeloRadius
import com.kelomart.app.ui.theme.LocalReducedMotion

enum class KeloButtonVariant {
    Primary,
    Secondary,
    Ghost,
    DangerOutline
}

@Composable
fun KeloButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: KeloButtonVariant = KeloButtonVariant.Primary,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: ImageVector? = null
) {
    val reducedMotion = LocalReducedMotion.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (!reducedMotion && pressed && enabled && !loading) 0.97f else 1f,
        animationSpec = KeloMotion.softSpring(),
        label = "btnScale"
    )

    val containerModifier = when (variant) {
        KeloButtonVariant.Primary -> Modifier.background(
            brush = if (enabled) Brush.horizontalGradient(listOf(KeloColors.Red500, KeloColors.Red600))
            else Brush.horizontalGradient(listOf(KeloColors.Lavender, KeloColors.Lavender)),
            shape = RoundedCornerShape(KeloRadius.Pill)
        )
        KeloButtonVariant.Secondary -> Modifier.background(
            color = if (enabled) KeloColors.Ink else KeloColors.Lavender,
            shape = RoundedCornerShape(KeloRadius.Pill)
        )
        KeloButtonVariant.Ghost -> Modifier.background(
            color = Color.Transparent,
            shape = RoundedCornerShape(KeloRadius.Pill)
        )
        KeloButtonVariant.DangerOutline -> Modifier
            .background(Color.Transparent, RoundedCornerShape(KeloRadius.Pill))
            .border(
                BorderStroke(1.5.dp, if (enabled) KeloColors.Danger else KeloColors.Lavender),
                RoundedCornerShape(KeloRadius.Pill)
            )
    }

    val contentColor = when (variant) {
        KeloButtonVariant.Primary -> if (enabled) KeloColors.Paper else KeloColors.Ink50
        KeloButtonVariant.Secondary -> if (enabled) KeloColors.Paper else KeloColors.Ink50
        KeloButtonVariant.Ghost -> if (enabled) KeloColors.Red600 else KeloColors.Ink30
        KeloButtonVariant.DangerOutline -> if (enabled) KeloColors.Danger else KeloColors.Ink30
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .defaultMinSize(minHeight = 52.dp)
            .clip(RoundedCornerShape(KeloRadius.Pill))
            .then(containerModifier)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled && !loading,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 22.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.2.dp,
                color = contentColor
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    color = contentColor,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun KeloTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    supportingHint: String? = null,
    error: String? = null,
    leadingIcon: ImageVector? = null,
    isPassword: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 4,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    onBlur: (() -> Unit)? = null
) {
    var passwordVisible by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = singleLine,
            minLines = minLines,
            maxLines = maxLines,
            label = { Text(label) },
            placeholder = placeholder?.let { { Text(it, color = KeloColors.Ink50) } },
            leadingIcon = leadingIcon?.let {
                { Icon(it, contentDescription = null, tint = if (error != null) KeloColors.Danger else KeloColors.Ink50) }
            },
            trailingIcon = if (isPassword) {
                {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (passwordVisible) "Sembunyikan password" else "Tampilkan password",
                            tint = KeloColors.Ink50
                        )
                    }
                }
            } else null,
            visualTransformation = if (isPassword && !passwordVisible) PasswordVisualTransformation() else VisualTransformation.None,
            isError = error != null,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            shape = RoundedCornerShape(KeloRadius.Field),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = KeloColors.Lavender50,
                unfocusedContainerColor = KeloColors.Lavender50,
                disabledContainerColor = KeloColors.Lavender50,
                errorContainerColor = KeloColors.DangerSoft.copy(alpha = 0.45f),
                focusedBorderColor = KeloColors.Ink,
                unfocusedBorderColor = Color.Transparent,
                errorBorderColor = KeloColors.Danger,
                focusedLabelColor = KeloColors.Ink,
                unfocusedLabelColor = KeloColors.Ink50,
                errorLabelColor = KeloColors.Danger,
                cursorColor = KeloColors.Red500
            ),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { focusState ->
                    if (focusState.isFocused) {
                        wasFocused = true
                    } else if (wasFocused) {
                        wasFocused = false
                        onBlur?.invoke()
                    }
                }
        )
        if (error != null) {
            Row(
                modifier = Modifier.padding(start = 6.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.ErrorOutline,
                    contentDescription = null,
                    tint = KeloColors.Danger,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(error, color = KeloColors.Danger, style = MaterialTheme.typography.bodySmall)
            }
        } else if (supportingHint != null) {
            Text(
                text = supportingHint,
                color = KeloColors.Ink50,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 6.dp, top = 4.dp)
            )
        }
    }
}

@Composable
fun QtyStepper(
    value: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    min: Int = 1,
    max: Int = 99
) {
    val haptic = LocalHapticFeedback.current
    val reducedMotion = LocalReducedMotion.current

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(KeloRadius.Pill))
            .background(KeloColors.Lavender50)
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StepperCircleButton(
            icon = Icons.Filled.Remove,
            contentDescription = "Kurangi jumlah",
            enabled = value > min,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onChange(value - 1)
            }
        )
        Box(
            modifier = Modifier.width(34.dp),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = value,
                transitionSpec = {
                    if (reducedMotion) fadeIn() togetherWith fadeOut()
                    else {
                        val up = targetState > initialState
                        (slideInVertically { if (up) it / 2 else -it / 2 } + fadeIn()) togetherWith
                            (slideOutVertically { if (up) -it / 2 else it / 2 } + fadeOut())
                    }.using(SizeTransform(clip = false))
                },
                label = "qtyNum"
            ) { n ->
                Text(
                    text = n.toString(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = KeloColors.Ink
                )
            }
        }
        StepperCircleButton(
            icon = Icons.Filled.Add,
            contentDescription = "Tambah jumlah",
            enabled = value < max,
            isAccent = true,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onChange(value + 1)
            }
        )
    }
}

@Composable
private fun StepperCircleButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    isAccent: Boolean = false,
    onClick: () -> Unit
) {
    // 48dp hit target wrapping a crisp 36dp circle
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.size(34.dp),
            shape = CircleShape,
            color = when {
                !enabled -> KeloColors.Lavender
                isAccent -> KeloColors.Red500
                else -> KeloColors.Paper
            }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = when {
                        !enabled -> KeloColors.Ink30
                        isAccent -> KeloColors.Paper
                        else -> KeloColors.Ink
                    },
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
fun AnimatedPrice(
    amount: Int,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.titleMedium,
    color: Color = KeloColors.Red600,
    prefix: String = ""
) {
    val reducedMotion = LocalReducedMotion.current
    AnimatedContent(
        targetState = amount,
        modifier = modifier,
        transitionSpec = {
            if (reducedMotion) fadeIn() togetherWith fadeOut()
            else {
                val up = targetState >= initialState
                (slideInVertically { if (up) it / 3 else -it / 3 } + fadeIn()) togetherWith
                    (slideOutVertically { if (up) -it / 3 else it / 3 } + fadeOut())
            }.using(SizeTransform(clip = false))
        },
        label = "priceRoll"
    ) { v ->
        Text(
            text = prefix + rupiah(v),
            style = style,
            color = color,
            fontWeight = FontWeight.Bold
        )
    }
}
