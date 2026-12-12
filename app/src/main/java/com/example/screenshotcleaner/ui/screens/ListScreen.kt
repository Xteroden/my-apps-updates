package com.example.screenshotcleaner.ui.screens

import com.example.screenshotcleaner.ui.theme.palette
import com.example.screenshotcleaner.ui.theme.TextPrimary
import com.example.screenshotcleaner.ui.theme.LiquidPalette
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.screenshotcleaner.data.Screenshot
import com.example.screenshotcleaner.data.Settings
import com.example.screenshotcleaner.data.formatShortDate
import com.example.screenshotcleaner.data.screenshotsWord
import com.example.screenshotcleaner.ui.theme.Accent
import com.example.screenshotcleaner.ui.theme.Black
import com.example.screenshotcleaner.ui.theme.CardHigh
import com.example.screenshotcleaner.ui.theme.Danger
import com.example.screenshotcleaner.ui.theme.TextMuted

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListScreen(
    settings: Settings,
    all: List<Screenshot>,
    candidates: List<Screenshot>,
    onBack: () -> Unit,
    onToggleExcluded: (Long) -> Unit,
    onClearExclusions: () -> Unit,
    onDeleteNow: () -> Unit,
) {
    var showAll by rememberSaveable { mutableStateOf(false) }
    val cutoff = settings.cutoffMillis()
    val excludedOld = all.filter { it.id in settings.excluded && it.dateMillis < cutoff }
    val items = if (showAll) all else (candidates + excludedOld).sortedByDescending { it.dateMillis }

    Scaffold(
        containerColor = Black,
        topBar = {
            TopAppBar(
                title = { Text("Скриншоты", style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    if (settings.excluded.isNotEmpty()) {
                        TextButton(onClick = onClearExclusions) { Text("Сбросить исключения") }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Black),
            )
        },
        bottomBar = {
            Column(
                Modifier
                    .background(Black)
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    "Нажмите на скриншот, чтобы исключить его из удаления",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                )
                BigButton(
                    text = "Удалить ${candidates.size} ${screenshotsWord(candidates.size)}",
                    onClick = onDeleteNow,
                    icon = Icons.Outlined.DeleteOutline,
                    container = Danger,
                    enabled = candidates.isNotEmpty(),
                )
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(
                Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GlassFilterChip(
                    selected = !showAll,
                    onClick = { showAll = false },
                    label = "К удалению · ${candidates.size}",
                )
                GlassFilterChip(
                    selected = showAll,
                    onClick = { showAll = true },
                    label = "Все · ${all.size}",
                )
            }

            if (items.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Нет скриншотов для удаления", color = TextMuted)
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 108.dp),
                    contentPadding = PaddingValues(20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(items, key = { it.id }) { shot ->
                        ScreenshotTile(
                            shot = shot,
                            excluded = shot.id in settings.excluded,
                            willDelete = shot.dateMillis < cutoff && shot.id !in settings.excluded,
                            onClick = { onToggleExcluded(shot.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
) {
    val p = palette
    val shape = RoundedCornerShape(50)
    if (p.liquidGlass) {
        val textColor = if (selected) TextPrimary else TextMuted
        val borderColor = if (selected) Color(0x88FFFFFF) else Color(0x44FFFFFF)
        Box(
            modifier = Modifier
                .clip(shape)
                .background(LiquidPalette.Card)
                .border(BorderStroke(1.dp, borderColor), shape)
                .background(LiquidPalette.GlassShine)
                .clickable(onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Text(label, color = textColor, style = MaterialTheme.typography.bodyMedium)
        }
    } else {
        FilterChip(
            selected = selected,
            onClick = onClick,
            label = { Text(label) },
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = Accent,
                selectedLabelColor = Black,
                containerColor = CardHigh,
            ),
        )
    }
}

@Composable
private fun ScreenshotTile(shot: Screenshot, excluded: Boolean, willDelete: Boolean, onClick: () -> Unit) {
    val state = when {
        excluded -> "исключён"
        willDelete -> "будет удалён"
        else -> "сохранится"
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            Modifier
                .aspectRatio(0.56f)
                .clip(RoundedCornerShape(14.dp))
                .background(CardHigh)
                .clickable(role = Role.Checkbox, onClickLabel = if (excluded) "Вернуть в удаление" else "Исключить", onClick = onClick)
                .semantics { stateDescription = state },
        ) {
            AsyncImage(
                model = shot.uri,
                contentDescription = "Скриншот от ${formatShortDate(shot.dateMillis)}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().alpha(if (excluded) 0.3f else 1f),
            )
            when {
                excluded -> Badge(Icons.Outlined.Shield, "Исключён", Accent, Modifier.align(Alignment.Center))
                willDelete -> Badge(Icons.Outlined.DeleteOutline, null, Danger, Modifier.align(Alignment.TopEnd).padding(6.dp))
            }
        }
        Text(formatShortDate(shot.dateMillis), style = MaterialTheme.typography.bodyMedium, color = TextMuted)
    }
}

@Composable
private fun Badge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String?,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier,
) {
    Row(
        modifier
            .background(Black.copy(alpha = 0.75f), RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        if (label != null) Text(label, color = color, style = MaterialTheme.typography.bodyMedium)
    }
}
