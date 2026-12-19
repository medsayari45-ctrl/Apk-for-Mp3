package com.sayari.mohamed.musicplayer.ui.common

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.sin

class EqView(ctx: Context, tint: Int) : View(ctx) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tint }
    private var phase = 0f
    private val anim = ValueAnimator.ofFloat(0f, (2 * Math.PI).toFloat()).apply {
        duration = 900
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener { phase = it.animatedValue as Float; invalidate() }
    }

    var active: Boolean = true
        set(v) { field = v; refresh() }

    private fun refresh() {
        if (active && isAttachedToWindow) {
            if (!anim.isStarted) anim.start()
        } else {
            anim.cancel(); invalidate()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow(); refresh()
    }

    override fun onDetachedFromWindow() {
        anim.cancel(); super.onDetachedFromWindow()
    }

    override fun onDraw(c: Canvas) {
        val n = 4
        val gap = width * 0.12f
        val bw = (width - gap * (n - 1)) / n
        for (i in 0 until n) {
            val f = if (active)
                0.25f + 0.75f * (0.5f + 0.5f * sin(phase * (1 + i * 0.35f) + i * 1.7f))
            else 0.25f
            val h = height * f
            val x = i * (bw + gap)
            c.drawRoundRect(x, height - h, x + bw, height.toFloat(),
                bw / 2, bw / 2, paint)
        }
    }
}
