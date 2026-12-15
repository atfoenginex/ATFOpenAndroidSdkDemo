package com.atfo.ad.demo.reward

import com.atfo.ad.core.ATFOAdLoader
import com.atfo.ad.demo.AdActivity
import com.atfo.ad.demo.BuildConfig
import com.atfo.ad.listener.ATFOAdError
import com.atfo.ad.listener.AdInteractionListener
import com.atfo.ad.model.ATFOAd
import com.atfo.ad.model.ATFOAdSlot
import com.atfo.ad.model.AdType
import com.atfo.ad.reward.RewardVerificationResult

class RewardAdActivity : AdActivity(
    "激励视频", "rewardSlotId", BuildConfig.ATFO_REWARD_SLOT_ID,
) {
    // 接入时照抄这段（开始）。page 来自 Demo 的布局，log 可替换为自己的日志方法。
    private var loader: ATFOAdLoader? = null
    private var ad: ATFOAd? = null
    private var showing = false

    override fun loadAd(slotId: String) {
        if (showing) return log("请等待本次激励结束")
        releaseAd()
        val slot = ATFOAdSlot.Builder()
            .adType(AdType.REWARD)
            .slotId(slotId)
            .size(page.root.width, page.root.height)
            .extras(mapOf("scene" to "reward"))
            // 服务端校验使用稳定的业务用户 ID，接入时替换成当前登录账号的 ID。
            .rewardUserKey("demo_user_id")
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

            override fun onReward(serverVerified: Boolean) {
                // 只在这里判断发奖。为 true 时业务端还要防止重复发奖。
                log("onReward serverVerified=$serverVerified")
            }

            override fun onRewardVerified(result: RewardVerificationResult) {
                log("onRewardVerified rewardId=${result.rewardId} duplicate=${result.duplicate}")
            }

            override fun onRewardVerifyFailed(errorCode: Int, errorMessage: String) {
                log("onRewardVerifyFailed code=$errorCode message=$errorMessage")
            }

            private fun finishAd() = runOnUiThread {
                if (ad === current) {
                    showing = false
                    releaseAd()
                }
            }
        }
        showing = true
        page.slot.isEnabled = false
        page.reset.isEnabled = false
        current.showAd(this, listener)
    }

    // 重新加载和 Activity.onDestroy 时调用。
    override fun releaseAd() {
        // 展示中销毁会丢失奖励回调，等关闭或展示失败后再释放。
        if (showing) return
        val pending = loader
        loader = null
        pending?.cancelLoad()
        val current = ad
        ad = null
        showing = false
        current?.destroy()
        page.slot.isEnabled = true
        page.reset.isEnabled = true
    }
    // 接入时照抄这段（结束）
}
