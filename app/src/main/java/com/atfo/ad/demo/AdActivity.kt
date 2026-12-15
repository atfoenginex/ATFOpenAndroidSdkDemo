package com.atfo.ad.demo

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.edit
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.doAfterTextChanged
import com.atfo.ad.demo.config.demoPreferences
import com.atfo.ad.demo.databinding.ActivityAdBinding
import com.atfo.ad.demo.utils.showPage

/** 六页共用的界面。加载、有效性检查、展示和销毁的 SDK 调用都在具体广告页。 */
abstract class AdActivity(
    private val heading: String,
    private val slotKey: String,
    private val defaultSlot: String,
) : AppCompatActivity() {
    protected lateinit var page: ActivityAdBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        page = ActivityAdBinding.inflate(layoutInflater)
        showPage(page.root)
        page.title.text = heading
        page.back.setOnClickListener { finish() }

        page.slot.setText(demoPreferences.getString(slotKey, defaultSlot))
        page.slot.doAfterTextChanged {
            // 避免展示上一个广告位的缓存，或被上一个请求的回调覆盖。
            releaseAd()
            val value = it.toString().trim()
            demoPreferences.edit { putString(slotKey, value.takeUnless { it == defaultSlot }) }
        }
        page.reset.setOnClickListener { page.slot.setText(defaultSlot) }
        page.load.setOnClickListener {
            WindowCompat.getInsetsController(window, page.root).hide(WindowInsetsCompat.Type.ime())
            val state = (application as AtfoDemoApplication).initState.value
            val slotId = page.slot.text.toString().trim()
            when {
                state?.ready != true -> log(state?.message ?: "初始化中…")
                slotId.isEmpty() -> log("请填写广告位 ID 或恢复默认")
                else -> {
                    log("loadAd slotId=$slotId")
                    loadAd(slotId)
                }
            }
        }
        page.check.setOnClickListener { log("isValid = ${isAdValid()}") }
        page.show.setOnClickListener { showAd() }
        page.destroy.setOnClickListener {
            releaseAd()
            log("已取消加载并释放广告")
        }
    }

    protected fun log(message: String) = page.console.log(message)

    protected abstract fun loadAd(slotId: String)
    protected abstract fun isAdValid(): Boolean
    protected abstract fun showAd()
    protected abstract fun releaseAd()

    override fun onDestroy() {
        releaseAd()
        super.onDestroy()
    }
}
