package com.atfo.ad.demo

import android.app.Application
import androidx.lifecycle.MutableLiveData
import com.atfo.ad.adapt.gdt.initializer.GDTAdSourceInitializer
import com.atfo.ad.adapt.gromore.initializer.GRMAdSourceInitializer
import com.atfo.ad.core.ATFOADSDKManager
import com.atfo.ad.core.ATFOSDKConfig
import com.atfo.ad.demo.config.DemoConfig
import com.atfo.ad.listener.ATFOAdInitListener

class AtfoDemoApplication : Application() {
    // 整个进程使用同一份配置，设置页的修改在下一次冷启动时读取。
    val config by lazy { DemoConfig.read(this) }
    val initState = MutableLiveData(InitState("初始化中…"))

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.ATFO_SECRET.isBlank()) {
            initState.value = InitState("初始化失败，缺少密钥，见 README")
            return
        }
        val environment = ATFOSDKConfig.Environment.values().find { it.name == config.environment }
        if (environment == null) {
            initState.value = InitState("初始化失败，请在设置中选择测试或正式环境")
            return
        }
        initializeSdk(environment)
    }

    // 接入时照抄这段（开始）。把 config 和 BuildConfig 换成自己的参数，按接入的广告源注册。
    private fun initializeSdk(environment: ATFOSDKConfig.Environment) {
        GRMAdSourceInitializer.register()
        GDTAdSourceInitializer.register()

        val sdkConfig = ATFOSDKConfig.Builder()
            .appId(config.appId)
            .mediaId(config.mediaId)
            .secret(BuildConfig.ATFO_SECRET)
            .appName(BuildConfig.ATFO_APP_NAME)
            .environment(environment)
            .debug(BuildConfig.ATFO_DEBUG)
            .grmAutoStart(true)
            // 如已有用户授权的 OAID，可在这里用 extra("cur_id", oaid) 传入。
            .build()

        ATFOADSDKManager.getInstance().init(this, sdkConfig, object : ATFOAdInitListener {
            override fun onSuccess() {
                initState.postValue(InitState("onSuccess 初始化成功", ready = true))
            }

            override fun onFail() {
                initState.postValue(InitState("onFail 初始化失败，SDK 未返回原因，请检查账号、密钥、环境和网络"))
            }
        })
    }
    // 接入时照抄这段（结束）。initState 只用于更新 Demo 界面。
}

data class InitState(val message: String, val ready: Boolean = false, val time: Long = System.currentTimeMillis())
