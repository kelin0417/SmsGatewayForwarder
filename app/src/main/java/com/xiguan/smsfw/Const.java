package com.xiguan.smsfw;

/**
 * 全局常量。
 */
public final class Const {

    private Const() {
    }

    public static final String PKG = BuildConfig.APPLICATION_ID;
    public static final String CHANNEL_PREFS_NAME = "channel_settings";

    /** SharedPreferences 文件名必须等于 包名 + "_preferences"，
     *  LSPosed 的 xposedsharedprefs 机制只认这个默认文件名。 */
    public static final String PREFS_NAME = PKG + "_preferences";

    /** 用户在设置页填写的通用 Webhook 地址 */
    public static final String DEF_WEBHOOK = "";

    /** 可选密钥；只保存在应用私有配置中，不写入仓库或日志 */
    public static final String DEF_WEBHOOK_SECRET = "";

    public static final String DEF_TITLE_TPL = "短信 · {sender}";
    public static final String DEF_BODY_TPL = "{content}\n时间: {time}\n卡槽: {slot}";

    /* ---------- 配置项 key ---------- */
    public static final String K_ENABLE = "fw_enable";
    public static final String K_WEBHOOK = "fw_webhook";
    public static final String K_WEBHOOK_SECRET = "fw_webhook_secret";
    public static final String K_TITLE_TPL = "fw_title_tpl";
    public static final String K_BODY_TPL = "fw_body_tpl";
    public static final String K_DEVICE = "fw_device";
    public static final String K_TIMEOUT = "fw_timeout";
    public static final String K_FILTER_ENABLE = "fw_filter_enable";
    public static final String K_FILTER_KEYWORDS = "fw_filter_keywords";
    public static final String K_FILTER_BLOCK = "fw_filter_block";
    public static final String K_NOTIFY_ENABLE = "fw_notify_enable";
    public static final String K_RETRY_ENABLE = "fw_retry_enable";
    public static final String K_CHANNEL_NAME = "channel_name";
    public static final String K_CHANNEL_BOT_TOKEN = "channel_bot_token";
    public static final String K_CHANNEL_ILINK_USER_ID = "channel_ilink_user_id";
    public static final String K_CHANNEL_TITLE_TEMPLATE = "channel_title_template";
    public static final String K_INITED = "fw_inited";

    public static final String ACTION_FORWARD_STATUS = "com.xiguan.smsfw.FORWARD_STATUS";
    public static final String EXTRA_SUCCESS = "success";
    public static final String EXTRA_HTTP_CODE = "http_code";
    public static final int NOTIFICATION_ID = 2401;
    public static final String NOTIFICATION_CHANNEL_ID = "forward_status";

    /* ---------- 日志 tag ---------- */
    public static final String TAG = "SmsFwWebhook";
}
