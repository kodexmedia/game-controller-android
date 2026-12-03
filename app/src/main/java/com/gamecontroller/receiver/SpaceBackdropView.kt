package com.gamecontroller.receiver

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.view.View
import kotlin.math.sin

/** Animated, lightweight space backdrop. Earth and gamepad drift gently. */
class SpaceBackdropView(context: Context) : View(context) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stars = Array(48) { i -> Pair(((i * 73 + 19) % 997) / 997f, ((i * 137 + 41) % 991) / 991f) }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat()
        val t = System.currentTimeMillis() / 1000.0
        canvas.drawColor(Color.rgb(4, 9, 23))
        p.shader = RadialGradient(w*.5f, h*.3f, w*.95f,
            intArrayOf(Color.rgb(17, 42, 83), Color.rgb(7, 14, 33), Color.rgb(4, 9, 23)),
            null, Shader.TileMode.CLAMP)
        canvas.drawRect(0f,0f,w,h,p); p.shader=null

        stars.forEachIndexed { i,s ->
            p.color = if (i%4==0) 0xff52cfff.toInt() else 0xffa0b7e1.toInt()
            p.alpha = (90+100*(.5+.5*sin(t*1.1+i))).toInt()
            canvas.drawCircle(s.first*w,s.second*h,if(i%6==0) 2.1f else 1.1f,p)
        }
        p.alpha=255
        val ex=w*.5f+(sin(t*.25)*w*.018).toFloat()
        val ey=h*.39f+(sin(t*.38)*h*.012).toFloat()
        val r=w*.53f
        p.shader=RadialGradient(ex-r*.28f,ey-r*.32f,r*1.5f,
            intArrayOf(0xff399bd7.toInt(),0xff123c79.toInt(),0xff030c22.toInt()),
            floatArrayOf(0f,.57f,1f),Shader.TileMode.CLAMP)
        canvas.drawCircle(ex,ey,r,p); p.shader=null
        p.style=Paint.Style.STROKE; p.strokeWidth=3f; p.color=0xff20baff.toInt(); p.alpha=110
        canvas.drawCircle(ex,ey,r-2,p); p.style=Paint.Style.FILL; p.alpha=255
        p.shader=RadialGradient(ex-r*.4f,ey-r*.5f,r*.9f,intArrayOf(0x553bdfff,0x003bdfff),null,Shader.TileMode.CLAMP)
        canvas.drawCircle(ex,ey,r,p); p.shader=null
        p.color=0x294bd5ff
        for(i in 0..5){val y=ey-r*.35f+i*r*.17f; canvas.drawOval(ex-r*.78f,y,ex+r*.78f,y+r*.035f,p)}

        val gx=w*.5f+(sin(t*.52)*w*.025).toFloat()
        val gy=h*.285f+(sin(t*.72)*h*.012).toFloat()
        canvas.save(); canvas.rotate((sin(t*.4)*1.7).toFloat(),gx,gy)
        val body=Path().apply {
            moveTo(gx-w*.30f,gy+h*.035f)
            cubicTo(gx-w*.34f,gy-h*.02f,gx-w*.27f,gy-h*.10f,gx-w*.17f,gy-h*.065f)
            cubicTo(gx-w*.08f,gy-h*.025f,gx+w*.08f,gy-h*.025f,gx+w*.17f,gy-h*.065f)
            cubicTo(gx+w*.27f,gy-h*.10f,gx+w*.34f,gy-h*.02f,gx+w*.30f,gy+h*.035f)
            cubicTo(gx+w*.28f,gy+h*.13f,gx+w*.22f,gy+h*.15f,gx+w*.16f,gy+h*.09f)
            lineTo(gx-w*.16f,gy+h*.09f)
            cubicTo(gx-w*.22f,gy+h*.15f,gx-w*.28f,gy+h*.13f,gx-w*.30f,gy+h*.035f); close()
        }
        p.setShadowLayer(22f,0f,0f,0xff13aaff.toInt()); p.color=0xff0b1934.toInt()
        canvas.drawPath(body,p); p.clearShadowLayer()
        p.style=Paint.Style.STROKE; p.strokeWidth=4f; p.color=0xff27cfff.toInt(); canvas.drawPath(body,p); p.style=Paint.Style.FILL
        p.color=0xff43dfff.toInt(); canvas.drawCircle(gx-w*.19f,gy+h*.005f,w*.027f,p)
        canvas.drawCircle(gx+w*.19f,gy+h*.005f,w*.027f,p)
        p.color=0xffc44dff.toInt(); canvas.drawCircle(gx+w*.235f,gy-h*.025f,w*.019f,p)
        p.color=0xff35e4ff.toInt(); canvas.drawCircle(gx+w*.19f,gy-h*.065f,w*.019f,p)
        p.color=0xffa9caff.toInt()
        canvas.drawRoundRect(gx-w*.23f,gy-h*.018f,gx-w*.15f,gy+h*.018f,5f,5f,p)
        canvas.restore()
        postInvalidateDelayed(45)
    }
}
