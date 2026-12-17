package com.example.screenshotcleaner.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.screenshotcleaner.data.Screenshot
import com.example.screenshotcleaner.data.Settings
import com.example.screenshotcleaner.data.formatSize
import com.example.screenshotcleaner.data.formatTime
import com.example.screenshotcleaner.data.retentionLabel
import com.example.screenshotcleaner.data.screenshotsWord
import com.example.screenshotcleaner.ui.theme.Accent
import com.example.screenshotcleaner.ui.theme.Black
import com.example.screenshotcleaner.ui.theme.CardHigh
import com.example.screenshotcleaner.ui.theme.Danger
import com.example.screenshotcleaner.ui.theme.LocalGlassPhase
import com.example.screenshotcleaner.ui.theme.TextMuted
import com.example.screenshotcleaner.ui.theme.TextPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    settings: Settings,
    total: Int,
    candidates: List<Screenshot>,
    loading: Boolean,
    hasPermission: Boolean,
    onGrantPermission: () -> Unit,
    onDeleteNow: () -> Unit,
    onOpenList: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleAuto: (Boolean) -> Unit,
) {
    var confirm by remember { mutableStateOf(false) }
    val count = candidates.size

    Scaffold(
        containerColor = Black,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Очистка скриншотов", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Версия ${com.example.screenshotcleaner.BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Настройки")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Black),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(PaddingValues(horizontal = 20.dp, vertical = 8.dp)),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (!hasPermission) {
                Panel {
                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = Accent)
                    Text("Нужен доступ к изображениям", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Приложение читает только папку со скриншотами. Фото и видео не затрагиваются.",
                        color = TextMuted,
                    )
                    BigButton("Разрешить доступ", onClick = onGrantPermission)
                }
            }

            LiquidSpectrumLevel(
                count = count,
                total = total,
                loading = loading,
                retention = retentionLabel(settings),
                sizeLabel = formatSize(candidates.sumOf { it.size }),
            )

            BigButton(
                text = "Удалить сейчас",
                onClick = { confirm = true },
                icon = Icons.Outlined.DeleteOutline,
                container = Danger,
                enabled = count > 0,
            )
            BigOutlinedButton("Показать список", onClick = onOpenList, icon = Icons.Outlined.GridView)

            Panel {
                LabeledRow(
                    title = "Автоудаление",
                    subtitle = if (settings.autoDelete) {
                        "Каждый день в ${formatTime(settings.hour, settings.minute)}"
                    } else {
                        "Выключено"
                    },
                ) {
                    GlassSwitch(
                        checked = settings.autoDelete,
                        onCheckedChange = onToggleAuto,
                    )
                }
            }

            Text(
                "Удаляются только изображения из папки «Screenshots». Фото, видео и другие файлы остаются на месте.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
            )
        }
    }

    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            containerColor = CardHigh,
            title = { Text("Удалить $count ${screenshotsWord(count)}?") },
            text = { Text("Скриншоты будут удалены без возможности восстановления. Исключённые останутся.") },
            confirmButton = {
                TextButton(onClick = { confirm = false; onDeleteNow() }) { Text("Удалить", color = Danger) }
            },
            dismissButton = { TextButton(onClick = { confirm = false }) { Text("Отмена") } },
        )
    }
}

@Composable
private fun LiquidSpectrumLevel(
    count: Int,
    total: Int,
    loading: Boolean,
    retention: String,
    sizeLabel: String,
) {
    val phase by LocalGlassPhase.current
    // The visual scale tops out at 1,000 items; the actual candidate count remains unlimited.
    val fraction = (count / 1000f).coerceIn(0f, 1f)
    val shape = RoundedCornerShape(32.dp)
    val digitSize = when {
        count >= 100_000 -> 46.sp
        count >= 10_000 -> 56.sp
        count >= 1_000 -> 66.sp
        else -> 78.sp
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(224.dp)
            .clip(shape)
            .background(Color(0xFF080A10)),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val radius = 32.dp.toPx()
            val tile = Path().apply {
                addRoundRect(
                    androidx.compose.ui.geometry.RoundRect(
                        0f, 0f, size.width, size.height,
                        androidx.compose.ui.geometry.CornerRadius(radius),
                    ),
                )
            }
            clipPath(tile) {
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF303B4B), Color(0xFF111722),
                            Color(0xFF080B12), Color(0xFF17111F),
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, size.height),
                    ),
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x6658BFFF), Color(0x001A8CFF)),
                        center = Offset(size.width * 0.18f, size.height * 0.12f),
                        radius = size.width * 0.8f,
                    ),
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x55D16BFF), Color.Transparent),
                        center = Offset(size.width * 0.92f, size.height * 0.72f),
                        radius = size.width * 0.72f,
                    ),
                )

                // The colored liquid rises with the real number of candidates.
                val fillTop = size.height * (1f - fraction)
                if (fraction > 0f) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            0f to Color(0xE62ADFFF),
                            0.28f to Color(0xD36C79FF),
                            0.58f to Color(0xD5D65BFF),
                            0.82f to Color(0xD9FF65B7),
                            1f to Color(0xE8FFB65C),
                            startY = fillTop,
                            endY = size.height,
                        ),
                        topLeft = Offset(0f, fillTop),
                        size = androidx.compose.ui.geometry.Size(size.width, size.height - fillTop),
                    )
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(Color(0x99FFFFFF), Color(0x22FFFFFF), Color.Transparent),
                            startY = fillTop - 8.dp.toPx(),
                            endY = fillTop + 30.dp.toPx(),
                        ),
                        topLeft = Offset(0f, (fillTop - 8.dp.toPx()).coerceAtLeast(0f)),
                        size = androidx.compose.ui.geometry.Size(
                            size.width,
                            (size.height - fillTop).coerceAtMost(38.dp.toPx()),
                        ),
                    )
                    drawLine(
                        brush = Brush.horizontalGradient(
                            listOf(Color.Transparent, Color(0xDDFFFFFF), Color(0x66FFFFFF), Color.Transparent),
                        ),
                        start = Offset(size.width * 0.08f, fillTop),
                        end = Offset(size.width * 0.92f, fillTop),
                        strokeWidth = 2.dp.toPx(),
                    )
                }

                // A broad prismatic refraction band, with a subtle tilt.
                val tilt = (phase - 0.5f) * 0.28f
                val bandY = (size.height * 0.63f).coerceIn(28.dp.toPx(), size.height - 28.dp.toPx())
                val bandStart = Offset(-size.width * 0.12f, bandY - size.height * tilt)
                val bandEnd = Offset(size.width * 1.12f, bandY + size.height * tilt)
                val spectrum = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFF536D), Color(0xFFFFB64A), Color(0xFFFFFF83),
                        Color(0xFF5CFFB5), Color(0xFF52DFFF), Color(0xFF7887FF),
                        Color(0xFFE17BFF),
                    ),
                    start = bandStart,
                    end = bandEnd,
                )
                drawLine(spectrum, bandStart, bandEnd, strokeWidth = 30.dp.toPx())
                drawLine(Color(0x66FFFFFF), bandStart, bandEnd, strokeWidth = 1.dp.toPx())

                // Optical lens reflections and polished glass edges.
                drawOval(
                    brush = Brush.linearGradient(
                        listOf(Color(0x66FFFFFF), Color(0x12FFFFFF), Color.Transparent),
                        start = Offset(size.width * 0.12f, 0f),
                        end = Offset(size.width * 0.8f, size.height * 0.42f),
                    ),
                    topLeft = Offset(size.width * 0.04f, -size.height * 0.28f),
                    size = androidx.compose.ui.geometry.Size(size.width * 0.94f, size.height * 0.62f),
                )
                drawLine(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xAAFFFFFF), Color(0x18FFFFFF), Color.Transparent),
                    ),
                    start = Offset(2.dp.toPx(), 28.dp.toPx()),
                    end = Offset(2.dp.toPx(), size.height - 28.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                )
                drawLine(
                    brush = Brush.verticalGradient(
                        listOf(Color(0x44FFFFFF), Color(0x0099CCFF), Color(0x66FFFFFF)),
                    ),
                    start = Offset(size.width - 2.dp.toPx(), 30.dp.toPx()),
                    end = Offset(size.width - 2.dp.toPx(), size.height - 30.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                )
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0x33FFFFFF), Color.Transparent, Color(0x44000000)),
                    ),
                )
                drawRoundRect(
                    color = Color(0x99FFFFFF),
                    style = Stroke(width = 1.dp.toPx()),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius),
                )
                drawRoundRect(
                    color = Color(0x3324BFFF),
                    topLeft = Offset(3.dp.toPx(), 3.dp.toPx()),
                    size = androidx.compose.ui.geometry.Size(size.width - 6.dp.toPx(), size.height - 6.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx()),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius - 2.dp.toPx()),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "ГОТОВО К УДАЛЕНИЮ",
                    color = Color(0xFFE7F2FF),
                    style = MaterialTheme.typography.labelMedium,
                    letterSpacing = 1.6.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                Text(
                    if (loading) "СКАНИРОВАНИЕ" else "LIVE",
                    color = Color(0xFFB9C9DB),
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 1.sp,
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    count.toString(),
                    color = Color(0xFFF7FBFF),
                    fontSize = digitSize,
                    lineHeight = (digitSize.value + 4).sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-4).sp,
                    style = MaterialTheme.typography.displayLarge.copy(
                        shadow = Shadow(
                            color = Color(0xCC050812),
                            offset = Offset(0f, 5.dp.toPx()),
                            blurRadius = 18.dp.toPx(),
                        ),
                    ),
                    modifier = Modifier.graphicsLayer {
                        rotationZ = -3.5f
                        shadowElevation = 12.dp.toPx()
                        shape = RoundedCornerShape(18.dp)
                        clip = false
                    },
                )
                Text(
                    "\${screenshotsWord(count)} можно удалить",
                    color = Color(0xFFE5EDF8),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.2.sp,
                )
            }

            Text(
                "$total найдено всего · $retention · $sizeLabel",
                color = Color(0xFFB7C4D5),
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 0.15.sp,
            )
        }

        // A faint moving specular streak crosses the numerals like a curved lens.
        Canvas(Modifier.fillMaxSize()) {
            val streakX = size.width * (0.28f + phase * 0.34f)
            drawLine(
                brush = Brush.linearGradient(
                    listOf(Color.Transparent, Color(0x44FFFFFF), Color(0x88FFFFFF), Color(0x22FFFFFF), Color.Transparent),
                    start = Offset(streakX - 54.dp.toPx(), size.height * 0.26f),
                    end = Offset(streakX + 54.dp.toPx(), size.height * 0.78f),
                ),
                start = Offset(streakX - 54.dp.toPx(), size.height * 0.26f),
                end = Offset(streakX + 54.dp.toPx(), size.height * 0.78f),
                strokeWidth = 3.dp.toPx(),
            )
        }
    }
}

