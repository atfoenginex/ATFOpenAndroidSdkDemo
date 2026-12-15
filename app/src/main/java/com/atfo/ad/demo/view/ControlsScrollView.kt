package com.atfo.ad.demo.view

import android.content.Context
import android.util.AttributeSet
import android.widget.ScrollView
import kotlin.math.roundToInt

/** 内容按需占高。横屏、键盘弹出或广告较高时，让操作区单独滚动，给日志留出空间。 */
class ControlsScrollView(context: Context, attrs: AttributeSet) : ScrollView(context, attrs) {
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val available = MeasureSpec.getSize(heightMeasureSpec)
        val logHeight = minOf(available / 3, (132 * resources.displayMetrics.density).roundToInt())
        super.onMeasure(widthMeasureSpec, MeasureSpec.makeMeasureSpec(available - logHeight, MeasureSpec.AT_MOST))
    }
}
