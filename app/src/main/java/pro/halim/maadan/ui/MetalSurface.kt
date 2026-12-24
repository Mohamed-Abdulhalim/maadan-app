package pro.halim.maadan.ui

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.util.Log
import android.view.Choreographer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleResumeEffect
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.max
import pro.halim.maadan.R
import pro.halim.maadan.data.Bond

val LocalSurface = compositionLocalOf { true }

object Look {
    const val SIZE = 23
    private const val COLOR = 9
    private const val PLACE = 21

    private fun base(bond: Bond) = when (bond) {
        Bond.Swallow -> floatArrayOf(-0.05f, 0.06f, 0.34f, 0.33f, -0.27f, 0.12f, 0.24f)
        Bond.Apart -> floatArrayOf(-0.17f, 0.12f, 0.27f, 0.32f, -0.27f, 0.14f, 0.12f)
        Bond.Press -> floatArrayOf(-0.13f, 0.12f, 0.27f, 0.23f, -0.20f, 0.17f, 0.10f)
        Bond.Even -> floatArrayOf(-0.23f, 0.09f, 0.20f, 0.25f, 0.03f, 0.20f, 0.10f)
        Bond.Reach -> floatArrayOf(-0.20f, 0.12f, 0.24f, 0.21f, -0.14f, 0.17f, 0.27f)
        Bond.One -> floatArrayOf(-0.12f, 0.07f, 0.23f, 0.15f, 0.04f, 0.23f, 0.34f)
    }

    fun of(seed: String, bond: Bond, metal: Metal, center: Float, unit: Float): FloatArray {
        val out = FloatArray(SIZE)
        base(bond).copyInto(out)
        if (seed.hashCode() and 1 == 1) {
            out[0] = -out[0]
            out[3] = -out[3]
        }
        if (metal.spikes > 0f) out[6] *= 0.4f
        if (metal.cube > 0f) out[6] = 0.02f
        out[7] = metal.spikes
        out[8] = metal.cube
        listOf(metal.ground, metal.dark, metal.mid, metal.light).forEachIndexed { i, c ->
            out[COLOR + i * 3] = c.red
            out[COLOR + i * 3 + 1] = c.green
            out[COLOR + i * 3 + 2] = c.blue
        }
        out[PLACE] = center
        out[PLACE + 1] = unit
        return out
    }

    fun mix(a: FloatArray, b: FloatArray, amount: Float): FloatArray {
        val t = amount.coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }
        return FloatArray(SIZE) { a[it] + (b[it] - a[it]) * t }
    }
}

private class Frame(val look: FloatArray, val time: Float, val tiltX: Float, val tiltY: Float)

private class MetalRenderer(private val fragment: String, private val onSlow: () -> Unit) : GLSurfaceView.Renderer {
    @Volatile var frame: Frame? = null
    private val names = listOf("res", "tilt", "place", "t", "A", "B", "X", "ground", "dark", "mid", "light")
    private val spots = HashMap<String, Int>()
    private val corners = ByteBuffer.allocateDirect(24).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
        put(floatArrayOf(-1f, -1f, 3f, -1f, -1f, 3f))
        position(0)
    }
    private var program = 0
    private var width = 1
    private var height = 1
    private var cost = 0f
    private var counted = 0

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        program = build()
        if (program == 0) return
        GLES20.glUseProgram(program)
        names.forEach { spots[it] = GLES20.glGetUniformLocation(program, it) }
        val spot = GLES20.glGetAttribLocation(program, "a")
        GLES20.glEnableVertexAttribArray(spot)
        GLES20.glVertexAttribPointer(spot, 2, GLES20.GL_FLOAT, false, 0, corners)
    }

    override fun onSurfaceChanged(gl: GL10?, w: Int, h: Int) {
        width = w
        height = h
        cost = 0f
        counted = 0
        GLES20.glViewport(0, 0, w, h)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = frame ?: return
        val v = now.look
        if (program == 0) {
            GLES20.glClearColor(v[9], v[10], v[11], 1f)
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
            return
        }
        val began = System.nanoTime()
        GLES20.glUniform2f(at("res"), width.toFloat(), height.toFloat())
        GLES20.glUniform2f(at("tilt"), now.tiltX, now.tiltY)
        GLES20.glUniform2f(at("place"), v[21], v[22])
        GLES20.glUniform1f(at("t"), now.time)
        GLES20.glUniform3f(at("A"), v[0], v[1], v[2])
        GLES20.glUniform3f(at("B"), v[3], v[4], v[5])
        GLES20.glUniform3f(at("X"), v[6], v[7], v[8])
        listOf("ground", "dark", "mid", "light").forEachIndexed { i, name ->
            GLES20.glUniform3f(at(name), v[9 + i * 3], v[10 + i * 3], v[11 + i * 3])
        }
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 3)
        GLES20.glFinish()
        val spent = (System.nanoTime() - began) / 1_000_000f
        counted++
        if (counted > 5) cost = if (cost == 0f) spent else cost + (spent - cost) * 0.1f
        if (counted > 25 && cost > 12f) {
            counted = 0
            cost = 0f
            onSlow()
        }
    }

    private fun at(name: String) = spots.getValue(name)

    private fun build(): Int {
        val vertex = compile(GLES20.GL_VERTEX_SHADER, "attribute vec2 a;void main(){gl_Position=vec4(a,0.,1.);}")
        val pixels = compile(GLES20.GL_FRAGMENT_SHADER, fragment)
        if (vertex == 0 || pixels == 0) return 0
        val made = GLES20.glCreateProgram()
        GLES20.glAttachShader(made, vertex)
        GLES20.glAttachShader(made, pixels)
        GLES20.glLinkProgram(made)
        val ok = IntArray(1)
        GLES20.glGetProgramiv(made, GLES20.GL_LINK_STATUS, ok, 0)
        if (ok[0] == 0) {
            Log.e("Maadan", GLES20.glGetProgramInfoLog(made))
            return 0
        }
        return made
    }

    private fun compile(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val ok = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, ok, 0)
        if (ok[0] == 0) {
            Log.e("Maadan", GLES20.glGetShaderInfoLog(shader))
            return 0
        }
        return shader
    }
}

private class MetalView(context: Context, private val motion: Boolean) : GLSurfaceView(context), Choreographer.FrameCallback {
    var goal: () -> FloatArray? = { null }
    var tilt: () -> Offset = { Offset.Zero }
    var active = true
    private val prefs = context.getSharedPreferences("metal", Context.MODE_PRIVATE)
    private var detail = prefs.getFloat("detail", 0.6f)
    private var live: FloatArray? = null
    private var clock = 4f
    private var last = 0L
    private var still = false
    private var running = false
    private val metal = MetalRenderer(
        context.resources.openRawResource(R.raw.metal).bufferedReader().use { it.readText() },
    ) { post { simplify() } }

    init {
        setEGLContextClientVersion(2)
        setEGLConfigChooser(8, 8, 8, 0, 0, 0)
        preserveEGLContextOnPause = true
        setRenderer(metal)
        renderMode = RENDERMODE_WHEN_DIRTY
    }

    fun start() {
        onResume()
        running = true
        last = 0L
        still = false
        Choreographer.getInstance().removeFrameCallback(this)
        Choreographer.getInstance().postFrameCallback(this)
    }

    fun stop() {
        running = false
        Choreographer.getInstance().removeFrameCallback(this)
        onPause()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        resize(w, h)
    }

    private fun resize(w: Int, h: Int) {
        if (w > 0 && h > 0) holder.setFixedSize((w * detail).toInt(), (h * detail).toInt())
        still = false
    }

    private fun simplify() {
        if (detail <= 0.26f) return
        detail = max(0.25f, detail * 0.8f)
        prefs.edit().putFloat("detail", detail).apply()
        resize(width, height)
    }

    override fun doFrame(now: Long) {
        if (!running) return
        Choreographer.getInstance().postFrameCallback(this)
        if (!active) return
        val target = goal() ?: return
        val before = live
        val moving = before != null && before.indices.any { abs(before[it] - target[it]) > 0.0015f }
        val wait = if (moving) 15_000_000L else 31_000_000L
        if (last != 0L && now - last < wait) return
        val step = if (last == 0L) 0f else ((now - last) / 1_000_000_000f).coerceAtMost(0.1f)
        last = now
        val next = if (before == null || !motion) target else {
            val pull = 1f - Math.pow(0.0005, step.toDouble()).toFloat()
            FloatArray(Look.SIZE) { before[it] + (target[it] - before[it]) * pull }
        }
        if (!motion && still && !moving) return
        still = true
        live = next
        if (motion) clock += step
        val lean = tilt()
        metal.frame = Frame(next, clock, lean.x, lean.y)
        requestRender()
    }
}

@Composable
fun MetalSurface(active: Boolean, tilt: () -> Offset, goal: () -> FloatArray?, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val motion = LocalMotion.current
    val view = remember { MetalView(context, motion) }
    LifecycleResumeEffect(view) {
        view.start()
        onPauseOrDispose { view.stop() }
    }
    AndroidView({ view }, modifier) {
        it.goal = goal
        it.tilt = tilt
        it.active = active
    }
}
