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
import androidx.compose.runtime.*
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
import com.wordpress.swiateklukasz.gk2.domain.model.GeoPoint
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
        shape = RoundedCornerShape(SpaceL)
    ) {
        Box(
            modifier = Modifier
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(SpaceM),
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
            .clip(RoundedCornerShape(SpaceL))
    ) {
        val blurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.graphicsLayer {
                renderEffect = RenderEffect.createBlurEffect(
                    20f, 20f, Shader.TileMode.CLAMP
                ).asComposeRenderEffect()
            }
        } else {
            Modifier.blur(SpaceL)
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
                .padding(SpaceL),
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
            .clip(RoundedCornerShape(SpaceM))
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
            .padding(vertical = SpaceM, horizontal = SpaceL),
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
            modifier = Modifier.padding(bottom = SpaceS)
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = SpaceM, topEnd = SpaceM))
                .background(MaterialTheme.colorScheme.secondaryContainer)
                .padding(SpaceM)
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

@Composable
fun CalculationFormSection(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    GeodeticCard(
        elevation = GeodeticElevation.High,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(SpaceM)
        ) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.titleMedium,
                color = GeodeticOrange,
                fontWeight = FontWeight.Bold
            )
            content()
        }
    }
}

/**
 * Sekcja wyniku obliczeń.
 */
@Composable
fun CalculationResultSection(
    modifier: Modifier = Modifier,
    title: String = "Wynik",
    onSaveClicked: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    CalculationFormSection(title = title, modifier = modifier) {
        content()
        onSaveClicked?.let {
            Spacer(modifier = Modifier.height(SpaceXS))
            GeodeticButton(
                text = "ZAPISZ WYNIK",
                onClick = it,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GeodeticPointDropdown(
    label: String,
    points: List<GeoPoint>,
    selectedPoint: GeoPoint?,
    onPointSelected: (GeoPoint) -> Unit,
    onAddPointClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier
    ) {
        GeodeticInput(
            value = selectedPoint?.name ?: "Wybierz punkt",
            onValueChange = {},
            readOnly = true,
            label = label,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.menuAnchor()
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            points.forEach { point ->
                DropdownMenuItem(
                    text = { Text("${point.name} (X:${String.format("%.2f", point.x)}, Y:${String.format("%.2f", point.y)})") },
                    onClick = {
                        onPointSelected(point)
                        expanded = false
                    }
                )
            }
            if (points.isNotEmpty()) {
                Spacer(modifier = Modifier.height(SpaceS))
            }
            DropdownMenuItem(
                text = { Text("➕ DODAJ PUNKT", color = GeodeticOrange, fontWeight = FontWeight.Bold) },
                onClick = {
                    expanded = false
                    onAddPointClicked()
                }
            )
        }
    }
}

/**
 * Mała odznaka techniczna dla statusów i typów.
 */
@Composable
fun TechnicalBadge(
    text: String,
    modifier: Modifier = Modifier,
    isHighlighted: Boolean = false
) {
    Surface(
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
        shape = RoundedCornerShape(SpaceXS),
        modifier = modifier
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = if (isHighlighted) GeodeticOrange else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            modifier = Modifier.padding(horizontal = SpaceS, vertical = SpaceXS)
        )
    }
}

/**
 * Wiersz wyniku z etykietą i odznaką techniczną.
 */
@Composable
fun ResultRow(label: String, value: String, isHighlighted: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
        )
        TechnicalBadge(text = value, isHighlighted = isHighlighted)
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
    GeodeticCard(
        modifier = modifier
            .fillMaxWidth()
            .height(320.dp)
            .padding(SpaceM)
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
