---
title: TopOn Custom Ad Platform Integration Guide
nav_order: 5
---

**English** ｜ [简体中文](TopOn-自定义广告平台接入说明.md)

# TopOn Custom Ad Platform Integration Guide

TopOn treats ATFO as a custom ad platform: TopOn creates the adapter from the class names configured in its dashboard, and the adapter forwards loading, presentation and callbacks to the ATFO SDK. Your TopOn integration stays the same; ATFO does not need to be configured as an aggregation source.

## 1. Installation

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

- Adapter coordinate: `com.atfo.ad.adapt:adapt-topon-adn`. The sample version is `2.14.1`; keep it aligned with the core version you use.
- The adapter POM does **not** transitively bring `com.atfo.ad:core` or the TopOn SDK: the core version is decided by the host, and the TopOn SDK version must match the aggregation version already used by the host, without duplicate declarations.
- The adapter reads `ATFOAd.price` for C2S bidding, so it must be paired with a price-enabled core build. The `2.14.1` core on Maven already exposes `getPrice()`.
- minSdk 23. The TopOn SDK itself is provided by the host (the adapter depends on it as `compileOnly`), and so is OkHttp.

## 2. TopOn Dashboard Configuration

Create a custom ad platform in the TopOn dashboard, set the network name to `ATFO`, and fill in the parameters below.

### 2.1 App-Level Parameters

| Parameter | Required | Description |
|---|---|---|
| `app_id` | Yes | ATFO media app ID |
| `media_id` | Yes | ATFO mediaId |
| `secret` | Yes | ATFO secret key |
| `environment` | No | `development` / `dev` / `staging` / `stage` / `test` use the test environment; any other value uses production |

App-level parameters are merged into each ad source's `serverExtra`; the adapter reads them from the load parameters, so the app does not need to pass them again.

### 2.2 Ad-Source Parameters

Fill in the custom parameters at ad-source level (per placement):

| Parameter | Required | Description |
|---|---|---|
| `slot_id` | Yes | ATFO placement ID |

### 2.3 Ad-Source Class Names

| Ad format | Fully qualified class name |
|---|---|
| Splash | `com.atfo.ad.topon.ATFTopOnSplashAdapter` |
| Interstitial | `com.atfo.ad.topon.ATFTopOnInterstitialAdapter` |
| Rewarded video | `com.atfo.ad.topon.ATFTopOnRewardAdapter` |
| Native / feed | `com.atfo.ad.topon.ATFTopOnNativeAdapter` |

Set the adapter version to `2.14.1` (the same as the Maven artifact) and the network name to `ATFO`. No `register()` call is needed — TopOn instantiates the adapter by class name.

## 3. Initialization

- Initialize TopOn the usual way. The adapter reads the app-level `app_id` / `media_id` / `secret` during TopOn initialization and initializes ATFO.
- If the host also calls `ATFOADSDKManager.getInstance().init(...)` itself, the parameters must match the `app_id` / `media_id` / `secret` configured in the TopOn dashboard. On mismatch the adapter refuses to load and returns a failure, so that two configurations are never mixed.
- Configure TopOn's privacy-compliance switches (OAID / Android ID) before TopOn initialization. When OAID is unavailable, ATFO requests with an empty value.

## 4. Price and Bidding

- The adapter reads `ATFOAd.price` (in fen, i.e. 1/100 CNY) as the TopOn C2S bid price. When `price <= 0` it does not take part in bidding: the bid is reported as failed and the ad material is destroyed.
- Waterfall (non-bidding) traffic does not require a price and loads normally.
- TopOn's win/loss callbacks are converted by the adapter into ATFO `BidFeedback` for bidding statistics; **the host does not need to report bid results manually**.
- `ecpm == 0` is not a load failure: it only means there is no valid bid at the moment. Do not treat it as an error code.

## 5. Ad Behavior

### Native / Feed

- Server-side `render_type=2/3` (template rendering): the adapter hands ATFO's template view to TopOn's `NativeAd`, and TopOn controls the presentation container.
- Server-side `render_type=1` (host self-rendering): the adapter returns the media view via `getAdMediaView()`, and click regions are bound by `registerInteraction(...)`.
- Use the ads the same way as any TopOn native ad (template or self-rendered); you do not need to check ATFO's `render_type`.

### Full-Screen Ads

Splash, interstitial and rewarded video follow the TopOn lifecycle callbacks. For rewarded video the reward is granted by ATFO's `onReward`; playback completion and close are reported separately.

## 6. FAQ

| Symptom | Cause | Fix |
|---|---|---|
| Load callback `应用维度参数未就绪或缺少 slot_id` (app-level parameters not ready or `slot_id` missing) | App-level parameters are not configured, or the ad source has no `slot_id` | Fill in the app-level parameters and `slot_id` |
| Initialization fails / parameter mismatch | The host initialized ATFO itself with parameters different from the TopOn dashboard | Use the same `app_id` / `media_id` / `secret` |
| Bidding keeps failing | The core is not a price-enabled build, or `price <= 0` | Use a price-enabled core; check that the placement has a bid |
| Empty native ad | The template view was not obtained, or the self-rendered container has a zero size | Check `render_type` and the container size |
| `NoClassDefFoundError: com.secmtp.sdk...` | The host did not add the TopOn SDK | Add `com.anythink.sdk:core-tpn:6.6.41` |
