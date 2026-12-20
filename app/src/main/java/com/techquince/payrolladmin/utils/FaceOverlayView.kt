package com.techquince.payrolladmin.utils

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

class FaceOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val backgroundPaint = Paint().apply {
        color = Color.parseColor("#F8FAFC")
        style = Paint.Style.FILL
    }

    private val clearPaint = Paint().apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        isAntiAlias = true
    }

    private val borderPaint = Paint().apply {
        color = Color.parseColor("#CBD5E1")
        style = Paint.Style.STROKE
        strokeWidth = 8f
        isAntiAlias = true
    }

    // Green Progress Ring (#16A34A)
    private val progressPaint = Paint().apply {
        color = Color.parseColor("#16A34A")
        style = Paint.Style.STROKE
        strokeWidth = 14f
        strokeCap = Paint.Cap.ROUND
        isAntiAlias = true
    }

    private val badgeOuterWhitePaint = Paint().apply {
        color = Color.WHITE
        style = Paint.Style.FILL
        isAntiAlias = true
    }

    private val badgeGreenPaint = Paint().apply {
        color = Color.parseColor("#16A34A")
        style = Paint.Style.FILL
        isAntiAlias = true
    }

    private val badgeCheckPaint = Paint().apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 6f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        isAntiAlias = true
    }

    private val arcRect = RectF()
    private val checkPath = Path()
    private var isAligned = false
    private var progress = 0f
    private var isCompleted = false

    init {
        setLayerType(LAYER_TYPE_HARDWARE, null)
    }

    fun setAligned(aligned: Boolean) {
        if (isAligned != aligned && !isCompleted) {
            isAligned = aligned
            borderPaint.color = if (aligned) Color.parseColor("#16A34A") else Color.parseColor("#CBD5E1")
            invalidate()
        }
    }

    fun setProgress(value: Float) {
        val clamped = value.coerceIn(0f, 1f)
        if (progress != clamped) {
            progress = clamped
            invalidate()
        }
    }

    fun setCompleted(completed: Boolean) {
        if (isCompleted != completed) {
            isCompleted = completed
            if (completed) {
                progress = 1f
                borderPaint.color = Color.parseColor("#16A34A")
            }
            invalidate()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), backgroundPaint)

        val cx = width / 2f
        val cy = height / 2f
        val radius = min(width, height) * 0.45f

        canvas.drawCircle(cx, cy, radius, clearPaint)
        canvas.drawCircle(cx, cy, radius, borderPaint)

        if (progress > 0f) {
            arcRect.set(cx - radius, cy - radius, cx + radius, cy + radius)
            canvas.drawArc(arcRect, -90f, 360f * progress, false, progressPaint)
        }

        if (isCompleted) {
            val angleRad = Math.toRadians(-45.0)
            val badgeX = cx + (radius * cos(angleRad)).toFloat()
            val badgeY = cy + (radius * sin(angleRad)).toFloat()
            val badgeRadius = radius * 0.16f

            canvas.drawCircle(badgeX, badgeY, badgeRadius + 6f, badgeOuterWhitePaint)
            canvas.drawCircle(badgeX, badgeY, badgeRadius, badgeGreenPaint)

            checkPath.reset()
            checkPath.moveTo(badgeX - badgeRadius * 0.42f, badgeY + badgeRadius * 0.02f)
            checkPath.lineTo(badgeX - badgeRadius * 0.10f, badgeY + badgeRadius * 0.34f)
            checkPath.lineTo(badgeX + badgeRadius * 0.46f, badgeY - badgeRadius * 0.30f)
            canvas.drawPath(checkPath, badgeCheckPaint)
        }
    }
}