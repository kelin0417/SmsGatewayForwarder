# SmsGatewayForwarder

SmsGatewayForwarder 是一个基于 LSPosed 的 Android 短信转发模块。收到系统短信后，模块会将发送号码、短信内容、接收时间和卡槽信息整理成标题与正文，并通过 HTTP POST 推送到 [cmcc-message-gateway](https://cmcc-message-gateway.hello-web.workers.dev)。

本仓库是经授权的独立副本与重写版，基于原项目 [xtjun/XposedForwardSms](https://github.com/xtjun/XposedForwardSms)。原项目自 2021 年起停止维护，在 LSPosed 2.x 与较新 Android 上可能出现设置页闪退、配置读取异常或多进程配置失效。本项目保留“短信转发”的核心用途，重新实现了界面、配置存储、Hook 与网络转发逻辑。

## 当前版本更新

当前版本号：**1.0.3**（`versionCode 4`）。本版本重点修复和增强：

- 修复旧版设置页打开后闪退的问题。
- 增加关键词过滤，可按“命中关键词不转发”或“只转发命中关键词”工作。
- 增加本机转发成功/失败通知，通知中不包含短信正文。
- 增加临时网络故障重试，失败时最多额外尝试 2 次。
- 增加短信去重，避免同一条短信在短时间内重复投递。
- 增加串行有界转发队列，避免每条短信都创建独立线程，并尽量维持接收顺序。
- 增加网关连通性检查、测试短信发送和模板变量展示。
- 增加通道名称、Bot Token、iLink 用户 ID 和通道标题模板的本机保存。
- 增加通用、小米、一加三个设备标签，以及 Android 6、10、13 三个最低 API 标签，共 9 个可安装 APK。
- 旧版依赖全部移除，只使用 Android SDK 与 LSPosed 编译 API；运行时不打包 Xposed API，也不引入 OkHttp、Retrofit、Cyanea 等第三方库。
- 配置读取改为逐字段类型校验和异常兜底，错误值只回退到对应默认值，不再拖垮整个设置页。
- 多进程配置改为 LSPosed 官方的 `xposedsharedprefs` 与 `XSharedPreferences`，不再手写权限修改或 MultiProcess SharedPreferences。
- 短信 Hook 改为按方法名与参数特征匹配，并在异常发生时在本地吞掉或记录，不让异常冒泡到电话进程。

## 软件功能

- 接收 `SMS_DELIVER` 短信并解析 PDU。
- 支持多段短信拼接、发送号码、接收时间和双卡槽识别。
- 支持使用模板自定义推送标题和正文。
- 支持启停转发、关键词过滤、网络重试和本机状态通知。
- 支持检测网关 `/health` 接口。
- 支持发送测试短信验证配置。
- 支持在设置页查看排查步骤和日志关键字。
- 支持保存外部通道配置信息，但不会伪造第三方二维码或向未验证接口发送凭据。

## 兼容范围

### Android 与 Root 环境

| 项目 | 说明 |
|---|---|
| 系统最低版本 | 取决于选择的 APK：API 23、29 或 33 |
| 目标 SDK | API 34 |
| 编译环境 | JDK 17、Gradle 8.7、Android SDK 34 |
| 框架要求 | LSPosed 或兼容的 LSPosed 环境，框架模块最低版本为 API 82 |
| 需要作用域 | `com.android.phone`；部分 ROM 使用 `com.android.services.telephony` |
| Root 要求 | Root 是基础条件，但仅 Root 或普通 Xposed 环境不保证模块可用 |
| 双卡支持 | 会尝试读取 `SubscriptionManager` 的卡槽索引；无法读取时显示“未知” |
| 通知权限 | Android 13（API 33）及以上启用通知时，需要授予 POST_NOTIFICATIONS 权限 |

模块只会尝试 Hook 电话进程中的 `com.android.internal.telephony.InboundSmsHandler`。因此设备兼容性取决于 ROM 是否保留这一实现、LSPosed 是否能正确注入，以及电话进程是否属于目标作用域。

以下情况不能保证可用：

- 未使用 LSPosed 或模块未开启。
- 未勾选电话进程作用域。
- 电话进程名称、短信处理类或方法签名与设备 ROM 差异较大。
- 系统或安全软件强制停止相关进程、限制后台网络或杀死模块进程。
- 设备制造商做了短信接收或电话进程的深度定制。

建议先使用 Android API 最低版本符合设备要求的 APK，在实际设备上验证；不能仅凭小米、一加标签判断 ROM兼容性。

### APK 型号与品牌标签

GitHub Actions 会同时生成以下 9 个 APK：

| Android 标签 | 最低版本 | 通用包名 | 小米标签包名 | 一加标签包名 |
|---|---|---|---|---|
| android6 | Android 6 / API 23 | `com.xiguan.smsfw` | `com.xiguan.smsfw.xiaomi` | `com.xiguan.smsfw.oneplus` |
| android10 | Android 10 / API 29 | `com.xiguan.smsfw` | `com.xiguan.smsfw.xiaomi` | `com.xiguan.smsfw.oneplus` |
| android13 | Android 13 / API 33 | `com.xiguan.smsfw` | `com.xiguan.smsfw.xiaomi` | `com.xiguan.smsfw.oneplus` |

选择规则：

1. 先确定设备 Android API 等级；只能选择系统版本高于或等于最低 API 的包。
2. 通用、小米、一加标签使用相同短信 Hook 和转发代码，只通过应用包名区分，方便多开、分组和排查。
3. 小米、一加标签不代表已在对应品牌或机型上完成实机兼容认证。
4. 品牌标签包名不同，LSPosed 中需要分别启用并勾选作用域。
5. 不建议同时安装或启用多个旧版本或多个相同目标的标签包，可能产生重复转发。

APK 文件名格式：

```text
SmsGatewayForwarder-{androidApi}-{device}-v1.0.3.apk
```

## 安装与首次配置

### 1. 安装 APK

在 GitHub Releases 或 Actions Artifact 中下载适合设备的 APK。预览包使用 Android 默认 Debug 签名，不是专用生产签名；如果以后要切换包名或签名，请先卸载旧包，否则 Android 系统可能拒绝覆盖安装。

### 2. 启用 LSPosed 模块

1. 在 LSPosed 管理器中启用已安装的模块。
2. 打开模块作用域并勾选：
   - `com.android.phone`（电话）
   - `com.android.services.telephony`（部分 ROM，若列表中存在）
3. 强制停止电话进程，或重启手机，使作用域重新注入。

旧模块包名通常为 `com.github.xtjun.xposed.forwardSms`。请先禁用或卸载旧模块，再启用新模块，否则一条短信可能被转发两次。

### 3. 填写网关配置

打开 SmsGatewayForwarder：

1. 打开“启用短信转发”。
2. 填写网关地址，例如 `https://example.com`；地址末尾的 `/push` 会自动处理，地址末尾不要留下多个斜杠。
3. 填写网关的 API Token。
4. 按需修改标题模板、内容模板、设备名和关键词过滤。
5. 点“保存配置”。
6. 点“发送测试消息”验证。
7. 点“检查网关连通性（/health）”检查基础连接。

Android 13 及以上启用本机通知时，授权通知权限后配置才会生效。拒绝权限后，模块会自动关闭通知开关。

## 网关接口

模块默认向网关发送：

```http
POST {gateway}/push?token={token}
Content-Type: application/json
```

请求体：

```json
{
  "title": "短信 · 10086",
  "body": "您的验证码是 1234\n时间: 2026-12-24 15:30:00\n卡槽: 卡1"
}
```

网关连通性检查：

```http
GET {gateway}/health
```

除 `?token=` 外，网关实现也可以支持：

- `Authorization: Bearer {token}`
- `X-API-Key: {token}`

模块同时发送查询参数与 Bearer 请求头，默认标题和正文使用配置模板生成。

## 模板变量

| 变量 | 含义 |
|---|---|
| `{sender}` | 短信发送号码 |
| `{content}` | 短信正文 |
| `{time}` | 短信接收时间，格式为 `yyyy-MM-dd HH:mm:ss` |
| `{slot}` | 卡槽名称：`卡1`、`卡2` 或 `未知` |
| `{device}` | 设置页填写的设备名；未填写时为空 |

默认模板：

```text
标题：短信 · {sender}
正文：{content}
时间: {time}
卡槽: {slot}
```

## 关键词过滤

关键词过滤会读取短信正文，多个关键词可用逗号、中文逗号、分号、中文分号或换行分隔。

- 未启用过滤：全部短信都转发。
- 命中关键词时不转发：适合屏蔽广告、营销或指定号码内容。
- 未命中关键词时不转发：适合只转发验证码、银行通知等指定内容。

关键词为空时不会触发过滤。

## 重试与通知

临时网络故障自动重试时，模块最多尝试 3 次：首次发送失败后等待约 1 秒，再失败后等待约 3 秒。关闭重试后只尝试一次。

以下 HTTP 响应不会继续重试：

- 4xx 鉴权或请求错误。
- 已获得明确 HTTP 成功响应。

网络异常、超时、5xx 等可重试的错误默认会进入重试流程。重试不能绕过系统强停、后台限制、网络断线或省电策略。

转发成功或失败时可发送本机通知。通知只包含成功/失败和 HTTP 状态，不包含短信发送号码或正文。

模块使用单线程、容量为 100 条短信的有界队列。队列已满时新短信会被记录为丢弃，不会无限创建线程。进程被杀、重启或系统清理后，未发送短信不保证继续保留。

## 通道与微信 ClawBot

设置页提供本地通道配置：

- 通道名称
- Bot Token
- iLink 用户 ID
- 通道标题模板

Bot Token 保存在应用私有配置文件 `channel_settings` 中，不放入 LSPosed 共享配置。它不会被写入仓库、日志或通知。

当前版本尚未接入微信官方 ClawBot/iLink 配对 API：

- “扫码绑定”按钮不会生成伪造二维码。
- 不会把 Bot Token 发往未知或非官方服务。
- 通道名称、Token、用户 ID 和标题模板仍可保存在本机。
- 官方接口文档和配对流程可验证后再接入自动绑定与 iLink 用户 ID 回填。
- “渠道订阅”目前仅为预留界面，不代表已完成渠道订阅服务。

若微信官方接入灰度开放，实际可用范围仍需依据官方服务说明，以个人单聊、主动消息频率和账号资格为准。

## 日志与排查

查看模块日志：

```bash
adb logcat -s SmsFwGateway
```

也可在 LSPosed 管理器中查看日志并搜索：

```text
[SmsFw]
SmsFw
```

常见步骤：

| 日志现象 | 含义与处理 |
|---|---|
| 没有任何 `SmsFw` 日志 | 模块未注入；检查启用状态、作用域和重启动作 |
| 出现探针 `dispatchIntent 被调用` | 目标 Hook 已进入电话进程，继续确认短信 action 是否匹配 |
| 出现 `命中类 InboundSmsHandler` | 找到短信处理类；如果没有下一条日志，继续检查 ROM 方法与短信 action |
| 出现 `收到短信 PDU` | 已收到短信 PDU；检查段数、短信格式与解析状态 |
| 出现 `准备转发` | 短信已解析并准备发送；再检查网络、Token 和最终结果 |
| 出现 `转发队列已满` | 短时间内短信量超过队列容量 |
| 出现 `重复投递，跳过` | 模块在 30 秒内识别到相同发送号、内容和时间，按去重规则跳过 |
| 出现配置为空 | 在 App 中保存一次配置，并确认对应包名已启用 LSPosed 共享配置 |
| 出现 `API Token 为空` | 网关测试或正式转发前需要填写 Token |

## 构建

仓库使用 GitHub Actions 自动构建：

- push 到 `main`：构建 9 个 Debug APK，并上传为 Artifact。
- push `v*` tag：构建 ZIP、生成 SHA-256 校验文件，并发布为 GitHub Pre-release。
- Release 包使用公开预览签名，不包含生产签名密钥。

本地构建：

```bash
gradle assembleDebug
```

构建产物位于：

```text
app/build/outputs/apk/
```

仓库不包含发布签名密钥；只有设置环境变量 `ANDROID_KEYSTORE_PATH`、`ANDROID_KEYSTORE_PASSWORD`、`ANDROID_KEY_ALIAS` 和 `ANDROID_KEY_PASSWORD` 时，Debug 或 Release 构建才会使用指定密钥签名。

`app/libs/api-82.jar` 是 LSPosed/Xposed API，只用于编译，不会进入 APK。

## 当前支持边界

本项目明确支持：

- LSPosed 环境中的短信 PDU 接收与 HTTP 转发。
- 系统原生设置界面、模板、过滤、重试和通知。
- 通用、小米、一加包名标签及不同 Android 最低 API 包。
- Android 兼容性问题的日志定位。

本项目不承诺：

- 不同厂商 ROM 的实机兼容认证。
- 绕过系统强停、后台杀进程或省电限制。
- 进程重启后未发送短信的持久化和零丢失。
- 微信官方配对接口尚未接入前的扫码绑定、二维码生成或用户 ID 自动回填。
- Root 数据库补偿、短信注入、Accessibility 心跳、system_server 保活或篡改系统短信框架。
- 替代运营商、短信中心或网络服务商对短信接收的保障。

兼容性必须以实际设备、实际 ROM、实际 LSPosed 版本和网关返回为准。
