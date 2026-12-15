# ATFO Android 广告接入示例

默认连接测试应用「棕榈树」，包名 `com.atf.adsdk.demo`，AppID `102443`，MediaID `1788508686888`，环境 `STAGING`。首次运行只需填写对应的测试密钥。

项目实际依赖版本由 [版本目录](gradle/libs.versions.toml) 的 `atfoCore` 统一指定。下方徽标由仓库工作流更新，表示 Maven 上的最新版本。

<!-- SDK-VERSION:START -->
![SDK 最新版本](https://img.shields.io/badge/SDK%20最新版本-2.15.0-1677FF?logo=android&logoColor=white&style=for-the-badge)

<font color="red">⚠️ 版本号最新不代表合入我们最新的功能，使用版本号前请联系我们的商务。</font>
<!-- SDK-VERSION:END -->

## 三步跑起来

1. **填密钥**。向商务获取测试应用密钥。在根目录的 `local.properties` 中填写 `atfo.secret`。已有此文件时请保留 `sdk.dir`，只追加缺少的项。没有时复制 [local.properties.example](local.properties.example)。本地文件已被 Git 忽略。密钥会编入 APK，请勿公开上传带有密钥的安装包或构建产物。
2. **装依赖**。使用 JDK 17，在 Android Studio 的 SDK Manager 安装 Android SDK Platform 37.1 和 Build-Tools 36.0.0。通过 `sdk.dir` 或 `ANDROID_HOME` 指定 SDK 目录。打开项目执行 Gradle Sync，或在根目录运行 `./gradlew :app:assembleDebug`，Gradle 会下载依赖并构建 APK。
3. **运行**。连接已开启 USB 调试的 Android 7.0 及以上设备，在 Android Studio 选择 `app` 点击运行，或运行 `./gradlew :app:installDebug` 后在设备上打开应用。等首页显示初始化成功，再选广告页，依次点击「加载」「是否有效」「展示」。开屏也可以开启「加载后自动展示」。

## 页面与公开 API

每个广告页都包含完整的加载、展示和回调代码。搜索「接入时照抄这段」找到起止位置。复制到自己的 Activity 时，用自己的视图和日志替换 `page`、`log`，去掉来自 [AdActivity](app/src/main/java/com/atfo/ad/demo/AdActivity.kt) 的方法重写标记，保留 SDK 回调的 `override`。页面销毁时调用 `releaseAd()`。

| 页面或入口 | 对应文件和公开 API |
| --- | --- |
| 应用启动 | [AtfoDemoApplication](app/src/main/java/com/atfo/ad/demo/AtfoDemoApplication.kt) 先注册 GroMore、优量汇，再用 `ATFOSDKConfig.Builder` 和 `ATFOADSDKManager.init` 初始化，监听 `ATFOAdInitListener` |
| 首页 | [MainActivity](app/src/main/java/com/atfo/ad/demo/MainActivity.kt) 用 `getSDKVersion()` 读取运行版本，显示启动配置和初始化结果 |
| 设置 | [SettingsActivity](app/src/main/java/com/atfo/ad/demo/settings/SettingsActivity.kt) 用系统 `SharedPreferences` 保存账号和环境，重启后生效 |
| 开屏 | [SplashAdActivity](app/src/main/java/com/atfo/ad/demo/splash/SplashAdActivity.kt) 用 `AdType.SPLASH` 和 `showAd(container, listener)`，关闭后回到原页 |
| 插屏 | [InterstitialAdActivity](app/src/main/java/com/atfo/ad/demo/interstitial/InterstitialAdActivity.kt) 用 `AdType.INTERSTITIAL` 和 `showAd(activity, listener)` |
| 激励视频 | [RewardAdActivity](app/src/main/java/com/atfo/ad/demo/reward/RewardAdActivity.kt) 用 `AdType.REWARD`、`rewardUserKey` 和 `showAd(activity, listener)`，在 `onReward(serverVerified)` 判断奖励 |
| 信息流（模板） | [FeedAdActivity](app/src/main/java/com/atfo/ad/demo/feed/FeedAdActivity.kt) 用 `AdType.FEED`、`isNativeExpress()` 和 `showAd(container, listener)` |
| 信息流（自渲染） | [FeedSelfRenderAdActivity](app/src/main/java/com/atfo/ad/demo/feed/FeedSelfRenderAdActivity.kt) 读取 `nativeInfo` 和 `getAdView()`，填充[卡片布局](app/src/main/res/layout/view_self_render_ad.xml)后调用 `registerInteraction` |
| 通知栏 | [NotifyAdActivity](app/src/main/java/com/atfo/ad/demo/notify/NotifyAdActivity.kt) 用 `AdType.FEED`、`scene=notify_ad` 和 `showAd(activity, listener)`。SDK 把卡片挂在当前窗口顶部，页面无需预留高度 |

下面摘自应用启动代码。先注册已引入的适配器，再把构建好的配置交给 SDK。

```kotlin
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
```

六个广告页都用 `ATFOAdLoader.loadAd` 请求广告，展示前检查 `ATFOAd.isValid()`，通过 `AdInteractionListener` 接收展示、曝光、点击和关闭事件。换广告位或退出时，取消未完成的请求并释放广告。模板信息流请求宽度按屏幕宽度减去左右各 16dp 计算，请求高度固定为 200dp。传给 SDK 的尺寸单位为像素。容器高度保留 `wrap_content`，由广告内容决定。以下两段摘自模板信息流页。

```kotlin
// 屏宽换算时加 0.5dp，左右各留 16dp。200dp 是请求高度，容器仍按内容自适应。
internal fun templateSize(screenWidthPx: Int, density: Float): Pair<Int, Int> {
    val screenWidthDp = screenWidthPx / density + 0.5f
    val widthPx = ((screenWidthDp - 32) * density).toInt()
    val heightPx = (200 * density).toInt()
    return widthPx to heightPx
}
```

```kotlin
        val metrics = resources.displayMetrics
        val (widthPx, heightPx) = templateSize(metrics.widthPixels, metrics.density)
        releaseAd()
        val slot = ATFOAdSlot.Builder()
            .adType(AdType.FEED)
            .slotId(slotId)
            .size(widthPx, heightPx)
            .extras(mapOf("scene" to "feed_list"))
            .build()
```

## 换成自己的账号

- 在 `local.properties` 按示例覆盖 `atfo.applicationId`、`atfo.appName`、`atfo.appId`、`atfo.mediaId`、`atfo.secret` 和 `atfo.env`。正式环境使用 `PRODUCTION`。修改构建配置后重新构建并安装。
- 对照后台填写六个广告位。开屏、插屏、激励分别用 `atfo.splashSlotId`、`atfo.interstitialSlotId`、`atfo.rewardSlotId`。模板和自渲染分别用 `atfo.feedSlotId`、`atfo.feedSelfRenderSlotId`。通知栏用 `atfo.notifySlotId`，后台选择「ATFO 模板渲染」和「信息流-通知广告」。
- 设备上的覆盖值优先。设置页可改 AppID、MediaID 和环境，保存后完全退出并重启进程。广告位按页自动保存，下一次加载生效。要回到构建配置，请在对应页面点「恢复默认」，设置页还需保存并重启。
- 激励视频把 `rewardUserKey` 换成稳定的业务账号 ID。只在 `onReward(true)` 时发奖，并防止重复发奖。展示期间提前调用 `destroy()` 会丢失奖励回调。

### 宿主工程必改配置

- 保留 [settings.gradle.kts](settings.gradle.kts) 中的 ATFO Maven 仓库、Google 和 Maven Central。对照 [app/build.gradle.kts](app/build.gradle.kts) 引入核心库、所需适配器、OkHttp 和 `mmkv-static`，避免混用不同 MMKV 变体。Demo 自渲染页用 Glide 加载图片。
- [gradle.properties](gradle.properties) 保留 `android.enableJetifier=true`，供仍引用旧 support 类的适配器使用。
- 在 [AndroidManifest.xml](app/src/main/AndroidManifest.xml) 注册初始化用的 Application，明确设置 `android:allowBackup` 并保留 `tools:replace="android:allowBackup"`，避免广告网络的清单声明冲突。

## 常见问题

**没有广告怎么办？** 测试广告位不保证一直有填充。先看页面日志中 `onAdLoadFailed`、`onAdShowFailed` 或 `onAdRenderFail` 的错误码和错误信息，再核对包名、环境、广告位和渲染方式。可查阅[聚合接入文档](docs/aggregation.md)的错误码表。

**初始化失败怎么办？** 首页提示「缺少密钥，见 README」时，检查根目录 `local.properties` 的 `atfo.secret`，填好后重新构建安装。`onFail()` 没有附带原因，请核对账号、密钥、环境是否配套，并确认网络可用。修改设置后要重启进程。

**为什么允许明文 HTTP？** 仅测试接口 `ad-test.cxwlad.com` 使用 HTTP。[网络安全配置](app/src/main/res/xml/network_security_config.xml) 默认禁用明文，只为这个域名放行。正式接入时删除该 `domain-config` 例外。

更多资料见[在线文档](https://atfoenginex.github.io/ATFOpenAndroidSdkDemo/)、[TopOn 自定义广告平台](docs/TopOn-自定义广告平台接入说明.md)和 [GroMore 自定义 ADN](docs/GroMore-自定义ADN接入说明.md)。
