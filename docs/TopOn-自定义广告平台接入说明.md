---
title: TopOn 自定义广告平台接入说明
nav_order: 4
---

[English](TopOn-Custom-Ad-Platform.md) ｜ **简体中文**

# TopOn 自定义广告平台接入说明

TopOn 把 ATFO 当成一个「自定义广告平台」：TopOn 按后台配置的类名创建适配器，适配器把加载、展示和回调转给 ATFO SDK。宿主侧的 TopOn 接入方式不变，不需要把 ATFO 配成聚合源。

## 1. 安装

```kotlin
dependencies {
    implementation("com.atfo.ad:core:2.14.1")
    implementation("com.atfo.ad.adapt:adapt-topon-adn:2.14.1")
    implementation("com.anythink.sdk:core-tpn:6.6.41") {
        isTransitive = false
    }
    implementation("com.squareup.okhttp3:okhttp:4.9.0")
}
```

- 适配器坐标 `com.atfo.ad.adapt:adapt-topon-adn`，示例版本 `2.14.1`，请与所用 core 版本保持一致。
- 适配器的 POM **不传递** `com.atfo.ad:core` 和 TopOn SDK：core 版本由宿主决定，TopOn SDK 版本也要和宿主现有聚合版本对齐，避免重复引入。
- 适配器源码读 `ATFOAd.price` 做 C2S 竞价，**只能搭配带价格的 core**；线上 `2.14.1` 的 core 已包含 `getPrice()`。
- minSdk 23；TopOn SDK 本体由宿主提供（适配器对它是 `compileOnly`），OkHttp 也由宿主提供。

## 2. TopOn 后台配置

在 TopOn 后台新建一个自定义广告平台，网络名称填 `ATFO`，再按下表填写参数。

### 2.1 应用维度参数

| 参数 | 必填 | 说明 |
|---|---|---|
| `app_id` | 是 | ATFO 媒体应用 ID |
| `media_id` | 是 | ATFO mediaId |
| `secret` | 是 | ATFO 安全密钥 |
| `environment` | 否 | `development` / `dev` / `staging` / `stage` / `test` 走测试环境；其它值走生产 |

应用维度的参数会被合并进每个广告源的 `serverExtra`，适配器从加载参数里读取，应用内不需要再传一遍。

### 2.2 广告源参数

在广告源维度（每个广告位）的自定义参数里填：

| 参数 | 必填 | 说明 |
|---|---|---|
| `slot_id` | 是 | ATFO 广告位 ID |

### 2.3 广告源类名

| 广告类型 | 完整类名 |
|---|---|
| 开屏 | `com.atfo.ad.topon.ATFTopOnSplashAdapter` |
| 插屏 | `com.atfo.ad.topon.ATFTopOnInterstitialAdapter` |
| 激励视频 | `com.atfo.ad.topon.ATFTopOnRewardAdapter` |
| 信息流 | `com.atfo.ad.topon.ATFTopOnNativeAdapter` |

适配器版本填 `2.14.1`（与 Maven 上的版本一致），网络名称 `ATFO`。不需要调用 `register()`，TopOn 按类名实例化适配器。

## 3. 初始化

- 宿主按 TopOn 的正常方式初始化即可；适配器在 TopOn 的初始化流程里读取应用维度的 `app_id` / `media_id` / `secret` 并初始化 ATFO。
- 如果宿主自己也调用 `ATFOADSDKManager.getInstance().init(...)`，参数必须和 TopOn 后台填的 `app_id` / `media_id` / `secret` 一致；不一致时适配器会拒绝加载并回失败，避免两套配置串用。
- TopOn 的隐私合规接口（OAID / Android ID 开关）要在 TopOn 初始化前设置；ATFO 拿不到 OAID 时按空值请求。

## 4. 价格与竞价

- 适配器读 `ATFOAd.price`（单位：分）作为 TopOn C2S 竞价价格；`price <= 0` 时不参与比价，按竞价失败处理并销毁物料。
- 瀑布流（非竞价）模式不要求价格，正常加载展示。
- TopOn 回传的竞胜/竞败结果由适配器转成 ATFO 的 `BidFeedback` 用于竞价统计，**宿主不需要再手动调用竞价回传接口**。
- `ecpm == 0` 不是加载失败：只表示当前没有有效出价，不要把它当错误码处理。

## 5. 广告行为

### 信息流

- 服务端 `render_type=2/3`（模板渲染）：适配器把 ATFO 的模板 View 交给 TopOn 的 `NativeAd`，展示容器由 TopOn 控制。
- 服务端 `render_type=1`（宿主自渲染）：适配器通过 `getAdMediaView()` 返回媒体 View，点击区域由 `registerInteraction(...)` 绑定。
- 宿主统一按 TopOn 原生广告的模板/自渲染方式使用，不需要判断 ATFO 的 `render_type`。

### 全屏广告

开屏、插屏、激励视频都按 TopOn 的生命周期回调；激励视频的发奖以 ATFO 的 `onReward` 为准，播放完成和关闭分别回调。

## 6. 常见问题

| 现象 | 原因 | 处理 |
|---|---|---|
| 加载回调 `应用维度参数未就绪或缺少 slot_id` | 应用维度参数没配、或广告源没填 `slot_id` | 补齐应用维度参数和 `slot_id` |
| 初始化失败/参数不一致 | 宿主自己初始化了 ATFO，参数和 TopOn 后台不同 | 统一成同一套 `app_id` / `media_id` / `secret` |
| 竞价一直失败 | core 不带价格，或 `price <= 0` | 换带价格的 core；确认广告位有出价 |
| 信息流空白 | 模板 View 没拿到，或自渲染容器尺寸为 0 | 检查 `render_type` 与容器宽高 |
| `NoClassDefFoundError: com.secmtp.sdk...` | 宿主没引入 TopOn SDK | 加 `com.anythink.sdk:core-tpn:6.6.41` |
