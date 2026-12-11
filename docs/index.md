---
title: 首页
nav_order: 1
permalink: /
---

# ATFO OpenAdSDK

ATFO OpenAdSDK（`com.atfo.ad:core`）是 Android 广告变现 SDK，覆盖**开屏、信息流（模板渲染 / 宿主自渲染）、插屏、激励视频、通知广告**五类广告。

本站在线文档包含两篇接入指南，另有 TopOn 自定义广告平台与 GroMore 自定义 ADN 两篇接入说明，按接入模式选择：

| 接入模式 | 说明 | 文档 |
|---|---|---|
| **非聚合** | 仅依赖 `com.atfo.ad:core`，ATFO 自有广告源开箱即用，无需三方 adapter | [非聚合接入指南](standalone.md) |
| **聚合** | 集成 GroMore、优量汇、百度、快手等三方广告网络的聚合模式 | [聚合接入指南](aggregation.md) |
| **TopOn 自定义广告平台** | 在 TopOn 后台以「自定义广告平台」形式把 ATFO 接进来（中/英） | [TopOn 接入说明](TopOn-自定义广告平台接入说明.md) |
| **GroMore 自定义 ADN** | 在 GroMore 后台以「自定义广告网络」形式把 ATFO 接进来 | [GroMore 接入说明](GroMore-自定义ADN接入说明.md) |

## 示例 Demo

仓库 [atfoenginex/ATFOpenAndroidSdkDemo](https://github.com/atfoenginex/ATFOpenAndroidSdkDemo) 提供了完整可运行工程，主页六个广告入口各对应一个接入示例（另有「设置」页：调试面板入口与代码位切换），每个示例是一个独立 Activity（配套同名布局），可直接整文件复制到自己的工程：

- 开屏 · 信息流（模板渲染）· 信息流（宿主自渲染）· 插屏 · 激励视频 · 通知广告

## 快速开始

1. 联系商务人员获取媒体账户、应用 ID、广告位 ID、安全密钥。
2. 按接入模式选择 [非聚合接入指南](standalone.md) 或 [聚合接入指南](aggregation.md) 完成依赖配置与 SDK 初始化。
3. 在主页面配置参数后运行 Demo，参考各广告类型的接入代码。