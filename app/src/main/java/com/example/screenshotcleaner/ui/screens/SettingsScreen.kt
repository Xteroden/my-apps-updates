package com.example.screenshotcleaner.ui.screens

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import com.example.screenshotcleaner.R
import com.example.screenshotcleaner.data.IconSwitcher
import com.example.screenshotcleaner.data.UpdateChecker
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.screenshotcleaner.data.NotifyMode
import com.example.screenshotcleaner.data.RetentionMode
import com.example.screenshotcleaner.data.Settings
import com.example.screenshotcleaner.data.formatDate
import com.example.screenshotcleaner.data.formatTime
import com.example.screenshotcleaner.data.plural
import com.example.screenshotcleaner.ui.theme.Accent
import com.example.screenshotcleaner.ui.theme.Black
import com.example.screenshotcleaner.ui.theme.CardHigh
import com.example.screenshotcleaner.ui.theme.Danger
import com.example.screenshotcleaner.ui.theme.Line
import com.example.screenshotcleaner.ui.theme.TextMuted
import com.example.screenshotcleaner.ui.theme.TextPrimary
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

private enum class Choice { PRESET, CUSTOM, DATE }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: Settings,
    silentDelete: Boolean,
    onBack: () -> Unit,
    onSetDays: (Int) -> Unit,
    onSetDate: (Long) -> Unit,
    onSetAuto: (Boolean) -> Unit,
    onSetTime: (Int, Int) -> Unit,
    onSetNotify: (NotifyMode) -> Unit,
    onOpenAllFilesAccess: () -> Unit,
    onSetLiquidGlass: (Boolean) -> Unit = {},
    onSetGlassAnim: (Boolean) -> Unit = {},
    onSetAppIcon: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val initialChoice = when {
        settings.mode == RetentionMode.DATE -> Choice.DATE
        settings.days in Settings.PRESET_DAYS -> Choice.PRESET
        else -> Choice.CUSTOM
    }
    var choice by rememberSaveable { mutableStateOf(initialChoice) }
    var customText by rememberSaveable { mutableStateOf(if (initialChoice == Choice.CUSTOM) settings.days.toString() else "") }
    var showDate by rememberSaveable { mutableStateOf(false) }
    var showTime by rememberSaveable { mutableStateOf(false) }

    // Update check state
    var updateStatus by remember { mutableStateOf<String?>(null) }
    var updateError by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }

    Scaffold(
        containerColor = Black,
        topBar = {
            TopAppBar(
                title = { Text("Настройки", style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Назад")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Black),
            )
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SectionTitle("Оформление")
            Panel {
                LabeledRow(
                    title = "Liquid Glass",
                    subtitle = "Чёрное глянцевое стекло",
                ) {
                    GlassSwitch(checked = settings.liquidGlass, onCheckedChange = onSetLiquidGlass)
                }
            }
            Panel {
                Text("Иконка приложения", style = MaterialTheme.typography.titleMedium)
                Text("Выбери иконку на рабочем столе", color = TextMuted, style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 8.dp).fillMaxWidth()) {
                    IconChoice(
                        label = "Зелёная",
                        res = R.drawable.ic_icon_green,
                        selected = settings.appIcon != IconSwitcher.GLASS,
                        onClick = { onSetAppIcon(IconSwitcher.GREEN) },
                        modifier = Modifier.weight(1f),
                    )
                    IconChoice(
                        label = "Стекло",
                        res = R.drawable.ic_icon_glass,
                        selected = settings.appIcon == IconSwitcher.GLASS,
                        onClick = { onSetAppIcon(IconSwitcher.GLASS) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            SectionTitle("Удалять скриншоты")
            Panel {
                Settings.PRESET_DAYS.forEach { d ->
                    OptionRow(
                        label = "Старше $d ${plural(d, "дня", "дней", "дней")}",
                        selected = choice == Choice.PRESET && settings.mode == RetentionMode.DAYS && settings.days == d,
                        onClick = { choice = Choice.PRESET; onSetDays(d) },
                    )
                }
                HorizontalDivider(color = Line)
                OptionRow(
                    label = "Свой срок",
                    selected = choice == Choice.CUSTOM,
                    onClick = {
                        choice = Choice.CUSTOM
                        customText.toIntOrNull()?.takeIf { it > 0 }?.let(onSetDays)
                    },
                )
                if (choice == Choice.CUSTOM) {
                    OutlinedTextField(
                        value = customText,
                        onValueChange = { text ->
                            customText = text.filter(Char::isDigit).take(4)
                            customText.toIntOrNull()?.takeIf { it > 0 }?.let(onSetDays)
                        },
                        label = { Text("Количество дней") },
                        suffix = { customText.toIntOrNull()?.let { Text(plural(it, "день", "дня", "дней")) } },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Accent, unfocusedBorderColor = Line),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                HorizontalDivider(color = Line)
                OptionRow(
                    label = "До конкретной даты",
                    subtitle = if (settings.mode == RetentionMode.DATE && settings.cutoffDate > 0) {
                        "Сделанные до ${formatDate(settings.cutoffDate)}"
                    } else {
                        "Выбрать дату"
                    },
                    selected = choice == Choice.DATE,
                    onClick = { choice = Choice.DATE; showDate = true },
                )
            }

            SectionTitle("Автоматическое удаление")
            Panel {
                LabeledRow("Удалять автоматически", "Проверка раз в сутки") {
                    GlassSwitch(
                        checked = settings.autoDelete,
                        onCheckedChange = onSetAuto,
                    )
                }
                HorizontalDivider(color = Line)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clickable(onClickLabel = "Изменить время") { showTime = true },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Время проверки", style = MaterialTheme.typography.titleMedium)
                        Text("Ежедневно", color = TextMuted, style = MaterialTheme.typography.bodyMedium)
                    }
                    Text(formatTime(settings.hour, settings.minute), style = MaterialTheme.typography.headlineSmall, color = Accent)
                }
            }

            SectionTitle("Уведомления")
            Panel {
                listOf(
                    NotifyMode.NONE to "Не уведомлять",
                    NotifyMode.BEFORE to "Перед удалением (за 30 мин, можно отменить)",
                    NotifyMode.AFTER to "После удаления",
                    NotifyMode.BOTH to "До и после",
                ).forEach { (mode, label) ->
                    OptionRow(label = label, selected = settings.notifyMode == mode, onClick = { onSetNotify(mode) })
                }
            }

            SectionTitle("Доступ")
            Panel {
                if (silentDelete) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = Accent)
                        Text("Фоновое удаление разрешено", style = MaterialTheme.typography.titleMedium)
                    }
                } else {
                    Text("Фоновое удаление", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Android требует подтверждения для каждого удаления. Чтобы удалять автоматически, " +
                            "разрешите приложению доступ ко всем файлам. Удаляются всё равно только скриншоты.",
                        color = TextMuted,
                    )
                    BigButton("Открыть настройки доступа", onClick = onOpenAllFilesAccess)
                }
            }

            // ── О приложении ──────────────────────────────────────────────
            SectionTitle("О приложении")
            Panel {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // XS logo at left, GitHub and Telegram links stacked on the right
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                    ) {
                        val logoShape = RoundedCornerShape(24.dp)
                        Image(
                            painter = painterResource(R.drawable.ic_about_logo),
                            contentDescription = "XS",
                            modifier = Modifier
                                .size(132.dp)
                                .clip(logoShape)
                                .border(BorderStroke(1.dp, Line), logoShape),
                            contentScale = ContentScale.Fit,
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                "GitHub",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        context.startActivity(android.content.Intent(
                                            android.content.Intent.ACTION_VIEW,
                                            android.net.Uri.parse("https://github.com/Xteroden/my-apps-updates")
                                        ))
                                    }
                                    .padding(vertical = 8.dp),
                                color = TextPrimary,
                                style = MaterialTheme.typography.titleLarge,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                "Логово XS",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        context.startActivity(android.content.Intent(
                                            android.content.Intent.ACTION_VIEW,
                                            android.net.Uri.parse("https://t.me/Xteroden2027")
                                        ))
                                    }
                                    .padding(vertical = 8.dp),
                                color = TextPrimary,
                                style = MaterialTheme.typography.titleLarge,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "Версия ${com.example.screenshotcleaner.BuildConfig.VERSION_NAME}",
                                color = TextMuted,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                    Text(
                        "На GitHub тоже можно перейти по ссылке «GitHub» в карточке. Нажми на XS или «Логово XS», чтобы открыть Telegram.",
                        color = TextMuted,
                        style = MaterialTheme.typography.bodySmall,
                    )

                    if (updateStatus != null) {
                        Text(
                            text = updateStatus!!,
                            color = if (updateError) Danger else TextPrimary,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }

                    if (downloading) {
                        LinearProgressIndicator(
                            progress = { downloadProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp)),
                            color = Accent,
                            trackColor = Line,
                        )
                    }

                    // Кнопка в стиле стеклянной плитки (без зелёного)
                    val btnShape = RoundedCornerShape(20.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clip(btnShape)
                            .border(BorderStroke(1.dp, Line), btnShape)
                            .clickable(enabled = !downloading) {
                                scope.launch {
                                    downloading = false
                                    downloadProgress = 0f
                                    updateError = false
                                    updateStatus = "Проверка…"
                                    when (val result = UpdateChecker.check()) {
                                        is UpdateChecker.CheckResult.Available -> {
                                            updateStatus = "Доступна версия ${result.info.versionName}"
                                            downloading = true
                                            try {
                                                val file = UpdateChecker.downloadApk(
                                                    context,
                                                    result.info.apkUrl,
                                                ) { p -> downloadProgress = p }
                                                UpdateChecker.installApk(context, file)
                                                updateStatus = "Установка…"
                                            } catch (e: Exception) {
                                                updateError = true
                                                updateStatus = e.message ?: "Ошибка скачивания"
                                            } finally {
                                                downloading = false
                                            }
                                        }
                                        is UpdateChecker.CheckResult.UpToDate -> {
                                            updateStatus = "У вас последняя версия"
                                            updateError = false
                                        }
                                        is UpdateChecker.CheckResult.Error -> {
                                            updateStatus = "Не удалось проверить"
                                            updateError = true
                                        }
                                    }
                                }
                            }
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = when {
                                downloading -> "Скачивание… ${(downloadProgress * 100).toInt()}%"
                                else -> "Проверить обновления"
                            },
                            color = if (downloading) TextMuted else TextPrimary,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }

    if (showDate) {
        val now = System.currentTimeMillis()
        val dateState = rememberDatePickerState(
            initialSelectedDateMillis = settings.cutoffDate.takeIf { it > 0 }?.let(::localToUtcMidnight) ?: now,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= now
            },
        )
        DatePickerDialog(
            onDismissRequest = { showDate = false },
            confirmButton = {
                TextButton(onClick = {
                    dateState.selectedDateMillis?.let { onSetDate(utcMidnightToLocal(it)) }
                    showDate = false
                }) { Text("Готово") }
            },
            dismissButton = { TextButton(onClick = { showDate = false }) { Text("Отмена") } },
            colors = DatePickerDefaults.colors(containerColor = CardHigh),
        ) {
            DatePicker(
                state = dateState,
                title = { Text("Удалить скриншоты до", modifier = Modifier.padding(start = 24.dp, top = 16.dp)) },
                colors = DatePickerDefaults.colors(containerColor = CardHigh),
            )
        }
    }

    if (showTime) {
        var hourText by rememberSaveable(showTime) {
            mutableStateOf(settings.hour.coerceIn(0, 23).toString().padStart(2, '0'))
        }
        var minuteText by rememberSaveable(showTime) {
            mutableStateOf(settings.minute.coerceIn(0, 59).toString().padStart(2, '0'))
        }

        val hourValue = hourText.toIntOrNull()
        val minuteValue = minuteText.toIntOrNull()
        val validTime = hourValue != null && minuteValue != null &&
            hourValue in 0..23 && minuteValue in 0..59

        AlertDialog(
            onDismissRequest = { showTime = false },
            containerColor = CardHigh,
            title = { Text("Время ежедневной проверки") },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AnimatedContent(
                        targetState = if (validTime) "${hourText.padStart(2, '0')}:${minuteText.padStart(2, '0')}" else "--:--",
                        transitionSpec = {
                            (fadeIn(animationSpec = tween(140)) + slideInVertically(
                                animationSpec = tween(140),
                                initialOffsetY = { it / 8 },
                            )) togetherWith (fadeOut(animationSpec = tween(100)) + slideOutVertically(
                                animationSpec = tween(100),
                                targetOffsetY = { -it / 8 },
                            ))
                        },
                        label = "time_preview_animation",
                    ) { displayedTime ->
                        Text(
                            text = displayedTime,
                            style = MaterialTheme.typography.headlineLarge,
                            color = Accent,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text("Часы", color = TextMuted)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = {
                                    val current = hourText.toIntOrNull() ?: settings.hour
                                    hourText = ((current - 1 + 24) % 24).toString().padStart(2, '0')
                                }) { Text("−") }
                                OutlinedTextField(
                                    value = hourText,
                                    onValueChange = { hourText = it.filter(Char::isDigit).take(2) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = {
                                    val current = hourText.toIntOrNull() ?: settings.hour
                                    hourText = ((current + 1) % 24).toString().padStart(2, '0')
                                }) { Text("+") }
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text("Минуты", color = TextMuted)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(onClick = {
                                    val current = minuteText.toIntOrNull() ?: settings.minute
                                    minuteText = ((current - 1 + 60) % 60).toString().padStart(2, '0')
                                }) { Text("−") }
                                OutlinedTextField(
                                    value = minuteText,
                                    onValueChange = { minuteText = it.filter(Char::isDigit).take(2) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = {
                                    val current = minuteText.toIntOrNull() ?: settings.minute
                                    minuteText = ((current + 1) % 60).toString().padStart(2, '0')
                                }) { Text("+") }
                            }
                        }
                    }
                    Text(
                        "Введите часы от 0 до 23 и минуты от 0 до 59.",
                        color = TextMuted,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = validTime,
                    onClick = {
                        onSetTime(hourValue!!, minuteValue!!)
                        showTime = false
                    },
                ) { Text("Готово") }
            },
            dismissButton = {
                TextButton(onClick = { showTime = false }) { Text("Отмена") }
            },
        )
    }
}

@Composable
private fun OptionRow(label: String, selected: Boolean, onClick: () -> Unit, subtitle: String? = null) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) Text(subtitle, color = TextMuted, style = MaterialTheme.typography.bodyMedium)
        }
        RadioButton(
            selected = selected,
            onClick = null,
            colors = RadioButtonDefaults.colors(selectedColor = Accent, unselectedColor = TextMuted),
        )
    }
}

/** DatePicker works in UTC midnights; settings store the local start of the chosen day. */
private fun utcMidnightToLocal(utcMillis: Long): Long =
    Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).toLocalDate()
        .atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

private fun localToUtcMidnight(localMillis: Long): Long =
    Instant.ofEpochMilli(localMillis).atZone(ZoneId.systemDefault()).toLocalDate()
        .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()


@Composable
private fun IconChoice(
    label: String,
    res: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) Accent else Line,
                shape = shape,
            )
            .clickable(onClick = onClick)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Image(
            painter = painterResource(res),
            contentDescription = label,
            modifier = Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(16.dp)),
            contentScale = ContentScale.Fit,
        )
        Text(
            label,
            color = if (selected) Accent else TextPrimary,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
