package kz.rama.tracker.ui

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

val PaperDay = Color(0xFFEEF3EE)
val PaperNight = Color(0xFF0C1716)
private val InkDay = Color(0xFF12302D)
private val InkNight = Color(0xFFE3EEE9)

private val dayScheme = lightColorScheme(
    primary = Color(0xFF00635B),
    onPrimary = Color.White,
    background = PaperDay,
    onBackground = InkDay,
    surface = PaperDay,
    onSurface = InkDay,
    onSurfaceVariant = Color(0xFF46605C),
    surfaceContainer = Color(0xFFF9FCF8),
    surfaceContainerHigh = Color(0xFFF9FCF8),
    secondaryContainer = Color(0xFFCBE5DD),
    onSecondaryContainer = InkDay,
    outline = Color(0xFF6F8984),
    outlineVariant = Color(0xFFBFD0CB),
    error = Color(0xFFA8321F),
)

private val nightScheme = darkColorScheme(
    primary = Color(0xFFE9C46A),
    onPrimary = Color(0xFF2B2000),
    background = PaperNight,
    onBackground = InkNight,
    surface = PaperNight,
    onSurface = InkNight,
    onSurfaceVariant = Color(0xFFA3B9B3),
    surfaceContainer = Color(0xFF162523),
    surfaceContainerHigh = Color(0xFF1C2E2B),
    secondaryContainer = Color(0xFF2B423E),
    onSecondaryContainer = InkNight,
    outline = Color(0xFF7E9690),
    outlineVariant = Color(0xFF2F4540),
    error = Color(0xFFFFB4A2),
)

private val typography = Typography().let {
    it.copy(
        headlineMedium = TextStyle(
            fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 28.sp,
            lineHeight = 34.sp,
        ),
        displaySmall = TextStyle(
            fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 36.sp,
            lineHeight = 42.sp,
        ),
    )
}

/** 0 — күн, 1 — түн. Тема ауысқанда барлық көрініс бірге күннен түнге ауысады. */
val LocalNight = staticCompositionLocalOf<State<Float>> { mutableFloatStateOf(0f) }

@Composable
fun RateTheme(dark: Boolean, content: @Composable () -> Unit) {
    val night = animateFloatAsState(if (dark) 1f else 0f, tween(500), label = "night")
    CompositionLocalProvider(LocalNight provides night) {
        MaterialTheme(if (dark) nightScheme else dayScheme, typography = typography, content = content)
    }
}

fun animationsEnabled(context: Context) = Settings.Global.getFloat(
    context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f
) > 0f

/** Банкноттардағыдай гильош өрнегі салынған фон. */
@Composable
fun Backdrop(content: @Composable BoxScope.() -> Unit) {
    val night = LocalNight.current
    Box(
        Modifier.fillMaxSize().drawWithCache {
            val top = rosette(Offset(size.width * 0.95f, size.height * 0.10f), size.width * 0.62f, 9)
            val bottom = rosette(Offset(size.width * 0.02f, size.height * 0.88f), size.width * 0.75f, 14)
            val stroke = Stroke(1.dp.toPx())
            onDrawBehind {
                val n = night.value
                drawRect(lerp(PaperDay, PaperNight, n))
                val teal = lerp(Color(0x1C00796B), Color(0x264DB6A5), n)
                val gold = lerp(Color(0x2EB07A10), Color(0x26E9C46A), n)
                top.forEach { drawPath(it, teal, style = stroke) }
                bottom.forEach { drawPath(it, gold, style = stroke) }
            }
        },
        content = content,
    )
}

private fun rosette(center: Offset, radius: Float, petals: Int): List<Path> = List(12) { i ->
    val phase = i / 12f * 2 * PI.toFloat()
    Path().apply {
        val steps = 480
        for (s in 0..steps) {
            val a = s / steps.toFloat() * 2 * PI.toFloat()
            val r = radius * (0.74f + 0.2f * sin(petals * a + phase) + 0.04f * cos(2 * petals * a - phase))
            val x = center.x + r * cos(a)
            val y = center.y + r * sin(a)
            if (s == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
}
