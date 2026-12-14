package com.wordpress.swiateklukasz.gk2.presentation.point

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import com.wordpress.swiateklukasz.gk2.data.local.PointDao
import com.wordpress.swiateklukasz.gk2.presentation.components.GeodeticButton
import com.wordpress.swiateklukasz.gk2.presentation.components.GeodeticInput
import com.wordpress.swiateklukasz.gk2.presentation.components.GlassOverlay
import com.wordpress.swiateklukasz.gk2.ui.theme.*



@Composable
fun AddPointDialog(
    projectId: Long,
    pointDao: PointDao,
    onDismiss: () -> Unit,
    onSuccess: () -> Unit
) {
    val viewModel: AddPointViewModel = viewModel(
        factory = AddPointViewModel.Factory(projectId, pointDao)
    )


    val uiState by viewModel.uiState.collectAsState()

    if (uiState.isSuccess) {
        SideEffect {
            onSuccess()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        GlassOverlay(
            modifier = Modifier
                .fillMaxWidth(0.9f)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(SpaceM)
            ) {
                Text(
                    text = "NOWY PUNKT",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = GeodeticOrange
                )

                GeodeticInput(
                    value = uiState.name,
                    onValueChange = { viewModel.onNameChanged(it) },
                    label = "Nazwa punktu",
                    modifier = Modifier.fillMaxWidth()
                )

                GeodeticInput(
                    value = uiState.x,
                    onValueChange = { viewModel.onXChanged(it) },
                    label = "Współrzędna X (N)",
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )

                GeodeticInput(
                    value = uiState.y,
                    onValueChange = { viewModel.onYChanged(it) },
                    label = "Współrzędna Y (E)",
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )

                GeodeticInput(
                    value = uiState.z,
                    onValueChange = { viewModel.onZChanged(it) },
                    label = "Wysokość Z (opcjonalnie)",
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )

                uiState.errorMessage?.let {
                    Text(
                        text = it.uppercase(),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = SpaceXS)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(SpaceS),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("ANULUJ", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                    }
                    GeodeticButton(
                        text = "DODAJ",
                        onClick = { viewModel.savePoint() },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
