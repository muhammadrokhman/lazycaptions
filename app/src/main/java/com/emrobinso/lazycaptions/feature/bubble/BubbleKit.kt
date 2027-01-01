package com.emrobinso.lazycaptions.feature.bubble

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.view.ContextThemeWrapper
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.emrobinso.lazycaptions.R
import com.emrobinso.lazycaptions.core.palette

/** Pembuat tampilan overlay dengan palet yang sama dengan aplikasi. */
class BubbleKit(base: Context, dark: Boolean) {
    val ui = ContextThemeWrapper(base, if (dark) R.style.Theme_Bubble_Dark else R.style.Theme_Bubble_Light)
    val pal = palette(dark)
    private val density = base.resources.displayMetrics.density
    fun px(v: Int) = (v * density).toInt()

    fun shape(color: Int, radius: Int = 12, stroke: Int? = null) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = px(radius).toFloat()
        if (stroke != null) setStroke(px(1), stroke)
    }

    private fun ripple(content: Drawable) = RippleDrawable(ColorStateList.valueOf(pal.outlineSoft), content, null)

    fun icon(res: Int, color: Int = pal.primary): Drawable? =
        ui.getDrawable(res)?.mutate()?.apply { setTint(color) }

    fun image(res: Int, color: Int = pal.primary) = ImageView(ui).apply { setImageDrawable(icon(res, color)) }

    fun text(value: String, size: Float = 14f, color: Int = pal.onBg) = TextView(ui).apply {
        text = value
        textSize = size
        setTextColor(color)
    }

    fun column(padding: Int = 12) = LinearLayout(ui).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(px(padding), px(padding), px(padding), px(padding))
    }

    /** Tombol berikon di atas label agar muat empat berderet. */
    fun button(label: String, res: Int, filled: Boolean = false, action: () -> Unit) = LinearLayout(ui).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        minimumHeight = px(52)
        setPadding(px(6), px(6), px(6), px(6))
        val fg = if (filled) pal.onPrimary else pal.primary
        background = ripple(if (filled) shape(pal.primary) else shape(pal.card))
        addView(image(res, fg), LinearLayout.LayoutParams(px(20), px(20)))
        addView(text(label, 12f, fg).apply { gravity = Gravity.CENTER })
        contentDescription = label
        isClickable = true
        setOnClickListener { action() }
    }

    fun iconButton(res: Int, label: String, action: () -> Unit) = image(res).apply {
        contentDescription = label
        setPadding(px(10), px(10), px(10), px(10))
        background = ripple(shape(0))
        setOnClickListener { action() }
    }

    fun row(vararg views: View) = LinearLayout(ui).apply {
        views.forEach {
            addView(it, LinearLayout.LayoutParams(0, -2, 1f).apply { setMargins(px(3), px(3), px(3), px(3)) })
        }
    }

    /** Deretan chip yang bisa digulir; satu terpilih. */
    fun chips(labels: List<String>, selected: Int, onSelect: (Int) -> Unit): View {
        val row = LinearLayout(ui)
        val views = mutableListOf<TextView>()
        fun paint(at: Int) = views.forEachIndexed { i, v ->
            v.setTextColor(if (i == at) pal.onContainer else pal.muted)
            v.background = ripple(shape(if (i == at) pal.container else pal.bg, 10, pal.outlineSoft))
            v.isSelected = i == at
        }
        labels.forEachIndexed { i, label ->
            val chip = text(label).apply {
                setPadding(px(12), px(8), px(12), px(8))
                setOnClickListener { paint(i); onSelect(i) }
            }
            views += chip
            row.addView(chip, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = px(6) })
        }
        paint(selected)
        return HorizontalScrollView(ui).apply {
            isHorizontalScrollBarEnabled = false
            setPadding(0, px(4), 0, px(4))
            addView(row)
        }
    }

    fun menuItem(res: Int, title: String, note: String, action: () -> Unit) = LinearLayout(ui).apply {
        gravity = Gravity.CENTER_VERTICAL
        setPadding(px(4), px(9), px(4), px(9))
        background = ripple(shape(0))
        addView(image(res), LinearLayout.LayoutParams(px(24), px(24)).apply { marginEnd = px(14) })
        addView(
            LinearLayout(ui).apply {
                orientation = LinearLayout.VERTICAL
                addView(text(title, 15f))
                addView(text(note, 12f, pal.muted))
            },
        )
        isClickable = true
        setOnClickListener { action() }
    }

    fun edit(value: String) = EditText(ui).apply {
        setText(value)
        gravity = Gravity.TOP
        textSize = 14f
        setTextColor(pal.onBg)
        background = shape(pal.card, 10, pal.outlineSoft)
        setPadding(px(10), px(8), px(10), px(8))
    }
}
