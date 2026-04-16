package com.wordpress.swiateklukasz.gk2.presentation.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wordpress.swiateklukasz.gk2.ui.theme.*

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
            .clip(RoundedCornerShape(8.dp))
            .background(
                brush = Brush.horizontalGradient(
                    listOf(GeodeticOrangeLight, GeodeticOrange)
                ),
                alpha = if (enabled) 1f else 0.5f
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null, // Brak domyślnego ripple
                enabled = enabled,
                onClick = onClick
            )
            .padding(vertical = 12.dp, horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = CharcoalBase,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

/**
 * Techniczne pole wprowadzania danych bez obramowania, z dolną linią focusu.
 */
@Composable
fun GeodeticInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    placeholder: String = ""
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (isFocused) GeodeticOrange else CharcoalSurfaceHigh,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        
        TextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            interactionSource = interactionSource,
            placeholder = { Text(placeholder, color = CharcoalSurfaceHigh) },
            keyboardOptions = keyboardOptions,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = CharcoalSurfaceLow,
                unfocusedContainerColor = CharcoalSurfaceLow,
                disabledContainerColor = CharcoalSurfaceLow,
                cursorColor = GeodeticOrange,
                focusedIndicatorColor = Color.Transparent, // Brak obramowania/linii wbudowanej
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
            ),
            shape = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp),
            singleLine = true
        )
        
        // Techniczna dolna linia (Focus)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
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
        color = CharcoalSurfaceHigh,
        shape = RoundedCornerShape(4.dp),
        modifier = modifier
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = GeodeticOrangeLight,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

/**
 * Karta systemowa z zaokrąglonymi rogami i tonalnym warstwowaniem.
 */
@Composable
fun GeodeticCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(CharcoalSurfaceLow)
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            )
            .padding(16.dp),
        content = content
    )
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

/**
 * Efekt szkła (Glassmorphism) z blurem dla API 31+.
 */
@Composable
fun GlassOverlay(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
    ) {
        val blurModifier = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            Modifier.graphicsLayer {
                renderEffect = android.graphics.RenderEffect
                    .createBlurEffect(20f, 20f, android.graphics.Shader.TileMode.CLAMP)
                    .asComposeRenderEffect()
            }
        } else {
            Modifier // Fallback: brak blur dla starszych wersji, tylko tło
        }

        Box(
            modifier = Modifier
                .matchParentSize()
                .then(blurModifier)
                .background(Color(0xCC1C1B1B))
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            content = content
        )
    }
}
