package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

enum class EmulatorControlTheme(
    val displayName: String,
    val accent: Color,
    val secondaryAccent: Color,
    val isLightSurface: Boolean,
    val socketOuter: Color,
    val socketInner: Color,
    val capLight: Color,
    val capMid: Color,
    val capDark: Color,
    val outlineColor: Color,
    val textPrimary: Color,
    val glyphMuted: Color,
    val swatchColor: Color
) {
    GAMEHUB_DARK(
        displayName = "GameHub Pro",
        accent = Color(0xFF38BDF8),
        secondaryAccent = Color(0xFF7DD3FC),
        isLightSurface = false,
        socketOuter = Color(0xFF171D28),
        socketInner = Color(0xFF0B0E14),
        capLight = Color(0xFF313A4B),
        capMid = Color(0xFF1F2633),
        capDark = Color(0xFF131822),
        outlineColor = Color(0xFFCBD5E1),
        textPrimary = Color(0xFFF1F5F9),
        glyphMuted = Color(0xFFCBD5E1),
        swatchColor = Color(0xFF1E2634)
    ),
    STEALTH_BLACK(
        displayName = "Negro Mate",
        accent = Color(0xFFE4E4E7),
        secondaryAccent = Color(0xFFA1A1AA),
        isLightSurface = false,
        socketOuter = Color(0xFF141416),
        socketInner = Color(0xFF050506),
        capLight = Color(0xFF27272A),
        capMid = Color(0xFF161618),
        capDark = Color(0xFF09090B),
        outlineColor = Color(0xFFA1A1AA),
        textPrimary = Color(0xFFFAFAFA),
        glyphMuted = Color(0xFFD4D4D8),
        swatchColor = Color(0xFF09090B)
    ),
    PURE_WHITE(
        displayName = "Blanco Puro",
        accent = Color(0xFF0284C7),
        secondaryAccent = Color(0xFF38BDF8),
        isLightSurface = true,
        socketOuter = Color(0xFFE2E8F0),
        socketInner = Color(0xFFCBD5E1),
        capLight = Color(0xFFFFFFFF),
        capMid = Color(0xFFF1F5F9),
        capDark = Color(0xFFDCE3EC),
        outlineColor = Color(0xFF64748B),
        textPrimary = Color(0xFF1E293B),
        glyphMuted = Color(0xFF334155),
        swatchColor = Color(0xFFF8FAFC)
    ),
    AETHER_GLASS(
        displayName = "Cristal Aether",
        accent = Color(0xFF818CF8),
        secondaryAccent = Color(0xFFC4B5FD),
        isLightSurface = false,
        socketOuter = Color(0xFF1E2436),
        socketInner = Color(0xFF111522),
        capLight = Color(0xFF3A435E),
        capMid = Color(0xFF282F45),
        capDark = Color(0xFF1B2030),
        outlineColor = Color(0xFFE0E7FF),
        textPrimary = Color(0xFFEEF2FF),
        glyphMuted = Color(0xFFC7D2FE),
        swatchColor = Color(0xFF2D354C)
    ),
    SA_SUNSET(
        displayName = "San Andreas",
        accent = Color(0xFFFF7043),
        secondaryAccent = Color(0xFFFFB74D),
        isLightSurface = false,
        socketOuter = Color(0xFF1D1719),
        socketInner = Color(0xFF0D0A0B),
        capLight = Color(0xFF35282B),
        capMid = Color(0xFF231A1D),
        capDark = Color(0xFF151012),
        outlineColor = Color(0xFFFFAB91),
        textPrimary = Color(0xFFFFF3E0),
        glyphMuted = Color(0xFFFFCCBC),
        swatchColor = Color(0xFF2B1D1F)
    )
}

data class TouchHudConfig(
    val opacity: Float = 0.88f,
    val scale: Float = 1.0f,
    val hapticFeedback: Boolean = true,
    val showDPadCross: Boolean = true,
    val isGameHubLayout: Boolean = true,
    val theme: EmulatorControlTheme = EmulatorControlTheme.GAMEHUB_DARK
)

/**
 * Builds a single seamless, precision-molded 12-corner cross path (no internal overlapping lines)
 * with smooth rounded outer arm tips and clean filleted inner corners.
 */
private fun buildUnifiedCrossPath(
    sizePx: Float,
    insetFraction: Float = 0.08f,
    armWidthFraction: Float = 0.34f,
    outerCornerFraction: Float = 0.055f,
    innerFilletFraction: Float = 0.035f
): Path {
    val inset = sizePx * insetFraction
    val armW = sizePx * armWidthFraction
    val halfArm = armW / 2f
    val cx = sizePx / 2f
    val cy = sizePx / 2f

    val left = inset
    val right = sizePx - inset
    val top = inset
    val bottom = sizePx - inset

    val xL = cx - halfArm
    val xR = cx + halfArm
    val yT = cy - halfArm
    val yB = cy + halfArm

    val rOut = (sizePx * outerCornerFraction).coerceAtMost(halfArm * 0.6f)
    val rIn = (sizePx * innerFilletFraction).coerceAtMost(halfArm * 0.4f)

    return Path().apply {
        // Start on top arm left-top edge after corner
        moveTo(xL + rOut, top)
        // Top tip
        lineTo(xR - rOut, top)
        quadraticTo(xR, top, xR, top + rOut)
        // Down to top-right inner corner
        lineTo(xR, yT - rIn)
        quadraticTo(xR, yT, xR + rIn, yT)
        // Right arm top edge
        lineTo(right - rOut, yT)
        quadraticTo(right, yT, right, yT + rOut)
        // Right tip
        lineTo(right, yB - rOut)
        quadraticTo(right, yB, right - rOut, yB)
        // Left to bottom-right inner corner
        lineTo(xR + rIn, yB)
        quadraticTo(xR, yB, xR, yB + rIn)
        // Down bottom arm right edge
        lineTo(xR, bottom - rOut)
        quadraticTo(xR, bottom, xR - rOut, bottom)
        // Bottom tip
        lineTo(xL + rOut, bottom)
        quadraticTo(xL, bottom, xL, bottom - rOut)
        // Up to bottom-left inner corner
        lineTo(xL, yB + rIn)
        quadraticTo(xL, yB, xL - rIn, yB)
        // Left arm bottom edge
        lineTo(left + rOut, yB)
        quadraticTo(left, yB, left, yB - rOut)
        // Left tip
        lineTo(left, yT + rOut)
        quadraticTo(left, yT, left + rOut, yT)
        // Right to top-left inner corner
        lineTo(xL - rIn, yT)
        quadraticTo(xL, yT, xL, yT - rIn)
        // Up top arm left edge
        lineTo(xL, top + rOut)
        quadraticTo(xL, top, xL + rOut, top)
        close()
    }
}

/**
 * High-fidelity emulator analog thumbstick with recessed bevel socket,
 * micro-chamfered gate ring, and concave sculpted thumb cap styled by [theme].
 */
@Composable
fun EmulatorAnalogJoystick(
    size: Dp = 112.dp,
    stickLabel: String = "L",
    opacity: Float = 0.88f,
    theme: EmulatorControlTheme = EmulatorControlTheme.GAMEHUB_DARK,
    accentColor: Color = theme.accent,
    hapticEnabled: Boolean = true,
    interactive: Boolean = true,
    modifier: Modifier = Modifier,
    onMove: (xNorm: Float, yNorm: Float) -> Unit = { _, _ -> }
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val sizePx = with(density) { size.toPx() }
    val maxRadius = sizePx * 0.30f

    var rawOffset by remember { mutableStateOf(Offset.Zero) }
    var isTouching by remember { mutableStateOf(false) }

    val animX by animateFloatAsState(
        targetValue = rawOffset.x,
        animationSpec = spring(stiffness = if (isTouching) Spring.StiffnessHigh else Spring.StiffnessMediumLow),
        label = "stick_x"
    )
    val animY by animateFloatAsState(
        targetValue = rawOffset.y,
        animationSpec = spring(stiffness = if (isTouching) Spring.StiffnessHigh else Spring.StiffnessMediumLow),
        label = "stick_y"
    )

    Box(
        modifier = modifier
            .size(size)
            .then(
                if (interactive) {
                    Modifier.pointerInput(sizePx) {
                        detectDragGestures(
                            onDragStart = {
                                isTouching = true
                                if (hapticEnabled) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            },
                            onDragEnd = {
                                isTouching = false
                                rawOffset = Offset.Zero
                                onMove(0f, 0f)
                            },
                            onDragCancel = {
                                isTouching = false
                                rawOffset = Offset.Zero
                                onMove(0f, 0f)
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val next = rawOffset + dragAmount
                                val dist = hypot(next.x, next.y)
                                val clamped = if (dist > maxRadius && dist > 0f) {
                                    val angle = atan2(next.y, next.x)
                                    Offset(cos(angle) * maxRadius, sin(angle) * maxRadius)
                                } else {
                                    next
                                }
                                rawOffset = clamped
                                onMove(
                                    (clamped.x / maxRadius).coerceIn(-1f, 1f),
                                    (clamped.y / maxRadius).coerceIn(-1f, 1f)
                                )
                            }
                        )
                    }
                } else {
                    Modifier
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val outerR = this.size.minDimension / 2f - 4f
            val innerGateR = outerR * 0.78f
            val capR = outerR * 0.44f
            val alpha = opacity.coerceIn(0.2f, 1f)
            val glassAlpha = if (theme == EmulatorControlTheme.AETHER_GLASS) 0.56f else 0.72f

            // Recessed housing well
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        theme.socketInner.copy(alpha = glassAlpha * alpha),
                        theme.socketOuter.copy(alpha = (glassAlpha * 0.85f) * alpha)
                    ),
                    center = center,
                    radius = outerR
                ),
                radius = outerR,
                center = center
            )

            // Crisp outer housing rim
            drawCircle(
                color = if (isTouching) accentColor.copy(alpha = 0.85f * alpha) else theme.outlineColor.copy(alpha = 0.30f * alpha),
                radius = outerR,
                center = center,
                style = Stroke(width = 2.0f)
            )

            // Subtle inner gate groove
            drawCircle(
                color = theme.outlineColor.copy(alpha = 0.12f * alpha),
                radius = innerGateR,
                center = center,
                style = Stroke(width = 1.3f)
            )

            val capCenter = center + Offset(animX, animY)

            // Active radial glow behind stick cap
            if (isTouching || hypot(animX, animY) > 2f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accentColor.copy(alpha = 0.42f * alpha), Color.Transparent),
                        center = capCenter,
                        radius = capR * 1.48f
                    ),
                    radius = capR * 1.48f,
                    center = capCenter
                )
            }

            // Cap drop shadow
            drawCircle(
                color = Color.Black.copy(alpha = (if (theme.isLightSurface) 0.28f else 0.58f) * alpha),
                radius = capR * 1.04f,
                center = capCenter + Offset(0f, 3.5f)
            )

            // Thumb cap outer rubberized body
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        theme.capLight.copy(alpha = 0.96f * alpha),
                        theme.capMid.copy(alpha = 0.96f * alpha),
                        theme.capDark.copy(alpha = 0.98f * alpha)
                    ),
                    start = capCenter - Offset(capR, capR),
                    end = capCenter + Offset(capR, capR)
                ),
                radius = capR,
                center = capCenter
            )

            // Recessed concave thumb dish inside the cap
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        theme.capDark.copy(alpha = 0.92f * alpha),
                        theme.capMid.copy(alpha = 0.94f * alpha)
                    ),
                    center = capCenter + Offset(capR * 0.12f, capR * 0.12f),
                    radius = capR * 0.72f
                ),
                radius = capR * 0.72f,
                center = capCenter
            )

            // Concave dish rim highlight
            drawCircle(
                color = theme.outlineColor.copy(alpha = (if (theme.isLightSurface) 0.25f else 0.18f) * alpha),
                radius = capR * 0.72f,
                center = capCenter,
                style = Stroke(width = 1.4f)
            )

            // Outer cap perimeter ring
            drawCircle(
                color = if (isTouching) accentColor.copy(alpha = 0.92f * alpha) else theme.outlineColor.copy(alpha = 0.40f * alpha),
                radius = capR,
                center = capCenter,
                style = Stroke(width = if (isTouching) 2.4f else 1.8f)
            )
        }

        val xDp = with(density) { animX.toDp() }
        val yDp = with(density) { animY.toDp() }
        Text(
            text = stickLabel,
            color = if (isTouching) accentColor else theme.textPrimary.copy(alpha = 0.58f * opacity.coerceIn(0.3f, 1f)),
            fontSize = (size.value * 0.12f).sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.offset(x = xDp, y = yDp)
        )
    }
}

/**
 * Seamless single-path D-Pad cross (no overlapping internal stroke lines),
 * seated inside a subtle recessed disc with a concave center pivot and crisp minimal chevrons.
 */
@Composable
fun EmulatorDPad(
    size: Dp = 96.dp,
    opacity: Float = 0.88f,
    theme: EmulatorControlTheme = EmulatorControlTheme.GAMEHUB_DARK,
    accentColor: Color = theme.accent,
    hapticEnabled: Boolean = true,
    interactive: Boolean = true,
    modifier: Modifier = Modifier,
    onDirectionTap: (String) -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val sizePx = with(density) { size.toPx() }
    var activeDir by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier
            .size(size)
            .then(
                if (interactive) {
                    Modifier.pointerInput(sizePx) {
                        val cx = sizePx / 2f
                        val cy = sizePx / 2f
                        detectTapGestures(
                            onPress = { offset ->
                                val dx = offset.x - cx
                                val dy = offset.y - cy
                                val dir = if (kotlin.math.abs(dx) > kotlin.math.abs(dy)) {
                                    if (dx > 0) "RIGHT" else "LEFT"
                                } else {
                                    if (dy > 0) "DOWN" else "UP"
                                }
                                activeDir = dir
                                if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onDirectionTap(dir)
                                tryAwaitRelease()
                                activeDir = null
                            }
                        )
                    }
                } else Modifier
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val alpha = opacity.coerceIn(0.2f, 1f)
            val w = this.size.width
            val h = this.size.height
            val center = Offset(w / 2f, h / 2f)
            val outerDiscR = w * 0.48f

            // Subtle recessed circular dish beneath the cross (Xbox / GameHub style)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        theme.socketInner.copy(alpha = 0.65f * alpha),
                        theme.socketOuter.copy(alpha = 0.42f * alpha)
                    ),
                    center = center,
                    radius = outerDiscR
                ),
                radius = outerDiscR,
                center = center
            )
            drawCircle(
                color = theme.outlineColor.copy(alpha = 0.16f * alpha),
                radius = outerDiscR,
                center = center,
                style = Stroke(width = 1.4f)
            )

            // Single unified 12-point cross path (ZERO crossing lines in the center)
            val crossPath = buildUnifiedCrossPath(sizePx = w)

            // Subtle drop shadow under the unified cross
            val shadowPath = Path().apply {
                addPath(crossPath, Offset(0f, 3f))
            }
            drawPath(
                path = shadowPath,
                color = Color.Black.copy(alpha = (if (theme.isLightSurface) 0.24f else 0.55f) * alpha)
            )

            // Cross satin hardware fill
            drawPath(
                path = crossPath,
                brush = Brush.linearGradient(
                    colors = listOf(
                        theme.capLight.copy(alpha = 0.94f * alpha),
                        theme.capMid.copy(alpha = 0.94f * alpha),
                        theme.capDark.copy(alpha = 0.96f * alpha)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                )
            )

            // Single clean perimeter stroke around the unified cross
            drawPath(
                path = crossPath,
                color = if (activeDir != null) accentColor.copy(alpha = 0.78f * alpha) else theme.outlineColor.copy(alpha = 0.36f * alpha),
                style = Stroke(width = 1.8f, join = StrokeJoin.Round)
            )

            // Subtle concave center thumb pivot dimple (doesn't slice the cross!)
            val pivotR = w * 0.115f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        theme.capDark.copy(alpha = 0.85f * alpha),
                        theme.capMid.copy(alpha = 0.55f * alpha)
                    ),
                    center = center + Offset(1.5f, 1.5f),
                    radius = pivotR
                ),
                radius = pivotR,
                center = center
            )
            drawCircle(
                color = theme.outlineColor.copy(alpha = 0.16f * alpha),
                radius = pivotR,
                center = center,
                style = Stroke(width = 1.1f)
            )

            // Crisp minimal chevron glyphs on the 4 arms
            fun drawChevron(cx: Float, cy: Float, dir: String) {
                val r = w * 0.052f
                val path = Path().apply {
                    when (dir) {
                        "UP" -> {
                            moveTo(cx - r, cy + r * 0.45f)
                            lineTo(cx, cy - r * 0.55f)
                            lineTo(cx + r, cy + r * 0.45f)
                        }
                        "DOWN" -> {
                            moveTo(cx - r, cy - r * 0.45f)
                            lineTo(cx, cy + r * 0.55f)
                            lineTo(cx + r, cy - r * 0.45f)
                        }
                        "LEFT" -> {
                            moveTo(cx + r * 0.45f, cy - r)
                            lineTo(cx - r * 0.55f, cy)
                            lineTo(cx + r * 0.45f, cy + r)
                        }
                        else -> {
                            moveTo(cx - r * 0.45f, cy - r)
                            lineTo(cx + r * 0.55f, cy)
                            lineTo(cx - r * 0.45f, cy + r)
                        }
                    }
                }
                val isDirActive = activeDir == dir
                if (isDirActive) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accentColor.copy(alpha = 0.48f * alpha), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = w * 0.16f
                        ),
                        radius = w * 0.16f,
                        center = Offset(cx, cy)
                    )
                }
                drawPath(
                    path = path,
                    color = if (isDirActive) accentColor.copy(alpha = alpha) else theme.glyphMuted.copy(alpha = 0.72f * alpha),
                    style = Stroke(width = 2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            drawChevron(w / 2f, h * 0.21f, "UP")
            drawChevron(w / 2f, h * 0.79f, "DOWN")
            drawChevron(w * 0.21f, h / 2f, "LEFT")
            drawChevron(w * 0.79f, h / 2f, "RIGHT")
        }
    }
}

/**
 * Sleek shoulder / system pill button (LT, LB, RB, RT, SELECT, START) adapted to [theme].
 */
@Composable
fun GameHubPillButton(
    label: String,
    width: Dp = 54.dp,
    height: Dp = 28.dp,
    opacity: Float = 0.88f,
    theme: EmulatorControlTheme = EmulatorControlTheme.GAMEHUB_DARK,
    accentColor: Color = theme.accent,
    hapticEnabled: Boolean = true,
    interactive: Boolean = true,
    modifier: Modifier = Modifier,
    onAction: () -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    var pressed by remember { mutableStateOf(false) }
    val scaleAnim by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "pill_scale"
    )

    Box(
        modifier = modifier
            .size(width, height)
            .graphicsLayer {
                scaleX = scaleAnim
                scaleY = scaleAnim
            }
            .then(
                if (interactive) {
                    Modifier.pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                pressed = true
                                if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onAction()
                                tryAwaitRelease()
                                pressed = false
                            }
                        )
                    }
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val alpha = opacity.coerceIn(0.2f, 1f)
            val corner = CornerRadius(this.size.height / 2f, this.size.height / 2f)
            val fillAlpha = if (theme == EmulatorControlTheme.AETHER_GLASS) 0.62f else 0.88f

            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = if (pressed) {
                        listOf(accentColor.copy(alpha = 0.40f * alpha), theme.capMid.copy(alpha = 0.90f * alpha))
                    } else {
                        listOf(theme.capLight.copy(alpha = fillAlpha * alpha), theme.capDark.copy(alpha = fillAlpha * alpha))
                    }
                ),
                cornerRadius = corner
            )
            drawRoundRect(
                color = if (pressed) accentColor.copy(alpha = alpha) else theme.outlineColor.copy(alpha = 0.34f * alpha),
                cornerRadius = corner,
                style = Stroke(width = if (pressed) 2.2f else 1.5f)
            )
        }
        Text(
            text = label,
            color = if (pressed) accentColor else theme.textPrimary.copy(alpha = opacity.coerceIn(0.45f, 1f)),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.4.sp
        )
    }
}

/**
 * Circular ABXY face button with authentic Xbox colors & surface skin matching [theme].
 */
@Composable
fun GameHubFaceButton(
    letter: String,
    letterColor: Color,
    size: Dp = 44.dp,
    opacity: Float = 0.88f,
    theme: EmulatorControlTheme = EmulatorControlTheme.GAMEHUB_DARK,
    hapticEnabled: Boolean = true,
    interactive: Boolean = true,
    modifier: Modifier = Modifier,
    onAction: () -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    var pressed by remember { mutableStateOf(false) }

    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "face_scale"
    )

    // Keep yellow 'Y' crisp & high-contrast on light white ceramic buttons
    val resolvedLetterColor = if (theme.isLightSurface && letter == "Y") {
        Color(0xFFD97706)
    } else if (theme.isLightSurface && letter == "A") {
        Color(0xFF16A34A)
    } else if (theme.isLightSurface && letter == "X") {
        Color(0xFF0284C7)
    } else if (theme.isLightSurface && letter == "B") {
        Color(0xFFDC2626)
    } else {
        letterColor
    }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .then(
                if (interactive) {
                    Modifier.pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                pressed = true
                                if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onAction()
                                tryAwaitRelease()
                                pressed = false
                            }
                        )
                    }
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val r = this.size.minDimension / 2f - 2f
            val alpha = opacity.coerceIn(0.2f, 1f)
            val surfaceAlpha = if (theme == EmulatorControlTheme.AETHER_GLASS) 0.68f else 0.92f

            if (pressed) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(resolvedLetterColor.copy(alpha = 0.45f * alpha), Color.Transparent),
                        center = center,
                        radius = r * 1.3f
                    ),
                    radius = r * 1.3f,
                    center = center
                )
            }

            // Subtle button shadow
            drawCircle(
                color = Color.Black.copy(alpha = (if (theme.isLightSurface) 0.20f else 0.48f) * alpha),
                radius = r,
                center = center + Offset(0f, 2.5f)
            )

            // Domed hardware button surface
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        theme.capLight.copy(alpha = surfaceAlpha * alpha),
                        theme.capMid.copy(alpha = surfaceAlpha * alpha),
                        theme.capDark.copy(alpha = (surfaceAlpha + 0.05f).coerceAtMost(1f) * alpha)
                    ),
                    start = center - Offset(r, r),
                    end = center + Offset(r, r)
                ),
                radius = r,
                center = center
            )

            // Crisp perimeter rim
            drawCircle(
                color = if (pressed) resolvedLetterColor.copy(alpha = alpha) else theme.outlineColor.copy(alpha = 0.34f * alpha),
                radius = r,
                center = center,
                style = Stroke(width = if (pressed) 2.6f else 1.7f)
            )
        }

        Text(
            text = letter,
            color = resolvedLetterColor.copy(alpha = opacity.coerceIn(0.55f, 1f)),
            fontSize = (size.value * 0.38f).sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

/**
 * GameHub authentic Xbox ABXY diamond (Y top, X left, B right, A bottom).
 */
@Composable
fun GameHubABXYDiamond(
    scale: Float = 1.0f,
    opacity: Float = 0.88f,
    theme: EmulatorControlTheme = EmulatorControlTheme.GAMEHUB_DARK,
    hapticEnabled: Boolean = true,
    interactive: Boolean = true,
    modifier: Modifier = Modifier,
    onActionPressed: (String) -> Unit = {}
) {
    val btnSize = (44f * scale).dp
    val boxSize = (126f * scale).dp

    Box(modifier = modifier.size(boxSize)) {
        GameHubFaceButton(
            letter = "Y",
            letterColor = Color(0xFFFFCA28),
            size = btnSize,
            opacity = opacity,
            theme = theme,
            hapticEnabled = hapticEnabled,
            interactive = interactive,
            modifier = Modifier.align(Alignment.TopCenter),
            onAction = { onActionPressed("Y (Vehículo)") }
        )
        GameHubFaceButton(
            letter = "X",
            letterColor = Color(0xFF42A5F5),
            size = btnSize,
            opacity = opacity,
            theme = theme,
            hapticEnabled = hapticEnabled,
            interactive = interactive,
            modifier = Modifier.align(Alignment.CenterStart),
            onAction = { onActionPressed("X (Saltar / Recargar)") }
        )
        GameHubFaceButton(
            letter = "B",
            letterColor = Color(0xFFEF5350),
            size = btnSize,
            opacity = opacity,
            theme = theme,
            hapticEnabled = hapticEnabled,
            interactive = interactive,
            modifier = Modifier.align(Alignment.CenterEnd),
            onAction = { onActionPressed("B (Atacar / Cancelar)") }
        )
        GameHubFaceButton(
            letter = "A",
            letterColor = Color(0xFF66BB6A),
            size = btnSize,
            opacity = opacity,
            theme = theme,
            hapticEnabled = hapticEnabled,
            interactive = interactive,
            modifier = Modifier.align(Alignment.BottomCenter),
            onAction = { onActionPressed("A (Correr / Aceptar)") }
        )
    }
}

/**
 * Sculpted emulator action button with icon (used in Classic GTA mode).
 */
@Composable
fun EmulatorActionButton(
    icon: ImageVector,
    contentDescription: String,
    size: Dp = 54.dp,
    opacity: Float = 0.88f,
    theme: EmulatorControlTheme = EmulatorControlTheme.GAMEHUB_DARK,
    accentColor: Color = theme.accent,
    hapticEnabled: Boolean = true,
    interactive: Boolean = true,
    modifier: Modifier = Modifier,
    onAction: () -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    var pressed by remember { mutableStateOf(false) }

    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "btn_scale"
    )

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .then(
                if (interactive) {
                    Modifier.pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                pressed = true
                                if (hapticEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onAction()
                                tryAwaitRelease()
                                pressed = false
                            }
                        )
                    }
                } else Modifier
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val r = this.size.minDimension / 2f - 3f
            val alpha = opacity.coerceIn(0.2f, 1f)

            if (pressed) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accentColor.copy(alpha = 0.50f * alpha), Color.Transparent),
                        center = center,
                        radius = r * 1.25f
                    ),
                    radius = r * 1.25f,
                    center = center
                )
            }

            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        theme.capLight.copy(alpha = 0.92f * alpha),
                        theme.capDark.copy(alpha = 0.96f * alpha)
                    ),
                    start = center - Offset(r, r),
                    end = center + Offset(r, r)
                ),
                radius = r,
                center = center
            )

            drawCircle(
                color = if (pressed) accentColor.copy(alpha = alpha) else theme.outlineColor.copy(alpha = 0.36f * alpha),
                radius = r,
                center = center,
                style = Stroke(width = if (pressed) 2.8f else 1.8f)
            )
        }

        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (pressed) accentColor else theme.textPrimary.copy(alpha = opacity.coerceIn(0.45f, 1f)),
            modifier = Modifier.size(size * 0.46f)
        )
    }
}

/**
 * Curved GTA / Emulator right-hand action cluster (for Classic GTA mode).
 */
@Composable
fun EmulatorActionCluster(
    scale: Float = 1.0f,
    opacity: Float = 0.88f,
    theme: EmulatorControlTheme = EmulatorControlTheme.SA_SUNSET,
    hapticEnabled: Boolean = true,
    interactive: Boolean = true,
    modifier: Modifier = Modifier,
    onActionPressed: (String) -> Unit = {}
) {
    val mainBtn = (62f * scale).dp
    val subBtn = (48f * scale).dp

    Box(
        modifier = modifier.size((176f * scale).dp, (152f * scale).dp)
    ) {
        EmulatorActionButton(
            icon = Icons.Default.DirectionsCar,
            contentDescription = "Vehicle",
            size = subBtn,
            opacity = opacity,
            theme = theme,
            accentColor = theme.secondaryAccent,
            hapticEnabled = hapticEnabled,
            interactive = interactive,
            modifier = Modifier.align(Alignment.TopStart),
            onAction = { onActionPressed("Entrar / Salir de vehículo") }
        )

        EmulatorActionButton(
            icon = Icons.Default.ArrowUpward,
            contentDescription = "Jump",
            size = subBtn,
            opacity = opacity,
            theme = theme,
            accentColor = theme.secondaryAccent,
            hapticEnabled = hapticEnabled,
            interactive = interactive,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-10 * scale).dp, y = (6 * scale).dp),
            onAction = { onActionPressed("Saltar / Trepar") }
        )

        EmulatorActionButton(
            icon = Icons.Default.MyLocation,
            contentDescription = "Aim",
            size = subBtn,
            opacity = opacity,
            theme = theme,
            accentColor = theme.secondaryAccent,
            hapticEnabled = hapticEnabled,
            interactive = interactive,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = (4 * scale).dp, y = (-10 * scale).dp),
            onAction = { onActionPressed("Apuntar") }
        )

        EmulatorActionButton(
            icon = Icons.Default.DirectionsRun,
            contentDescription = "Sprint",
            size = subBtn,
            opacity = opacity,
            theme = theme,
            accentColor = theme.accent,
            hapticEnabled = hapticEnabled,
            interactive = interactive,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(x = (4 * scale).dp),
            onAction = { onActionPressed("Correr / Sprint") }
        )

        EmulatorActionButton(
            icon = Icons.Default.GpsFixed,
            contentDescription = "Attack",
            size = mainBtn,
            opacity = opacity,
            theme = theme,
            accentColor = theme.accent,
            hapticEnabled = hapticEnabled,
            interactive = interactive,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(y = (10 * scale).dp),
            onAction = { onActionPressed("Atacar / Disparar") }
        )
    }
}

/**
 * Full GameHub-style virtual Xbox/XInput overlay styled by [TouchHudConfig.theme]:
 * - Top corners: LT / LB and RB / RT shoulder pills
 * - Left: Unified cross D-Pad + L analog stick
 * - Center bottom: SELECT & START micro pills
 * - Right: Colored ABXY diamond + R analog stick
 */
@Composable
fun GameHubVirtualGamepadOverlay(
    config: TouchHudConfig,
    interactive: Boolean = true,
    showTopTriggers: Boolean = true,
    modifier: Modifier = Modifier,
    onInputFeedback: (String) -> Unit = {}
) {
    val s = config.scale
    val op = config.opacity
    val theme = config.theme
    val accent = theme.accent
    val haptic = config.hapticFeedback

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isCompactWidth = maxWidth < 460.dp
        val stickSize = ((if (isCompactWidth) 92f else 112f) * s).dp
        val rightStickSize = ((if (isCompactWidth) 76f else 94f) * s).dp
        val dpadSize = ((if (isCompactWidth) 82f else 98f) * s).dp
        val abxyScale = (if (isCompactWidth) 0.82f else 1.0f) * s

        // Top Shoulders (LT/LB on left, RB/RT on right)
        if (showTopTriggers) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GameHubPillButton(
                        label = "LT",
                        width = (46f * s).dp,
                        height = (26f * s).dp,
                        opacity = op,
                        theme = theme,
                        accentColor = accent,
                        hapticEnabled = haptic,
                        interactive = interactive,
                        onAction = { onInputFeedback("LT (Freno / Apuntar)") }
                    )
                    GameHubPillButton(
                        label = "LB",
                        width = (46f * s).dp,
                        height = (26f * s).dp,
                        opacity = op,
                        theme = theme,
                        accentColor = accent,
                        hapticEnabled = haptic,
                        interactive = interactive,
                        onAction = { onInputFeedback("LB (Radio / Arma anterior)") }
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    GameHubPillButton(
                        label = "RB",
                        width = (46f * s).dp,
                        height = (26f * s).dp,
                        opacity = op,
                        theme = theme,
                        accentColor = accent,
                        hapticEnabled = haptic,
                        interactive = interactive,
                        onAction = { onInputFeedback("RB (Disparar / Freno de mano)") }
                    )
                    GameHubPillButton(
                        label = "RT",
                        width = (46f * s).dp,
                        height = (26f * s).dp,
                        opacity = op,
                        theme = theme,
                        accentColor = accent,
                        hapticEnabled = haptic,
                        interactive = interactive,
                        onAction = { onInputFeedback("RT (Acelerar / Disparar)") }
                    )
                }
            }
        }

        // Bottom Left: Seamless Cross D-Pad + L Stick
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 12.dp, bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (config.showDPadCross) {
                EmulatorDPad(
                    size = dpadSize,
                    opacity = op,
                    theme = theme,
                    accentColor = accent,
                    hapticEnabled = haptic,
                    interactive = interactive,
                    onDirectionTap = { dir -> onInputFeedback("D-Pad: $dir") }
                )
            }
            EmulatorAnalogJoystick(
                size = stickSize,
                stickLabel = "L",
                opacity = op,
                theme = theme,
                accentColor = accent,
                hapticEnabled = haptic,
                interactive = interactive,
                onMove = { x, y ->
                    onInputFeedback(
                        if (x == 0f && y == 0f) "${theme.displayName} listo"
                        else String.format("Stick L  X:%.2f  Y:%.2f", x, -y)
                    )
                }
            )
        }

        // Center Bottom: SELECT & START micro pills
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GameHubPillButton(
                label = "SELECT",
                width = (58f * s).dp,
                height = (23f * s).dp,
                opacity = op,
                theme = theme,
                accentColor = accent,
                hapticEnabled = haptic,
                interactive = interactive,
                onAction = { onInputFeedback("SELECT (Cámara)") }
            )
            GameHubPillButton(
                label = "START",
                width = (56f * s).dp,
                height = (23f * s).dp,
                opacity = op,
                theme = theme,
                accentColor = accent,
                hapticEnabled = haptic,
                interactive = interactive,
                onAction = { onInputFeedback("START (Menú / Mapa)") }
            )
        }

        // Bottom Right: ABXY Diamond + R Stick
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GameHubABXYDiamond(
                scale = abxyScale,
                opacity = op,
                theme = theme,
                hapticEnabled = haptic,
                interactive = interactive,
                onActionPressed = { action -> onInputFeedback(action) }
            )
            EmulatorAnalogJoystick(
                size = rightStickSize,
                stickLabel = "R",
                opacity = op,
                theme = theme,
                accentColor = accent,
                hapticEnabled = haptic,
                interactive = interactive,
                onMove = { x, y ->
                    onInputFeedback(
                        if (x == 0f && y == 0f) "${theme.displayName} listo"
                        else String.format("Cámara R  X:%.2f  Y:%.2f", x, -y)
                    )
                }
            )
        }
    }
}
