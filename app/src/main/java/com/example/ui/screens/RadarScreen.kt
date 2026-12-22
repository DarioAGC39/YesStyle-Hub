package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GroundedWebSource
import com.example.data.MinedFormsBundle
import com.example.data.ProductCategory
import com.example.data.RadarScanState
import com.example.data.ScanLogEntity
import com.example.data.SocialChannel
import com.example.ui.DirectSyncUiState
import com.example.util.formatRelativeScanTime

private val REGION_OPTIONS = listOf("Global", "LATAM", "US / Canadá", "Europa / UK")
private val SYNC_INTERVAL_OPTIONS = listOf(
    12L to "Cada 12 h",
    24L to "Diaria (24 h)",
    168L to "Semanal"
)

private data class QuickSocialShortcut(
    val title: String,
    val subtitle: String,
    val url: String
)

private val SOCIAL_SHORTCUTS = listOf(
    QuickSocialShortcut(
        title = "Instagram #kbeautypr",
        subtitle = "Reels, posts y cuentas que comparten formularios PR",
        url = "https://www.instagram.com/explore/tags/kbeautypr/"
    ),
    QuickSocialShortcut(
        title = "Instagram #yesstylecollab",
        subtitle = "Convocatorias y reseñas patrocinadas de YesStyle",
        url = "https://www.instagram.com/explore/tags/yesstylecollab/"
    ),
    QuickSocialShortcut(
        title = "Instagram @yesstyleinfluencers",
        subtitle = "Historias y campañas oficiales de YesStyle",
        url = "https://www.instagram.com/yesstyleinfluencers/"
    ),
    QuickSocialShortcut(
        title = "TikTok #kbeautypr",
        subtitle = "Videos con enlaces de aplicación en la biografía",
        url = "https://www.tiktok.com/tag/kbeautypr"
    ),
    QuickSocialShortcut(
        title = "Buscar Google Forms en Linktree/IG",
        subtitle = "Consulta web en vivo filtrada a formularios abiertos",
        url = "https://www.google.com/search?q=site:linktr.ee+OR+site:beacons.ai+%22kbeauty%22+%22PR%22+form"
    )
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RadarScreen(
    radarState: RadarScanState,
    directSyncState: DirectSyncUiState,
    minedBundle: MinedFormsBundle?,
    scanLogs: List<ScanLogEntity>,
    onStartScan: (ProductCategory, String, Boolean, Set<SocialChannel>) -> Unit,
    onRunDirectSync: () -> Unit,
    onToggleAutoSync: (Boolean) -> Unit,
    onSelectSyncInterval: (Long) -> Unit,
    onResyncMined: () -> Unit,
    onOpenWidgetStudio: () -> Unit,
    onOpenUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var focusCategory by remember { mutableStateOf(ProductCategory.ALL) }
    var selectedRegion by remember { mutableStateOf("Global") }
    var prioritizeForms by remember { mutableStateOf(true) }
    var selectedChannels by remember { mutableStateOf(SocialChannel.entries.toSet()) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_radar_scan),
                        contentDescription = "Radar de búsqueda automatizada K-Beauty",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.2f),
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(18.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TravelExplore,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "BÚSQUEDA WEB EN TIEMPO REAL",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.radar_title),
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.radar_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                val settings = directSyncState.settings
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = "Actualización automática gratuita",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Auto-actualización gratuita (en tu móvil)",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }

                        Text(
                            text = if (settings.lastSyncMillis > 0L) {
                                "Última revisión: ${formatRelativeScanTime(settings.lastSyncMillis)} · ${settings.lastSyncHubsOk} hubs · ${settings.lastSyncNewCount} nuevos · ${settings.lastSyncClosedSkipped} cerrados omitidos."
                            } else if (minedBundle != null) {
                                "Base inicial lista: ${minedBundle.totalForms} formularios activos (${minedBundle.googleFormsCount} Google Forms) de ${minedBundle.uniqueBrandsCount} marcas. Se actualiza directo desde tu móvil sin servidores ni costos."
                            } else {
                                "Revisa los 12 hubs oficiales de YesStyle y marcas K-Beauty directo desde tu móvil, sin pagar servidores ni claves de API."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.92f)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Actualización automática",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "Busca formularios nuevos al abrir la app y en segundo plano con internet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = settings.autoSyncEnabled,
                                onCheckedChange = onToggleAutoSync,
                                modifier = Modifier.testTag("auto_sync_switch")
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Frecuencia en segundo plano",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                SYNC_INTERVAL_OPTIONS.forEach { (hours, label) ->
                                    FilterChip(
                                        selected = settings.intervalHours == hours,
                                        onClick = { onSelectSyncInterval(hours) },
                                        enabled = settings.autoSyncEnabled,
                                        modifier = Modifier.testTag("sync_interval_${hours}h"),
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = onRunDirectSync,
                            enabled = !directSyncState.isSyncing,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("run_direct_free_sync_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            if (directSyncState.isSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = directSyncState.progressMessage.ifBlank { "Actualizando…" },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Sync,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Actualizar formularios ahora ($0)")
                            }
                        }

                        OutlinedButton(
                            onClick = onOpenWidgetStudio,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("radar_open_widget_studio_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Widgets,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Widget animado y alertas de Yuri")
                        }

                        if (minedBundle != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Base local: ${minedBundle.totalForms} forms · ${minedBundle.googleFormsCount} Google",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                )
                                TextButton(
                                    onClick = onResyncMined,
                                    modifier = Modifier.testTag("resync_mined_forms_button")
                                ) {
                                    Text("Re-sincronizar base")
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Configuración del escaneo",
                            style = MaterialTheme.typography.titleMedium
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Categoría objetivo",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                ProductCategory.entries.forEach { cat ->
                                    FilterChip(
                                        selected = focusCategory == cat,
                                        onClick = { focusCategory = cat },
                                        modifier = Modifier.testTag("radar_cat_${cat.name.lowercase()}"),
                                        label = { Text(cat.label) }
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Región de envío",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                REGION_OPTIONS.forEach { reg ->
                                    FilterChip(
                                        selected = selectedRegion == reg,
                                        onClick = { selectedRegion = reg },
                                        modifier = Modifier.testTag("radar_region_${reg.lowercase().replace(" ", "_")}"),
                                        label = { Text(reg) }
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Redes y fuentes a rastrear",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                SocialChannel.entries.forEach { channel ->
                                    val isSelected = channel in selectedChannels
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            selectedChannels = if (isSelected && selectedChannels.size > 1) {
                                                selectedChannels - channel
                                            } else {
                                                selectedChannels + channel
                                            }
                                        },
                                        modifier = Modifier.testTag("radar_channel_${channel.name.lowercase()}"),
                                        label = { Text(channel.label) }
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Priorizar Google Forms y Linktrees",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                                Text(
                                    text = "Enfoca el radar en docs.google.com/forms, forms.gle, Instagram y bio-links PR.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Switch(
                                checked = prioritizeForms,
                                onCheckedChange = { prioritizeForms = it },
                                modifier = Modifier.testTag("radar_prioritize_forms_switch")
                            )
                        }

                        Button(
                            onClick = {
                                onStartScan(focusCategory, selectedRegion, prioritizeForms, selectedChannels)
                            },
                            enabled = radarState !is RadarScanState.Running,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("run_deep_radar_button"),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            if (radarState is RadarScanState.Running) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(radarState.stepMessage, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.action_run_scan))
                            }
                        }
                    }
                }
            }

            when (radarState) {
                is RadarScanState.Error -> {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = "Error",
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Column {
                                    Text(
                                        text = "Error al ejecutar el radar",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    Text(
                                        text = radarState.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                is RadarScanState.Success -> {
                    val res = radarState.result
                    item {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f)
                            ),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary
                                    )
                                    Text(
                                        text = "Escaneo completado · ${radarState.insertedCount} nuevas guardadas",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }

                                Text(
                                    text = res.summaryText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                if (res.webSearchQueries.isNotEmpty()) {
                                    Text(
                                        text = "Consultas ejecutadas en Google: ${res.webSearchQueries.joinToString(" · ")}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (res.groundedSources.isNotEmpty()) {
                                    Text(
                                        text = "Fuentes web verificadas (${res.groundedSources.size}):",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    res.groundedSources.take(8).forEach { src ->
                                        GroundedSourceRow(
                                            source = src,
                                            onClick = { onOpenUrl(src.uri) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                else -> Unit
            }

            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Explorar directo en Instagram y TikTok",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Abre hashtags y perfiles en vivo. Cuando encuentres un formulario en stories, bios o canales de difusión, pégalo en el botón «Agregar» para analizarlo con IA.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        SOCIAL_SHORTCUTS.forEach { shortcut ->
                            GroundedSourceRow(
                                source = GroundedWebSource(
                                    title = shortcut.title,
                                    uri = shortcut.subtitle
                                ),
                                onClick = { onOpenUrl(shortcut.url) }
                            )
                        }
                    }
                }
            }

            if (scanLogs.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Historial de búsquedas recientes",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
                items(scanLogs, key = { it.id }) { log ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = log.querySummary,
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = formatRelativeScanTime(log.timestampMillis),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = log.summaryText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${log.foundCount} oportunidades detectadas",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(88.dp)) }
        }
    }
}

@Composable
private fun GroundedSourceRow(
    source: GroundedWebSource,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Language,
                contentDescription = "Fuente web",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = source.title,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = source.uri,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                contentDescription = "Abrir fuente",
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
