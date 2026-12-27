package kz.rama.tracker.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Валютаның тірі көрінісі. [draw] параметрлері: t — секунд, m — көңіл күй (-1 құлдырау … +1 өсу),
 * n — түн деңгейі (0 күн … 1 түн).
 */
class Scene(
    val skyDay: Color,
    val skyNight: Color,
    val up: String,
    val down: String,
    val flat: String,
    val draw: DrawScope.(t: Float, m: Float, n: Float) -> Unit,
) {
    fun caption(change: Double?) = when {
        change == null || abs(change) < FLAT_PERCENT -> flat
        change > 0 -> up
        else -> down
    }
}

const val FLAT_PERCENT = 0.01

/** Аз өзгеріс те көрінуі үшін көңіл күй 0.25-тен басталады. */
fun mood(change: Double?, crypto: Boolean): Float {
    if (change == null || abs(change) < FLAT_PERCENT) return 0f
    val full = if (crypto) 4.0 else 1.0
    return (sign(change) * (0.25 + 0.75 * minOf(1.0, abs(change) / full))).toFloat()
}

val scenes: Map<String, Scene> = mapOf(
    "USD" to Scene(
        Color(0xFFD5E8DC), Color(0xFF10241F),
        "Терезелер жанып, қала биіктеп жатыр",
        "Шамдар сөніп, қала аласарып барады",
        "Қала тыныш, бәрі орнында",
    ) { t, m, n -> city(t, m, n) },
    "EUR" to Scene(
        Color(0xFFD6E0F5), Color(0xFF111B3A),
        "Он екі жұлдыз шеңберін кеңейтті",
        "Жұлдыздар шеңберден төмен сырғып барады",
        "Жұлдыздар бір қалыпта айналып тұр",
    ) { t, m, n -> stars(t, m, n) },
    "KZT" to Scene(
        Color(0xFFC9EBF0), Color(0xFF0B2A36),
        "Дала үстінен күн көтерілді, қыран самғап жүр",
        "Күн ұясына батып, қыран төмендеді",
        "Қыран дала үстінде қалықтап тұр",
    ) { t, m, n -> steppe(t, m, n) },
    "RUB" to Scene(
        Color(0xFFE1E8F1), Color(0xFF17202F),
        "Қар жерден аспанға қарай ұшып жатыр",
        "Қалың қар басып барады",
        "Қар ауада қалқып тұр",
    ) { t, m, n -> snow(t, m, n) },
    "CNY" to Scene(
        Color(0xFFF7DDD3), Color(0xFF311316),
        "Қызыл шамдар аспанға көтерілді",
        "Шамдар төмен түсіп, жарығы бәсеңдеді",
        "Шамдар желмен тербеліп тұр",
    ) { t, m, n -> lanterns(t, m, n) },
    "GBP" to Scene(
        Color(0xFFE3E0EC), Color(0xFF1F1B30),
        "Мұнара сағаты алға жүгірді",
        "Жаңбыр құйып, сағат кері кетті",
        "Сағат бірқалыпты соғып тұр",
    ) { t, m, n -> clock(t, m, n) },
    "TRY" to Scene(
        Color(0xFFFBE3CB), Color(0xFF33201A),
        "Әуе шарлары жартастардан биікке шықты",
        "Шарлар жерге қонып жатыр",
        "Шарлар аңғар үстінде қалқып тұр",
    ) { t, m, n -> balloons(t, m, n) },
    "BTC" to Scene(
        Color(0xFFFBE6C2), Color(0xFF2C1F0C),
        "Тізбекке жаңа блоктар қаланып жатыр",
        "Блоктар мұнарадан құлап жатыр",
        "Блоктар берік тұр",
    ) { t, m, n -> blocks(t, m, n) },
    "ETH" to Scene(
        Color(0xFFDDDDF3), Color(0xFF191A35),
        "Кристалл биікке көтеріліп, жылдам айналды",
        "Кристалл төмендеп, сынықтары шашырады",
        "Кристалл баяу айналып тұр",
    ) { t, m, n -> crystal(t, m, n) },
    "USDT" to Scene(
        Color(0xFFCDEBE1), Color(0xFF0A2925),
        "Толқын қайықты сәл көтерді",
        "Толқын қайықты сәл шайқады",
        "Қайық зәкірде, теңіз тынық",
    ) { t, m, n -> boat(t, m, n) },
    "SOL" to Scene(
        Color(0xFFD9F2EC), Color(0xFF151334),
        "Жарық ағыны алға атылды",
        "Жарық ағыны кері бұрылды",
        "Жарық ағыны баяулады",
    ) { t, m, n -> streaks(t, m, n) },
    "BNB" to Scene(
        Color(0xFFF9EDBE), Color(0xFF2A2410),
        "Ара ұясы балға толып жатыр",
        "Ұядағы бал азайып барады",
        "Ара ұяны айналып жүр",
    ) { t, m, n -> honey(t, m, n) },
    "TON" to Scene(
        Color(0xFFD0E8F8), Color(0xFF0C2338),
        "Қағаз ұшақ биікке бет алды",
        "Қағаз ұшақ төмен сорғалады",
        "Қағаз ұшақ түзу ұшып барады",
    ) { t, m, n -> plane(t, m, n) },
)

private const val TAU = (2 * PI).toFloat()
private fun fract(x: Float) = x - floor(x)

/** Тұрақты "кездейсоқ" сан: 0..1. */
private fun rnd(i: Int, k: Int = 0) = fract(sin(i * 127.1f + k * 311.7f) * 43758.547f)

private fun polygon(a: Offset, b: Offset, c: Offset, d: Offset = a) = Path().apply {
    moveTo(a.x, a.y)
    lineTo(b.x, b.y)
    lineTo(c.x, c.y)
    lineTo(d.x, d.y)
    close()
}

private fun DrawScope.glow(center: Offset, radius: Float, color: Color) = drawCircle(
    Brush.radialGradient(listOf(color, color.copy(alpha = 0f)), center, radius), radius, center,
)

private fun DrawScope.city(t: Float, m: Float, n: Float) {
    val w = size.width
    val h = size.height
    val body = lerp(Color(0xFF4E8571), Color(0xFF24483D), n)
    val back = lerp(Color(0xFFA5CBB8), Color(0xFF193329), n)
    val lit = lerp(Color(0xFFFFE9A3), Color(0xFFFFD56B), n)
    val dim = lerp(Color(0xFF3C6E5C), Color(0xFF1A352D), n)
    val grow = 0.72f + 0.28f * m
    for (i in 0 until 9) {
        val bh = h * (0.25f + 0.35f * rnd(i, 9)) * grow
        drawRect(back, Offset(w * (0.40f + i * 0.07f), h - bh), Size(w * 0.06f, bh))
    }
    val heights = floatArrayOf(0.40f, 0.62f, 0.88f, 0.70f, 0.50f, 0.78f)
    val tw = w * 0.082f
    heights.forEachIndexed { i, k ->
        val x = w * (0.47f + i * 0.088f)
        val bh = h * k * grow
        drawRect(body, Offset(x, h - bh), Size(tw, bh))
        if (i == 2 || i == 5) {
            drawLine(body, Offset(x + tw / 2, h - bh), Offset(x + tw / 2, h - bh - h * 0.09f), h * 0.012f)
            val blink = 0.4f + 0.6f * abs(sin(t * 2 + i))
            drawCircle(Color(0xFFE2543E).copy(alpha = blink), h * 0.014f, Offset(x + tw / 2, h - bh - h * 0.09f))
        }
        val cell = h * 0.075f
        val rows = (bh / cell).toInt()
        for (r in 0 until rows) for (c in 0 until 3) {
            val id = i * 97 + r * 7 + c
            val on = rnd(id, floor(t * 0.35f + rnd(id)).toInt() % 50) < 0.45f + 0.45f * m
            drawRect(
                if (on) lit else dim,
                Offset(x + tw * (0.14f + c * 0.27f), h - bh + cell * (r + 0.35f)),
                Size(tw * 0.18f, cell * 0.45f),
            )
        }
    }
}

private fun star(c: Offset, r: Float, spin: Float) = Path().apply {
    for (i in 0 until 10) {
        val a = -PI.toFloat() / 2 + spin + i * TAU / 10
        val k = if (i % 2 == 0) r else r * 0.42f
        if (i == 0) moveTo(c.x + k * cos(a), c.y + k * sin(a)) else lineTo(c.x + k * cos(a), c.y + k * sin(a))
    }
    close()
}

private fun DrawScope.stars(t: Float, m: Float, n: Float) {
    val h = size.height
    val c = Offset(size.width * 0.74f, h * 0.5f)
    val gold = lerp(Color(0xFFC98A00), Color(0xFFFFD24A), n)
    val rx = h * (0.40f + 0.10f * m)
    glow(c, rx * 1.3f, lerp(Color(0xFF7C9BE8), Color(0xFF3A57B8), n).copy(alpha = 0.45f))
    for (i in 0 until 12) {
        val a = i * TAU / 12 + t * (0.25f + 0.2f * maxOf(m, 0f))
        val depth = 0.5f + 0.5f * sin(a)
        val sag = maxOf(-m, 0f) * h * 0.26f * fract(t * 0.18f + rnd(i))
        val p = Offset(c.x + rx * cos(a), c.y + rx * 0.72f * sin(a) + sag)
        val fade = 1f - 0.7f * (sag / (h * 0.26f))
        drawPath(star(p, h * (0.045f + 0.03f * depth), t * 0.4f), gold.copy(alpha = fade * (0.55f + 0.45f * depth)))
    }
}

private fun DrawScope.steppe(t: Float, m: Float, n: Float) {
    val w = size.width
    val h = size.height
    val sun = Offset(w * 0.74f, h * (0.56f - 0.24f * m))
    val gold = lerp(Color(0xFFF2B21B), Color(0xFFFFCC4D), n)
    glow(sun, h * 0.55f, gold.copy(alpha = 0.45f))
    rotate(t * 5f, sun) {
        for (i in 0 until 32) rotate(i * 360f / 32, sun) {
            drawPath(
                polygon(
                    Offset(sun.x - h * 0.012f, sun.y - h * 0.18f),
                    Offset(sun.x + h * 0.012f, sun.y - h * 0.18f),
                    Offset(sun.x, sun.y - h * 0.25f),
                ),
                gold,
            )
        }
    }
    drawCircle(gold, h * 0.155f, sun)
    fun hill(base: Float, amp: Float, phase: Float, color: Color) {
        val p = Path().apply {
            moveTo(0f, h)
            for (i in 0..24) {
                val x = i / 24f
                lineTo(x * w, h * (base - amp * sin(x * 5f + phase)))
            }
            lineTo(w, h)
            close()
        }
        drawPath(p, color)
    }
    hill(0.80f, 0.06f, 0.6f, lerp(Color(0xFF8FC2A8), Color(0xFF16443F), n))
    hill(0.90f, 0.05f, 2.6f, lerp(Color(0xFF5B9E83), Color(0xFF0F332F), n))
    val e = Offset(w * (0.72f + 0.14f * sin(t * 0.45f)), h * (0.40f - 0.17f * m + 0.04f * sin(t * 0.9f)))
    val flap = sin(t * (3f + 2f * maxOf(m, 0f))) * 0.06f
    val s = h * 0.24f
    val ink = lerp(Color(0xFF3A2A17), Color(0xFFF6E7C4), n)
    drawPath(
        Path().apply {
            moveTo(e.x - s, e.y - s * (0.22f + flap * 3))
            quadraticTo(e.x - s * 0.45f, e.y - s * 0.38f, e.x, e.y - s * 0.05f)
            quadraticTo(e.x + s * 0.45f, e.y - s * 0.38f, e.x + s, e.y - s * (0.22f + flap * 3))
            quadraticTo(e.x + s * 0.45f, e.y - s * 0.08f, e.x + s * 0.1f, e.y + s * 0.12f)
            lineTo(e.x + s * 0.12f, e.y + s * 0.32f)
            lineTo(e.x - s * 0.12f, e.y + s * 0.32f)
            lineTo(e.x - s * 0.1f, e.y + s * 0.12f)
            quadraticTo(e.x - s * 0.45f, e.y - s * 0.08f, e.x - s, e.y - s * (0.22f + flap * 3))
            close()
        },
        ink,
    )
    drawOval(ink, Offset(e.x - s * 0.09f, e.y - s * 0.26f), Size(s * 0.18f, s * 0.3f))
    drawPath(polygon(Offset(e.x - s * 0.05f, e.y - s * 0.22f), Offset(e.x + s * 0.05f, e.y - s * 0.22f), Offset(e.x, e.y - s * 0.34f)), Color(0xFFE59A1C))
}

private fun DrawScope.snow(t: Float, m: Float, n: Float) {
    val w = size.width
    val h = size.height
    val wall = lerp(Color(0xFFB9C7DA), Color(0xFF2C3A54), n)
    val colors = listOf(Color(0xFF4C78B8), Color(0xFFC79A2B), Color(0xFFB64B45))
    val xs = floatArrayOf(0.60f, 0.76f, 0.91f)
    val tops = floatArrayOf(0.52f, 0.34f, 0.56f)
    for (i in 0..2) {
        val x = w * xs[i]
        val y = h * tops[i]
        val r = h * if (i == 1) 0.13f else 0.10f
        drawRect(wall, Offset(x - r * 0.72f, y + r), Size(r * 1.44f, h))
        val dome = Path().apply {
            moveTo(x, y - r * 1.5f)
            cubicTo(x + r * 0.1f, y - r * 0.7f, x + r * 1.35f, y - r * 0.4f, x + r * 0.72f, y + r)
            lineTo(x - r * 0.72f, y + r)
            cubicTo(x - r * 1.35f, y - r * 0.4f, x - r * 0.1f, y - r * 0.7f, x, y - r * 1.5f)
            close()
        }
        drawPath(dome, lerp(colors[i], lerp(colors[i], Color.Black, 0.25f), n))
        drawRoundRect(
            lerp(Color(0xFF61748F), Color(0xFFFFD98A), n),
            Offset(x - r * 0.18f, y + r * 1.7f), Size(r * 0.36f, r * 0.9f), CornerRadius(r * 0.18f),
        )
    }
    val ground = h * (0.93f - 0.07f * maxOf(-m, 0f))
    drawOval(lerp(Color.White, Color(0xFFB8C6DC), n), Offset(w * 0.30f, ground), Size(w * 0.95f, h * 0.4f))
    val flake = lerp(Color(0xFF7F9BC4), Color.White, n)
    val count = if (m < 0) 60 else 36
    for (i in 0 until count) {
        val speed = (0.05f + 0.10f * rnd(i, 1)) * if (m == 0f) 0.15f else -m * 1.6f
        val x = w * (0.38f + 0.64f * rnd(i)) + sin(t + i) * h * 0.03f
        drawCircle(flake.copy(alpha = 0.85f), h * (0.008f + 0.011f * rnd(i, 3)), Offset(x, h * fract(rnd(i, 2) + t * speed)))
    }
}

private fun DrawScope.lanterns(t: Float, m: Float, n: Float) {
    val w = size.width
    val h = size.height
    val red = lerp(Color(0xFFD03A2B), Color(0xFFE5493A), n)
    val gold = Color(0xFFE8B33C)
    for (i in 0..2) {
        val r = h * (0.17f - 0.025f * i)
        val c = Offset(
            w * floatArrayOf(0.74f, 0.55f, 0.91f)[i] + sin(t * 0.8f + i * 2) * h * 0.03f,
            h * (floatArrayOf(0.46f, 0.62f, 0.60f)[i] - 0.20f * m + 0.03f * sin(t * 1.1f + i * 1.7f)),
        )
        val light = 0.55f + 0.35f * m
        glow(c, r * 2.3f, Color(0xFFFF9A4A).copy(alpha = light * (0.45f + 0.3f * n)))
        rotate(sin(t * 0.8f + i * 2) * 5f, c) {
            drawLine(gold, Offset(c.x, c.y - r * 1.5f), Offset(c.x, c.y - r * 0.8f), h * 0.01f)
            drawOval(red, Offset(c.x - r, c.y - r * 0.82f), Size(r * 2, r * 1.64f))
            drawOval(
                Color(0xFFFFC46B).copy(alpha = light * 0.75f),
                Offset(c.x - r * 0.5f, c.y - r * 0.7f), Size(r, r * 1.4f),
            )
            for (k in listOf(0.35f, 0.72f)) drawOval(
                Color(0x669A1D14), Offset(c.x - r * k, c.y - r * 0.82f), Size(r * 2 * k, r * 1.64f),
                style = Stroke(h * 0.008f),
            )
            for (s in listOf(-0.92f, 0.76f)) drawRoundRect(
                gold, Offset(c.x - r * 0.4f, c.y + r * s), Size(r * 0.8f, r * 0.17f), CornerRadius(r * 0.05f),
            )
            for (k in -2..2) drawLine(
                gold, Offset(c.x + k * r * 0.1f, c.y + r * 0.93f),
                Offset(c.x + k * r * 0.13f, c.y + r * 1.45f), h * 0.007f,
            )
        }
    }
}

private fun DrawScope.clock(t: Float, m: Float, n: Float) {
    val w = size.width
    val h = size.height
    val stone = lerp(Color(0xFFA594B8), Color(0xFF4A4066), n)
    val dark = lerp(Color(0xFF6D5C86), Color(0xFF332B4B), n)
    val c = Offset(w * 0.77f, h * 0.48f)
    val r = h * 0.21f
    drawRect(stone, Offset(c.x - r * 1.25f, c.y - r * 1.25f), Size(r * 2.5f, h))
    drawPath(polygon(Offset(c.x - r * 1.35f, c.y - r * 1.2f), Offset(c.x + r * 1.35f, c.y - r * 1.2f), Offset(c.x, c.y - r * 2.5f)), dark)
    for (k in -1..1) drawRect(dark, Offset(c.x + k * r * 0.7f - r * 0.14f, c.y + r * 1.4f), Size(r * 0.28f, h))
    glow(c, r * 1.9f, Color(0xFFFFE6A0).copy(alpha = 0.5f * n))
    drawCircle(lerp(Color(0xFFFDFBF3), Color(0xFFFFEDB8), n), r, c)
    drawCircle(dark, r, c, style = Stroke(h * 0.02f))
    for (i in 0 until 12) rotate(i * 30f, c) {
        drawLine(dark, Offset(c.x, c.y - r * 0.86f), Offset(c.x, c.y - r * 0.7f), h * 0.012f)
    }
    val turn = if (m == 0f) floor(t) * 6f else t * 90f * m
    val hand = Color(0xFF2C2440)
    rotate(turn, c) { drawLine(hand, c, Offset(c.x, c.y - r * 0.76f), h * 0.018f, StrokeCap.Round) }
    rotate(turn / 12 + 60f, c) { drawLine(hand, c, Offset(c.x, c.y - r * 0.48f), h * 0.026f, StrokeCap.Round) }
    drawCircle(hand, h * 0.018f, c)
    if (m < 0) {
        val rain = lerp(Color(0xFF7A86B5), Color(0xFFA9B4E6), n).copy(alpha = 0.7f)
        for (i in 0 until 34) {
            val y = h * (fract(rnd(i) + t * (0.9f + 0.4f * rnd(i, 1))) * 1.2f - 0.1f)
            val x = w * (0.42f + 0.62f * rnd(i, 2)) - y * 0.12f
            drawLine(rain, Offset(x, y), Offset(x - h * 0.012f, y + h * 0.09f), h * 0.007f)
        }
    }
}

private fun DrawScope.balloons(t: Float, m: Float, n: Float) {
    val w = size.width
    val h = size.height
    val rock = lerp(Color(0xFFDDA877), Color(0xFF5D3A2C), n)
    for (i in 0 until 7) {
        val x = w * (0.40f + i * 0.1f)
        val rh = h * (0.16f + 0.18f * rnd(i, 4))
        drawPath(
            Path().apply {
                moveTo(x - w * 0.07f, h)
                quadraticTo(x - w * 0.02f, h - rh * 0.6f, x, h - rh)
                quadraticTo(x + w * 0.03f, h - rh * 0.6f, x + w * 0.08f, h)
                close()
            },
            if (i % 2 == 0) rock else lerp(rock, Color.Black, 0.12f),
        )
    }
    val tones = listOf(
        Color(0xFFD5402F) to Color(0xFFFFE2B8),
        Color(0xFF1E8A8A) to Color(0xFFFFC857),
        Color(0xFF8B3F87) to Color(0xFFF7B7A3),
    )
    for (i in 0..2) {
        val r = h * floatArrayOf(0.19f, 0.13f, 0.11f)[i]
        val c = Offset(
            w * floatArrayOf(0.75f, 0.57f, 0.92f)[i] + sin(t * 0.35f + i * 2) * w * 0.02f,
            h * (floatArrayOf(0.44f, 0.50f, 0.56f)[i] - 0.20f * m + 0.025f * sin(t * 0.8f + i)),
        )
        val (a, b) = tones[i]
        val rope = lerp(Color(0xFF6B4630), Color(0xFFD9B99B), n)
        for (s in listOf(-1f, 1f)) drawLine(rope, Offset(c.x + s * r * 0.4f, c.y + r * 0.8f), Offset(c.x + s * r * 0.16f, c.y + r * 1.5f), h * 0.006f)
        val flame = 0.5f + 0.5f * sin(t * 9 + i * 3)
        if (m >= 0) glow(Offset(c.x, c.y + r * 1.15f), r * (0.4f + 0.25f * flame * (0.4f + m)), Color(0xFFFFA62B))
        for (k in listOf(1f, 0.68f, 0.3f)) {
            val rx = r * k
            drawPath(
                Path().apply {
                    moveTo(c.x, c.y - r)
                    cubicTo(c.x + rx * 1.35f, c.y - r, c.x + rx * 1.2f, c.y + r * 0.35f, c.x + rx * 0.36f, c.y + r)
                    lineTo(c.x - rx * 0.36f, c.y + r)
                    cubicTo(c.x - rx * 1.2f, c.y + r * 0.35f, c.x - rx * 1.35f, c.y - r, c.x, c.y - r)
                    close()
                },
                if (k == 0.68f) b else a,
            )
        }
        drawRoundRect(rope, Offset(c.x - r * 0.2f, c.y + r * 1.45f), Size(r * 0.4f, r * 0.3f), CornerRadius(r * 0.06f))
    }
}

private fun DrawScope.cube(c: Offset, s: Float, color: Color, alpha: Float = 1f) {
    val dx = s * 0.866f
    val top = polygon(Offset(c.x, c.y - s), Offset(c.x + dx, c.y - s / 2), c, Offset(c.x - dx, c.y - s / 2))
    val left = polygon(Offset(c.x - dx, c.y - s / 2), c, Offset(c.x, c.y + s), Offset(c.x - dx, c.y + s / 2))
    val right = polygon(Offset(c.x + dx, c.y - s / 2), c, Offset(c.x, c.y + s), Offset(c.x + dx, c.y + s / 2))
    drawPath(top, lerp(color, Color.White, 0.35f), alpha)
    drawPath(left, color, alpha)
    drawPath(right, lerp(color, Color.Black, 0.28f), alpha)
    val seam = lerp(color, Color.Black, 0.5f)
    for (side in listOf(left, right)) drawPath(side, seam, alpha * 0.55f, Stroke(s * 0.05f))
}

private fun DrawScope.blocks(t: Float, m: Float, n: Float) {
    val h = size.height
    val s = h * 0.145f
    val orange = lerp(Color(0xFFF0921E), Color(0xFFE8891A), n)
    val x = size.width * 0.76f
    val floorY = h * 0.92f
    fun side(col: Int, dir: Int, count: Int) {
        val cx = x + dir * col * s * 0.866f * 2
        for (i in 0 until count) cube(Offset(cx, floorY - i * s), s, lerp(orange, Color(0xFFB9640B), 0.25f * col))
    }
    side(1, -1, 2)
    side(1, 1, 1)
    val stack = 3 + if (m > 0) 1 else 0
    for (i in 0 until stack) cube(Offset(x, floorY - i * s), s, orange)
    val topY = floorY - stack * s
    val p = fract(t * 0.45f)
    if (m > 0) {
        // Жаңа блок жоғарыдан түсіп, орнына отырады.
        val fall = minOf(1f, p * 2f)
        val y = topY - (1 - fall * fall) * h * 0.55f
        cube(Offset(x, y), s, Color(0xFFFFC04D), if (p > 0.85f) (1 - p) / 0.15f else 1f)
    } else if (m < 0) {
        val dir = if (floor(t * 0.45f).toInt() % 2 == 0) 1f else -1f
        val c = Offset(x + dir * p * s * 3f, topY - sin(p * PI.toFloat()) * s * 0.5f + p * p * h * 0.75f)
        rotate(dir * p * 160f, c) { cube(c, s * 0.9f, Color(0xFFC9552A), 1f - p * p) }
    }
}

private fun DrawScope.crystal(t: Float, m: Float, n: Float) {
    val h = size.height
    val c = Offset(size.width * 0.76f, h * (0.50f - 0.08f * m + 0.03f * sin(t * 1.2f)))
    val r = h * 0.36f
    val a = t * (0.6f + 0.9f * maxOf(m, 0f))
    val base = lerp(Color(0xFF6F78D8), Color(0xFF8D97FF), n)
    glow(c, r * 1.5f, base.copy(alpha = 0.35f + 0.2f * m))
    val tilt = 0.28f
    fun project(x: Float, y: Float, z: Float): FloatArray {
        val y2 = y * cos(tilt) - z * sin(tilt)
        val z2 = y * sin(tilt) + z * cos(tilt)
        val k = r * 3f / (3f - z2)
        return floatArrayOf(c.x + x * k, c.y - y2 * k, z2)
    }
    val ring = List(4) { i -> project(0.62f * cos(a + i * TAU / 4), 0f, 0.62f * sin(a + i * TAU / 4)) }
    val faces = buildList {
        for (i in 0 until 4) for (s in listOf(1f, -1f)) {
            val mid = a + (i + 0.5f) * TAU / 4
            add(Triple(i, s, sin(mid) * cos(tilt) + s * 0.5f * sin(tilt)))
        }
    }.sortedBy { it.third }
    for ((i, s, depth) in faces) {
        val tip = project(0f, s, 0f)
        val p = ring[i]
        val q = ring[(i + 1) % 4]
        val light = (0.5f + 0.35f * depth + 0.2f * s).coerceIn(0f, 1f)
        val color = if (light > 0.5f) lerp(base, Color.White, (light - 0.5f) * 1.2f) else lerp(base, Color(0xFF1C2060), (0.5f - light) * 1.4f)
        drawPath(polygon(Offset(tip[0], tip[1]), Offset(p[0], p[1]), Offset(q[0], q[1])), color.copy(alpha = 0.92f))
    }
    for (i in 0 until 7) {
        val b = i * TAU / 7 + t * 0.5f
        val drop = maxOf(-m, 0f) * h * 0.4f * fract(t * 0.3f + rnd(i))
        val p = Offset(c.x + cos(b) * r * 1.15f, c.y + sin(b) * r * 0.45f + drop)
        val k = h * (0.018f + 0.014f * rnd(i))
        drawPath(polygon(Offset(p.x, p.y - k * 1.6f), Offset(p.x + k, p.y), Offset(p.x, p.y + k * 1.6f), Offset(p.x - k, p.y)), base.copy(alpha = 0.8f))
    }
}

private fun DrawScope.boat(t: Float, m: Float, n: Float) {
    val w = size.width
    val h = size.height
    val amp = h * (0.018f + 0.05f * abs(m))
    val level = h * (0.70f - 0.06f * m)
    fun wave(x: Float, k: Float) = level + amp * sin(x / h * 4f + t * 1.4f + k)
    val bx = w * 0.75f
    val by = wave(bx, 0f)
    val lean = sin(t * 1.4f + bx / h * 4f + 1.2f) * (2f + 9f * abs(m))
    val rope = lerp(Color(0xFF39685C), Color(0xFF9ED6C5), n)
    rotate(lean, Offset(bx, by)) {
        val s = h * 0.24f
        drawLine(lerp(Color(0xFF6B4A2D), Color(0xFFC9A37A), n), Offset(bx, by), Offset(bx, by - s * 2.1f), h * 0.016f)
        drawPath(polygon(Offset(bx + s * 0.08f, by - s * 2f), Offset(bx + s * 0.08f, by - s * 0.45f), Offset(bx + s * 1.05f, by - s * 0.45f)), lerp(Color.White, Color(0xFFE6F5EF), n))
        drawPath(polygon(Offset(bx - s * 0.08f, by - s * 1.75f), Offset(bx - s * 0.08f, by - s * 0.45f), Offset(bx - s * 0.7f, by - s * 0.45f)), Color(0xFF26A17B))
        drawPath(
            Path().apply {
                moveTo(bx - s, by - s * 0.28f)
                lineTo(bx + s * 1.15f, by - s * 0.28f)
                quadraticTo(bx + s * 0.8f, by + s * 0.35f, bx + s * 0.3f, by + s * 0.35f)
                lineTo(bx - s * 0.5f, by + s * 0.35f)
                quadraticTo(bx - s * 0.9f, by + s * 0.25f, bx - s, by - s * 0.28f)
                close()
            },
            lerp(Color(0xFF8C5A33), Color(0xFF7A4C2B), n),
        )
    }
    val anchor = Offset(w * 0.60f, h * 0.93f)
    listOf(0f, 1.8f).forEachIndexed { i, k ->
        val p = Path().apply {
            moveTo(w * 0.3f, h)
            for (j in 0..30) {
                val x = w * (0.3f + 0.7f * j / 30f)
                lineTo(x, wave(x, k) + i * h * 0.07f)
            }
            lineTo(w, h)
            close()
        }
        drawPath(p, lerp(Color(0xFF3FAF93), Color(0xFF126352), n).copy(alpha = 0.6f))
    }
    drawLine(rope, Offset(bx - h * 0.2f, by), anchor, h * 0.008f)
    val a = h * 0.045f
    drawLine(rope, Offset(anchor.x, anchor.y - a), Offset(anchor.x, anchor.y + a), h * 0.014f)
    drawArc(rope, 20f, 140f, false, Offset(anchor.x - a, anchor.y - a), Size(a * 2, a * 2), style = Stroke(h * 0.014f))
}

private fun DrawScope.streaks(t: Float, m: Float, n: Float) {
    val w = size.width
    val h = size.height
    val tones = listOf(Color(0xFF12B886), Color(0xFF3B9EDB), Color(0xFF9A4DEB))
    val speed = if (m == 0f) 0.06f else m * 0.65f
    for (i in 0 until 15) {
        val tone = lerp(tones[i % 3], Color.White, 0.15f * n)
        val p = fract(rnd(i) + t * speed * (0.6f + 0.6f * rnd(i, 1)))
        val x = w * (0.30f + 0.85f * p)
        val y = h * (0.10f + 0.8f * (i + 0.5f) / 15f)
        val len = h * (0.12f + 0.55f * abs(m) * (0.5f + rnd(i, 2)))
        val back = if (speed >= 0) -1f else 1f
        val tail = Offset(x + back * len, y - back * len * 0.28f)
        val head = Offset(x, y)
        val fade = minOf(1f, p * 5, (1 - p) * 5)
        drawLine(
            Brush.linearGradient(listOf(tone.copy(alpha = 0f), tone.copy(alpha = fade)), tail, head),
            tail, head, h * (0.02f + 0.02f * rnd(i, 3)), StrokeCap.Round,
        )
        drawCircle(lerp(tone, Color.White, 0.5f).copy(alpha = fade), h * 0.017f, head)
    }
}

private fun DrawScope.honey(t: Float, m: Float, n: Float) {
    val w = size.width
    val h = size.height
    val r = h * 0.135f
    val wax = lerp(Color(0xFFE3B53A), Color(0xFF6A5317), n)
    val gold = lerp(Color(0xFFF2A200), Color(0xFFF7B52A), n)
    val c = Offset(w * 0.76f, h * 0.52f)
    val cells = listOf(0f to 0f, 1f to 0f, -1f to 0f, 0.5f to -1f, -0.5f to -1f, 0.5f to 1f, -0.5f to 1f)
    fun hex(p: Offset, k: Float) = Path().apply {
        for (i in 0 until 6) {
            val a = TAU / 12 + i * TAU / 6
            if (i == 0) moveTo(p.x + k * cos(a), p.y + k * sin(a)) else lineTo(p.x + k * cos(a), p.y + k * sin(a))
        }
        close()
    }
    cells.forEachIndexed { i, (gx, gy) ->
        val p = Offset(c.x + gx * r * sqrt(3f), c.y + gy * r * 1.5f)
        drawPath(hex(p, r * 0.94f), wax.copy(alpha = 0.35f))
        val fill = (0.5f + 0.42f * m + 0.06f * sin(t * 1.3f + i * 1.4f)).coerceIn(0.05f, 1f)
        drawPath(hex(p, r * 0.84f * sqrt(fill)), gold)
        drawPath(hex(p, r * 0.94f), wax, style = Stroke(h * 0.014f))
    }
    val a = t * (0.9f + 0.5f * m)
    val b = Offset(c.x + cos(a) * r * 3.1f, c.y + sin(a * 1.7f) * r * 2.4f)
    val s = h * 0.05f
    val wing = 0.6f + 0.4f * abs(sin(t * 30))
    drawOval(lerp(Color(0xAAFFFFFF), Color(0xAAE8F2FF), n), Offset(b.x - s * 0.7f, b.y - s * 1.7f * wing), Size(s * 0.8f, s * 1.5f * wing))
    drawOval(lerp(Color(0xAAFFFFFF), Color(0xAAE8F2FF), n), Offset(b.x, b.y - s * 1.7f * wing), Size(s * 0.8f, s * 1.5f * wing))
    drawOval(Color(0xFFFFCB3D), Offset(b.x - s * 1.2f, b.y - s * 0.7f), Size(s * 2.4f, s * 1.4f))
    for (k in listOf(-0.45f, 0.25f)) drawRect(Color(0xFF2B2107), Offset(b.x + k * s, b.y - s * 0.62f), Size(s * 0.34f, s * 1.24f))
}

private fun DrawScope.plane(t: Float, m: Float, n: Float) {
    val w = size.width
    val h = size.height
    val cloud = lerp(Color.White, Color(0xFF24476A), n)
    for (i in 0..3) {
        val x = w * (1.15f - fract(rnd(i) + t * 0.05f * (1 + 0.5f * i)) * 0.95f)
        val y = h * (0.2f + 0.2f * i)
        val r = h * (0.05f + 0.02f * i)
        for (k in -1..1) drawCircle(cloud.copy(alpha = 0.7f), r * (1.2f - 0.35f * abs(k)), Offset(x + k * r * 1.2f, y))
        drawRoundRect(cloud.copy(alpha = 0.7f), Offset(x - r * 2, y), Size(r * 4, r * 1.1f), CornerRadius(r * 0.55f))
    }
    val c = Offset(w * 0.78f + sin(t * 0.7f) * h * 0.06f, h * (0.48f - 0.20f * m + 0.04f * sin(t * 1.3f)))
    val pitch = -m * 28f + 4f * sin(t * 1.3f)
    val trail = lerp(Color(0xFF3390C9), Color(0xFF7CC8F5), n)
    val dir = pitch / 180f * PI.toFloat()
    for (i in 1..12) {
        val d = h * (0.16f + (i - fract(t * 1.2f)) * 0.07f)
        val curve = (d / h) * (d / h) * h * 0.25f * m
        drawCircle(trail.copy(alpha = 0.8f * (1 - i / 13f)), h * 0.011f, Offset(c.x - cos(dir) * d, c.y - sin(dir) * d - curve))
    }
    rotate(pitch, c) {
        translate(c.x, c.y) {
            val s = h * 0.27f
            val nose = Offset(s, 0f)
            drawPath(polygon(nose, Offset(-s * 0.8f, -s * 0.62f), Offset(-s * 0.42f, -s * 0.05f)), lerp(Color(0xFFFFFFFF), Color(0xFFD9EEFC), n))
            drawPath(polygon(nose, Offset(-s * 0.42f, -s * 0.05f), Offset(-s * 0.35f, s * 0.45f)), Color(0xFF1B78B3))
            drawPath(polygon(nose, Offset(-s * 0.2f, s * 0.1f), Offset(-s * 0.75f, s * 0.35f)), Color(0xFF4FB3E8))
        }
    }
}
