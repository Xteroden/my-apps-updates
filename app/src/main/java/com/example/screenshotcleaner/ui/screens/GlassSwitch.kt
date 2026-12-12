package com.example.screenshotcleaner.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Полупрозрачное стекло: серый → зелёный трек, белый широкий ползунок.
private val OffTop = Color(0x66FFFFFF)
private val OffBottom = Color(0x33FFFFFF)
private val OnTop = Color(0xAA5CDB7E)
private val OnBottom = Color(0x882FBA50)
private val OffRimL = Color(0x55B8E8FF)
private val OffRimR = Color(0x55D0B8FF)
private val OnRimL = Color(0x88FFFFFF)
private val OnRimR = Color(0x66B8FFD0)
private val InnerOff = Color(0x44FFFFFF)
private val InnerOn = Color(0x6634B955)
private val GlassCyan = Color(0xFF7FE6FF)
private val GlassBlue = Color(0xFF8FB4FF)

/**
 * Переключатель Liquid Glass «в точь» как на GIF:
 * - серый трек → зелёный градиент, тёмный ободок;
 * - широкий белый ползунок (≈64% ширины трека);
 * - при нажатии ползунок превращается в стеклянную «линзу»: выходит за края трека,
 *   белое кольцо с голубым краем и внутренней частью цвета трека;
 * - пружинная анимация, можно перетаскивать.
 */
@Composable
fun GlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val scope = rememberCoroutineScope()
    val currentChecked by rememberUpdatedState(checked)
    val currentOnChange by rememberUpdatedState(onCheckedChange)

    val pos = remember { Animatable(if (checked) 1f else 0f) }
    val press = remember { Animatable(0f) }
    var dragging by remember { mutableStateOf(false) }
    var dragPos by remember { mutableFloatStateOf(0f) }
    var tapPressed by remember { mutableStateOf(false) }
    val pressed = tapPressed || dragging

    LaunchedEffect(checked) {
        if (!dragging) {
            pos.animateTo(if (checked) 1f else 0f, spring(dampingRatio = 0.62f, stiffness = 260f))
        }
    }
    LaunchedEffect(pressed) {
        // Стекло остаётся ещё на мгновение, пока ползунок едет на новое место.
        if (!pressed) delay(110)
        press.animateTo(if (pressed) 1f else 0f, spring(dampingRatio = 0.7f, stiffness = 420f))
    }

    fun finishDrag() {
        scope.launch {
            val target = dragPos > 0.5f
            pos.snapTo(dragPos)
            dragging = false
            if (target != currentChecked) {
                currentOnChange(target)
            } else {
                pos.animateTo(if (target) 1f else 0f, spring(dampingRatio = 0.62f, stiffness = 260f))
            }
        }
    }

    Box(
        modifier = modifier
            .size(56.dp, 32.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .semantics(mergeDescendants = true) {
                role = Role.Switch
                stateDescription = if (checked) "Включено" else "Выключено"
                onClick {
                    if (enabled) currentOnChange(!currentChecked)
                    enabled
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                detectTapGestures(
                    onPress = {
                        tapPressed = true
                        tryAwaitRelease()
                        tapPressed = false
                    },
                    onTap = { currentOnChange(!currentChecked) },
                )
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                val w = size.width.toFloat()
                val h = size.height.toFloat()
                val travel = w - 2 * h * 0.10f - w * 0.46f
                detectHorizontalDragGestures(
                    onDragStart = {
                        dragPos = pos.value.coerceIn(0f, 1f)
                        dragging = true
                    },
                    onHorizontalDrag = { change, dx ->
                        change.consume()
                        dragPos = (dragPos + dx / travel).coerceIn(0f, 1f)
                    },
                    onDragEnd = { finishDrag() },
                    onDragCancel = { finishDrag() },
                )
            }
            .drawBehind {
                val p = if (dragging) dragPos else pos.value
                val pr = press.value
                val prC = pr.coerceIn(0f, 1f)
                val frac = p.coerceIn(0f, 1f)
                val w = size.width
                val h = size.height
                val r = h / 2f

                // ── трек ─────────────────────────────────────────────
                drawRoundRect(
                    brush = Brush.linearGradient(
                        listOf(lerp(OffTop, OnTop, frac), lerp(OffBottom, OnBottom, frac)),
                        start = Offset(0f, 0f),
                        end = Offset(w, h),
                    ),
                    cornerRadius = CornerRadius(r),
                )
                val rim = 1.6.dp.toPx()
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        listOf(lerp(OffRimL, OnRimL, frac), lerp(OffRimR, OnRimR, frac)),
                    ),
                    topLeft = Offset(rim / 2, rim / 2),
                    size = Size(w - rim, h - rim),
                    cornerRadius = CornerRadius(r - rim / 2),
                    style = Stroke(rim),
                )

                // ── геометрия ползунка (уже, как на референсе) ──────
                val pad = h * 0.10f
                val w0 = w * 0.46f
                val h0 = h - 2 * pad
                val wP = w * 0.78f
                val hP = h * 1.12f
                val ov = w * 0.012f
                val xRest = pad + (w - 2 * pad - w0) * p
                val xGlass = -ov + (w + 2 * ov - wP) * p
                val x = xRest + (xGlass - xRest) * pr
                val tw = w0 + (wP - w0) * pr
                val th = h0 + (hP - h0) * pr
                val y = (h - th) / 2f
                val tr = th / 2f

                // ── белый ползунок (в покое) ─────────────────────────
                val restA = (1f - prC)
                if (restA > 0.01f) {
                    drawIntoCanvas { canvas ->
                        val paint = Paint().apply {
                            color = Color.White
                            alpha = restA
                            asFrameworkPaint().setShadowLayer(
                                5.dp.toPx(), 0f, 2.dp.toPx(),
                                Color(0xFF000000).copy(alpha = 0.28f * restA).toArgb(),
                            )
                        }
                        canvas.drawRoundRect(x, y, x + tw, y + th, tr, tr, paint)
                    }
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color.Transparent, Color(0x14000000))),
                        topLeft = Offset(x, y),
                        size = Size(tw, th),
                        cornerRadius = CornerRadius(tr),
                        alpha = restA,
                    )
                }

                // ── стеклянная линза (при нажатии) ───────────────────
                if (prC > 0.01f) {
                    val tl = Offset(x, y)
                    val sz = Size(tw, th)
                    // кольцо
                    drawRoundRect(
                        brush = Brush.verticalGradient(listOf(Color(0xF5FFFFFF), Color(0xDDEFF4F7))),
                        topLeft = tl,
                        size = sz,
                        cornerRadius = CornerRadius(tr),
                        alpha = prC,
                    )
                    // внутренняя часть цвета трека
                    val ix = th * 0.115f * prC
                    val iTop = th * 0.115f * prC
                    val iBot = th * 0.165f * prC
                    val inner = lerp(InnerOff, InnerOn, frac)
                    val itl = Offset(x + ix, y + iTop)
                    val isz = Size(tw - 2 * ix, th - iTop - iBot)
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(lerp(inner, Color.White, 0.10f), lerp(inner, Color.Black, 0.14f)),
                        ),
                        topLeft = itl,
                        size = isz,
                        cornerRadius = CornerRadius(isz.height / 2f),
                        alpha = prC,
                    )
                    drawRoundRect(
                        color = Color(0x99FFFFFF),
                        topLeft = itl,
                        size = isz,
                        cornerRadius = CornerRadius(isz.height / 2f),
                        style = Stroke(1.dp.toPx()),
                        alpha = prC,
                    )
                    // голубой край линзы
                    val edge = 1.5.dp.toPx()
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            listOf(GlassCyan, Color.White, Color.White, GlassBlue),
                            start = tl,
                            end = Offset(x + tw, y + th),
                        ),
                        topLeft = Offset(x + edge / 2, y + edge / 2),
                        size = Size(tw - edge, th - edge),
                        cornerRadius = CornerRadius(tr - edge / 2),
                        style = Stroke(edge),
                        alpha = prC,
                    )
                }
            },
    )
}
