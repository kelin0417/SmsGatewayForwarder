package com.xiguan.smsfw;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;

public final class ForwardStatusReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !Const.ACTION_FORWARD_STATUS.equals(intent.getAction())) {
            return;
        }

        SharedPreferences preferences = context.getSharedPreferences(
                Const.PREFS_NAME, Context.MODE_PRIVATE);
        if (!preferences.getBoolean(Const.K_NOTIFY_ENABLE, true)) {
            return;
        }
        if (Build.VERSION.SDK_INT >= 33
                && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            XLog.i("系统通知权限未授予，跳过本机转发状态通知");
            return;
        }

        boolean success = intent.getBooleanExtra(Const.EXTRA_SUCCESS, false);
        int httpCode = intent.getIntExtra(Const.EXTRA_HTTP_CODE, -1);
        NotificationManager manager = (NotificationManager)
                context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) {
            XLog.w("无法获取 NotificationManager");
            return;
        }

        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(
                    Const.NOTIFICATION_CHANNEL_ID,
                    "短信转发状态",
                    NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("仅显示短信转发是否成功，不包含短信内容");
            manager.createNotificationChannel(channel);
        }

        Intent openApp = new Intent(context, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context, 0, openApp, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        String title = success ? "短信转发成功" : "短信转发失败";
        String message = success
                ? "短信已发送到 Webhook"
                : httpCode > 0 ? "Webhook 响应 HTTP " + httpCode : "网络连接失败，请查看 LSPosed 日志";
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(context, Const.NOTIFICATION_CHANNEL_ID)
                : new Notification.Builder(context);
        Notification notification = builder
                .setSmallIcon(android.R.drawable.stat_notify_sync)
                .setContentTitle(title)
                .setContentText(message)
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build();
        manager.notify(Const.NOTIFICATION_ID, notification);
    }
}
