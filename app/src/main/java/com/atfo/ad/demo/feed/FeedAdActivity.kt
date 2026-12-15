package com.atfo.ad.demo.feed

import android.os.Bundle
import android.view.View
import com.atfo.ad.core.ATFOAdLoader
import com.atfo.ad.demo.AdActivity
import com.atfo.ad.demo.BuildConfig
import com.atfo.ad.listener.ATFOAdError
import com.atfo.ad.listener.AdInteractionListener
import com.atfo.ad.model.ATFOAd
import com.atfo.ad.model.ATFOAdSlot
import com.atfo.ad.model.AdType

class FeedAdActivity : AdActivity(
    "信息流（模板）", "feedSlotId", BuildConfig.ATFO_FEED_SLOT_ID,
) {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        page.destroy.visibility = View.VISIBLE
    }

    // 接入时照抄这段（开始）。page 来自 Demo 的布局，log 可替换为自己的日志方法。
    private var loader: ATFOAdLoader? = null
    private var ad: ATFOAd? = null
    private var showing = false

    override fun loadAd(slotId: String) {
        val metrics = resources.displayMetrics
        val (widthPx, heightPx) = templateSize(metrics.widthPixels, metrics.density)
        releaseAd()
        val slot = ATFOAdSlot.Builder()
            .adType(AdType.FEED)
            .slotId(slotId)
            .size(widthPx, heightPx)
            .extras(mapOf("scene" to "feed_list"))
            .build()

        val request = ATFOAdLoader(this, BuildConfig.ATFO_DEBUG)
        loader = request
        request.loadAd(slot, object : ATFOAdLoader.AdLoadListener {
            override fun onAdLoadSuccess(adObject: ATFOAd) {
                runOnUiThread {
                    if (loader !== request) {
                        adObject.destroy()
                        return@runOnUiThread
                    }
                    loader = null
                    ad = adObject
                    log("onAdLoadSuccess adId=${adObject.adId} isNativeExpress=${adObject.isNativeExpress()}")
                }
            }

            override fun onAdLoadFailed(error: ATFOAdError) {
                runOnUiThread {
                    if (loader !== request) return@runOnUiThread
                    loader = null
                    log("onAdLoadFailed code=${error.code} message=${error.message}")
                }
            }
        })
    }

    override fun isAdValid() = ad?.isValid() == true

    override fun showAd() {
        if (showing) return log("广告正在展示")
        val current = ad ?: return log("请先加载广告")
        if (!current.isValid()) return log("广告已失效，请重新加载")
        if (!current.isNativeExpress()) return log("该广告位返回自渲染素材，请使用自渲染页")

        val listener = object : AdInteractionListener {
            override fun onAdShowSuccess() = log("onAdShowSuccess")
            override fun onAdExposed() = log("onAdExposed")
            override fun onAdClicked() = log("onAdClicked")

            override fun onAdClosed() {
                log("onAdClosed")
                finishAd()
            }

            override fun onAdShowFailed(errorCode: Int, errorMessage: String) {
                log("onAdShowFailed code=$errorCode message=$errorMessage")
                finishAd()
            }

            override fun onAdRenderFail(errorCode: Int, errorMessage: String) {
                log("onAdRenderFail code=$errorCode message=$errorMessage")
                finishAd()
            }

            private fun finishAd() = runOnUiThread {
                if (ad === current) {
                    showing = false
                    releaseAd()
                }
            }
        }
        showing = true
        current.showAd(page.container, listener)
    }

    // 重新加载和 Activity.onDestroy 时调用。
    override fun releaseAd() {
        val pending = loader
        loader = null
        pending?.cancelLoad()
        val current = ad
        ad = null
        showing = false
        current?.destroy()
        page.container.removeAllViews()
    }
}

// 屏宽换算时加 0.5dp，左右各留 16dp。200dp 是请求高度，容器仍按内容自适应。
internal fun templateSize(screenWidthPx: Int, density: Float): Pair<Int, Int> {
    val screenWidthDp = screenWidthPx / density + 0.5f
    val widthPx = ((screenWidthDp - 32) * density).toInt()
    val heightPx = (200 * density).toInt()
    return widthPx to heightPx
}
// 接入时照抄这段（结束）
