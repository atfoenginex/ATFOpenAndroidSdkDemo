---
title: GroMore 自定义 ADN 接入说明
nav_order: 6
---

# GroMore 自定义 ADN 接入说明

> 版本：2.14.1　|　更新日期：2026-12-11　|　适用：GroMore（穿山甲融合 SDK）自定义广告网络

## 目录

- [一、简介](#一简介)
- [二、依赖配置](#二依赖配置)
- [三、GroMore 后台配置](#三gromore-后台配置)
- [四、代码初始化](#四代码初始化)
- [五、竞价与价格](#五竞价与价格)
- [六、注意事项](#六注意事项)

## 一、简介

GroMore 是穿山甲官方聚合平台。通过 GroMore 的**自定义广告网络（自定义 ADN）**功能，可以把 ATFO SDK 作为一个广告网络接入 GroMore：GroMore 按后台配置的类全路径反射创建适配器，适配器把加载、展示、竞价回传转发给 ATFO SDK，广告在 ATFO 侧完成加载与渲染。

宿主的 GroMore 聚合接入方式完全不变，ATFO 不需要也不能被配置成 GroMore 的聚合广告源；ATFO 内部的聚合体系（core 的竞价/瀑布流）对 GroMore 透明。

适配器为 `com.atfo.ad.adapt:adapt-gromore-adn`，由 GroMore 反射创建以下类（无需任何手动注册代码）：

| 广告形式 | 类全路径 |
|---|---|
| 初始化 | `com.atfo.ad.gromore.adn.ATFGroMoreInitAdapter` |
| 开屏 | `com.atfo.ad.gromore.adn.ATFGroMoreSplashAdapter` |
| 插屏 | `com.atfo.ad.gromore.adn.ATFGroMoreInterstitialAdapter` |
| 激励视频 | `com.atfo.ad.gromore.adn.ATFGroMoreRewardAdapter` |
| 原生/信息流 | `com.atfo.ad.gromore.adn.ATFGroMoreNativeAdapter` |

## 二、依赖配置

### 1. 添加 Maven 仓库

在项目的 `settings.gradle.kts` 中添加：

```kotlin
dependencyResolutionManagement {
    repositories {
        maven {
            url = uri("https://maven.cxwlad.com/repository/maven-releases/")
        }
        maven {
            url = uri("https://artifact.bytedance.com/repository/pangle")
        }
        google()
        mavenCentral()
    }
}
```

### 2. 添加依赖

在 app 模块的 `build.gradle.kts` 中添加：

```kotlin
dependencies {
    // ATFO GroMore 自定义 ADN 适配器（POM 已传递 com.atfo.ad:core:2.14.1 带价格构建，媒体无需再声明 core）
    implementation("com.atfo.ad.adapt:adapt-gromore-adn:2.14.1")
    // GroMore 融合 SDK：由媒体自备，版本不写死（适配器验证版本 7.8.1.4）
    implementation("com.pangle.cn:mediation-sdk:7.8.1.4")
    // ATFO core 依赖 OkHttp，由宿主提供，3.x / 4.x 均可
    implementation("com.squareup.okhttp3:okhttp:4.9.0")
}
```

### 3. 版本要求

- 适配器 `adapt-gromore-adn` 版本与 core 版本配对发布（当前 2.14.1），POM 已锁定对应 core 版本，请勿单独升 core。
- minSdk 24（融合 SDK 要求）；适配器模块自身兼容 minSdk 23。
- compileSdk 31+。
- 适配器对融合 SDK 是 `compileOnly` 依赖：融合 SDK 版本由媒体决定，不与适配器版本绑定；升级融合 SDK 版本前请联系 ATFO 侧验证适配器兼容性。

## 三、GroMore 后台配置

登录穿山甲媒体平台：【GroMore】→【应用管理】→【管理广告网络】→【+自定义广告网络】。

### 1. 广告网络（应用维度）参数

| 配置项 | 填写内容 |
|---|---|
| 广告网络名称 | 自定义（建议 `ATFO`） |
| 账户名称 | 网络名称 |
| 自定义 ADN 类全路径 | `com.atfo.ad.gromore.adn.ATFGroMoreInitAdapter` |
| AppId | ATFO 的 `app_id` |
| AppKey | JSON：`{"md":"<media_id>","sd":"<secret>","test":false,"debug":false}` |

AppKey 各字段：

| 字段 | 必填 | 说明 |
|---|---|---|
| `md` | 是 | ATFO mediaId |
| `sd` | 是 | ATFO secret |
| `test` | 否 | `true` 走 ATFO 测试环境（STAGING），默认 `false` |
| `debug` | 否 | ATFO 调试日志开关，默认 `false` |

### 2. 代码位（广告源维度）参数

GroMore 代码位维度支持配置自定义 JSON（适配器从 `getCustomAdapterJson()` 读取）：

| 参数 | 必填 | 说明 |
|---|---|---|
| `slot_id` | 见说明 | ATFO 广告位 ID。**不填时默认用 GroMore 代码位 ID 本身**，即约定 GroMore 后台的代码位 ID 直接填 ATFO slotId |
| `app_id` / `media_id` / `secret` | 否 | 三项**成组覆盖**应用参数，缺任一项则整组回退应用维度参数 |
| `test` / `debug` | 否 | 覆盖应用维度的同名参数 |

### 3. 代码侧兜底（可选）

应用参数也可以不配后台，改由媒体代码传入：`MediationConfig.Builder().setLocalExtra(mapOf("app_id" to ..., "media_id" to ..., "secret" to ...))`。优先级：**后台 AppId/AppKey > localExtra**；localExtra 缺 `app_id` 时用后台 AppId 兜底，但 `media_id` / `secret` 仍必须有值。

## 四、代码初始化

- **无需手动初始化 ATFO**：GroMore 反射创建 `ATFGroMoreInitAdapter` 后自动初始化 ATFO（test=true 时走 STAGING 环境）。`initializeADN` 可能在本地配置加载和服务器配置更新后各调一次，适配器已处理。
- 媒体若自己初始化了 ATFO，参数与 GroMore 后台配置一致时直接复用；不一致（appId / mediaId / secret 任一不同）时该 ADN 拒绝加载，避免两套配置串用。
- 应用参数未就绪时早到的加载会先等最多 2 秒再判失败，不会让该 ADN 在冷启动时永远进不了比价。
- 配置 GroMore 隐私合规开关（OAID / Android ID 等）应在融合 SDK 初始化前完成，ATFO 侧不单独控制。

## 五、竞价与价格

- 支持参与 GroMore **client bidding**；ATFO 与 GroMore 价格单位都是**分**，无需换算。
- client bidding 流量下 `price <= 0` 不参与比价：适配器回加载失败（code `-2`「ATFO 无有效出价」）并销毁物料，避免 0 价广告赢得竞价。
- 瀑布流（非竞价）流量不要求价格，0 价正常返回成功。
- GroMore 的竞胜/竞败回调由适配器转成 ATFO 的赢/败通知（`receiveBidResult` → ATFO `BidFeedback`）自动回传，**宿主无需手动上报竞价结果**；竞败原因映射：GroMore `1`（价格较低）→ ATFO `LOW_PRICE`，其余 → `OTHER`。
- `ecpm == 0` 不是加载失败，只表示当前无有效出价，不要按错误处理。

## 六、注意事项

1. **混淆**：自定义 ADN 类由 GroMore 反射创建，`consumer-rules.pro` 已自动 keep `com.atfo.ad.gromore.adn.ATFGroMore*` 的类名与无参构造。类被混淆时不会崩溃，表现为「自定义 ADN 无填充」，容易误判成平台配置问题。
2. 融合 SDK 要求 minSdk 24，宿主低于 24 时融合 SDK 会降级不工作。
3. 不要在宿主中单独声明 `com.atfo.ad:core`，版本配对由适配器 POM 锁定。
4. 升级融合 SDK（mediation-sdk）版本前请联系 ATFO 侧验证适配器兼容性。
5. 排查日志 TAG 为 `ATF_GroMoreAdn`，debug 参数开启后打印初始化与加载入参（secret / AppKey 自动脱敏）。

## 技术支持

如有接入问题，请联系 ATFO 团队。
