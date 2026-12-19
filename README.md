# SCPrivacy

面向 com.miui.securitycenter 的 libxposed API 102 模块。使用 JDK 17、Gradle 8.7 和 Android SDK 35。

## 首次配置签名

手动填写只需一个 Secret。在本机项目目录用 Bash 运行以下命令，需 JDK 17 和 OpenSSL，无需 GitHub CLI。

```bash
bash scripts/setup-signing.sh --manual
```

打开 `~/.scprivacy/signing.secret`，复制完整的一行。在 [新建 Actions Secret](https://github.com/Matchout/scprivacy/settings/secrets/actions/new) 页面，Name 填 `SC_SIGNING`，Secret 粘贴这一行，点击 Add secret。脚本仅在本地生成文件，不会读取或写入 GitHub。若已配置，请勿使用新密钥覆盖。

备份文件包含完整私钥，请离线保管。重复运行会复用本机备份，换电脑时先恢复原文件。已登录 GitHub CLI 的管理员也可去掉 `--manual` 自动上传，已有同名 Secret 时自动退出。

- 每次推送到 main 或手动在 main 运行 Build SCPrivacy 都会使用同一签名。到该次运行的 Artifacts 下载并解压 APK。未配置时 push 仅验证，手动发布会报错。PR 不接触正式密钥。
- 首次切换新签名时卸载旧模块后安装，之后使用新构建的更高版本覆盖安装。不要重新生成密钥、删除工作流重置版本号或重新发布旧构建。
- 旧签名缓存不再使用。不要重跑旧工作流。
- 本地可运行 `bash tests/run.sh` 进行回归测试，`gradle assembleRelease lintRelease` 生成未签名 APK 并检查代码。

## 兼容性

仅对主进程与 .remote 进程中的混淆接口启用版本限制。默认没有已验证的清单，内部接口跳过并报告 SKIPPED_UNKNOWN_VERSION。URL 规则和 OneTrack 仍会运行。日志仅汇总安装结果，不能据此认定拦截生效或宿主业务正常。

仓库变量 SC_MANIFESTS 是经测试的安全中心基础 APK 内 AndroidManifest.xml 原始字节的 SHA-256，多个值用英文逗号分隔。清单相同的不同代码版本可能共用摘要，不能用来认证 APK。仅在核对具体版本和方法签名并完成设备回归后纳入，变更变量需重新构建。

设备回归应覆盖冷启动、安全中心扫描、权限管理、正常网络请求、消息回调及升级后未知版本降级，检查异常退出、卡顿以及日志是否带有路径、调用方或操作记录。自动测试未覆盖 Android 和 LSPosed 真机行为。
