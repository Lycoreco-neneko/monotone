# 发布签名指南

本文说明如何为单色生成**新的专用发布密钥**，以及如何把它配置到 GitHub Actions。密钥和密码只保存在本机与 GitHub Actions Secrets，不进入仓库、Issue、聊天记录或构建日志。

> 当前状态：发布密钥尚未生成，Actions Secrets 尚未配置，也尚未创建 `v0.1.1` 标签或 GitHub Release。请由仓库所有者在本机执行以下步骤。

## 1. 生成专用密钥

把密钥放在仓库之外，例如 `%USERPROFILE%\monotone-signing\`。不要把 `.jks` 文件放进 `C:\deepseek\mp4app`。

```powershell
$signingDir = Join-Path $env:USERPROFILE 'monotone-signing'
New-Item -ItemType Directory -Force -Path $signingDir | Out-Null
$keytool = Join-Path $env:JAVA_HOME 'bin\keytool.exe'
& $keytool -genkeypair -v `
  -keystore (Join-Path $signingDir 'monotone-release.jks') `
  -storetype PKCS12 `
  -alias monotone `
  -keyalg RSA `
  -keysize 4096 `
  -validity 10000 `
  -dname 'CN=MonoTone, OU=Personal, O=Lycoreco-neneko, C=CN'
```

`keytool` 会交互式要求输入密钥库密码并确认；随后可能要求输入密钥密码。请直接在终端输入一个高强度密码，不要把密码写在命令参数、脚本或仓库文件里。PKCS12 通常使用同一个密码作为密钥库密码和密钥密码；若 `keytool` 单独询问，请按提示输入。

生成后立即做好离线备份：备份 `.jks` 文件并单独保管密码。**发布密钥丢失后，已安装用户无法覆盖升级到同一签名的后续版本。** 不要将密钥提交到 Git，`.gitignore` 已排除 `*.jks`、`*.keystore` 和 `keystore.properties`。

## 2. 确认 GitHub 登录与仓库

```powershell
$gh = 'C:\Program Files\GitHub CLI\gh.exe'
& $gh auth status
& $gh repo view Lycoreco-neneko/monotone --json nameWithOwner,visibility,url
```

应看到已登录账号 `Lycoreco-neneko`，仓库为公开的 `monotone`。

## 3. 配置四个 Actions Secrets

发布工作流读取以下四个仓库级 Secrets：

| Secret 名称 | 内容 |
|---|---|
| `MONOTONE_KEYSTORE_BASE64` | `monotone-release.jks` 的 Base64 文本（单行） |
| `MONOTONE_KEYSTORE_PASSWORD` | 密钥库密码 |
| `MONOTONE_KEY_ALIAS` | `monotone` |
| `MONOTONE_KEY_PASSWORD` | 密钥密码（PKCS12 通常与密钥库密码相同） |

在 PowerShell 中把密钥库编码为 Base64 并直接通过管道交给 `gh`，不要把长文本打印到屏幕或写入仓库：

```powershell
$gh = 'C:\Program Files\GitHub CLI\gh.exe'
$repo = 'Lycoreco-neneko/monotone'
$keystore = Join-Path $env:USERPROFILE 'monotone-signing\monotone-release.jks'

$base64 = [Convert]::ToBase64String([IO.File]::ReadAllBytes($keystore))
$base64 | & $gh secret set MONOTONE_KEYSTORE_BASE64 --repo $repo

# 以下两个命令会交互式提示输入密码，输入时不会回显，也不会进入命令行历史。
& $gh secret set MONOTONE_KEYSTORE_PASSWORD --repo $repo
& $gh secret set MONOTONE_KEY_PASSWORD --repo $repo

'monotone' | & $gh secret set MONOTONE_KEY_ALIAS --repo $repo
```

只列出 Secret 名称以确认存在（不会显示值）：

```powershell
& $gh secret list --repo $repo
```

## 4. 发布前检查

- 真机验收记录见 [Qin2 验收记录](qin2-acceptance.md)。
- 确认工作树干净：`git status --short` 应无输出。
- 确认 `app/build.gradle.kts` 中的 `versionName` 为 `0.1.1`，且存在 `.github/release-notes-v0.1.1.md`。
- 确认 `.jks` 没有被 Git 跟踪：`git ls-files | Select-String '\.jks$'` 应无输出。

## 5. 打标签触发自动发布

```powershell
git tag -a v0.1.1 -m "单色 v0.1.1"
git push origin v0.1.1
```

发布工作流会：

1. 校验标签 `v0.1.1` 与应用 `versionName` 一致；
2. 在 Ubuntu Runner 上解码临时密钥库并构建签名 release APK（构建后删除临时密钥库文件）；
3. 运行单元测试，并用 `apksigner verify --verbose --print-certs` 校验签名；
4. 检查最终 APK 不申请 `INTERNET`；
5. 生成 `monotone-v0.1.1.apk` 与 `SHA256SUMS.txt`，创建 GitHub Release。

在 GitHub 的 **Actions → Release** 页面确认构建成功，在 **Releases** 页面下载 APK 并核对校验和：

```powershell
Get-FileHash .\monotone-v0.1.1.apk -Algorithm SHA256
```

本地如需用同一把密钥构建 release（可选），先把四个环境变量设在当前进程，再执行 `.\gradlew.bat assembleRelease`：

- `MONOTONE_KEYSTORE_PATH`：`.jks` 的绝对路径；
- `MONOTONE_KEYSTORE_PASSWORD`；
- `MONOTONE_KEY_ALIAS`；
- `MONOTONE_KEY_PASSWORD`。

不要把密码写入 `gradle.properties` 或任何已跟踪文件。只设置了部分变量时 Gradle 会直接报错，避免误产出未签名的 release 包。
