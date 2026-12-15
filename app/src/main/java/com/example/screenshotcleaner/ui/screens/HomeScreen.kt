package com.example.screenshotcleaner.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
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
import com.example.screenshotcleaner.ui.theme.TextMuted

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
                .padding(PaddingValues(horizontal = 20.dp, vertical = 10.dp)),
            verticalArrangement = Arrangement.spacedBy(16.dp),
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

            LiquidHeroPanel {
                Text(
                    "ГЛАВНАЯ ОЧИСТКА",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextMuted,
                )
                Text(
                    "$count",
                    style = MaterialTheme.typography.displayLarge,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    "скриншотов готовы к удалению",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    "из $total · ${formatSize(candidates.sumOf { it.size })}",
                    color = TextMuted,
                )
                if (loading) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = Accent,
                        trackColor = CardHigh,
                    )
                }
                Row(
                    modifier = Modifier
                        .background(Color(0x22FFFFFF), RoundedCornerShape(50))
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                ) {
                    Text(
                        "Хранение: ${retentionLabel(settings)}",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                BigButton(
                    text = "Очистить скриншоты",
                    onClick = { confirm = true },
                    icon = Icons.Outlined.DeleteOutline,
                    container = Color(0xFFEDEDF0),
                    content = Color(0xFF08080A),
                    enabled = count > 0,
                )
            }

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
