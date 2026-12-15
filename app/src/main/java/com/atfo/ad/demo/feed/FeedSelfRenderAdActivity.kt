package com.atfo.ad.demo.feed

import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import android.widget.VideoView
import androidx.core.view.isVisible
import com.atfo.ad.core.ATFOAdLoader
import com.atfo.ad.demo.AdActivity
import com.atfo.ad.demo.BuildConfig
import com.atfo.ad.demo.databinding.ViewSelfRenderAdBinding
import com.atfo.ad.listener.ATFOAdError
import com.atfo.ad.listener.AdInteractionListener
import com.atfo.ad.model.ATFOAd
import com.atfo.ad.model.ATFOAdSlot
import com.atfo.ad.model.ATFONativeFeedAdData
import com.atfo.ad.model.AdType
import com.atfo.ad.model.hasRenderableMaterial
import com.atfo.ad.model.primaryImageUrl
import com.bumptech.glide.Glide

class FeedSelfRenderAdActivity : AdActivity(
    "信息流（自渲染）", "feedSelfRenderSlotId", BuildConfig.ATFO_FEED_SELF_RENDER_SLOT_ID,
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
        releaseAd()
        val slot = ATFOAdSlot.Builder()
            .adType(AdType.FEED)
            .slotId(slotId)
            .size(page.container.width, page.container.width)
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
        if (current.isNativeExpress()) return log("该广告位返回模板素材，请使用模板页")
        val info = current.nativeInfo
        if (info == null || !info.hasRenderableMaterial()) return log("缺少可展示的广告素材")
        val media = current.getAdView()
        if (info.sdkVideoRender && media == null) return log("缺少 SDK 视频视图")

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
        // 自渲染先把宿主卡片加入视图树，再把曝光、点击、关闭交给 SDK。
        val card = ViewSelfRenderAdBinding.inflate(layoutInflater, page.container, false)
        bindCard(card, info, media)
        page.container.addView(card.root)
        current.registerInteraction(
            container = card.root,
            clickableViews = listOf(card.flMedia, card.tvTitle, card.tvDesc, card.flMore),
            closeViews = listOf(card.ivClose),
            interactionListener = listener,
        )
    }

    private var player: VideoView? = null

    private fun bindCard(card: ViewSelfRenderAdBinding, info: ATFONativeFeedAdData, media: View?) {
        card.tvTitle.text = info.title
        card.tvDesc.text = info.description
        card.tvSource.text = info.appInfo?.name ?: info.source
        card.tvDesc.isVisible = !card.tvDesc.text.isNullOrBlank()
        card.tvSource.isVisible = !card.tvSource.text.isNullOrBlank()

        // 宿主绘制广告角标，注册交互时无需重复传入 adLogoParams。
        val logo = info.adLogo
        card.llBadge.clipToOutline = true
        when {
            !logo?.url.isNullOrBlank() -> Glide.with(this).load(logo?.url).into(card.ivBadgeLogo)
            logo?.bitmap != null -> card.ivBadgeLogo.setImageBitmap(logo.bitmap)
            else -> card.ivBadgeLogo.isVisible = false
        }

        val button = info.buttonText.orEmpty()
        if (button.startsWith("https://") || button.startsWith("http://")) {
            card.tvMore.isVisible = false
            card.ivMoreImage.isVisible = true
            Glide.with(this).load(button).into(card.ivMoreImage)
        } else {
            card.tvMore.text = button.ifBlank { "查看" }
        }

        // getAdView() 只占媒体位。SDK 提供播放器时，宿主不再自行播放视频。
        card.flMedia.clipToOutline = true
        val videoUrl = info.videoUrl
        val fill = FrameLayout.LayoutParams.MATCH_PARENT
        when {
            media != null -> card.flMedia.addView(media, fill, fill)
            !videoUrl.isNullOrBlank() -> {
                val video = VideoView(this)
                player = video
                card.flMedia.addView(video, fill, fill)
                video.setOnPreparedListener {
                    it.isLooping = true
                    it.setVolume(0f, 0f)
                    video.start()
                }
                video.setVideoPath(videoUrl)
            }
            else -> Glide.with(this).load(info.primaryImageUrl()).into(card.ivCover)
        }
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
        player?.stopPlayback()
        player = null
        page.container.removeAllViews()
    }
    // 接入时照抄这段（结束）
}
