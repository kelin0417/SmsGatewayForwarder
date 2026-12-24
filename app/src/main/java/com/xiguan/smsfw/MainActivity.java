package com.xiguan.smsfw;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private Switch swEnable;
    private Switch swFilter;
    private Switch swBlock;
    private Switch swNotify;
    private Switch swRetry;
    private EditText etWebhook;
    private EditText etSecret;
    private EditText etTitle;
    private EditText etBody;
    private EditText etDevice;
    private EditText etKeywords;
    private TextView tvResult;
    private SharedPreferences sp;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setTitle(getString(R.string.app_name));
        sp = getSharedPreferences(Const.PREFS_NAME, Context.MODE_PRIVATE);
        try {
            buildUi();
            ensureDefaults();
            load();
            swNotify.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked && Build.VERSION.SDK_INT >= 33
                        && checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                        != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(
                            new String[]{"android.permission.POST_NOTIFICATIONS"}, 4102);
                }
            });
        } catch (Throwable t) {
            XLog.e("界面初始化失败", t);
            Toast.makeText(this, "界面初始化失败: " + t, Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        try {
            save(false);
        } catch (Throwable t) {
            XLog.e("保存配置失败", t);
        }
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(16);
        root.setPadding(pad, pad, pad, pad);
        scroll.addView(root, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(scroll);

        root.addView(title("织信通 · Webhook 转发"));

        swEnable = new Switch(this);
        swEnable.setText("启用短信转发");
        root.addView(swEnable, matchWrap());

        root.addView(label("Webhook 地址（必填，使用完整 POST 地址）"));
        etWebhook = field("https://example.com/api/sms", false);
        etWebhook.setInputType(InputType.TYPE_TEXT_VARIATION_URI);
        root.addView(etWebhook, matchWrap());

        root.addView(label("Webhook 密钥（可选）"));
        etSecret = field("留空表示不发送鉴权请求头", false);
        etSecret.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        root.addView(etSecret, matchWrap());

        root.addView(label("标题模板"));
        etTitle = field(Const.DEF_TITLE_TPL, false);
        root.addView(etTitle, matchWrap());

        root.addView(label("内容模板"));
        etBody = field(Const.DEF_BODY_TPL, true);
        root.addView(etBody, matchWrap());

        root.addView(label("设备名（可选）"));
        etDevice = field("", false);
        root.addView(etDevice, matchWrap());

        swFilter = new Switch(this);
        swFilter.setText("启用关键词过滤");
        root.addView(swFilter, matchWrap());

        root.addView(label("关键词（多个用逗号或换行分隔）"));
        etKeywords = field("", true);
        root.addView(etKeywords, matchWrap());

        swBlock = new Switch(this);
        swBlock.setText("命中关键词时不转发");
        root.addView(swBlock, matchWrap());

        swNotify = new Switch(this);
        swNotify.setText("显示本机转发成功/失败通知");
        root.addView(swNotify, matchWrap());

        swRetry = new Switch(this);
        swRetry.setText("网络故障时自动重试");
        root.addView(swRetry, matchWrap());

        Button btnSave = new Button(this);
        btnSave.setText("保存配置");
        btnSave.setOnClickListener(v -> {
            if (save(true)) {
                tvResult.setText("配置已保存");
            }
        });
        root.addView(btnSave, matchWrap());

        Button btnTest = new Button(this);
        btnTest.setText("发送测试 Webhook");
        btnTest.setOnClickListener(v -> doTest());
        root.addView(btnTest, matchWrap());

        Button btnLsposed = new Button(this);
        btnLsposed.setText("打开 LSPosed 管理器");
        btnLsposed.setOnClickListener(v -> openLsposed());
        root.addView(btnLsposed, matchWrap());

        tvResult = new TextView(this);
        tvResult.setTextSize(13f);
        tvResult.setTextColor(Color.parseColor("#333333"));
        tvResult.setPadding(0, dp(12), 0, dp(8));
        tvResult.setText("尚未测试");
        root.addView(tvResult, matchWrap());

        root.addView(label("模板变量"));
        TextView vars = new TextView(this);
        vars.setTextSize(13f);
        vars.setText("{sender} 号码\n{content} 短信内容\n{time} 接收时间\n"
                + "{slot} 卡槽（卡1/卡2/未知）\n{device} 设备名");
        root.addView(vars, matchWrap());

        root.addView(label("Webhook 请求格式"));
        TextView format = new TextView(this);
        format.setTextSize(13f);
        format.setText("POST 用户填写的地址\n"
                + "通用 Webhook: {\"title\":\"...\",\"body\":\"...\"}\n"
                + "企业微信群机器人地址会自动使用 text 消息格式；地址里的 key 已是鉴权信息，不需要额外填写密钥。");
        root.addView(format, matchWrap());

        root.addView(label("安装与排查"));
        TextView steps = new TextView(this);
        steps.setTextSize(13f);
        steps.setText("1. 在 LSPosed 中启用本模块\n"
                + "2. 勾选 com.android.phone 和可用的电话服务作用域\n"
                + "3. 保存 Webhook 地址并发送测试\n"
                + "4. 重启电话进程或手机\n\n"
                + "日志：adb logcat -s SmsFwWebhook");
        root.addView(steps, matchWrap());
    }

    private TextView title(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(17f);
        tv.setPadding(0, 0, 0, dp(8));
        return tv;
    }

    private TextView label(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(12f);
        tv.setTextColor(Color.parseColor("#888888"));
        tv.setPadding(0, dp(10), 0, dp(2));
        return tv;
    }

    private EditText field(String hint, boolean multiLine) {
        EditText et = new EditText(this);
        et.setHint(hint);
        et.setTextSize(14f);
        if (multiLine) {
            et.setSingleLine(false);
            et.setMinLines(2);
            et.setGravity(android.view.Gravity.TOP | android.view.Gravity.START);
        } else {
            et.setSingleLine(true);
        }
        return et;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private int dp(int v) {
        return Math.round(getResources().getDisplayMetrics().density * v);
    }

    private void ensureDefaults() {
        if (sp.getBoolean(Const.K_INITED, false)) {
            return;
        }
        SharedPreferences.Editor e = sp.edit();
        e.putBoolean(Const.K_ENABLE, true);
        e.putString(Const.K_WEBHOOK, "");
        e.putString(Const.K_WEBHOOK_SECRET, "");
        e.putString(Const.K_TITLE_TPL, Const.DEF_TITLE_TPL);
        e.putString(Const.K_BODY_TPL, Const.DEF_BODY_TPL);
        e.putString(Const.K_DEVICE, "");
        e.putBoolean(Const.K_FILTER_ENABLE, false);
        e.putString(Const.K_FILTER_KEYWORDS, "");
        e.putBoolean(Const.K_FILTER_BLOCK, true);
        e.putBoolean(Const.K_NOTIFY_ENABLE, true);
        e.putBoolean(Const.K_RETRY_ENABLE, true);
        e.putInt(Const.K_TIMEOUT, 10000);
        e.putBoolean(Const.K_INITED, true);
        e.apply();
    }

    private void load() {
        Settings s = Settings.load(sp);
        swEnable.setChecked(s.enable);
        etWebhook.setText(s.webhook);
        etSecret.setText(s.webhookSecret);
        etTitle.setText(s.titleTpl);
        etBody.setText(s.bodyTpl);
        etDevice.setText(s.device);
        swFilter.setChecked(s.filterEnable);
        etKeywords.setText(s.filterKeywords);
        swBlock.setChecked(s.filterBlock);
        swNotify.setChecked(s.notifyResult);
        swRetry.setChecked(s.retryOnFailure);
        if (s.webhook == null || s.webhook.trim().isEmpty()) {
            tvResult.setText("提示：先填写 Webhook 地址，再发送测试。");
        }
    }

    private boolean save(boolean toastIt) {
        try {
            SharedPreferences.Editor e = sp.edit();
            e.putBoolean(Const.K_ENABLE, swEnable.isChecked());
            e.putString(Const.K_WEBHOOK, etWebhook.getText().toString().trim());
            e.putString(Const.K_WEBHOOK_SECRET, etSecret.getText().toString().trim());
            e.putString(Const.K_TITLE_TPL, etTitle.getText().toString());
            e.putString(Const.K_BODY_TPL, etBody.getText().toString());
            e.putString(Const.K_DEVICE, etDevice.getText().toString().trim());
            e.putBoolean(Const.K_FILTER_ENABLE, swFilter.isChecked());
            e.putString(Const.K_FILTER_KEYWORDS, etKeywords.getText().toString());
            e.putBoolean(Const.K_FILTER_BLOCK, swBlock.isChecked());
            e.putBoolean(Const.K_NOTIFY_ENABLE, swNotify.isChecked());
            e.putBoolean(Const.K_RETRY_ENABLE, swRetry.isChecked());
            e.putInt(Const.K_TIMEOUT, 10000);
            e.putBoolean(Const.K_INITED, true);
            e.apply();
            return true;
        } catch (Throwable t) {
            XLog.e("保存失败", t);
            if (toastIt) {
                Toast.makeText(this, "保存失败: " + t, Toast.LENGTH_SHORT).show();
            }
            return false;
        }
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 4102 && (grantResults.length == 0
                || grantResults[0] != android.content.pm.PackageManager.PERMISSION_GRANTED)) {
            swNotify.setChecked(false);
            save(false);
            Toast.makeText(this, "未授予通知权限，本机状态通知已关闭",
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void doTest() {
        save(false);
        tvResult.setText("发送中…");
        Settings s = Settings.load(sp);
        SmsInfo info = new SmsInfo("10086", "这是一条来自「织信通」的测试消息",
                System.currentTimeMillis(), 0);
        String title = info.render(s.titleTpl, s.device);
        String body = info.render(s.bodyTpl, s.device);
        new Thread(() -> {
            Webhook.Result r = Webhook.push(s, title, body);
            runOnUiThread(() -> tvResult.setText(
                    "标题: " + title + "\n\n" + r.summary()));
        }, "zhixintong-test").start();
    }

    private void openLsposed() {
        try {
            Intent i = getPackageManager().getLaunchIntentForPackage("org.lsposed.manager");
            if (i == null) {
                Toast.makeText(this, "未找到 LSPosed 管理器", Toast.LENGTH_SHORT).show();
                return;
            }
            startActivity(i);
        } catch (Throwable t) {
            Toast.makeText(this, "打开失败: " + t, Toast.LENGTH_SHORT).show();
        }
    }
}
