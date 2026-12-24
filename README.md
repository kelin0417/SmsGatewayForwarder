# 织信通（ZhiXinTong）

织信通是一个面向 LSPosed 环境的 Android 短信 Webhook 转发模块。收到系统短信后，将发送号码、短信内容、接收时间和卡槽整理为 JSON，通过用户填写的完整 Webhook 地址以 HTTP POST 推送。

支持通用 `title/body` JSON Webhook，也支持企业微信群机器人 Webhook；识别到企业微信地址时会自动转换为机器人要求的 `text` 消息格式，并检查响应中的 `errcode`。

## 当前版本

- 软件名称：织信通（ZhiXinTong）
- Android 最低版本：按 APK 标签选择 API 23、29 或 33
- 编译目标：Android API 34
- 小米 5X（Android 8 / API 26）：请安装通用或小米标签的 `android6` APK
- 包名：通用 `com.xiguan.smsfw`，小米标签 `com.xiguan.smsfw.xiaomi`
- 一加标签包名：`com.xiguan.smsfw.oneplus`

## APK 版本说明

| Android 标签 | 最低 Android / API | 通用包名 | 小米包名 | 一加包名 |
|---|---|---|---|---|
| `android6` | Android 6 / API 23 | `ZhiXinTong-android6UniversalDebug-v1.1.1.apk` | `ZhiXinTong-android6XiaomiDebug-v1.1.1.apk` | `ZhiXinTong-android6OneplusDebug-v1.1.1.apk` |
| `android10` | Android 10 / API 29 | `ZhiXinTong-android10UniversalDebug-v1.1.1.apk` | `ZhiXinTong-android10XiaomiDebug-v1.1.1.apk` | `ZhiXinTong-android10OneplusDebug-v1.1.1.apk` |
| `android13` | Android 13 / API 33 | `ZhiXinTong-android13UniversalDebug-v1.1.1.apk` | `ZhiXinTong-android13XiaomiDebug-v1.1.1.apk` | `ZhiXinTong-android13OneplusDebug-v1.1.1.apk` |

三组兼容范围和对应包名：

- `android6`：最低 API 23，适合较旧的 Android 设备；小米 5X 可优先选择同包名的通用或小米版本。
- `android10`：最低 API 29，适合 Android 10 至 Android 12 设备。
- `android13`：最低 API 33，适合 Android 13 至较新设备。
- `universal`：通用包名，不区分厂商。
- `xiaomi`：独立包名，便于与通用或一加版本并行安装、排查配置。
- `oneplus`：独立包名，便于与通用或小米版本并行安装、排查配置。

厂商标签仅用于区分 APK 和包名，不代表已经完成对应 ROM 的兼容性认证；短信 Hook 实现本身相同。

## 功能

- 只保留通用 Webhook 推送
- 可选 Bearer 与 `X-Webhook-Secret` 请求头
- 标题模板和正文模板
- 关键词过滤
- 网络异常重试
- 短信去重
- 本机成功/失败通知
- LSPosed 电话进程日志排查

## Webhook 请求

企业微信群机器人地址通常为 `https://qyapi.weixin.qq.com/cgi-bin/webhook/send?key=...`。直接填写企业微信后台生成的完整地址即可；URL 中的 key 是鉴权信息，不要再填写“Webhook 密钥”字段。出于安全考虑，不要公开或分享包含 key 的完整地址。

该地址会发送企业微信要求的文本消息：

```json
{"msgtype":"text","text":{"content":"短信 · 10086\\n您的短信内容"}}
```

其他 Webhook 地址仍发送下面的通用格式：

```http
POST https://your-endpoint.example/api/sms
Content-Type: application/json
Authorization: Bearer <可选密钥>
X-Webhook-Secret: <可选密钥>

{
  "title": "短信 · 10086",
  "body": "您的短信内容\n时间: 2026-12-24 15:30:00\n卡槽: 卡1"
}
```

密钥只保存在应用私有配置中，不写入仓库、通知或日志。

## 模板变量

| 变量 | 含义 |
|---|---|
| `{sender}` | 发送号码 |
| `{content}` | 短信正文 |
| `{time}` | 接收时间 |
| `{slot}` | 卡1、卡2或未知 |
| `{device}` | 设置页中的设备名 |

默认模板：

- 标题：`短信 · {sender}`
- 正文：`{content}\n时间: {time}\n卡槽: {slot}`

## 安装

1. 安装包含 Android 6 标签且适合设备包名的 APK。
2. 在 LSPosed 中启用模块。
3. 勾选 `com.android.phone`；部分 ROM 同时勾选 `com.android.services.telephony`。
4. 重启电话进程或手机。
5. 打开织信通，填写完整 Webhook 地址并保存。
6. 点击“发送测试 Webhook”验证。

小米 5X 应优先选择同包名、最低 API 为 23 的小米标签或通用 APK。实际兼容性仍取决于 ROM 和 LSPosed 注入情况。

## 构建

```bash
gradle assembleDebug --no-daemon
```

产物位于 `app/build/outputs/apk/`。

日志：

```bash
adb logcat -s SmsFwWebhook
```
