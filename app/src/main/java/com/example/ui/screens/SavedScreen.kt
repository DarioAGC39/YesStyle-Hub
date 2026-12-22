package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ApplicationStatus
import com.example.data.OpportunityEntity
import com.example.ui.components.OpportunityCard

@Composable
fun SavedScreen(
    allTrackedCount: Int,
    savedCount: Int,
    appliedCount: Int,
    selectedCount: Int,
    opportunities: List<OpportunityEntity>,
    activeFilter: ApplicationStatus?,
    onSelectFilter: (ApplicationStatus?) -> Unit,
    onOpenDetail: (OpportunityEntity) -> Unit,
    onToggleSave: (OpportunityEntity) -> Unit,
    onOpenUrl: (String) -> Unit,
    onExploreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(bottom = 104.dp)
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = "Mis envíos y seguimiento",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Controla a qué formularios ya te postulaste, tus fechas límite y notas de reseña.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusMetricCard(
                            value = "$savedCount",
                            label = "Guardadas",
                            modifier = Modifier.weight(1f)
                        )
                        StatusMetricCard(
                            value = "$appliedCount",
                            label = "Postuladas",
                            modifier = Modifier.weight(1f)
                        )
                        StatusMetricCard(
                            value = "$selectedCount",
                            label = "Aprobadas",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = activeFilter == null,
                            onClick = { onSelectFilter(null) },
                            modifier = Modifier.testTag("saved_filter_all"),
                            label = { Text("Todas ($allTrackedCount)") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = activeFilter == ApplicationStatus.SAVED,
                            onClick = { onSelectFilter(ApplicationStatus.SAVED) },
                            modifier = Modifier.testTag("saved_filter_saved"),
                            label = { Text("Guardadas ($savedCount)") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = activeFilter == ApplicationStatus.APPLIED,
                            onClick = { onSelectFilter(ApplicationStatus.APPLIED) },
                            modifier = Modifier.testTag("saved_filter_applied"),
                            label = { Text("Postuladas ($appliedCount)") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = activeFilter == ApplicationStatus.SELECTED,
                            onClick = { onSelectFilter(ApplicationStatus.SELECTED) },
                            modifier = Modifier.testTag("saved_filter_selected"),
                            label = { Text("Seleccionadas ($selectedCount)") }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            if (opportunities.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 28.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_empty_saved),
                            contentDescription = "Caja PR vacía",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(190.dp)
                                .clip(RoundedCornerShape(24.dp))
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.empty_saved_title),
                            style = MaterialTheme.typography.headlineSmall,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.empty_saved_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onExploreClick,
                            modifier = Modifier.testTag("saved_explore_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Explorar oportunidades")
                        }
                    }
                }
            } else {
                items(opportunities, key = { it.id }) { item ->
                    OpportunityCard(
                        opportunity = item,
                        onClickCard = { onOpenDetail(item) },
                        onToggleSave = { onToggleSave(item) },
                        onOpenUrl = { onOpenUrl(item.formUrl) },
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusMetricCard(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
