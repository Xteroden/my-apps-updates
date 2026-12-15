package com.example.screenshotcleaner.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.screenshotcleaner.ui.theme.LiquidPalette
import com.example.screenshotcleaner.ui.theme.LocalGlassPhase
import com.example.screenshotcleaner.ui.theme.palette
import com.example.screenshotcleaner.ui.theme.Black
import com.example.screenshotcleaner.ui.theme.Card
import com.example.screenshotcleaner.ui.theme.Line
import com.example.screenshotcleaner.ui.theme.TextMuted
import com.example.screenshotcleaner.ui.theme.TextPrimary

@Composable
fun BigButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    container: Color = MaterialTheme.colorScheme.primary,
    content: Color = Black,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().heightIn(min = 64.dp),
        shape = RoundedCornerShape(20.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = content,
            disabledContainerColor = Card,
            disabledContentColor = TextMuted,
        ),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun BigOutlinedButton(text: String, onClick: () -> Unit, icon: ImageVector? = null, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().heightIn(min = 64.dp),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, Line),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun LiquidHeroPanel(content: @Composable ColumnScope.() -> Unit) {
    val phaseState = LocalGlassPhase.current
    val phase by phaseState
    val shape = RoundedCornerShape(34.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF242429),
                        Color(0xFF101013),
                        Color(0xFF070708),
                        Color(0xFF19191E),
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(900f, 1200f),
                ),
            )
            .border(BorderStroke(1.dp, LiquidPalette.GlassBorder), shape)
            .drawBehind {
                val centerX = size.width * (0.18f + phase * 0.62f)
                val centerY = size.height * (0.08f + (1f - phase) * 0.18f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x44FFFFFF), Color(0x14A8C8FF), Color.Transparent),
                        center = Offset(centerX, centerY),
                        radius = size.maxDimension * 0.9f,
                    ),
                    radius = size.maxDimension * 0.9f,
                    center = Offset(centerX, centerY),
                )
                drawCircle(
                    color = Color(0x12FFFFFF),
                    radius = size.width * 0.34f,
                    center = Offset(size.width * (0.82f - phase * 0.18f), size.height * 0.78f),
                )
                val band = size.width * 0.5f
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0x18FFFFFF),
                            Color(0x36FFFFFF),
                            Color(0x12FFFFFF),
                            Color.Transparent,
                        ),
                        start = Offset(size.width * phase - band, 0f),
                        end = Offset(size.width * phase + band, size.height),
                    ),
                )
            }
            .padding(24.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(13.dp), content = content)
    }
}

@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val p = palette
    if (p.liquidGlass) {
        val shape = RoundedCornerShape(28.dp)
        val phaseState = LocalGlassPhase.current
        val phase by phaseState
        Box(
            modifier = modifier
                .fillMaxWidth()
                .clip(shape)
                .background(LiquidPalette.Card)
                .border(BorderStroke(1.dp, LiquidPalette.GlassBorder), shape)
                .background(LiquidPalette.GlassShine)
                .drawBehind {
                    val band = size.width * 0.42f
                    val x = size.width * (phase * 1.35f - 0.2f)
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color(0x18FFFFFF),
                                Color(0x40FFFFFF),
                                Color(0x18FFFFFF),
                                Color.Transparent,
                            ),
                            start = Offset(x - band, 0f),
                            end = Offset(x + band, size.height),
                        ),
                    )
                }
                .padding(20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
        }
    } else {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(Card)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.bodyMedium,
        color = TextMuted,
        modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 4.dp),
    )
}

@Composable
fun LabeledRow(title: String, subtitle: String?, trailing: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextMuted)
            }
        }
        trailing()
    }
}
