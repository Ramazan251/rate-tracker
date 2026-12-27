package kz.rama.tracker.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kz.rama.tracker.data.Assets
import kz.rama.tracker.formatRate
import java.util.Locale

/** Барлық көріністерге ортақ сағат. Жүйеде анимация өшірулі болса, бір кадрда тұрады. */
@Composable
fun rememberSceneClock(): State<Float> {
    val enabled = animationsEnabled(LocalContext.current)
    return if (!enabled) remember { mutableFloatStateOf(2f) } else produceState(0f) {
        val start = withFrameNanos { it }
        while (true) withFrameNanos { value = (it - start) / 1e9f }
    }
}

private val signs = mapOf("KZT" to "₸", "RUB" to "₽", "USD" to "$", "EUR" to "€", "GBP" to "£", "CNY" to "¥", "TRY" to "₺")

@Composable
fun RateCard(
    base: String,
    quote: String,
    rate: Double?,
    change: Double?,
    clock: State<Float>,
    modifier: Modifier = Modifier,
    footer: @Composable () -> Unit = {},
) {
    val asset = Assets.all.first { it.code == base }
    val scene = scenes.getValue(base)
    val night = LocalNight.current
    val mood by animateFloatAsState(mood(change, asset.isCrypto || Assets.isCrypto(quote)), tween(900), label = "mood")
    Surface(
        modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column {
            Box(Modifier.fillMaxWidth().heightIn(min = 184.dp)) {
                Canvas(Modifier.matchParentSize()) {
                    val n = night.value
                    val sky = lerp(scene.skyDay, scene.skyNight, n)
                    drawRect(sky)
                    clipRect { scene.draw(this, clock.value, mood, n) }
                    // Мәтін оқылуы үшін сол жақ көмескіленеді.
                    drawRect(
                        Brush.horizontalGradient(
                            0f to sky, 0.42f to sky.copy(alpha = 0.92f), 0.62f to sky.copy(alpha = 0f),
                        )
                    )
                }
                Column(Modifier.padding(16.dp).fillMaxWidth(0.56f)) {
                    Text("1 $base", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(asset.title, style = MaterialTheme.typography.bodySmall)
                    Text(
                        rate?.let { "${formatRate(it)} ${signs[quote] ?: quote}" } ?: "Күтілуде",
                        Modifier.padding(top = 8.dp),
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Text(
                        changeText(change),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        scene.caption(change),
                        Modifier.padding(top = 8.dp).fillMaxWidth(0.8f),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            footer()
        }
    }
}

private fun changeText(change: Double?): String = when {
    change == null -> "Тәуліктік өзгеріс белгісіз"
    change >= FLAT_PERCENT -> String.format(Locale.US, "▲ %.2f%% тәулікте", change)
    change <= -FLAT_PERCENT -> String.format(Locale.US, "▼ %.2f%% тәулікте", -change)
    else -> "Тәулікте өзгеріссіз"
}
