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
    // The visual scale tops out at 1,000 items; the actual candidate count remains unlimited.\n    val percent = (count / 1000f * 100f).toInt().coerceIn(0, 100)
    val fraction = (count / 1000f).coerceIn(0f, 1f)
    val shape = RoundedCornerShape(30.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(204.dp)
            .clip(shape)
            .background(Color(0xFF0B0B0E)),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val radius = 30.dp.toPx()
            val tile = Path().apply {
                addRoundRect(androidx.compose.ui.geometry.RoundRect(0f, 0f, size.width, size.height, androidx.compose.ui.geometry.CornerRadius(radius)))
            }
            clipPath(tile) {
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF20232B), Color(0xFF08090D), Color(0xFF050507)),
                    ),
                )
                val fillTop = size.height * (1f - fraction)
                if (fraction > 0f) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            0f to Color(0xCC20D9FF),
                            0.34f to Color(0xAA7A55FF),
                            0.68f to Color(0xAAFF4FB8),
                            1f to Color(0xCCFFB34F),
                            startY = fillTop,
                            endY = size.height,
                        ),
                        topLeft = androidx.compose.ui.geometry.Offset(0f, fillTop),
                        size = androidx.compose.ui.geometry.Size(size.width, size.height - fillTop),
                    )
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(Color(0x44FFFFFF), Color.Transparent),
                            startY = fillTop,
                            endY = (fillTop + 28.dp.toPx()).coerceAtMost(size.height),
                        ),
                        topLeft = androidx.compose.ui.geometry.Offset(0f, fillTop),
                        size = androidx.compose.ui.geometry.Size(size.width, (size.height - fillTop).coerceAtMost(28.dp.toPx())),
                    )
                }

                // Радужная полоса уровня наклоняется вслед за датчиком наклона телефона.
                val tilt = (phase - 0.5f) * 0.42f
                val bandY = (size.height * 0.57f).coerceIn(24.dp.toPx(), size.height - 24.dp.toPx())
                val start = androidx.compose.ui.geometry.Offset(-size.width * 0.08f, bandY - size.height * tilt)
                val end = androidx.compose.ui.geometry.Offset(size.width * 1.08f, bandY + size.height * tilt)
                val spectrum = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFF4B5C), Color(0xFFFFA43A), Color(0xFFFFFF55),
                        Color(0xFF4DFF9A), Color(0xFF42D9FF), Color(0xFF6875FF),
                        Color(0xFFCE65FF),
                    ),
                    start = start,
                    end = end,
                )
                drawLine(spectrum, start, end, strokeWidth = 22.dp.toPx())
                drawLine(Color(0x99FFFFFF), start, end, strokeWidth = 1.4.dp.toPx())
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0x55FFFFFF), Color(0x05FFFFFF), Color(0x33000000)),
                    ),
                )
                drawRoundRect(
                    color = Color(0x77FFFFFF),
                    style = Stroke(width = 1.dp.toPx()),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius),
                )
            }
        }

        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 17.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "LIQUID SPECTRUM LEVEL",
                    color = Color(0xFFD8E5F5),
                    style = MaterialTheme.typography.labelMedium,
                    letterSpacing = 1.4.sp,
                )
                androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                Text(
                    if (loading) "СКАНИРОВАНИЕ" else "LIVE",
                    color = Color(0xFFB7C7D9),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    Text(
                        "$percent%",
                        color = TextPrimary,
                        fontSize = 58.sp,
                        lineHeight = 62.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-3).sp,
                        modifier = Modifier.graphicsLayer { rotationZ = -7f },
                    )
                    Text(
                        "$count ${screenshotsWord(count)} · из $total",
                        color = Color(0xFFE0E7F0),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        "$retention · $sizeLabel",
                        color = Color(0xFF9EADBE),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
                Text(
                    "1000",
                    color = Color(0x77FFFFFF),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.align(Alignment.Bottom),
                )
            }
        }
    }
}
