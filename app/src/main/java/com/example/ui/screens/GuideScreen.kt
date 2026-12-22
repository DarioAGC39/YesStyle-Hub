package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GppMaybe
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.ui.UpdateUiState

private const val PITCH_TEMPLATE_EN = """Hi [Brand] team!
I'm [Your Name], a K-beauty & skincare content creator based in [Country].
I regularly share honest reviews, texture shots, and routines featuring brands on YesStyle.
• TikTok / IG: @[yourhandle] ([followers] followers, [engagement]% engagement)
• Media kit / Portfolio: [link]
I'd love to be considered for your upcoming PR list or gifted review campaign!"""

private const val PITCH_TEMPLATE_ES = """¡Hola equipo de [Marca]!
Soy [Tu Nombre], creador/a de contenido de skincare y K-Beauty desde [País].
Comparto reseñas honestas, texturas y rutinas de productos disponibles en YesStyle.
• TikTok / IG: @[tuusuario] ([seguidores] seguidores)
• Portafolio / Media kit: [enlace]
Me encantaría postularme a su próxima lista PR o campaña de reseñas."""

@Composable
fun GuideScreen(
    githubRepo: String,
    updateUiState: UpdateUiState,
    onCopyTemplate: (String, String) -> Unit,
    onShareApp: () -> Unit,
    onSaveGithubRepo: (String) -> Unit,
    onCheckForUpdate: () -> Unit,
    modifier: Modifier = Modifier
) {
    var repoDraft by remember(githubRepo) { mutableStateOf(githubRepo) }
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
                Text(
                    text = "Guía de verificación y PR",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Cómo funcionan realmente los formularios de YesStyle, cómo evitar estafas y plantillas listas para copiar.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Comparte YesStyle Hub con amigas",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Envía la app (APK o enlace) por WhatsApp, Bluetooth, Quick Share o cualquier otra opción disponible en tu móvil.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f)
                        )
                        Button(
                            onClick = onShareApp,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("guide_share_app_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Compartir app ahora")
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text(
                                    text = "Actualizaciones automáticas ($0 · GitHub)",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Versión instalada: v${BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Text(
                            text = "Conecta tu repositorio público de GitHub. Cuando publiques un nuevo Release con el APK (ej. v1.1), Yuri avisará a todos los usuarios con un botón «Actualizar».",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        OutlinedTextField(
                            value = repoDraft,
                            onValueChange = { repoDraft = it },
                            label = { Text("Repositorio GitHub (público)") },
                            placeholder = { Text("usuario/yesstyle-hub") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("github_repo_input")
                        )

                        if (updateUiState.statusMessage.isNotBlank()) {
                            Text(
                                text = updateUiState.statusMessage,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onSaveGithubRepo(repoDraft) },
                                enabled = !updateUiState.isChecking,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("save_github_repo_button")
                            ) {
                                Text("Guardar")
                            }
                            OutlinedButton(
                                onClick = onCheckForUpdate,
                                enabled = !updateUiState.isChecking,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height(48.dp)
                                    .testTag("check_app_update_button")
                            ) {
                                if (updateUiState.isChecking) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Revisando…")
                                } else {
                                    Text("Buscar actualización")
                                }
                            }
                        }
                    }
                }
            }

            item {
                GuideCard(
                    icon = Icons.Rounded.VerifiedUser,
                    title = "¿YesStyle usa Google Forms?",
                    tint = MaterialTheme.colorScheme.tertiary,
                    bullets = listOf(
                        "YesStyle NO suele usar Google Forms públicos para su programa general: gestiona productos gratis y Brand Invitations dentro de yesstyle.com/influencers.",
                        "Quienes SÍ usan Google Forms, Typeform o Shopify Collabs son las marcas coreanas asociadas (Mixsoon, Haruharu Wonder, Skinfood, Purito, etc.) y perfiles recopiladores en Instagram y TikTok.",
                        "En Instagram revisa historias destacadas, enlaces en bio (Linktree/Beacons) y canales de difusión usando #kbeautypr o #yesstylecollab; luego pega el enlace en «Agregar» para extraer fecha y categoría."
                    )
                )
            }

            item {
                GuideCard(
                    icon = Icons.Rounded.GppMaybe,
                    title = "Señales de estafa (rechaza de inmediato)",
                    tint = MaterialTheme.colorScheme.error,
                    bullets = listOf(
                        "Te piden pagar tarifa de envío, aduanas o impuestos para recibir un producto supuestamente gratis.",
                        "Solicitan contraseñas, códigos de verificación, tarjeta bancaria o fotos de documentos de identidad.",
                        "Correos que imitan a YesStyle desde Gmail o dominios raros que no terminan en @yesstyle.com o dominio oficial de la marca."
                    )
                )
            }

            item {
                GuideCard(
                    icon = Icons.Rounded.TipsAndUpdates,
                    title = "Checklist antes de llenar un formulario",
                    tint = MaterialTheme.colorScheme.primary,
                    bullets = listOf(
                        "Ten listo tu perfil público enfocado en skincare, maquillaje o moda (muchas marcas aceptan desde 500–1K seguidores).",
                        "Guarda en notas tus estadísticas: país principal de audiencia, tasa de interacción y 2 videos recientes de reseñas.",
                        "Revisa el país de envío y la fecha límite de publicación de la reseña para mantener buena reputación."
                    )
                )
            }

            item {
                TemplateCard(
                    title = "Plantilla de pitch en inglés (recomendada)",
                    body = PITCH_TEMPLATE_EN,
                    onCopy = { onCopyTemplate("Plantilla EN", PITCH_TEMPLATE_EN) },
                    testTag = "copy_template_en_button"
                )
            }

            item {
                TemplateCard(
                    title = "Plantilla de pitch en español",
                    body = PITCH_TEMPLATE_ES,
                    onCopy = { onCopyTemplate("Plantilla ES", PITCH_TEMPLATE_ES) },
                    testTag = "copy_template_es_button"
                )
            }

            item { Spacer(modifier = Modifier.height(88.dp)) }
        }
    }
}

@Composable
private fun GuideCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    tint: androidx.compose.ui.graphics.Color,
    bullets: List<String>
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
                Text(text = title, style = MaterialTheme.typography.titleMedium)
            }
            bullets.forEach { line ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircleOutline,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(16.dp)
                    )
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun TemplateCard(
    title: String,
    body: String,
    onCopy: () -> Unit,
    testTag: String
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(12.dp)
                )
            }
            FilledTonalButton(
                onClick = onCopy,
                modifier = Modifier.testTag(testTag),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Copiar plantilla")
            }
        }
    }
}
