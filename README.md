# uxjl-echo (v1.0.0)

全安卓通用本地通知归档、验证码提取与剪贴板记录客户端（Kotlin + Jetpack Compose + Room），视觉令牌对齐 Apple 原生与 `uxjl` 暖纸白 / 黑曜石体系，原生适配折叠屏双栏与外屏单手模式。

## 特性
- 100% 本地运行，零后台网络请求，不上传任何隐私数据
- 基于 `NotificationListenerService`，自动过滤常驻噪音与 5 秒内重复通知
- 上下文关键词校验提取 4–8 位验证码，一键复制与震动反馈
- 通知被撤回或清除后本地仍保留原文
- 已预留 `SyncTransport` 接口，便于 v2.0 接入 Cloudflare Workers 端到端跨设备同步

## 构建 APK（推荐 GitHub Actions）
直接将本目录推送至 GitHub 仓库 `main` 分支，`.github/workflows/build-apk.yml` 会自动使用 JDK 17 + Gradle 8.7 编译并上传可直接安装的 APK。
