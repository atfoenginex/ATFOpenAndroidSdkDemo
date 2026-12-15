package com.atfo.ad.demo.config

import android.content.Context
import androidx.core.content.edit
import com.atfo.ad.demo.BuildConfig

// 只保存用户改过的值。恢复默认后，后续安装的新版本可以直接使用新的构建参数。
data class DemoConfig(
    val appId: String = BuildConfig.ATFO_APP_ID,
    val mediaId: String = BuildConfig.ATFO_MEDIA_ID,
    val environment: String = BuildConfig.ATFO_ENV,
) {
    fun save(context: Context) {
        val defaults = DemoConfig()
        context.demoPreferences.edit {
            putString("appId", appId.takeUnless { it == defaults.appId })
            putString("mediaId", mediaId.takeUnless { it == defaults.mediaId })
            putString("environment", environment.takeUnless { it == defaults.environment })
        }
    }

    companion object {
        fun read(context: Context): DemoConfig = with(context.demoPreferences) {
            val defaults = DemoConfig()
            DemoConfig(
                getString("appId", null) ?: defaults.appId,
                getString("mediaId", null) ?: defaults.mediaId,
                getString("environment", null) ?: defaults.environment,
            )
        }
    }
}

val Context.demoPreferences
    get() = getSharedPreferences("demo", Context.MODE_PRIVATE)
