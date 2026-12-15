package com.atfo.ad.demo.notify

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

class NotifyAdActivity : AdActivity(
    "通知栏", "notifySlotId", BuildConfig.ATFO_NOTIFY_SLOT_ID,
) {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        page.notice.visibility = View.VISIBLE
        page.destroy.visibility = View.VISIBLE
        page.destroy.text = "关闭"
    }

    // 接入时照抄这段（开始）。page 来自 Demo 的布局，log 可替换为自己的日志方法。
    private var loader: ATFOAdLoader? = null
    private var ad: ATFOAd? = null
    private var showing = false

    override fun loadAd(slotId: String) {
        releaseAd()
        val slot = ATFOAdSlot.Builder()
            .adType(AdType.FEED)
            .slotId(slotId)
            .size(1000, 1000)
            .extras(mapOf("scene" to "notify_ad"))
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
        // 通知栏模板由 SDK 挂到窗口顶部，传入 Activity 即可。
        current.showAd(this, listener)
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
    }
    // 接入时照抄这段（结束）
}
