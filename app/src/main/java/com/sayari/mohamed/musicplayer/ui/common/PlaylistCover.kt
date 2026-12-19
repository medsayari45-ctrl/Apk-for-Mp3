package com.sayari.mohamed.musicplayer.ui.common

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.View

class PlaylistCoverView(ctx: Context) : View(ctx) {
    private var covers: List<Bitmap> = emptyList()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    fun setCovers(bitmaps: List<Bitmap>) { covers = bitmaps.take(4); invalidate() }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val w = width.toFloat(); val h = height.toFloat()
        val halfW = w / 2; val halfH = h / 2; val radius = 8f
        when (covers.size) {
            0 -> {
                paint.color = Color.parseColor("#1C1C29")
                c.drawRoundRect(RectF(0f, 0f, w, h), radius, radius, paint)
                paint.color = Color.parseColor("#9A9AB0"); paint.textSize = w / 4
                paint.textAlign = Paint.Align.CENTER
                c.drawText("♪", w / 2, h / 2 + w / 8, paint)
            }
            1 -> c.drawBitmap(covers[0], null, RectF(0f, 0f, w, h), paint)
            2 -> {
                c.drawBitmap(covers[0], null, RectF(0f, 0f, halfW, h), paint)
                c.drawBitmap(covers[1], null, RectF(halfW, 0f, w, h), paint)
            }
            3 -> {
                c.drawBitmap(covers[0], null, RectF(0f, 0f, halfW, halfH), paint)
                c.drawBitmap(covers[1], null, RectF(halfW, 0f, w, halfH), paint)
                c.drawBitmap(covers[2], null, RectF(0f, halfH, w, h), paint)
            }
            else -> {
                c.drawBitmap(covers[0], null, RectF(0f, 0f, halfW, halfH), paint)
                c.drawBitmap(covers[1], null, RectF(halfW, 0f, w, halfH), paint)
                c.drawBitmap(covers[2], null, RectF(0f, halfH, halfW, h), paint)
                c.drawBitmap(covers[3], null, RectF(halfW, halfH, w, h), paint)
            }
        }
    }
}
