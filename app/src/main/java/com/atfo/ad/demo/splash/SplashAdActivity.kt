package com.atfo.ad.demo.splash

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

class SplashAdActivity : AdActivity(
    "开屏", "splashSlotId", BuildConfig.ATFO_SPLASH_SLOT_ID,
) {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        page.autoShow.visibility = View.VISIBLE
    }

    // 接入时照抄这段（开始）。page 来自 Demo 的布局，log 可替换为自己的日志方法。
    private var loader: ATFOAdLoader? = null
    private var ad: ATFOAd? = null
    private var showing = false
    private var resumed = false
    private var pendingAutoShow = false

    override fun loadAd(slotId: String) {
        releaseAd()
        val slot = ATFOAdSlot.Builder()
            .adType(AdType.SPLASH)
            .slotId(slotId)
            .size(page.splashContainer.width, page.splashContainer.height)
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
                    log("onAdLoadSuccess adId=${adObject.adId}")
                    pendingAutoShow = page.autoShow.isChecked
                    tryAutoShow()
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

    // 广告在后台加载完成时，等页面回到前台再展示。
    override fun onResume() {
        super.onResume()
        resumed = true
        tryAutoShow()
    }

    override fun onPause() {
        resumed = false
        super.onPause()
    }

    private fun tryAutoShow() {
        if (!pendingAutoShow || !resumed) return
        pendingAutoShow = false
        if (!isFinishing && page.autoShow.isChecked) showAd()
    }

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
        page.splashContainer.visibility = View.VISIBLE
        current.showAd(page.splashContainer, listener)
    }

    // 重新加载和 Activity.onDestroy 时调用。
    override fun releaseAd() {
        pendingAutoShow = false
        val pending = loader
        loader = null
        pending?.cancelLoad()
        val current = ad
        ad = null
        showing = false
        current?.destroy()
        page.splashContainer.removeAllViews()
        page.splashContainer.visibility = View.INVISIBLE
    }
    // 接入时照抄这段（结束）
}
