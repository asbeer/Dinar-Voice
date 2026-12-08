package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R

@Composable
fun SoundboxHeroCard(
    isListening: Boolean,
    isSpeaking: Boolean,
    hasSmsPermission: Boolean,
    todayTotalFormatted: String,
    todayCount: Int,
    filteredCount: Int,
    onToggleListening: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isSpeaking) 1.32f else 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isSpeaking) 550 else 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val active = isListening && hasSmsPermission
    val statusText = when {
        !hasSmsPermission -> stringResource(R.string.monitor_status_permission_needed)
        isSpeaking -> "Speaking Received Amount…"
        isListening -> stringResource(R.string.monitor_status_active)
        else -> stringResource(R.string.monitor_status_paused)
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF2B0912))
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_soundbox_banner),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .alpha(0.55f)
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xCC5A0B1B),
                                Color(0xEE18080D)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (active) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .scale(pulseScale)
                                        .clip(CircleShape)
                                        .background(Color(0x40F5C34C))
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = if (active) Color(0xFFF5C34C) else Color(0x33FFFFFF),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (active) {
                                            Icons.AutoMirrored.Rounded.VolumeUp
                                        } else {
                                            Icons.AutoMirrored.Rounded.VolumeOff
                                        },
                                        contentDescription = statusText,
                                        tint = if (active) Color(0xFF2D1D00) else Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }

                        Column {
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Bahrain Credits Only • Auto-Filtered",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFEBD7DA)
                            )
                        }
                    }

                    Switch(
                        checked = isListening,
                        onCheckedChange = onToggleListening,
                        modifier = Modifier.testTag("listening_toggle"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF2D1D00),
                            checkedTrackColor = Color(0xFFF5C34C),
                            uncheckedThumbColor = Color(0xFFE0D4D6),
                            uncheckedTrackColor = Color(0x44FFFFFF)
                        )
                    )
                }

                // Today's Received Credits Totals
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0x28FFFFFF),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.monitor_today_total_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFFF7DCE0)
                        )
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = todayTotalFormatted,
                                style = MaterialTheme.typography.displayMedium,
                                color = Color(0xFFF5C34C)
                            )
                            Text(
                                text = "BHD",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFFF5C34C),
                                modifier = Modifier.padding(bottom = 5.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFF0A6C5C)
                            ) {
                                Text(
                                    text = "$todayCount Received Today",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = Color(0xFFD9C5C8),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "$filteredCount Debits/OTPs Ignored",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFD9C5C8)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
