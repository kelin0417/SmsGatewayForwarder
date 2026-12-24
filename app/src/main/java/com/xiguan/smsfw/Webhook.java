package com.xiguan.smsfw;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

import org.json.JSONObject;

/**
 * Webhook HTTP 客户端，支持通用 JSON Webhook 和企业微信群机器人。
 * <p>
 * 通用地址使用 {@code {"title":"...","body":"..."}}；企业微信机器人使用其要求的文本消息格式。
 * 通用地址的可选密钥通过 Authorization: Bearer 和 X-Webhook-Secret 请求头发送。
 * <p>
 * 只用 JDK 自带的 HttpURLConnection，不引入 OkHttp / Retrofit，减少依赖与体积。
 */
public final class Webhook {

    public static final class Result {
        public final boolean ok;
        public final int code;
        public final String body;

        Result(boolean ok, int code, String body) {
            this.ok = ok;
            this.code = code;
            this.body = body;
        }

        public String summary() {
            if (code < 0) {
                return "失败: " + body;
            }
            return (ok ? "成功 " : "失败 ") + "HTTP " + code
                    + (body == null || body.isEmpty() ? "" : " · " + trim(body, 200));
        }
    }

    private Webhook() {
    }

    public static Result push(Settings s, String title, String body) {
        HttpURLConnection conn = null;
        try {
            String url = normalizeWebhook(s.webhook);
            if (url.isEmpty()) {
                return new Result(false, -1, "Webhook 地址为空");
            }
            boolean weCom = isWeComWebhook(url);
            byte[] payload = (weCom ? buildWeComJson(title, body) : buildJson(title, body))
                    .getBytes("UTF-8");

            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(s.timeoutMs);
            conn.setReadTimeout(s.timeoutMs);
            conn.setDoOutput(true);
            conn.setUseCaches(false);
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            conn.setRequestProperty("Accept", "application/json");
            if (!weCom && s.webhookSecret != null && !s.webhookSecret.trim().isEmpty()) {
                conn.setRequestProperty("Authorization", "Bearer " + s.webhookSecret.trim());
                conn.setRequestProperty("X-Webhook-Secret", s.webhookSecret.trim());
            }

            OutputStream os = conn.getOutputStream();
            os.write(payload);
            os.flush();
            os.close();

            int code = conn.getResponseCode();
            InputStream is = (code >= 400) ? conn.getErrorStream() : conn.getInputStream();
            String resp = readAll(is);
            boolean ok = code >= 200 && code < 300;
            if (ok && weCom) {
                try {
                    ok = new JSONObject(resp).optInt("errcode", -1) == 0;
                } catch (Exception e) {
                    ok = false;
                }
            }
            XLog.i("推送 " + (ok ? "成功" : "失败") + " HTTP " + code + " -> " + trim(resp, 300));
            return new Result(ok, code, resp);
        } catch (Throwable t) {
            XLog.e("推送异常", t);
            return new Result(false, -1, t.getClass().getSimpleName() + ": " + t.getMessage());
        } finally {
            if (conn != null) {
                try {
                    conn.disconnect();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    /* ---------------- 内部工具 ---------------- */

    static String normalizeWebhook(String webhook) {
        String b = webhook == null ? "" : webhook.trim();
        if (b.isEmpty()) {
            return "";
        }
        if (!b.startsWith("http://") && !b.startsWith("https://")) {
            b = "https://" + b;
        }
        while (b.endsWith("/")) {
            b = b.substring(0, b.length() - 1);
        }
        return b;
    }

    static boolean isWeComWebhook(String webhook) {
        try {
            URL url = new URL(webhook);
            return "qyapi.weixin.qq.com".equalsIgnoreCase(url.getHost())
                    && "/cgi-bin/webhook/send".equals(url.getPath());
        } catch (Exception e) {
            return false;
        }
    }

    static String buildJson(String title, String body) {
        return "{\"title\":\"" + escape(title) + "\",\"body\":\"" + escape(body) + "\"}";
    }

    static String buildWeComJson(String title, String body) {
        String content = title == null || title.isEmpty() ? body : title + "\n" + body;
        return "{\"msgtype\":\"text\",\"text\":{\"content\":\"" + escape(content) + "\"}}";
    }

    static String escape(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(s.length() + 32);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.toString();
    }

    static String readAll(InputStream is) {
        if (is == null) {
            return "";
        }
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[2048];
            int n;
            while ((n = is.read(buf)) > 0) {
                bos.write(buf, 0, n);
            }
            return new String(bos.toByteArray(), "UTF-8");
        } catch (Throwable t) {
            return "";
        } finally {
            try {
                is.close();
            } catch (Throwable ignored) {
            }
        }
    }

    static String trim(String s, int max) {
        if (s == null) {
            return "";
        }
        s = s.replace('\n', ' ').replace('\r', ' ').trim();
        return s.length() <= max ? s : s.substring(0, max) + "…";
    }
}
