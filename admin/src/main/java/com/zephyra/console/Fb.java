package com.zephyra.console;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONObject;
import org.json.JSONTokener;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.security.MessageDigest;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Firebase REST client (Auth + Realtime Database) built on HttpURLConnection. */
final class Fb {
    interface Fn<T> { T run() throws Exception; }

    interface Cb<T> {
        void ok(T v);
        void err(String m);
    }

    interface Pg { void on(long done, long total); }

    static class FbErr extends Exception {
        final int code;

        FbErr(int code, String m) {
            super(m);
            this.code = code;
        }
    }

    static final ExecutorService EX = Executors.newFixedThreadPool(3);
    static final Handler H = new Handler(Looper.getMainLooper());

    static <T> void async(final Fn<T> f, final Cb<T> cb) {
        EX.execute(() -> {
            try {
                final T r = f.run();
                H.post(() -> cb.ok(r));
            } catch (final Throwable e) {
                final String m = msg(e);
                H.post(() -> cb.err(m));
            }
        });
    }

    static String msg(Throwable e) {
        if (e instanceof FbErr) return e.getMessage();
        if (e instanceof java.net.UnknownHostException || e instanceof java.net.ConnectException)
            return "No internet connection";
        if (e instanceof java.net.SocketTimeoutException) return "Connection timed out";
        String m = e.getMessage();
        return m == null ? e.getClass().getSimpleName() : m;
    }

    // ------------------------------------------------------------------ http
    static String readAll(InputStream in) throws Exception {
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        byte[] b = new byte[4096];
        int n;
        while ((n = in.read(b)) > 0) bo.write(b, 0, n);
        return bo.toString("UTF-8");
    }

    static String http(String method, String url, String body, String ctype) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        try {
            c.setConnectTimeout(15000);
            c.setReadTimeout(25000);
            c.setRequestMethod(method);
            c.setRequestProperty("Accept", "application/json");
            if (body != null) {
                byte[] b = body.getBytes("UTF-8");
                c.setDoOutput(true);
                c.setRequestProperty("Content-Type", ctype);
                c.setFixedLengthStreamingMode(b.length);
                OutputStream o = c.getOutputStream();
                o.write(b);
                o.close();
            }
            int code = c.getResponseCode();
            InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
            String s = in == null ? "" : readAll(in);
            if (code >= 400) throw new FbErr(code, friendly(s, code));
            return s;
        } finally {
            c.disconnect();
        }
    }

    static String friendly(String s, int code) {
        String m = "";
        try {
            JSONObject j = new JSONObject(s);
            Object e = j.opt("error");
            if (e instanceof JSONObject) m = ((JSONObject) e).optString("message", "");
            else if (e != null) m = String.valueOf(e);
        } catch (Exception ignored) {
        }
        String u = m.toUpperCase();
        if (u.contains("INVALID_LOGIN_CREDENTIALS") || u.contains("EMAIL_NOT_FOUND") || u.contains("INVALID_PASSWORD"))
            return "Wrong e-mail or password";
        if (u.contains("EMAIL_EXISTS")) return "This account already exists. Sign in instead";
        if (u.contains("OPERATION_NOT_ALLOWED")) return "Enable Email/Password in Firebase > Authentication";
        if (u.contains("WEAK_PASSWORD")) return "Password needs at least 6 characters";
        if (u.contains("INVALID_EMAIL")) return "That e-mail looks wrong";
        if (u.contains("API KEY") || u.contains("API_KEY")) return "The Web API key is wrong";
        if (u.contains("TOO_MANY_ATTEMPTS")) return "Too many attempts. Try again later";
        if (u.contains("TOKEN_EXPIRED") || u.contains("USER_DISABLED") || u.contains("USER_NOT_FOUND"))
            return "Session expired. Sign in again";
        if (m.toLowerCase().contains("permission denied"))
            return "Permission denied. Paste the security rules (Guide > Step 2)";
        if (code == 404) return "Database not found. Check the database URL";
        if (m.length() > 0) return m;
        return "Server error " + code;
    }

    // ------------------------------------------------------------------ auth
    static void signIn(String email, String pass, boolean create) throws Exception {
        JSONObject j = new JSONObject();
        j.put("email", email);
        j.put("password", pass);
        j.put("returnSecureToken", true);
        String ep = create ? "signUp" : "signInWithPassword";
        String r = http("POST", "https://identitytoolkit.googleapis.com/v1/accounts:" + ep + "?key=" + St.apiKey,
                j.toString(), "application/json");
        JSONObject o = new JSONObject(r);
        St.idToken = o.getString("idToken");
        St.refresh = o.getString("refreshToken");
        St.uid = o.optString("localId", St.uid);
        St.email = email.toLowerCase();
        St.exp = System.currentTimeMillis() + (long) (Double.parseDouble(o.optString("expiresIn", "3600")) * 1000) - 60000;
        St.save();
    }

    static synchronized void ensure() throws Exception {
        if (St.refresh.length() == 0) throw new FbErr(401, "Session expired. Sign in again");
        if (St.idToken.length() > 0 && System.currentTimeMillis() < St.exp) return;
        String body = "grant_type=refresh_token&refresh_token=" + URLEncoder.encode(St.refresh, "UTF-8");
        String r = http("POST", "https://securetoken.googleapis.com/v1/token?key=" + St.apiKey, body,
                "application/x-www-form-urlencoded");
        JSONObject o = new JSONObject(r);
        St.idToken = o.getString("id_token");
        St.refresh = o.optString("refresh_token", St.refresh);
        St.uid = o.optString("user_id", St.uid);
        St.exp = System.currentTimeMillis() + (long) (Double.parseDouble(o.optString("expires_in", "3600")) * 1000) - 60000;
        St.save();
    }

    // ------------------------------------------------------------------ database
    static String dbu(String path) throws Exception {
        return St.dbUrl + "/" + path + ".json?auth=" + URLEncoder.encode(St.idToken, "UTF-8");
    }

    static Object get(String path) throws Exception {
        ensure();
        String s = http("GET", dbu(path), null, null).trim();
        if (s.length() == 0 || s.equals("null")) return null;
        return new JSONTokener(s).nextValue();
    }

    static void put(String path, Object v) throws Exception {
        ensure();
        String body = v instanceof String ? JSONObject.quote((String) v) : String.valueOf(v);
        http("PUT", dbu(path), body, "application/json");
    }

    static void del(String path) throws Exception {
        ensure();
        http("DELETE", dbu(path), null, null);
    }

    // ------------------------------------------------------------------ link check
    static long clen(HttpURLConnection c) {
        try {
            String s = c.getHeaderField("Content-Length");
            return s == null ? -1 : Long.parseLong(s.trim());
        } catch (Exception e) {
            return -1;
        }
    }

    static String hex(byte[] b) {
        StringBuilder sb = new StringBuilder();
        for (byte x : b) sb.append(String.format("%02x", x));
        return sb.toString();
    }

    /**
     * Opens the APK link, follows redirects, checks that it is really a zip/APK file and
     * (when full = true) streams it to calculate the SHA-256. Returns {sha256, size}.
     */
    static String[] probe(String url, boolean full, Pg pg) throws Exception {
        String cur = url;
        for (int i = 0; i < 8; i++) {
            HttpURLConnection c = (HttpURLConnection) new URL(cur).openConnection();
            c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(15000);
            c.setReadTimeout(30000);
            c.setRequestProperty("User-Agent", "ZephyraConsole/1.0");
            int code = c.getResponseCode();
            if (code >= 300 && code < 400) {
                String loc = c.getHeaderField("Location");
                c.disconnect();
                if (loc == null) throw new FbErr(code, "The link redirects to nowhere");
                cur = new URL(new URL(cur), loc).toString();
                if (!cur.startsWith("https://")) throw new FbErr(code, "The link redirects to a non-https address");
                continue;
            }
            if (code != 200) {
                c.disconnect();
                throw new FbErr(code, "The link answered HTTP " + code);
            }
            String ct = c.getContentType();
            if (ct != null && ct.toLowerCase().contains("text/html")) {
                c.disconnect();
                throw new FbErr(0, "That link is a web page, not a direct .apk download");
            }
            long total = clen(c);
            InputStream in = c.getInputStream();
            try {
                MessageDigest md = MessageDigest.getInstance("SHA-256");
                byte[] b = new byte[32768];
                int n;
                long done = 0, last = 0;
                boolean first = true;
                while ((n = in.read(b)) > 0) {
                    if (first) {
                        first = false;
                        if (n < 4 || b[0] != 'P' || b[1] != 'K')
                            throw new FbErr(0, "That file is not an APK. Use a direct download link");
                        if (!full) return new String[]{"", String.valueOf(Math.max(total, 0))};
                    }
                    md.update(b, 0, n);
                    done += n;
                    long now = System.nanoTime();
                    if (now - last > 80000000L) {
                        last = now;
                        pg.on(done, total);
                    }
                }
                if (first) throw new FbErr(0, "The link returned an empty file");
                pg.on(done, done);
                return new String[]{hex(md.digest()), String.valueOf(done)};
            } finally {
                try { in.close(); } catch (Exception ignored) { }
                c.disconnect();
            }
        }
        throw new FbErr(0, "Too many redirects");
    }
}
