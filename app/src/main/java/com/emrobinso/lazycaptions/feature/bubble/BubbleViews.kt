package com.emrobinso.lazycaptions.feature.bubble

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.view.MotionEvent
import android.view.View
import com.emrobinso.lazycaptions.core.HOLD_AREA_MS
import com.emrobinso.lazycaptions.core.Hold

/** Lingkaran 56dp dengan cincin kemajuan saat ditahan. */
@SuppressLint("ViewConstructor")
class BubbleView(context: Context) : View(context) {
    private val dp = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    var stage = Hold.TAP
    var heldMs = 0L

    override fun onDraw(canvas: Canvas) {
        val c = width / 2f
        paint.style = Paint.Style.FILL
        paint.color = 0xFFFF9100.toInt()
        canvas.drawCircle(c, c, 28 * dp, paint)
        paint.color = 0xFF263238.toInt()
        paint.textSize = 22 * dp
        paint.textAlign = Paint.Align.CENTER
        val icon = when (stage) { Hold.TAP -> "T"; Hold.PICK -> "☝"; Hold.AREA -> "▢" }
        canvas.drawText(icon, c, c - (paint.ascent() + paint.descent()) / 2, paint)
        if (heldMs > 150) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 5 * dp
            paint.color = when (stage) { Hold.TAP -> Color.LTGRAY; Hold.PICK -> 0xFF40C4FF.toInt(); Hold.AREA -> Color.WHITE }
            val r = 33 * dp
            val sweep = 360f * (heldMs.toFloat() / HOLD_AREA_MS).coerceAtMost(1f)
            canvas.drawArc(c - r, c - r, c + r, c + r, -90f, sweep, false, paint)
        }
    }
}

/** Lapisan selayar untuk mode ketuk pilih (items tidak kosong) atau kotak area. */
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

    override fun onDraw(canvas: Canvas) {
        getLocationOnScreen(origin)
        canvas.drawColor(0x33000000)
        canvas.save()
        canvas.translate(-origin[0].toFloat(), -origin[1].toFloat())
        if (onArea == null) {
            items.forEach { item ->
                if (item in picked) {
                    paint.style = Paint.Style.FILL
                    paint.color = 0x664B53C4
                    canvas.drawRect(item.bounds, paint)
                }
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = (if (item in picked) 3 else 1) * dp
                paint.color = 0xFF40C4FF.toInt()
                canvas.drawRect(item.bounds, paint)
            }
        }
        box?.let {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 2 * dp
            paint.color = 0xFF40C4FF.toInt()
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
