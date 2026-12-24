package com.xiguan.smsfw;

import android.content.SharedPreferences;

import java.util.Map;

/** Locally stored settings for an external messaging channel. */
public final class ChannelSettings {

    public String name = "微信 ClawBot";
    public String botToken = "";
    public String ilinkUserId = "";
    public String titleTemplate = Const.DEF_TITLE_TPL;

    private ChannelSettings() {
    }

    public static ChannelSettings defaults() {
        return new ChannelSettings();
    }

    public static ChannelSettings load(SharedPreferences preferences) {
        ChannelSettings settings = new ChannelSettings();
        if (preferences == null) {
            return settings;
        }

        Map<String, ?> values;
        try {
            values = preferences.getAll();
        } catch (RuntimeException e) {
            XLog.w("读取通道配置失败，使用默认值: " + e);
            return settings;
        }
        if (values == null) {
            return settings;
        }

        settings.name = string(values, Const.K_CHANNEL_NAME, settings.name);
        settings.botToken = string(values, Const.K_CHANNEL_BOT_TOKEN, settings.botToken);
        settings.ilinkUserId = string(
                values, Const.K_CHANNEL_ILINK_USER_ID, settings.ilinkUserId);
        settings.titleTemplate = string(
                values, Const.K_CHANNEL_TITLE_TEMPLATE, settings.titleTemplate);
        return settings;
    }

    public void save(SharedPreferences preferences) {
        preferences.edit()
                .putString(Const.K_CHANNEL_NAME, name)
                .putString(Const.K_CHANNEL_BOT_TOKEN, botToken)
                .putString(Const.K_CHANNEL_ILINK_USER_ID, ilinkUserId)
                .putString(Const.K_CHANNEL_TITLE_TEMPLATE, titleTemplate)
                .apply();
    }

    private static String string(Map<String, ?> values, String key, String fallback) {
        Object value = values.get(key);
        return value instanceof String ? (String) value : fallback;
    }
}
