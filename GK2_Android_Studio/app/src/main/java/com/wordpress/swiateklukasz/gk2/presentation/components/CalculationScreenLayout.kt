package com.wordpress.swiateklukasz.gk2.presentation.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wordpress.swiateklukasz.gk2.presentation.common.VisualizationData
import com.wordpress.swiateklukasz.gk2.ui.theme.GeodeticOrange

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculationScreenLayout(
    title: String,
    onBackClick: () -> Unit,
    onAddPointClick: (() -> Unit)? = null,
    visualization: VisualizationData?,
    formContent: @Composable ColumnScope.() -> Unit,
    resultContent: (@Composable ColumnScope.() -> Unit)? = null
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(title, fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Wstecz")
                    }
                },
                actions = {
                    if (onAddPointClick != null) {
                        IconButton(onClick = onAddPointClick) {
                            Icon(Icons.Default.Add, contentDescription = "Dodaj punkt", tint = GeodeticOrange)
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. CalculationVisualizationCard (TOP - stała wysokość ~260dp)
            if (visualization != null) {
                CalculationVisualizationCard(
                    visualization = visualization,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                )
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 2. GeodeticCard (FORMULARZ)
                GeodeticCard(
                    elevation = GeodeticElevation.High,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        formContent()
                    }
                }

                // 3. ResultCard (WYNIKI)
                if (resultContent != null) {
                    GeodeticCard(
                        elevation = GeodeticElevation.High,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            resultContent()
                        }
                    }
                }
            }

            // 4. Spacer(height = 80.dp)
            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}
