package com.atfo.ad.demo.settings

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.atfo.ad.demo.R
import com.atfo.ad.demo.config.DemoConfig
import com.atfo.ad.demo.databinding.ActivitySettingsBinding
import com.atfo.ad.demo.utils.showPage

class SettingsActivity : AppCompatActivity() {
    private lateinit var page: ActivitySettingsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        page = ActivitySettingsBinding.inflate(layoutInflater)
        showPage(page.root)
        display(DemoConfig.read(this))
        page.back.setOnClickListener { finish() }
        page.reset.setOnClickListener {
            display(DemoConfig())
            page.hint.text = "已填入默认配置，点击保存并重启应用后生效。"
        }
        page.save.setOnClickListener {
            val appId = page.appId.text.toString().trim()
            val mediaId = page.mediaId.text.toString().trim()
            val env = when (page.environment.checkedRadioButtonId) {
                R.id.staging -> "STAGING"
                R.id.production -> "PRODUCTION"
                else -> ""
            }
            if (appId.isEmpty() || mediaId.isEmpty() || env.isEmpty()) {
                page.hint.text = "请填写 AppID 和 MediaID，并选择环境。"
                return@setOnClickListener
            }
            DemoConfig(appId, mediaId, env).save(this)
            page.hint.text = "已保存。请完全退出并重启应用后生效。"
        }
    }

    private fun display(config: DemoConfig) {
        page.appId.setText(config.appId)
        page.mediaId.setText(config.mediaId)
        page.environment.check(
            when (config.environment) {
                "STAGING" -> R.id.staging
                "PRODUCTION" -> R.id.production
                else -> -1
            }
        )
    }
}
