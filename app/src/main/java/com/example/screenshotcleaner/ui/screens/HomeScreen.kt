package com.example.screenshotcleaner.ui.screens

import android.graphics.RuntimeShader
import android.os.Build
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
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asComposeRenderEffect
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
    val lensShader = remember {
        if (Build.VERSION.SDK_INT >= 33) RuntimeShader(LENS_REFRACTION_SHADER) else null
    }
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
            .background(Color(0xFF080A10))
            .graphicsLayer {
                if (Build.VERSION.SDK_INT >= 33 && lensShader != null) {
                    lensShader.setFloatUniform("resolution", size.width, size.height)
                    lensShader.setFloatUniform("phase", phase)
                    renderEffect = android.graphics.RenderEffect
                        .createRuntimeShaderEffect(lensShader, "content")
                        .asComposeRenderEffect()
                }
            },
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

                // Two floating optical bubbles inspired by the iOS Level instrument.
                // Keep the left side quiet so the large count remains the primary element.
                val bubbleX = size.width * 0.79f
                val bubbleY = size.height * 0.50f
                val bubbleRadius = size.height * 0.235f
                listOf(
                    Offset(bubbleX - bubbleRadius * 0.66f, bubbleY),
                    Offset(bubbleX + bubbleRadius * 0.66f, bubbleY),
                ).forEachIndexed { index, center ->
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0x66FFFFFF),
                                Color(0x2297DFFF),
                                Color(0x116A82B8),
                                Color(0x00000000),
                            ),
                            center = Offset(center.x - bubbleRadius * 0.30f, center.y - bubbleRadius * 0.38f),
                            radius = bubbleRadius * 1.35f,
                        ),
                        radius = bubbleRadius,
                        center = center,
                    )
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                Color(0x00FFFFFF),
                                Color(0x77A7EFFF),
                                Color(0x55FFFFFF),
                                Color(0x44D9A6FF),
                                Color(0x00FFFFFF),
                            ),
                            center = center,
                        ),
                        radius = bubbleRadius,
                        center = center,
                        style = Stroke(width = 3.2.dp.toPx()),
                    )
                    drawCircle(
                        color = Color(0x88FFFFFF),
                        radius = bubbleRadius - 2.dp.toPx(),
                        center = center,
                        style = Stroke(width = 0.8.dp.toPx()),
                    )
                    drawOval(
                        brush = Brush.linearGradient(
                            listOf(Color(0x99FFFFFF), Color(0x22FFFFFF), Color.Transparent),
                            start = Offset(center.x - bubbleRadius * 0.72f, center.y - bubbleRadius * 0.62f),
                            end = Offset(center.x + bubbleRadius * 0.25f, center.y - bubbleRadius * 0.12f),
                        ),
                        topLeft = Offset(center.x - bubbleRadius * 0.76f, center.y - bubbleRadius * 0.70f),
                        size = androidx.compose.ui.geometry.Size(bubbleRadius * 1.18f, bubbleRadius * 0.34f),
                    )
                    drawArc(
                        color = Color(0x77FFFFFF),
                        startAngle = 205f,
                        sweepAngle = 115f,
                        useCenter = false,
                        topLeft = Offset(center.x - bubbleRadius * 0.80f, center.y - bubbleRadius * 0.80f),
                        size = androidx.compose.ui.geometry.Size(bubbleRadius * 1.60f, bubbleRadius * 1.60f),
                        style = Stroke(width = 1.2.dp.toPx()),
                    )
                }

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

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(0.62f),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.Center,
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
                                offset = Offset(0f, 5f),
                                blurRadius = 18f,
                            ),
                        ),
                        modifier = Modifier.graphicsLayer {
                            rotationZ = -3.5f
                            shadowElevation = 12.dp.toPx()
                        },
                    )
                    Text(
                        "${screenshotsWord(count)} можно удалить",
                        color = Color(0xFFE5EDF8),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.2.sp,
                    )
                }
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



@androidx.annotation.RequiresApi(33)
private const val LENS_REFRACTION_SHADER = """
uniform shader content;
uniform float2 resolution;
uniform float phase;

half4 main(float2 coord) {
    float2 uv = coord / resolution;
    float2 p = (uv - 0.5) * 2.0;
    float radius = length(p);
    float edge = smoothstep(0.18, 1.08, radius);
    float lens = 1.0 - smoothstep(0.55, 1.12, radius);

    float waveA = sin((uv.y * 13.0) + phase * 6.28318);
    float waveB = sin((uv.x * 9.0) - phase * 4.2);
    float ripple = sin((radius * 24.0) - phase * 5.0);

    float2 radial = normalize(p + float2(0.0001, 0.0001));
    float2 displacement = radial * (0.010 + 0.020 * lens) * waveA;
    displacement += float2(waveB, ripple) * (0.004 + 0.008 * lens);
    displacement += radial * edge * 0.012;

    float2 samplePoint = clamp(coord + displacement * resolution,
                               float2(0.0), resolution - float2(1.0));
    half4 center = content.eval(samplePoint);
    half red = content.eval(clamp(samplePoint + float2(2.2, 0.0),
                                  float2(0.0), resolution - float2(1.0))).r;
    half blue = content.eval(clamp(samplePoint - float2(2.2, 0.0),
                                   float2(0.0), resolution - float2(1.0))).b;

    float rim = exp(-pow((radius - 0.88) * 17.0, 2.0));
    float highlight = exp(-pow((uv.y - 0.16 - uv.x * 0.18) * 24.0, 2.0))
                    * smoothstep(0.05, 0.35, uv.x)
                    * (1.0 - smoothstep(0.68, 0.98, uv.x));
    float caustic = pow(max(0.0, 1.0 - abs(ripple) * 0.55), 7.0)
                   * lens * 0.12;

    half3 rgb = half3(red, center.g, blue);
    rgb += half3(0.42, 0.72, 1.0) * half(rim * 0.24);
    rgb += half3(1.0) * half(highlight * 0.19 + caustic);
    return half4(rgb, center.a);
}
"""
