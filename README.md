# SCPrivacy

面向 com.miui.securitycenter 的 libxposed API 102 模块。使用 JDK 17、Gradle 8.7 和 Android SDK 35。

## 验证和发布

- 运行 `bash tests/run.sh` 检查 URL 边界、重载歧义、异常隔离和版本识别。运行 `gradle assembleRelease lintRelease` 构建未签名 APK 并执行静态检查。
- push 和 PR 只验证。正式发布需在 main 手动运行 Build SCPrivacy 并勾选 release。仅上传通过 apksigner 验证的 APK。
- 在 GitHub Actions Secrets 配置 KEYSTORE_B64（签名库的 Base64）、KEYSTORE_PASS、KEYSTORE_ALIAS、KEYSTORE_KEY_PASS。缺少任一项将中止签名。禁止将签名材料放在缓存或源码内。
- 旧流程使用过缓存密钥。管理员应清理历史 scprivacy-ks-v1 缓存并评估换签。换签前核对已安装版本证书和升级方案，直接更换签名可能无法覆盖安装。旧工作流运行请勿重新执行。

## 兼容性

仅对主进程与 .remote 进程中的混淆接口启用版本限制。默认没有已验证的清单，内部接口跳过并报告 SKIPPED_UNKNOWN_VERSION。URL 规则和 OneTrack 仍会运行。日志仅汇总安装结果，不能据此认定拦截生效或宿主业务正常。

仓库变量 SC_MANIFESTS 是经测试的安全中心基础 APK 内 AndroidManifest.xml 原始字节的 SHA-256，多个值用英文逗号分隔。清单相同的不同代码版本可能共用摘要，不能用来认证 APK。仅在核对具体版本和方法签名并完成设备回归后纳入，变更变量需重新构建。

设备回归应覆盖冷启动、安全中心扫描、权限管理、正常网络请求、消息回调及升级后未知版本降级，检查异常退出、卡顿以及日志是否带有路径、调用方或操作记录。自动测试未覆盖 Android 和 LSPosed 真机行为。
