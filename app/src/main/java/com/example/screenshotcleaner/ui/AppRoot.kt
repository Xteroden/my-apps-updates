package com.example.screenshotcleaner.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.screenshotcleaner.data.IconSwitcher
import com.example.screenshotcleaner.data.Permissions
import com.example.screenshotcleaner.data.screenshotsWord
import com.example.screenshotcleaner.ui.screens.HomeScreen
import com.example.screenshotcleaner.ui.screens.ListScreen
import com.example.screenshotcleaner.ui.screens.SettingsScreen
import com.example.screenshotcleaner.ui.theme.CardHigh
import com.example.screenshotcleaner.ui.theme.ScreenshotCleanerTheme
import com.example.screenshotcleaner.ui.theme.TextPrimary

private enum class Screen { HOME, LIST, SETTINGS }

@Composable
fun AppRoot(vm: MainViewModel = viewModel()) {
    val settingsPreview by vm.settings.collectAsStateWithLifecycle()
    ScreenshotCleanerTheme(liquidGlass = settingsPreview.liquidGlass, glassAnim = true) {
        AppRootContent(vm)
    }
}

@Composable
private fun AppRootContent(vm: MainViewModel) {
    val context = LocalContext.current
    val settings by vm.settings.collectAsStateWithLifecycle()
    val contextIcon = LocalContext.current
    LaunchedEffect(settings.appIcon) {
        IconSwitcher.apply(contextIcon, settings.appIcon)
    }
    val all by vm.all.collectAsStateWithLifecycle()
    val candidates by vm.candidates.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()

    var hasPermission by remember { mutableStateOf(Permissions.canReadImages(context)) }
    var silentDelete by remember { mutableStateOf(Permissions.canDeleteSilently()) }
    var screen by rememberSaveable { mutableStateOf(Screen.HOME) }
    val snackbar = remember { SnackbarHostState() }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        hasPermission = Permissions.canReadImages(context)
        vm.refresh()
    }
    val deleteLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result -> vm.onConfirmationResult(result.resultCode == Activity.RESULT_OK) }

    LaunchedEffect(Unit) {
        if (!hasPermission) permissionLauncher.launch(Permissions.runtime())
    }

    LifecycleResumeEffect(Unit) {
        hasPermission = Permissions.canReadImages(context)
        silentDelete = Permissions.canDeleteSilently()
        vm.refresh()
        onPauseOrDispose { }
    }

    LaunchedEffect(Unit) {
        vm.events.collect { event ->
            when (event) {
                is DeleteEvent.NeedConfirmation ->
                    deleteLauncher.launch(IntentSenderRequest.Builder(event.sender).build())
                is DeleteEvent.Done ->
                    snackbar.showSnackbar("Удалено ${event.count} ${screenshotsWord(event.count)}")
                DeleteEvent.Declined -> snackbar.showSnackbar("Удаление отменено")
            }
        }
    }

    BackHandler(enabled = screen != Screen.HOME) { screen = Screen.HOME }

    Box(Modifier.fillMaxSize()) {
        when (screen) {
            Screen.HOME -> HomeScreen(
                settings = settings,
                total = all.size,
                candidates = candidates,
                loading = loading,
                hasPermission = hasPermission,
                onGrantPermission = { permissionLauncher.launch(Permissions.runtime()) },
                onDeleteNow = vm::deleteNow,
                onOpenList = { screen = Screen.LIST },
                onOpenSettings = { screen = Screen.SETTINGS },
                onToggleAuto = vm::setAutoDelete,
            )
            Screen.LIST -> ListScreen(
                settings = settings,
                all = all,
                candidates = candidates,
                onBack = { screen = Screen.HOME },
                onToggleExcluded = vm::toggleExcluded,
                onClearExclusions = vm::clearExclusions,
                onDeleteNow = vm::deleteNow,
            )
            Screen.SETTINGS -> SettingsScreen(
                settings = settings,
                silentDelete = silentDelete,
                onBack = { screen = Screen.HOME },
                onSetDays = vm::setDays,
                onSetDate = vm::setCutoffDate,
                onSetAuto = vm::setAutoDelete,
                onSetTime = vm::setTime,
                onSetNotify = vm::setNotifyMode,
                onOpenAllFilesAccess = { context.startActivity(Permissions.allFilesAccessIntent(context)) },
                onSetLiquidGlass = vm::setLiquidGlass,
                onSetGlassAnim = vm::setGlassAnim,
                onSetAppIcon = vm::setAppIcon,
            )
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(16.dp),
        ) { data -> Snackbar(data, containerColor = CardHigh, contentColor = TextPrimary) }
    }
}
