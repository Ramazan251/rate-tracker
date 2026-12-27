package kz.rama.tracker.ui

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.opengl.EGL14
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.opengl.Matrix
import android.os.SystemClock
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGL10
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.egl.EGLDisplay
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

/** 4x тегістеуі бар конфигурация, ол болмаса — қарапайымы. */
class MsaaConfigChooser : GLSurfaceView.EGLConfigChooser {
    override fun chooseConfig(egl: EGL10, display: EGLDisplay): EGLConfig {
        for (samples in intArrayOf(4, 0)) {
            val spec = intArrayOf(
                EGL10.EGL_RED_SIZE, 8, EGL10.EGL_GREEN_SIZE, 8, EGL10.EGL_BLUE_SIZE, 8,
                EGL10.EGL_DEPTH_SIZE, 16, EGL10.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL10.EGL_SAMPLES, samples, EGL10.EGL_NONE,
            )
            val configs = arrayOfNulls<EGLConfig>(1)
            val count = IntArray(1)
            if (egl.eglChooseConfig(display, spec, configs, 1, count) && count[0] > 0) return configs[0]!!
        }
        error("OpenGL ES 2 конфигурациясы табылмады")
    }
}

/** Ортада үлкен теңге монетасы, айналасында басқа валюталар ұшып жүретін 3D көрініс. */
class CoinRenderer(private val animate: Boolean) : GLSurfaceView.Renderer {
    /** UI ағыны жазады, GL ағыны оқиды. */
    @Volatile var night = 0f
    /** 0 — кіреберіс, 1 — камера монетаға толық кірді. */
    @Volatile var exit = 0f
    @Volatile private var dragging = false
    private val lock = Any()
    private var yaw = -0.5f
    private var pitch = 0.18f
    private var velocity = 0f

    private class Coin(val front: Int, val back: Int, val color: FloatArray)

    private var coinProgram = 0
    private var skyProgram = 0
    private lateinit var coins: List<Coin>
    private val mesh = buildMesh()
    private val quad = floatBuffer(floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f))
    private val projection = FloatArray(16)
    private val viewProjection = FloatArray(16)
    private val model = FloatArray(16)
    private var lastFrame = 0L
    private var time = 0f

    fun drag(dx: Float, dy: Float) = synchronized(lock) {
        dragging = true
        yaw += dx
        pitch = (pitch + dy).coerceIn(-0.9f, 0.9f)
        velocity = dx * 60f
    }

    fun release() {
        dragging = false
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        coinProgram = program(COIN_VERTEX, COIN_FRAGMENT)
        skyProgram = program(SKY_VERTEX, SKY_FRAGMENT)
        val gold = floatArrayOf(1.00f, 0.74f, 0.30f)
        val silver = floatArrayOf(0.86f, 0.90f, 0.94f)
        val copper = floatArrayOf(0.95f, 0.56f, 0.38f)
        fun small(symbol: String, color: FloatArray) = relief(symbol, 256).let { Coin(it, it, color) }
        coins = listOf(
            Coin(relief("₸", 512), relief("$", 512), gold),
            small("€", silver), small("₿", gold), small("₽", copper),
            small("¥", gold), small("£", silver), small("Ξ", floatArrayOf(0.62f, 0.68f, 1f)),
        )
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        lastFrame = 0L
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val aspect = width / height.toFloat()
        // Монета тік экранда да, көлденең экранда да толық сыяды.
        val half = 0.086f * maxOf(1f, 0.52f / aspect)
        Matrix.frustumM(projection, 0, -half * aspect, half * aspect, -half, half, 0.2f, 40f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = SystemClock.uptimeMillis()
        val dt = if (lastFrame == 0L) 0f else ((now - lastFrame) / 1000f).coerceAtMost(0.05f)
        lastFrame = now
        val leaving = exit
        val (turn, lean) = synchronized(lock) {
            if (!dragging) {
                val idle = if (animate) 0.7f + leaving * 9f else 0f
                velocity = idle + (velocity - idle) * exp(-dt * 1.8f)
                yaw += velocity * dt
                pitch += (0.18f - pitch) * (1 - exp(-dt * 1.5f))
            }
            yaw to pitch
        }
        if (animate) time += dt

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        drawSky()

        val view = FloatArray(16)
        Matrix.setLookAtM(view, 0, 0f, 0f, 8f - 6.4f * leaving * leaving, 0f, 0f, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(viewProjection, 0, projection, 0, view, 0)

        GLES20.glUseProgram(coinProgram)
        bindMesh()
        GLES20.glUniform1f(uniform("uFade"), ((leaving - 0.45f) / 0.5f).coerceIn(0f, 1f))
        GLES20.glUniform3fv(uniform("uPaper"), 1, paper(), 0)

        Matrix.setIdentityM(model, 0)
        Matrix.rotateM(model, 0, Math.toDegrees(lean.toDouble()).toFloat(), 1f, 0f, 0f)
        Matrix.rotateM(model, 0, Math.toDegrees(turn.toDouble()).toFloat(), 0f, 1f, 0f)
        drawCoin(coins[0])

        val spread = 1f + leaving * 1.6f
        for (i in 1 until coins.size) {
            val a = (i / 6f * 2 * PI + time * 0.35f + turn * 0.12f).toFloat()
            Matrix.setIdentityM(model, 0)
            Matrix.translateM(
                model, 0, 1.22f * cos(a) * spread, 1.72f * sin(a) * spread, 1.2f * cos(a - 0.7f),
            )
            Matrix.rotateM(model, 0, 14f * sin(time + i), 0f, 0f, 1f)
            Matrix.rotateM(model, 0, 38f * sin(time * 0.8f + i * 1.3f), 0f, 1f, 0f)
            Matrix.scaleM(model, 0, 0.27f, 0.27f, 0.27f)
            drawCoin(coins[i])
        }
    }

    private fun paper(): FloatArray {
        val n = night
        fun mix(a: Int, b: Int) = (a + (b - a) * n) / 255f
        return floatArrayOf(mix(0xEE, 0x0C), mix(0xF3, 0x17), mix(0xEE, 0x16))
    }

    private fun drawSky() {
        GLES20.glUseProgram(skyProgram)
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        val pos = GLES20.glGetAttribLocation(skyProgram, "aPos")
        GLES20.glEnableVertexAttribArray(pos)
        GLES20.glVertexAttribPointer(pos, 2, GLES20.GL_FLOAT, false, 0, quad)
        GLES20.glUniform3fv(GLES20.glGetUniformLocation(skyProgram, "uPaper"), 1, paper(), 0)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(skyProgram, "uNight"), night)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(skyProgram, "uExit"), exit)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES20.glDisableVertexAttribArray(pos)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
    }

    private fun uniform(name: String) = GLES20.glGetUniformLocation(coinProgram, name)

    private fun bindMesh() {
        var offset = 0
        for ((name, size) in listOf("aPos" to 3, "aNormal" to 3, "aUv" to 2)) {
            val location = GLES20.glGetAttribLocation(coinProgram, name)
            mesh.position(offset)
            GLES20.glEnableVertexAttribArray(location)
            GLES20.glVertexAttribPointer(location, size, GLES20.GL_FLOAT, false, STRIDE * 4, mesh)
            offset += size
        }
    }

    private fun drawCoin(coin: Coin) {
        val mvp = FloatArray(16)
        Matrix.multiplyMM(mvp, 0, viewProjection, 0, model, 0)
        GLES20.glUniformMatrix4fv(uniform("uMvp"), 1, false, mvp, 0)
        GLES20.glUniformMatrix4fv(uniform("uModel"), 1, false, model, 0)
        GLES20.glUniform3fv(uniform("uColor"), 1, coin.color, 0)
        GLES20.glUniform1i(uniform("uRelief"), 0)
        for ((part, texture) in listOf(0 to coin.front, 1 to coin.back, 2 to coin.front)) {
            GLES20.glUniform1f(uniform("uSide"), if (part == 2) 1f else 0f)
            GLES20.glUniform1f(uniform("uFlip"), if (part == 1) -1f else 1f)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texture)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, part * SEGMENTS * PART, if (part == 2) SEGMENTS * 6 else SEGMENTS * PART)
        }
    }

    companion object {
        private const val SEGMENTS = 96
        private const val STRIDE = 8
        private const val PART = 3
        private const val HALF_THICKNESS = 0.085f

        private fun floatBuffer(data: FloatArray): FloatBuffer =
            ByteBuffer.allocateDirect(data.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
                .put(data).also { it.position(0) }

        /** Рет-ретімен: алдыңғы бет, артқы бет, қыры. */
        private fun buildMesh(): FloatBuffer {
            val out = ArrayList<Float>()
            fun vertex(vararg v: Float) = v.forEach { out.add(it) }
            fun angle(i: Int) = (i * 2 * PI / SEGMENTS).toFloat()
            for (s in listOf(1f, -1f)) for (i in 0 until SEGMENTS) {
                vertex(0f, 0f, s * HALF_THICKNESS, 0f, 0f, s, 0.5f, 0.5f)
                for (k in 0..1) {
                    val x = cos(angle(i + k))
                    val y = sin(angle(i + k))
                    vertex(x, y, s * HALF_THICKNESS, 0f, 0f, s, 0.5f + 0.5f * x * s, 0.5f - 0.5f * y)
                }
            }
            for (i in 0 until SEGMENTS) {
                fun edge(k: Int, z: Float) {
                    val a = angle(i + k)
                    vertex(cos(a), sin(a), z * HALF_THICKNESS, cos(a), sin(a), 0f, a, z)
                }
                edge(0, -1f); edge(1, -1f); edge(1, 1f)
                edge(0, -1f); edge(1, 1f); edge(0, 1f)
            }
            return floatBuffer(out.toFloatArray())
        }

        /** Таңбадан биіктік картасын салып, одан нормальдар текстурасын есептейді. */
        private fun relief(symbol: String, size: Int): Int {
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(android.graphics.Color.BLACK)
            val c = size / 2f
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                maskFilter = BlurMaskFilter(size / 90f, BlurMaskFilter.Blur.NORMAL)
            }
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = size * 0.045f
            canvas.drawCircle(c, c, size * 0.465f, paint)
            paint.style = Paint.Style.FILL
            for (i in 0 until 48) {
                val a = i * 2 * PI / 48
                canvas.drawCircle(c + size * 0.405f * cos(a).toFloat(), c + size * 0.405f * sin(a).toFloat(), size * 0.009f, paint)
            }
            paint.typeface = Typeface.create(if (symbol == "Ξ") Typeface.SANS_SERIF else Typeface.SERIF, Typeface.BOLD)
            paint.textAlign = Paint.Align.CENTER
            paint.textSize = size * 0.56f
            val bounds = android.graphics.Rect()
            paint.getTextBounds(symbol, 0, symbol.length, bounds)
            canvas.drawText(symbol, c, c - bounds.exactCenterY(), paint)
            // Таңбаның артындағы жұқа гильош сызықтары.
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = size * 0.004f
            paint.color = android.graphics.Color.argb(60, 255, 255, 255)
            for (i in 0 until 24) canvas.save().also {
                canvas.rotate(i * 7.5f, c, c)
                canvas.drawOval(c - size * 0.37f, c - size * 0.2f, c + size * 0.37f, c + size * 0.2f, paint)
                canvas.restoreToCount(it)
            }

            val pixels = IntArray(size * size)
            bitmap.getPixels(pixels, 0, size, 0, 0, size, size)
            val height = FloatArray(pixels.size) { (pixels[it] and 0xFF) / 255f }
            val strength = size / 110f
            for (y in 0 until size) for (x in 0 until size) {
                fun at(px: Int, py: Int) = height[py.coerceIn(0, size - 1) * size + px.coerceIn(0, size - 1)]
                val nx = (at(x - 1, y) - at(x + 1, y)) * strength
                val ny = (at(x, y + 1) - at(x, y - 1)) * strength
                val inv = 1f / sqrt(nx * nx + ny * ny + 1f)
                fun pack(v: Float) = ((v * 0.5f + 0.5f) * 255).toInt()
                pixels[y * size + x] = android.graphics.Color.rgb(
                    pack(nx * inv), pack(ny * inv), (at(x, y) * 255).toInt()
                )
            }
            bitmap.setPixels(pixels, 0, size, 0, 0, size, size)

            val id = IntArray(1)
            GLES20.glGenTextures(1, id, 0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id[0])
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
            GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            bitmap.recycle()
            return id[0]
        }

        private fun program(vertex: String, fragment: String): Int {
            fun shader(type: Int, source: String): Int {
                val id = GLES20.glCreateShader(type)
                GLES20.glShaderSource(id, source)
                GLES20.glCompileShader(id)
                val ok = IntArray(1)
                GLES20.glGetShaderiv(id, GLES20.GL_COMPILE_STATUS, ok, 0)
                check(ok[0] != 0) { GLES20.glGetShaderInfoLog(id) }
                return id
            }
            val id = GLES20.glCreateProgram()
            GLES20.glAttachShader(id, shader(GLES20.GL_VERTEX_SHADER, vertex))
            GLES20.glAttachShader(id, shader(GLES20.GL_FRAGMENT_SHADER, fragment))
            GLES20.glLinkProgram(id)
            val ok = IntArray(1)
            GLES20.glGetProgramiv(id, GLES20.GL_LINK_STATUS, ok, 0)
            check(ok[0] != 0) { GLES20.glGetProgramInfoLog(id) }
            return id
        }

        private const val SKY_VERTEX = """
            attribute vec2 aPos;
            varying vec2 vPos;
            void main() { vPos = aPos; gl_Position = vec4(aPos, 0.0, 1.0); }
        """

        private const val SKY_FRAGMENT = """
            precision mediump float;
            varying vec2 vPos;
            uniform vec3 uPaper;
            uniform float uNight;
            uniform float uExit;
            void main() {
                float d = length(vPos * vec2(0.8, 1.0));
                vec3 halo = mix(vec3(0.66, 0.86, 0.80), vec3(0.09, 0.27, 0.25), uNight);
                float k = smoothstep(1.1, 0.0, d) * (1.0 - uExit);
                gl_FragColor = vec4(mix(uPaper, halo, k), 1.0);
            }
        """

        private const val COIN_VERTEX = """
            attribute vec3 aPos;
            attribute vec3 aNormal;
            attribute vec2 aUv;
            uniform mat4 uMvp;
            uniform mat4 uModel;
            varying vec3 vNormal;
            varying vec3 vWorld;
            varying vec2 vUv;
            void main() {
                vNormal = mat3(uModel) * aNormal;
                vWorld = (uModel * vec4(aPos, 1.0)).xyz;
                vUv = aUv;
                gl_Position = uMvp * vec4(aPos, 1.0);
            }
        """

        private const val COIN_FRAGMENT = """
            precision highp float;
            varying vec3 vNormal;
            varying vec3 vWorld;
            varying vec2 vUv;
            uniform mat4 uModel;
            uniform sampler2D uRelief;
            uniform vec3 uColor;
            uniform vec3 uPaper;
            uniform float uSide;
            uniform float uFlip;
            uniform float uFade;

            // Студия жарығы: жоғарыда кең жұмсақ шам, бүйірде жіңішке жолақ, төменде көмескі.
            float studio(vec3 r) {
                float top = smoothstep(0.15, 0.75, r.y) * 0.9;
                float strip = smoothstep(0.16, 0.0, abs(r.x - 0.55)) * smoothstep(-0.5, 0.2, r.z);
                float fill = smoothstep(0.5, 0.0, abs(r.x + 0.6)) * 0.35;
                return 0.62 + top + strip * 0.8 + fill;
            }

            void main() {
                vec3 n = normalize(vNormal);
                float height = 0.6;
                if (uSide > 0.5) {
                    vec3 along = normalize(cross(normalize(uModel[2].xyz), n));
                    n = normalize(n + along * 0.7 * sin(vUv.x * 120.0));
                } else {
                    vec3 tex = texture2D(uRelief, vUv).xyz;
                    vec2 slope = tex.xy * 2.0 - 1.0;
                    vec3 tx = normalize(uModel[0].xyz) * uFlip;
                    vec3 ty = normalize(uModel[1].xyz);
                    float nz = sqrt(max(0.0, 1.0 - dot(slope, slope)));
                    n = normalize(tx * slope.x + ty * slope.y + n * nz);
                    height = tex.z;
                }
                vec3 eye = normalize(vec3(0.0, 0.0, 8.0) - vWorld);
                float light = studio(reflect(-eye, n));
                float diffuse = max(dot(n, normalize(vec3(-0.4, 0.8, 0.7))), 0.0);
                vec3 color = uColor * (light * 0.75 + diffuse * 0.35) * (0.74 + 0.5 * height);
                float shine = pow(max(dot(reflect(-eye, n), normalize(vec3(-0.35, 0.65, 0.75))), 0.0), 40.0);
                color += vec3(1.0, 0.95, 0.85) * shine * 0.7;
                gl_FragColor = vec4(mix(min(color, 1.0), uPaper, uFade), 1.0);
            }
        """
    }
}
