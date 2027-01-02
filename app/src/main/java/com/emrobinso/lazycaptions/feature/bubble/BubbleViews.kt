package com.emrobinso.lazycaptions.feature.bubble

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Path
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.Paint
import android.graphics.Rect
import android.view.MotionEvent
import android.view.View
import com.emrobinso.lazycaptions.R
import com.emrobinso.lazycaptions.core.BUBBLE_COLOR
import com.emrobinso.lazycaptions.core.HOLD_AREA_MS
import com.emrobinso.lazycaptions.core.Hold

/** Lingkaran berikon dengan cincin kemajuan saat ditahan. */
@SuppressLint("ViewConstructor")
class BubbleView(context: Context, private val diameter: Int) : View(context) {
    private val dp = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    var stage = Hold.TAP
    var heldMs = 0L

    override fun onDraw(canvas: Canvas) {
        val c = width / 2f
        val radius = diameter * dp / 2
        if (stage == Hold.TAP) {
            drawAppIcon(canvas, c, radius)
        } else {
            paint.style = Paint.Style.FILL
            paint.color = BUBBLE_COLOR
            canvas.drawCircle(c, c, radius, paint)
            val res = if (stage == Hold.PICK) R.drawable.ic_pick else R.drawable.ic_area
            context.getDrawable(res)?.mutate()?.let {
                val half = (radius * 0.5f).toInt()
                it.setTint(Color.WHITE)
                it.setBounds(c.toInt() - half, c.toInt() - half, c.toInt() + half, c.toInt() + half)
                it.draw(canvas)
            }
        }
        if (heldMs > 150) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 5 * dp
            paint.color = when (stage) { Hold.TAP -> Color.LTGRAY; Hold.PICK -> BUBBLE_COLOR; Hold.AREA -> Color.WHITE }
            val r = radius + 5 * dp
            val sweep = 360f * (heldMs.toFloat() / HOLD_AREA_MS).coerceAtMost(1f)
            canvas.drawArc(c - r, c - r, c + r, c + r, -90f, sweep, false, paint)
        }
    }

    private val appIcon = context.getDrawable(R.mipmap.ic_launcher) as? AdaptiveIconDrawable
    private val clip = Path()

    /** Ikon aplikasi dalam lingkaran. Lapisan ikon adaptif 108dp, bagian terlihat 72dp. */
    private fun drawAppIcon(canvas: Canvas, c: Float, radius: Float) {
        clip.reset()
        clip.addCircle(c, c, radius, Path.Direction.CW)
        canvas.save()
        canvas.clipPath(clip)
        val half = (radius * 1.5f).toInt()
        listOfNotNull(appIcon?.background, appIcon?.foreground).forEach {
            it.setBounds(c.toInt() - half, c.toInt() - half, c.toInt() + half, c.toInt() + half)
            it.draw(canvas)
        }
        canvas.restore()
    }
}

/** Lapisan selayar untuk mode ketuk pilih atau kotak area (bila onArea diisi). */
@SuppressLint("ViewConstructor", "ClickableViewAccessibility")
class SelectView(
    context: Context,
    private val items: List<ScreenText>,
    private val onPick: (List<ScreenText>) -> Unit = {},
    private val onArea: ((Rect) -> Unit)? = null,
) : View(context) {
    private val dp = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val picked = linkedSetOf<ScreenText>()
    private val origin = IntArray(2)
    private var box: Rect? = null
    private var startX = 0
    private var startY = 0

    fun selectAll() {
        picked.addAll(items)
        onPick(picked.toList())
        invalidate()
    }

    /** Kosongkan pilihan atau kotak. */
    fun reset() {
        picked.clear()
        box = null
        onPick(emptyList())
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        getLocationOnScreen(origin)
        canvas.drawColor(0x33000000)
        canvas.save()
        canvas.translate(-origin[0].toFloat(), -origin[1].toFloat())
        if (onArea == null) {
            items.forEach { item ->
                if (item in picked) {
                    paint.style = Paint.Style.FILL
                    paint.color = 0x66E8590C
                    canvas.drawRect(item.bounds, paint)
                }
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = (if (item in picked) 3 else 1) * dp
                paint.color = BUBBLE_COLOR
                canvas.drawRect(item.bounds, paint)
            }
        }
        box?.let {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2 * dp
            paint.color = BUBBLE_COLOR
            canvas.drawRect(it, paint)
        }
        canvas.restore()
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val x = e.rawX.toInt()
        val y = e.rawY.toInt()
        if (onArea == null) {
            if (e.actionMasked == MotionEvent.ACTION_UP) {
                // Kotak terkecil di bawah jari = blok paling spesifik.
                val hit = items.filter { it.bounds.contains(x, y) }
                    .minByOrNull { it.bounds.width().toLong() * it.bounds.height() } ?: return true
                if (!picked.remove(hit)) picked.add(hit)
                onPick(picked.toList())
                invalidate()
            }
            return true
        }
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                startX = x
                startY = y
            }
            MotionEvent.ACTION_MOVE, MotionEvent.ACTION_UP -> {
                val r = Rect(minOf(startX, x), minOf(startY, y), maxOf(startX, x), maxOf(startY, y))
                box = r
                invalidate()
                if (e.actionMasked == MotionEvent.ACTION_UP && !r.isEmpty) onArea.invoke(r)
            }
        }
        return true
    }
}
