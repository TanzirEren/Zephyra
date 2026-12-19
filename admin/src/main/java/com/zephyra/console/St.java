package com.zephyra.console;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** App-wide state: saved settings, login tokens and cached database snapshots. */
final class St {
    static SharedPreferences sp;
    static String dbUrl = "", apiKey = "", email = "", uid = "", idToken = "", refresh = "";
    static long exp = 0;
    static JSONObject apps = new JSONObject();
    static JSONObject reports = new JSONObject();

    static void load(Context c) {
        sp = c.getSharedPreferences("zph", Context.MODE_PRIVATE);
        dbUrl = sp.getString("db", "");
        apiKey = sp.getString("api", "");
        email = sp.getString("email", "");
        uid = sp.getString("uid", "");
        refresh = sp.getString("refresh", "");
        idToken = sp.getString("id", "");
        exp = sp.getLong("exp", 0);
    }

    static void save() {
        sp.edit().putString("db", dbUrl).putString("api", apiKey).putString("email", email).putString("uid", uid)
                .putString("refresh", refresh).putString("id", idToken).putLong("exp", exp).apply();
    }

    static boolean hasSetup() { return dbUrl.length() > 0 && apiKey.length() > 0; }

    static boolean loggedIn() { return refresh.length() > 0; }

    static void logout() {
        idToken = "";
        refresh = "";
        exp = 0;
        apps = new JSONObject();
        reports = new JSONObject();
        save();
    }

    static void resetAll() {
        logout();
        dbUrl = "";
        apiKey = "";
        email = "";
        uid = "";
        save();
    }

    static String host() {
        try {
            return new java.net.URL(dbUrl).getHost();
        } catch (Exception e) {
            return dbUrl;
        }
    }

    static String normDb(String s) {
        s = s.trim();
        while (s.endsWith("/")) s = s.substring(0, s.length() - 1);
        if (s.startsWith("http://")) s = "https://" + s.substring(7);
        if (!s.startsWith("https://")) s = "https://" + s;
        return s;
    }

    static String name() {
        int i = email.indexOf('@');
        String n = i > 0 ? email.substring(0, i) : "Admin";
        if (n.length() == 0) n = "Admin";
        return Character.toUpperCase(n.charAt(0)) + n.substring(1);
    }

    static String initial() { return name().substring(0, 1); }

    // ---- send log (used for the week strip on Home)
    static List<Long> sends() {
        List<Long> out = new ArrayList<>();
        String s = sp.getString("log", "");
        if (s.length() > 0) {
            for (String p : s.split(",")) {
                try {
                    out.add(Long.parseLong(p));
                } catch (Exception ignored) {
                }
            }
        }
        return out;
    }

    static void addSend(long t) {
        List<Long> l = sends();
        l.add(t);
        while (l.size() > 60) l.remove(0);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < l.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(l.get(i));
        }
        sp.edit().putString("log", sb.toString()).apply();
    }

    /** Firebase security rules, with the admin's own e-mail filled in. */
    static String rules() {
        String e = (email.length() > 0 ? email : "you@example.com").toLowerCase();
        String a = "auth != null && auth.token.email == '" + e + "'";
        return "{\n"
                + "  \"rules\": {\n"
                + "    \".read\": false,\n"
                + "    \".write\": false,\n"
                + "    \"apps\": {\n"
                + "      \".read\": \"" + a + "\",\n"
                + "      \".write\": \"" + a + "\"\n"
                + "    },\n"
                + "    \"agents\": {\n"
                + "      \"$key\": {\n"
                + "        \".read\": true,\n"
                + "        \".write\": \"" + a + "\"\n"
                + "      }\n"
                + "    },\n"
                + "    \"reports\": {\n"
                + "      \".read\": \"" + a + "\",\n"
                + "      \"$key\": {\n"
                + "        \"$dev\": {\n"
                + "          \".write\": true,\n"
                + "          \".validate\": \"newData.hasChildren(['s','t'])\",\n"
                + "          \"m\": { \".validate\": \"newData.isString() && newData.val().length < 80\" },\n"
                + "          \"v\": { \".validate\": \"newData.isString() && newData.val().length < 40\" },\n"
                + "          \"s\": { \".validate\": \"newData.isString() && newData.val().length < 200\" },\n"
                + "          \"t\": { \".validate\": \"newData.isNumber()\" },\n"
                + "          \"$other\": { \".validate\": false }\n"
                + "        }\n"
                + "      }\n"
                + "    }\n"
                + "  }\n"
                + "}";
    }
}
