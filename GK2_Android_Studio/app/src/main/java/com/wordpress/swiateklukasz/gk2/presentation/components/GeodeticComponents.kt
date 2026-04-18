package com.wordpress.swiateklukasz.gk2.presentation.components

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wordpress.swiateklukasz.gk2.ui.theme.*

/**
 * Karta systemowa z zaokrąglonymi rogami i tonalnym warstwowaniem.
 */
@Composable
fun GeodeticCard(
    modifier: Modifier = Modifier,
    elevation: GeodeticElevation = GeodeticElevation.Low,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val finalBackgroundColor = when (elevation) {
        GeodeticElevation.Low -> MaterialTheme.colorScheme.surfaceVariant
        GeodeticElevation.High -> MaterialTheme.colorScheme.secondaryContainer
    }

    Surface(
        modifier = modifier,
        color = finalBackgroundColor,
        shape = RoundedCornerShape(24.dp)
    ) {
        Box(
            modifier = Modifier
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(16.dp),
            content = content
        )
    }
}

enum class GeodeticElevation {
    Low, High
}

/**
 * Komponent nakładki szklanej dla dialogów i tooltipów.
 */
@Composable
fun GlassOverlay(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
    ) {
        val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.graphicsLayer {
                renderEffect = RenderEffect.createBlurEffect(
                    20f, 20f, Shader.TileMode.CLAMP
                ).asComposeRenderEffect()
            }
        } else {
            Modifier.blur(20.dp)
        }

        Spacer(
            modifier = Modifier
                .matchParentSize()
                .then(blurModifier)
                .background(Color(0xCC1C1B1B))
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            content = content
        )
    }
}

/**
 * Główny przycisk systemowy z gradientem i animacją naciśnięcia.
 */
@Composable
fun GeodeticButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (isPressed) 0.98f else 1f, label = "buttonScale")

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(12.dp))
            .background(
                brush = Brush.horizontalGradient(
                    listOf(GeodeticOrangeLight, GeodeticOrange)
                ),
                alpha = if (enabled) 1f else 0.5f
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick
            )
            .padding(vertical = 14.dp, horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text.uppercase(),
            color = MaterialTheme.colorScheme.onPrimary,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold
        )
    }
}

/**
 * Techniczne pole wprowadzania danych bez ramek, z dolnym paskiem focusu.
 */
@Composable
fun GeodeticInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    placeholder: String = "",
    readOnly: Boolean = false,
    trailingIcon: @Composable (() -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    Column(modifier = modifier) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = if (isFocused) GeodeticOrange else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            modifier = Modifier.padding(bottom = 8.dp)
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                .background(MaterialTheme.colorScheme.secondaryContainer)
                .padding(16.dp)
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.fillMaxWidth(),
                interactionSource = interactionSource,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(GeodeticOrange),
                keyboardOptions = keyboardOptions,
                singleLine = true,
                readOnly = readOnly,
                decorationBox = { innerTextField ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            if (value.isEmpty()) {
                                Text(
                                    text = placeholder,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                                )
                            }
                            innerTextField()
                        }
                        trailingIcon?.invoke()
                    }
                }
            )
        }

        // Dolny pasek focusu 1dp
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(if (isFocused) GeodeticOrange else Color.Transparent)
        )
    }
}

/**
 * Mała odznaka techniczna dla statusów i typów.
 */
@Composable
fun TechnicalBadge(
    text: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
        shape = RoundedCornerShape(4.dp),
        modifier = modifier
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = GeodeticOrange,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

/**
 * Wiersz wyniku z etykietą i odznaką techniczną.
 */
@Composable
fun ResultRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
        )
        TechnicalBadge(text = value)
    }
}

/**
 * Ujednolicony komponent wizualizacji obliczeń.
 * Zawiera kartę GeodeticCard i dedykowany GeodesyCanvas.
 */
@Composable
fun CalculationVisualizationCard(
    visualization: com.wordpress.swiateklukasz.gk2.presentation.common.VisualizationData,
    modifier: Modifier = Modifier
) {
    if (visualization.basePoints.isNotEmpty() || visualization.resultPoints.isNotEmpty()) {
        GeodeticCard(
            modifier = modifier
                .fillMaxWidth()
                .height(320.dp)
        ) {
            GeodesyCanvas(
                points = visualization.basePoints,
                resultPoints = visualization.resultPoints,
                lines = visualization.lines,
                circles = visualization.circles,
                highlightedPoints = visualization.highlightedPoints,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
