package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.widget.WidgetTheme
import kotlinx.coroutines.delay

@Composable
fun AnimatedYuriMascot(
    poseIndex: Int,
    pokeTrigger: Int,
    sizeDp: Int = 88,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "yuri_idle")
    val bobY by infinite.animateFloat(
        initialValue = -3.5f,
        targetValue = 3.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bob_y"
    )
    val tilt by infinite.animateFloat(
        initialValue = -2.2f,
        targetValue = 2.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tilt"
    )
    val sparkleScale by infinite.animateFloat(
        initialValue = 0.78f,
        targetValue = 1.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sparkle_scale"
    )
    val sparkleAlpha by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sparkle_alpha"
    )

    var bouncing by remember { mutableStateOf(false) }
    LaunchedEffect(pokeTrigger) {
        if (pokeTrigger > 0) {
            bouncing = true
            delay(210)
            bouncing = false
        }
    }
    val bounceScale by animateFloatAsState(
        targetValue = if (bouncing) 1.16f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "poke_bounce"
    )

    val drawableRes = when (poseIndex % 3) {
        0 -> R.drawable.img_mascot_excited
        1 -> R.drawable.img_mascot_celebrate
        else -> R.drawable.img_mascot_calm
    }

    Box(
        modifier = modifier.size(sizeDp.dp),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = drawableRes,
            transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(200)) },
            label = "mascot_pose"
        ) { resId ->
            Image(
                painter = painterResource(id = resId),
                contentDescription = "Yuri, tu compañera animada de YesStyle Hub",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(sizeDp.dp)
                    .graphicsLayer {
                        translationY = bobY.dp.toPx()
                        rotationZ = if (bouncing) 7f else tilt
                        scaleX = bounceScale
                        scaleY = bounceScale
                    }
            )
        }

        // Cute twinkling floating sparkle
        Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = null,
            tint = Color(0xFFFFB800),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-2).dp, y = 2.dp)
                .size(18.dp)
                .scale(sparkleScale)
                .alpha(sparkleAlpha)
        )

        // Heart pop on poke
        if (bouncing) {
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = null,
                tint = Color(0xFFE2587D),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset(x = 2.dp, y = (-2).dp)
                    .size(18.dp)
                    .scale(1.15f)
            )
        }
    }
}

@Composable
fun MascotCompanionCard(
    widgetTheme: WidgetTheme,
    title: String = "Yuri · Tu amiga PR",
    message: String,
    badgeText: String,
    unseenNewCount: Int,
    notificationsEnabled: Boolean,
    pokeCount: Int,
    onPokeMascot: () -> Unit,
    onOpenStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    var localPose by remember { mutableIntStateOf(0) }
    val poseIndex = when {
        unseenNewCount > 0 && localPose == 0 -> 0
        else -> (localPose + pokeCount) % 3
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(3600)
            localPose = (localPose + 1) % 3
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.2.dp, widgetTheme.borderCompose),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(widgetTheme.gradientStart, widgetTheme.gradientEnd)
                    )
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onPokeMascot
                    )
                    .testTag("mascot_companion_poke")
            ) {
                AnimatedYuriMascot(
                    poseIndex = poseIndex,
                    pokeTrigger = pokeCount,
                    sizeDp = 82
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = widgetTheme.titleCompose,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        color = widgetTheme.accentCompose,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, widgetTheme.borderCompose.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFF2B1C20),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = onOpenStudio,
                        color = widgetTheme.accentCompose,
                        contentColor = Color.White,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.testTag("open_widget_studio_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Widgets,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Widget y alertas",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    Surface(
                        onClick = onPokeMascot,
                        color = Color.White.copy(alpha = 0.92f),
                        contentColor = widgetTheme.titleCompose,
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, widgetTheme.borderCompose),
                        modifier = Modifier.testTag("mascot_say_hi_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (notificationsEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = widgetTheme.accentCompose,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Saludar",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                        }
                    }
                }
            }
        }
    }
}
