package com.example.helloworld.api;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * 义卖后台 API 客户端。
 * 默认地址 https://yimai.aicoat.top，可在设置页修改。
 * 契约与 functions/api/[[path]].js 完全一致。
 */
public class ApiClient {

    public static final String DEFAULT_BASE_URL = "https://yimai.aicoat.top";

    private static final String PREFS = "aile_prefs";
    private static final String KEY_BASE_URL = "base_url";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_USER_ID = "user_id";
    private static final MediaType JSON_MT = MediaType.parse("application/json; charset=utf-8");

    private final Context ctx;
    private final OkHttpClient http;

    public ApiClient(Context ctx) {
        this.ctx = ctx.getApplicationContext();
        this.http = new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .build();
    }

    // ---------- 配置 / 登录态 ----------

    private SharedPreferences prefs() {
        return ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public String getBaseUrl() {
        String u = prefs().getString(KEY_BASE_URL, "");
        return (u == null || u.trim().isEmpty()) ? DEFAULT_BASE_URL : trimSlash(u.trim());
    }

    public void setBaseUrl(String url) {
        prefs().edit().putString(KEY_BASE_URL, trimSlash(url == null ? "" : url.trim())).apply();
    }

    public String getUsername() {
        return prefs().getString(KEY_USERNAME, "");
    }

    public int getUserId() {
        return prefs().int(KEY_USER_ID, 0);
    }

    public boolean isLoggedIn() {
        int id = getUserId();
        String name = getUsername();
        return id > 0 && name != null && !name.isEmpty();
    }

    public void saveUser(String username, int userId) {
        prefs().edit()
                .putString(KEY_USERNAME, username)
                .putInt(KEY_USER_ID, userId)
                .apply();
    }

    public void logout() {
        prefs().edit().remove(KEY_USERNAME).remove(KEY_USER_ID).apply();
    }

    private static String trimSlash(String s) {
        while (s.endsWith("/")) s = s.substring(0, s.length() - 1);
        return s;
    }

    /** 后端用 encodeURIComponent(username) 作为 Authorization 值 */
    private String authHeader() {
        try {
            return URLEncoder.encode(getUsername(), StandardCharsets.UTF_8.name()).replace("+", "%20");
        } catch (Exception e) {
            return getUsername();
        }
    }

    // ---------- 底层请求 ----------

    private static class Result {
        int code;
        String body;
        Result(int code, String body) { this.code = code; this.body = body; }
    }

    private Result request(Request req) throws ApiException {
        try (Response resp = http.newCall(req).execute()) {
            ResponseBody rb = resp.body();
            String body = rb == null ? "" : rb.string();
            return new Result(resp.code(), body);
        } catch (IOException e) {
            throw new ApiException("网络连接失败：" + e.getMessage());
        }
    }

    private JSONObject parseJson(Result r) throws ApiException {
        JSONObject obj;
        try {
            obj = new JSONObject(r.body);
        } catch (Exception e) {
            throw new ApiException("服务器返回异常(" + r.code + ")：" + safe(r.body));
        }
        if (r.code < 200 || r.code >= 300) {
            String err = obj.optString("error", "请求失败(" + r.code + ")");
            throw new ApiException(err);
        }
        return obj;
    }

    private static String safe(String s) {
        return s == null ? "" : (s.length() > 120 ? s.substring(0, 120) : s);
    }

    private Request.Builder auth(Request.Builder b) {
        return b.header("Authorization", authHeader());
    }

    // ---------- 业务接口 ----------

    /** 登录：返回 {username, userId} */
    public void login(String username, String password) throws ApiException {
        JSONObject payload = new JSONObject();
        try {
            payload.put("username", username);
            payload.put("password", password);
        } catch (Exception ignored) {}
        RequestBody body = RequestBody.create(payload.toString(), JSON_MT);
        Request req = new Request.Builder()
                .url(getBaseUrl() + "/api/login")
                .post(body).build();
        JSONObject obj = parseJson(request(req));
        saveUser(obj.optString("username", username), obj.optInt("userId", 0));
    }

    /** 注册：返回 {username, userId} */
    public void register(String username, String password) throws ApiException {
        JSONObject payload = new JSONObject();
        try {
            payload.put("username", username);
            payload.put("password", password);
        } catch (Exception ignored) {}
        RequestBody body = RequestBody.create(payload.toString(), JSON_MT);
        Request req = new Request.Builder()
                .url(getBaseUrl() + "/api/register")
                .post(body).build();
        JSONObject obj = parseJson(request(req));
        saveUser(obj.optString("username", username), obj.optInt("userId", 0));
    }

    /** 上传图片到 COS（经后端签名），返回 imageUrl */
    public String uploadImage(Context c, Uri uri) throws ApiException {
        byte[] bytes;
        String mime;
        String name;
        try (InputStream in = c.getContentResolver().openInputStream(uri)) {
            if (in == null) throw new ApiException("无法读取图片");
            bytes = readAll(in);
        } catch (IOException e) {
            throw new ApiException("读取图片失败：" + e.getMessage());
        }
        if (bytes.length > 5 * 1024 * 1024) throw new ApiException("图片大小不能超过5MB");
        mime = c.getContentResolver().getType(uri);
        if (mime == null || !mime.startsWith("image/")) mime = "image/jpeg";
        name = "photo_" + System.currentTimeMillis() + ".jpg";

        RequestBody fileBody = RequestBody.create(bytes, MediaType.parse(mime));
        MultipartBody mp = new MultipartBody.Builder().setType(MultipartBody.FORM)
                .addFormDataPart("image", name, fileBody)
                .build();
        Request req = auth(new Request.Builder()
                .url(getBaseUrl() + "/api/upload-image")
                .post(mp)).build();
        JSONObject obj = parseJson(request(req));
        String url = obj.optString("imageUrl", "");
        if (url.isEmpty()) throw new ApiException("未获取到图片地址");
        return url;
    }

    /** 添加销售记录 */
    public void addSale(String itemName, int quantity, double price, String buyerName, String imageUrl) throws ApiException {
        JSONObject payload = new JSONObject();
        try {
            payload.put("itemName", itemName);
            payload.put("quantity", quantity);
            payload.put("price", price);
            payload.put("buyerName", buyerName == null ? "" : buyerName);
            if (imageUrl != null && !imageUrl.isEmpty()) payload.put("imageUrl", imageUrl);
        } catch (Exception ignored) {}
        RequestBody body = RequestBody.create(payload.toString(), JSON_MT);
        Request req = auth(new Request.Builder()
                .url(getBaseUrl() + "/api/sales")
                .post(body)).build();
        parseJson(request(req));
    }

    /** 我的销售记录 + 个人统计 */
    public JSONObject getMySales() throws ApiException {
        Request req = auth(new Request.Builder().url(getBaseUrl() + "/api/mysales").get()).build();
        return parseJson(request(req));
    }

    /** 删除销售记录 */
    public void deleteSale(int id) throws ApiException {
        Request req = auth(new Request.Builder()
                .url(getBaseUrl() + "/api/sales/" + id)
                .delete()).build();
        parseJson(request(req));
    }

    /** 全局统计（总体 / 今日 / 分类 / 热门） */
    public JSONObject getStats() throws ApiException {
        Request req = auth(new Request.Builder().url(getBaseUrl() + "/api/stats").get()).build();
        return parseJson(request(req));
    }

    // ---------- 工具 ----------

    public static JSONArray array(JSONObject obj, String key) {
        if (obj == null) return new JSONArray();
        JSONArray a = obj.optJSONArray(key);
        return a == null ? new JSONArray() : a;
    }

    public static JSONObject object(JSONObject obj, String key) {
        if (obj == null) return new JSONObject();
        JSONObject o = obj.optJSONObject(key);
        return o == null ? new JSONObject() : o;
    }

    private static byte[] readAll(InputStream in) throws IOException {
        java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) != -1) bos.write(buf, 0, n);
        return bos.toByteArray();
    }

    public static class ApiException extends Exception {
        public ApiException(String msg) { super(msg); }
    }
}
