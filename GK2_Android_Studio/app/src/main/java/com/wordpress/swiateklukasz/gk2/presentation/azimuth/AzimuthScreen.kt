package com.wordpress.swiateklukasz.gk2.presentation.azimuth

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val OrangeAccent = Color(0xFFFF9800)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AzimuthScreen(
    viewModel: AzimuthViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()

    val configuration = LocalConfiguration.current
    val isWideScreen = configuration.screenWidthDp > 600

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Kalkulator Azymutu", fontWeight = FontWeight.Bold) }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (isWideScreen) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    PointInputCard(
                        title = "Punkt A",
                        x = uiState.pointAX,
                        y = uiState.pointAY,
                        onChanged = { x, y -> viewModel.onPointAChanged(x, y) },
                        modifier = Modifier.weight(1f)
                    )
                    PointInputCard(
                        title = "Punkt B",
                        x = uiState.pointBX,
                        y = uiState.pointBY,
                        onChanged = { x, y -> viewModel.onPointBChanged(x, y) },
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                PointInputCard(
                    title = "Punkt A",
                    x = uiState.pointAX,
                    y = uiState.pointAY,
                    onChanged = { x, y -> viewModel.onPointAChanged(x, y) }
                )
                PointInputCard(
                    title = "Punkt B",
                    x = uiState.pointBX,
                    y = uiState.pointBY,
                    onChanged = { x, y -> viewModel.onPointBChanged(x, y) }
                )
            }

            ResultCard(
                resultText = uiState.resultText,
                errorMessage = uiState.errorMessage
            )

            ActionButtons(
                onCalculate = { viewModel.calculate() },
                isValid = uiState.pointAX.isNotEmpty() && uiState.pointAY.isNotEmpty() &&
                        uiState.pointBX.isNotEmpty() && uiState.pointBY.isNotEmpty()
            )
        }
    }
}

@Composable
fun PointInputCard(
    title: String,
    x: String,
    y: String,
    onChanged: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val glassModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.graphicsLayer {
            renderEffect = RenderEffect.createBlurEffect(15f, 15f, Shader.TileMode.CLAMP).asComposeRenderEffect()
        }
    } else {
        Modifier.blur(10.dp)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
    ) {
        // Blur background layer
        Spacer(
            modifier = Modifier
                .matchParentSize()
                .then(glassModifier)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.4f))
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = Color.Transparent
            ),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = OrangeAccent)
                OutlinedTextField(
                    value = x,
                    onValueChange = { onChanged(it, y) },
                    label = { Text("X") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = y,
                    onValueChange = { onChanged(x, it) },
                    label = { Text("Y") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun ResultCard(resultText: String, errorMessage: String?) {
    if (resultText.isNotEmpty() || errorMessage != null) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                if (errorMessage != null) {
                    Text(errorMessage, color = MaterialTheme.colorScheme.error)
                } else {
                    Text(resultText, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

@Composable
fun ActionButtons(onCalculate: () -> Unit, isValid: Boolean) {
    Button(
        onClick = onCalculate,
        modifier = Modifier.fillMaxWidth().height(56.dp),
        enabled = isValid,
        colors = ButtonDefaults.buttonColors(containerColor = OrangeAccent),
        shape = RoundedCornerShape(16.dp)
    ) {
        Text("OBLICZ", fontWeight = FontWeight.Bold)
    }
}

@Preview
@Composable
fun AzimuthScreenPreview() {
    MaterialTheme {
        ResultCard(resultText = "Azymut: 123.4567\nOdległość: 100.0000", errorMessage = null)
    }
}
