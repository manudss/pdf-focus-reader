package com.pdffocus.reader

import android.graphics.*

internal object ComicBubbleIndicator {
    private val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply{style=Paint.Style.STROKE}
    fun draw(canvas:Canvas,box:RectF,density:Float){
        paint.pathEffect=DashPathEffect(floatArrayOf(3*density,3*density),0f)
        // Pale halo makes the violet dashed line readable on both paper and busy art.
        paint.color=Color.argb(150,255,255,255);paint.strokeWidth=2.5f*density
        canvas.drawRoundRect(box,4*density,4*density,paint)
        paint.color=Color.argb(205,117,73,158);paint.strokeWidth=1.2f*density
        canvas.drawRoundRect(box,4*density,4*density,paint)
    }
}
