package kz.rama.tracker.ui

import android.annotation.SuppressLint
import android.content.Context
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleResumeEffect

@SuppressLint("ViewConstructor")
private class CoinView(context: Context, val coin: CoinRenderer) : GLSurfaceView(context) {
    private var lastX = 0f
    private var lastY = 0f

    init {
        setEGLContextClientVersion(2)
        setEGLConfigChooser(MsaaConfigChooser())
        setRenderer(coin)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_MOVE ->
                coin.drag((event.x - lastX) / width * 4f, (event.y - lastY) / width * 3f)
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> coin.release()
        }
        lastX = event.x
        lastY = event.y
        return true
    }
}

/** 3D кіреберіс. Лентаға тек пайдаланушы батырманы басқанда ғана өтеді. */
@Composable
fun Intro(onEnter: () -> Unit) {
    val context = LocalContext.current
    val night = LocalNight.current
    val animate = remember { animationsEnabled(context) }
    val view = remember { CoinView(context, CoinRenderer(animate)) }
    val exit = remember { Animatable(0f) }
    var leaving by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { snapshotFlow { night.value }.collect { view.coin.night = it } }
    LaunchedEffect(Unit) { snapshotFlow { exit.value }.collect { view.coin.exit = it } }
    LifecycleResumeEffect(Unit) {
        view.onResume()
        onPauseOrDispose { view.onPause() }
    }
    LaunchedEffect(leaving) {
        if (leaving) {
            exit.animateTo(1f, tween(1000, easing = FastOutSlowInEasing))
            onEnter()
        }
    }

    Box(Modifier.fillMaxSize()) {
        AndroidView({ view }, Modifier.fillMaxSize())
        Column(
            Modifier
                .align(Alignment.TopCenter)
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 32.dp)
                .graphicsLayer { alpha = (1 - exit.value * 3).coerceIn(0f, 1f) },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                "Бағам трекері",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
        }
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding()
                .padding(24.dp)
                .graphicsLayer { alpha = (1 - exit.value * 3).coerceIn(0f, 1f) },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                "Монетаны саусақпен айналдырып көріңіз",
                Modifier.padding(bottom = 16.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
            Button(
                onClick = { leaving = true },
                modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth().height(56.dp),
            ) {
                Text("Бағамдарды ашу", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
