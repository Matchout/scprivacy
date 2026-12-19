# SCPrivacy

面向 com.miui.securitycenter 的 libxposed API 102 模块。使用 JDK 17、Gradle 8.7 和 Android SDK 35。

## 自动签名和升级

在仓库 Actions Secrets 中设置一次 `SC_SIGNING`，值为随机生成的 32 个可打印 ASCII 字符。已配置时无需本地脚本。请单独离线备份，勿使用示例、常见密码或与其他项目共用。任何得到该值的人都能重建签名密钥。

- 合并到 main 后自动构建，也可在 main 手动运行 Build SCPrivacy。到成功运行的 Artifacts 下载并解压 APK。首次更换签名时卸载旧模块，再安装新版本。此后使用新运行生成的更高版本号 APK 覆盖安装。重跑旧任务不会增加版本号。
- 保持 `SC_SIGNING`、应用 ID、身份派生参数及工作流版本号序列不变。密码丢失无法恢复原签名。若改为另一个有效的 32 位值，会产生不同签名。
- 可选保护：首次成功后将 apksigner 日志中的 Signer #1 certificate SHA-256 digest 填入仓库 Actions **变量** `SC_CERT_SHA256`，此后证书变化会中止发布。
- 工作流只有仓库读取权限。仅 main 发布步骤接收正式密钥。每次用固定参数的 scrypt、P-256 和确定性自签名重建同一证书，临时私钥用完即清理。不上传密钥，不创建签名分支，不使用旧缓存。
- 本地验证可运行 `bash tests/run.sh`、`gradle assembleRelease lintRelease`。安装工作流指定版本的 Python cryptography 和 Android Build Tools 后可运行 `bash tests/signing.sh`。签名回归使用公开测试数据和临时值。

## 兼容性

仅对主进程与 .remote 进程中的混淆接口启用版本限制。默认没有已验证的清单，内部接口跳过并报告 SKIPPED_UNKNOWN_VERSION。URL 规则和 OneTrack 仍会运行。日志仅汇总安装结果，不能据此认定拦截生效或宿主业务正常。

仓库变量 SC_MANIFESTS 是经测试的安全中心基础 APK 内 AndroidManifest.xml 原始字节的 SHA-256，多个值用英文逗号分隔。清单相同的不同代码版本可能共用摘要，不能用来认证 APK。仅在核对具体版本和方法签名并完成设备回归后纳入，变更变量需重新构建。

设备回归应覆盖冷启动、安全中心扫描、权限管理、正常网络请求、消息回调及升级后未知版本降级，检查异常退出、卡顿以及日志是否带有路径、调用方或操作记录。自动测试未覆盖 Android 和 LSPosed 真机行为。
