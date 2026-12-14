package com.wordpress.swiateklukasz.gk2.presentation.history

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.wordpress.swiateklukasz.gk2.data.local.CalculationHistoryEntity
import com.wordpress.swiateklukasz.gk2.presentation.components.GeodeticCard
import com.wordpress.swiateklukasz.gk2.presentation.components.TechnicalBadge
import com.wordpress.swiateklukasz.gk2.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel,
    onBack: () -> Unit
) {
    val historyItems by viewModel.historyItems.collectAsState()

    HistoryContent(
        historyItems = historyItems,
        onBack = onBack,
        onClearHistory = { viewModel.clearHistory() }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryContent(
    historyItems: List<CalculationHistoryEntity>,
    onBack: () -> Unit,
    onClearHistory: () -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("HISTORIA OBLICZEŃ", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Wstecz"
                        )
                    }
                },
                actions = {
                    if (historyItems.isNotEmpty()) {
                        IconButton(onClick = onClearHistory) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "Wyczyść",
                                tint = GeodeticOrange
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        if (historyItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Brak zarejestrowanych obliczeń",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(SpaceM),
                verticalArrangement = Arrangement.spacedBy(SpaceS)
            ) {
                items(historyItems) { item ->
                    HistoryItemCard(item)
                }
            }
        }
    }
}

@Composable
fun HistoryItemCard(item: CalculationHistoryEntity) {
    val dateFormat = remember { SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()) }
    
    GeodeticCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TechnicalBadge(text = item.calculationType)
                Text(
                    text = dateFormat.format(Date(item.timestamp)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
            }
            
            Spacer(modifier = Modifier.height(SpaceS))
            
            Text(
                text = "WEJŚCIE:",
                style = MaterialTheme.typography.labelSmall,
                color = GeodeticOrange,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = item.inputData.uppercase(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            
            Spacer(modifier = Modifier.height(SpaceS))
            
            Text(
                text = "WYNIK:",
                style = MaterialTheme.typography.labelSmall,
                color = GeodeticOrange,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = item.resultSummary.uppercase(),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun HistoryPreview() {
    GK2Theme {
        HistoryContent(
            historyItems = listOf(
                CalculationHistoryEntity(
                    id = 1,
                    projectId = 1,
                    calculationType = "AZYMUT",
                    inputData = "P1(0,0), P2(100,100)",
                    resultSummary = "A=50.0000g, D=141.42m",
                    timestamp = System.currentTimeMillis()
                ),
                CalculationHistoryEntity(
                    id = 2,
                    projectId = 1,
                    calculationType = "DOMIAR",
                    inputData = "LINIA 1-2, P3(10,20)",
                    resultSummary = "B=10.00m, O=5.00m",
                    timestamp = System.currentTimeMillis()
                )
            ),
            onBack = {},
            onClearHistory = {}
        )
    }
}
