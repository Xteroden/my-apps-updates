package com.example.screenshotcleaner.ui.theme

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp

// ─── Shared tokens ──────────────────────────────────────────────────────────

val Accent = Color(0xFFB4F05A)
val Danger = Color(0xFFFF5A5F)
val TextPrimary = Color(0xFFF5F5F5)
val TextMuted = Color(0xFF9A9A9A)

/** Classic (default) palette — solid dark cards, white text. */
object ClassicPalette {
    val Black = Color(0xFF000000)
    val Card = Color(0xFF141414)
    val CardHigh = Color(0xFF1E1E1E)
    val CardSolid = Color(0xFF1E1E1E)
    val Line = Color(0xFF2A2A2A)
    val LineBright = Color(0xFF3A3A3A)
    val Accent = Color(0xFFB4F05A)
}

/** Liquid Glass — чёрное глянцевое стекло (как на фото), без радуги. */
object LiquidPalette {
    val Black = Color(0xFF000000)
    val Card = Color(0xFF0C0C0E)
    val CardHigh = Color(0xFF141416)
    val CardSolid = Color(0xFF101012)
    val Line = Color(0x33FFFFFF)
    val LineBright = Color(0x55FFFFFF)
    val Accent = Color(0xFFE8E8EC)
    val GlassHighlight = Color(0x44FFFFFF)
    val EdgeTop = Color(0x77FFFFFF)
    val EdgeSide = Color(0x33FFFFFF)

    // Блик сверху как у толстого стекла
    val GlassShine = Brush.verticalGradient(
        0f to Color(0x2AFFFFFF),
        0.08f to Color(0x12FFFFFF),
        0.35f to Color(0x06FFFFFF),
        1f to Color(0x00FFFFFF),
    )

    // Светлая кромка (белый блик, не радуга)
    val GlassBorder = Brush.verticalGradient(
        0f to Color(0x88FFFFFF),
        0.25f to Color(0x33FFFFFF),
        0.7f to Color(0x18FFFFFF),
        1f to Color(0x44FFFFFF),
    )
}

val LocalLiquidGlass = staticCompositionLocalOf { false }

/** Фаза 0..1 для переливающегося градиента Liquid Glass (читается только при отрисовке). */
val LocalGlassPhase = staticCompositionLocalOf<State<Float>> { mutableFloatStateOf(0f) }

// Backward-compatible aliases (classic defaults for non-composable code / static imports).
val Black get() = ClassicPalette.Black
val Card get() = ClassicPalette.Card
val CardHigh get() = ClassicPalette.CardHigh
val CardSolid get() = ClassicPalette.CardSolid
val Line get() = ClassicPalette.Line
val LineBright get() = ClassicPalette.LineBright

data class AppPalette(
    val black: Color,
    val card: Color,
    val cardHigh: Color,
    val cardSolid: Color,
    val line: Color,
    val lineBright: Color,
    val accent: Color,
    val liquidGlass: Boolean,
)

val LocalPalette = staticCompositionLocalOf {
    AppPalette(
        black = ClassicPalette.Black,
        card = ClassicPalette.Card,
        cardHigh = ClassicPalette.CardHigh,
        cardSolid = ClassicPalette.CardSolid,
        line = ClassicPalette.Line,
        lineBright = ClassicPalette.LineBright,
        accent = ClassicPalette.Accent,
        liquidGlass = false,
    )
}

val palette: AppPalette
    @Composable
    @ReadOnlyComposable
    get() = LocalPalette.current

private val typography = Typography(
    displayLarge = TextStyle(
        fontSize = 88.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-3).sp,
        lineHeight = 92.sp,
        color = TextPrimary,
    ),
    headlineLarge = TextStyle(
        fontSize = 32.sp,
        fontWeight = FontWeight.Bold,
        color = TextPrimary,
    ),
    headlineSmall = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary),
    titleMedium = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, color = TextPrimary),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, color = TextPrimary),
    labelLarge = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary),
)

/** Масштаб всего интерфейса: 1f — исходный размер, 0.5f — в 2 раза меньше. */
const val UI_SCALE = 0.7f

@Composable
fun ScreenshotCleanerTheme(
    liquidGlass: Boolean = false,
    glassAnim: Boolean = true,
    content: @Composable () -> Unit,
) {
    val p = if (liquidGlass) {
        AppPalette(
            black = LiquidPalette.Black,
            card = LiquidPalette.Card,
            cardHigh = LiquidPalette.CardHigh,
            cardSolid = LiquidPalette.CardSolid,
            line = LiquidPalette.Line,
            lineBright = LiquidPalette.LineBright,
            accent = LiquidPalette.Accent,
            liquidGlass = true,
        )
    } else {
        AppPalette(
            black = ClassicPalette.Black,
            card = ClassicPalette.Card,
            cardHigh = ClassicPalette.CardHigh,
            cardSolid = ClassicPalette.CardSolid,
            line = ClassicPalette.Line,
            lineBright = ClassicPalette.LineBright,
            accent = ClassicPalette.Accent,
            liquidGlass = false,
        )
    }

    val colors = darkColorScheme(
        primary = p.accent,
        onPrimary = Color.Black,
        secondary = p.accent,
        onSecondary = Color.Black,
        background = p.black,
        onBackground = TextPrimary,
        surface = p.black,
        onSurface = TextPrimary,
        surfaceVariant = p.cardSolid,
        onSurfaceVariant = TextMuted,
        surfaceContainerLowest = p.black,
        surfaceContainerLow = p.cardSolid,
        surfaceContainer = p.cardSolid,
        surfaceContainerHigh = p.cardSolid,
        surfaceContainerHighest = p.cardSolid,
        secondaryContainer = p.cardSolid,
        onSecondaryContainer = TextPrimary,
        error = Danger,
        onError = Color.Black,
        outline = p.line,
        outlineVariant = p.line,
    )

    val base = LocalDensity.current
    val scaled = Density(density = base.density * UI_SCALE, fontScale = base.fontScale)
    // Белый блик от наклона телефона
    val phase = rememberTiltPhase(enabled = liquidGlass)
    CompositionLocalProvider(
        LocalGlassPhase provides phase,
        LocalDensity provides scaled,
        LocalPalette provides p,
        LocalLiquidGlass provides liquidGlass,
    ) {
        MaterialTheme(colorScheme = colors, typography = typography, content = content)
    }
}

/**
 * Фаза 0..1 от наклона устройства. В выключенном режиме — константа (без сенсора).
 * При покачивании телефона перелив Liquid Glass становится заметным.
 */
@Composable
fun rememberTiltPhase(enabled: Boolean): State<Float> {
    val phase = remember { mutableFloatStateOf(0.45f) }
    val context = LocalContext.current
    DisposableEffect(enabled) {
        if (!enabled) {
            phase.floatValue = 0.45f
            return@DisposableEffect onDispose { }
        }
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sm.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (sensor == null) {
            return@DisposableEffect onDispose { }
        }
        // Сглаживание, чтобы не дёргалось
        var sx = 0f
        var sy = 0f
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val ax = event.values[0]
                val ay = event.values[1]
                sx = sx * 0.82f + ax * 0.18f
                sy = sy * 0.82f + ay * 0.18f
                // -g..g → 0..1
                val nx = ((-sx / 9.8f) + 1f) * 0.5f
                val ny = ((sy / 9.8f) + 1f) * 0.5f
                phase.floatValue = (nx * 0.65f + ny * 0.35f).coerceIn(0f, 1f)
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        onDispose { sm.unregisterListener(listener) }
    }
    return phase
}
