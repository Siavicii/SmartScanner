package com.smartscanner.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.SystemClock
import android.view.View
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Dot-matrix flag, same behaviour as SmartProxy's DotMatrixView:
 * 21x11 dots, idle = dim grid, scanning = lime radar pulse,
 * flag = country flag with a 3D cloth wave (left edge anchored,
 * right edge flying, depth shading), ~30fps while visible.
 */
class DotMatrixView(context: Context) : View(context) {
    enum class Mode { IDLE, SCANNING, FLAG }

    private val cols = FlagGrids.COLS
    private val rows = FlagGrids.ROWS
    private var mode = Mode.IDLE
    private var grid: Array<IntArray>? = null
    private var phase = 0f
    private var lastFrameMs = 0L

    private val dimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#1D1D1D"); style = Paint.Style.FILL
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val lime = Color.parseColor("#C6FF00")

    fun setIdle() { if (mode != Mode.IDLE) { mode = Mode.IDLE; grid = null; invalidate() } }

    fun setScanning() { if (mode != Mode.SCANNING) { mode = Mode.SCANNING; lastFrameMs = 0L; invalidate() } }

    fun setFlag(countryCode: String) {
        val g = FlagGrids.build(countryCode)
        if (g == null) { setIdle(); return }
        grid = g; mode = Mode.FLAG; lastFrameMs = 0L; invalidate()
    }

    private fun shouldAnimate() =
        mode != Mode.IDLE && isAttachedToWindow && windowVisibility == VISIBLE && visibility == VISIBLE

    override fun onMeasure(w: Int, h: Int) {
        val width = MeasureSpec.getSize(w)
        setMeasuredDimension(width, (width * 0.42f).toInt())
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val now = SystemClock.uptimeMillis()
        if (shouldAnimate()) {
            val dt = if (lastFrameMs == 0L) 0.033f else (now - lastFrameMs).coerceIn(8L, 100L) / 1000f
            lastFrameMs = now
            phase += dt * if (mode == Mode.SCANNING) 4.2f else 2.6f
            if (phase > 6283f) phase -= 6283f
        } else lastFrameMs = 0L

        val padX = w * 0.06f; val padY = h * 0.11f
        val stepX = (w - 2 * padX) / (cols - 1)
        val stepY = (h - 2 * padY) / (rows - 1)
        val baseRadius = (minOf(stepX, stepY) * 0.31f).coerceAtLeast(3f)
        val centerX = (cols - 1) / 2f; val centerY = (rows - 1) / 2f
        val waveAmpY = stepY * 0.34f
        val g = grid

        for (r in 0 until rows) for (c in 0 until cols) {
            val baseX = padX + c * stepX
            val baseY = padY + r * stepY
            when {
                mode == Mode.FLAG && g != null -> {
                    val baseColor = g[r][c]
                    if (baseColor == 0) {
                        canvas.drawCircle(baseX, baseY, baseRadius, dimPaint)
                    } else {
                        val angle = c * 0.36f + r * 0.18f - phase
                        val wave = sin(angle.toDouble()).toFloat()
                        val depth = cos(angle.toDouble()).toFloat()
                        val cloth = 0.35f + 0.65f * (c.toFloat() / (cols - 1))
                        val drawY = baseY + wave * waveAmpY * cloth
                        val drawX = baseX + depth * (stepX * 0.08f) * cloth
                        val radius = baseRadius * (1f + 0.18f * depth * cloth)
                        dotPaint.color = shade(baseColor, 1f + 0.22f * depth * cloth)
                        dotPaint.alpha = (228 + (depth * 27f).toInt()).coerceIn(175, 255)
                        canvas.drawCircle(drawX, drawY, radius, dotPaint)
                    }
                }
                mode == Mode.SCANNING -> {
                    val dx = (c - centerX) / centerX
                    val dy = (r - centerY) / centerY
                    val dist = sqrt(dx * dx + dy * dy)
                    val wave = sin(dist * 5.0 - phase)
                    if (wave > 0.15) {
                        dotPaint.color = lime
                        dotPaint.alpha = (110 + (wave * 145).toInt()).coerceIn(90, 255)
                        canvas.drawCircle(baseX, baseY, baseRadius * (0.9f + 0.22f * wave.toFloat()), dotPaint)
                    } else canvas.drawCircle(baseX, baseY, baseRadius, dimPaint)
                }
                else -> canvas.drawCircle(baseX, baseY, baseRadius, dimPaint)
            }
        }
        if (shouldAnimate()) postInvalidateDelayed(33L)
    }

    private fun shade(color: Int, brightness: Float): Int {
        val r = (Color.red(color) * brightness).toInt().coerceIn(0, 255)
        val g = (Color.green(color) * brightness).toInt().coerceIn(0, 255)
        val b = (Color.blue(color) * brightness).toInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }
}

/** Pure flag grids (21x11) for the 14 Windscribe locations, SmartProxy patterns. */
object FlagGrids {
    const val COLS = 21
    const val ROWS = 11
    private const val WHITE = 0xFFF5F5F5.toInt()
    private const val BLACK = 0xFF2E2E32.toInt()
    private const val RED = 0xFFFF3B30.toInt()
    private const val DARK_RED = 0xFFD32F2F.toInt()
    private const val GREEN = 0xFF169B62.toInt()
    private const val ORANGE = 0xFFFF883E.toInt()
    private const val BLUE = 0xFF0055A4.toInt()
    private const val LIGHT_BLUE = 0xFF2196F3.toInt()
    private const val NAVY = 0xFF1A237E.toInt()
    private const val YELLOW = 0xFFFFCC00.toInt()

    fun build(code: String): Array<IntArray>? {
        val g = Array(ROWS) { IntArray(COLS) { 0xFF2A2A2A.toInt() } }
        fun vTri(c1: Int, c2: Int, c3: Int) {
            for (r in 0 until ROWS) for (c in 0 until COLS)
                g[r][c] = when { c < 7 -> c1; c < 14 -> c2; else -> c3 }
        }
        fun hTri(c1: Int, c2: Int, c3: Int) {
            for (r in 0 until ROWS) for (c in 0 until COLS)
                g[r][c] = when { r < 4 -> c1; r < 7 -> c2; else -> c3 }
        }
        fun hBi(top: Int, bottom: Int) {
            for (r in 0 until ROWS) for (c in 0 until COLS) g[r][c] = if (r < 5) top else bottom
        }
        when (code.uppercase()) {
            "TR" -> {
                for (r in 0 until ROWS) for (c in 0 until COLS) g[r][c] = RED
                listOf(3 to 8, 4 to 7, 5 to 7, 6 to 7, 7 to 8, 3 to 9, 7 to 9).forEach { (r, c) -> g[r][c] = WHITE }
                g[5][11] = WHITE
            }
            "AE" -> for (r in 0 until ROWS) for (c in 0 until COLS) g[r][c] = when {
                c < 5 -> RED; r < 4 -> GREEN; r < 7 -> WHITE; else -> BLACK
            }
            "NL" -> hTri(RED, WHITE, BLUE)
            "DE" -> hTri(BLACK, RED, YELLOW)
            "FR" -> vTri(BLUE, WHITE, RED)
            "CH" -> for (r in 0 until ROWS) for (c in 0 until COLS) {
                val cross = (r in 4..6 && c in 7..13) || (r in 2..8 && c in 9..11)
                g[r][c] = if (cross) WHITE else RED
            }
            "AT" -> hTri(RED, WHITE, RED)
            "PL" -> hBi(WHITE, RED)
            "SE" -> for (r in 0 until ROWS) for (c in 0 until COLS)
                g[r][c] = if (r in 4..6 || c in 6..8) YELLOW else BLUE
            "GB" -> for (r in 0 until ROWS) for (c in 0 until COLS) {
                val cross = (r == 5 || c == 10)
                val border = (r in 4..6 || c in 9..11)
                val diag = kotlin.math.abs(r * 2 - c) <= 1 || kotlin.math.abs(r * 2 - (COLS - 1 - c)) <= 1
                g[r][c] = when { cross -> RED; border -> WHITE; diag -> RED; else -> NAVY }
            }
            "CA" -> for (r in 0 until ROWS) for (c in 0 until COLS) g[r][c] = when {
                c < 5 || c >= 16 -> RED
                (r in 3..7 && c in 9..11) || (r in 4..6 && c in 8..12) || (r == 8 && c == 10) -> RED
                else -> WHITE
            }
            "US" -> for (r in 0 until ROWS) for (c in 0 until COLS) {
                g[r][c] = if (r < 6 && c < 9) {
                    if ((r + c) % 2 == 0 && r in 1..4 && c in 1..7) WHITE else NAVY
                } else if (r % 2 == 0) RED else WHITE
            }
            "SG" -> { hBi(RED, WHITE); g[2][4] = WHITE; g[2][5] = WHITE; g[3][4] = WHITE }
            "JP" -> {
                val cx = 10f; val cy = 5f
                for (r in 0 until ROWS) for (c in 0 until COLS) {
                    val dist = sqrt((c - cx) * (c - cx) * 0.55f + (r - cy) * (r - cy))
                    g[r][c] = if (dist <= 2.6f) RED else WHITE
                }
            }
            else -> return null
        }
        return g
    }
}
