package com.atfo.ad.demo

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.atfo.ad.core.ATFOADSDKManager
import com.atfo.ad.demo.databinding.ActivityMainBinding
import com.atfo.ad.demo.feed.FeedAdActivity
import com.atfo.ad.demo.feed.FeedSelfRenderAdActivity
import com.atfo.ad.demo.interstitial.InterstitialAdActivity
import com.atfo.ad.demo.notify.NotifyAdActivity
import com.atfo.ad.demo.reward.RewardAdActivity
import com.atfo.ad.demo.settings.SettingsActivity
import com.atfo.ad.demo.splash.SplashAdActivity
import com.atfo.ad.demo.utils.showPage

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val page = ActivityMainBinding.inflate(layoutInflater)
        showPage(page.root)

        val app = application as AtfoDemoApplication
        val version = ATFOADSDKManager.getInstance().getSDKVersion()
        page.account.text = "SDK  $version\nAppID  ${app.config.appId}\n环境  ${app.config.environment}"
        app.initState.observe(this) {
            page.state.text = it.message
            page.console.log(it.message, it.time)
        }

        open(page.settings, SettingsActivity::class.java)
        open(page.splash, SplashAdActivity::class.java)
        open(page.interstitial, InterstitialAdActivity::class.java)
        open(page.reward, RewardAdActivity::class.java)
        open(page.feed, FeedAdActivity::class.java)
        open(page.nativeFeed, FeedSelfRenderAdActivity::class.java)
        open(page.notifyAd, NotifyAdActivity::class.java)
    }

    private fun open(button: View, target: Class<out AppCompatActivity>) {
        button.setOnClickListener { startActivity(Intent(this, target)) }
    }
}
