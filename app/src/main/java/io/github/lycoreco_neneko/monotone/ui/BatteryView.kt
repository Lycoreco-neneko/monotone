package io.github.lycoreco_neneko.monotone.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import io.github.lycoreco_neneko.monotone.R

/**
 * 极简单色电池图标：圆角轮廓 + 右侧电极 + 按比例填充的内部区域。
 */
class BatteryView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {
    private val foreground = context.getColor(R.color.mono_fg)
    private val density = resources.displayMetrics.density
    private val strokeWidth = 1.4f * density

    private val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = foreground
        style = Paint.Style.STROKE
        strokeWidth = this@BatteryView.strokeWidth
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = foreground
        style = Paint.Style.FILL
    }

    private var batteryLevel = 0

    init {
        setLevel(0)
    }

    fun setLevel(level: Int) {
        val clamped = level.coerceIn(0, 100)
        if (clamped == batteryLevel && contentDescription != null) return
        batteryLevel = clamped
        contentDescription = context.getString(R.string.cd_battery, clamped)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val halfStroke = strokeWidth / 2f
        val capWidth = width * 0.10f
        val left = halfStroke
        val right = width - capWidth - halfStroke * 1.6f
        val top = halfStroke
        val bottom = height - halfStroke
        val radius = height * 0.24f

        canvas.drawRoundRect(left, top, right, bottom, radius, radius, outlinePaint)

        // 右侧电极
        val capLeft = right + strokeWidth * 0.2f
        val capTop = height * 0.34f
        val capBottom = height * 0.66f
        canvas.drawRoundRect(capLeft, capTop, width - halfStroke * 0.2f, capBottom, halfStroke, halfStroke, fillPaint)

        // 内部电量
        val inset = strokeWidth * 2.1f
        val available = (right - left) - inset * 2f
        val fillWidth = available * batteryLevel / 100f
        if (fillWidth > 0f) {
            val fillLeft = left + inset
            val fillTop = top + inset
            val fillBottom = bottom - inset
            val fillRadius = (fillBottom - fillTop) * 0.35f
            canvas.drawRoundRect(
                fillLeft,
                fillTop,
                fillLeft + fillWidth,
                fillBottom,
                fillRadius,
                fillRadius,
                fillPaint,
            )
        }
    }
}
