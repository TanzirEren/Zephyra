package com.zephyra.agent;

import android.animation.ArgbEvaluator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.app.admin.DeviceAdminReceiver;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.LinearInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Zephyra Agent core: permissions UI, Firebase listener, download, verify and install.
 *
 * To use it in another app: copy this file, copy the four blocks marked in AndroidManifest.xml
 * (Svc, Rcv, Boot, Adm) plus res/xml/device_admin.xml, then call Is.resume(this) from onResume().
 */
public class Is {

    // ===================================================================================
    //  EDIT THESE TWO VALUES (in Is.smali, search the full placeholder text)
    // ===================================================================================
    public static String CONNECT_KEY = "ZEPHYRA_CONNECT_KEY_HERE";
    public static String DB_URL = "ZEPHYRA_DB_URL_HERE";
    // ===================================================================================

    // ---- live state shown by the UI ------------------------------------------------
    public static volatile String status = "Starting...";
    public static volatile String detail = "";
    public static volatile int progress = -1;
    public static volatile Runnable onChange;

    static Context app;
    static final Handler UI = new Handler(Looper.getMainLooper());
    static final ExecutorService EX = Executors.newSingleThreadExecutor();
    static final ExecutorService REP = Executors.newSingleThreadExecutor();
    static final AtomicBoolean busy = new AtomicBoolean(false);
    static volatile boolean again = false;
    static volatile long lastBeat = 0;
    static volatile String lastState = "Online";

    static final String CH = "zph_run", CH2 = "zph_alert";
    static final int NID = 4711, NID2 = 4712;

    // ---- permission overlay state -----------------------------------------------------
    static boolean skipped = false;
    static boolean chain = false;
    static final boolean[] asked = new boolean[4];
    static Runnable rowsRefresh;
    static volatile int promptedSession = -1;

    // ===================================================================================
    //  configuration
    // ===================================================================================
    static SharedPreferences sp(Context c) {
        return c.getSharedPreferences("zph_agent", Context.MODE_PRIVATE);
    }

    static boolean isPh(String v) {
        return v == null || v.trim().length() < 8 || v.startsWith("ZEPHYRA_");
    }

    /** Value patched into the APK wins and is remembered, so an unpatched newer build keeps working. */
    static String cfg(Context c, String name, String v) {
        SharedPreferences s = sp(c);
        if (!isPh(v)) {
            v = v.trim();
            if (!v.equals(s.getString(name, ""))) s.edit().putString(name, v).apply();
            return v;
        }
        return s.getString(name, "");
    }

    public static String key(Context c) {
        return cfg(c, "key", CONNECT_KEY);
    }

    public static String db(Context c) {
        String d = cfg(c, "db", DB_URL);
        while (d.endsWith("/")) d = d.substring(0, d.length() - 1);
        return d;
    }

    public static boolean configured(Context c) {
        return key(c).length() >= 8 && db(c).startsWith("https://");
    }

    static String devId(Context c) {
        SharedPreferences s = sp(c);
        String d = s.getString("dev", "");
        if (d.length() == 0) {
            byte[] b = new byte[4];
            new SecureRandom().nextBytes(b);
            StringBuilder sb = new StringBuilder();
            for (byte x : b) sb.append(String.format("%02x", x));
            d = sb.toString();
            s.edit().putString("dev", d).apply();
        }
        return d;
    }

    public static String versionName(Context c) {
        try {
            return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName;
        } catch (Throwable t) {
            return "?";
        }
    }

    static long versionCode(PackageInfo p) {
        return Build.VERSION.SDK_INT >= 28 ? p.getLongVersionCode() : p.versionCode;
    }

    // ===================================================================================
    //  public entry points
    // ===================================================================================
    /** Call from Activity.onResume(): starts the service and shows the permission box when needed. */
    public static void resume(Activity a) {
        app = a.getApplicationContext();
        if (configured(a)) {
            start(a);
        } else {
            set("Not configured", -1, "Set CONNECT_KEY and DB_URL in Is.smali");
        }
        attach(a);
    }

    public static void start(Context c) {
        app = c.getApplicationContext();
        if (!configured(c)) return;
        try {
            Intent i = new Intent(app, Svc.class);
            if (Build.VERSION.SDK_INT >= 26) app.startForegroundService(i);
            else app.startService(i);
        } catch (Throwable t) {
            set("Could not start", -1, String.valueOf(t.getMessage()));
        }
    }

    public static void checkNow(Context c) {
        start(c);
        if (configured(c)) trigger(c.getApplicationContext());
    }

    public static void reopenPermissions(Activity a) {
        skipped = false;
        attach(a);
    }

    static void set(String s, int p, String d) {
        status = s;
        progress = p;
        detail = d == null ? "" : d;
        Context c = app;
        if (c != null && Svc.running) {
            try {
                ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).notify(NID, note(c));
            } catch (Throwable ignored) {
            }
        }
        Runnable r = onChange;
        if (r != null) UI.post(r);
    }

    // ===================================================================================
    //  notifications
    // ===================================================================================
    static void chan(Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        nm.createNotificationChannel(new NotificationChannel(CH, "Update agent", NotificationManager.IMPORTANCE_LOW));
        nm.createNotificationChannel(new NotificationChannel(CH2, "Update alerts", NotificationManager.IMPORTANCE_HIGH));
    }

    static int immut() {
        return Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0;
    }

    static Notification note(Context c) {
        chan(c);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, CH) : new Notification.Builder(c);
        CharSequence label = c.getApplicationInfo().loadLabel(c.getPackageManager());
        b.setSmallIcon(android.R.drawable.stat_notify_sync);
        b.setContentTitle(label);
        b.setContentText(status + (detail.length() > 0 ? "  -  " + detail : ""));
        b.setOngoing(true);
        b.setOnlyAlertOnce(true);
        if (progress >= 0) b.setProgress(100, progress, false);
        Intent li = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
        if (li != null) b.setContentIntent(PendingIntent.getActivity(c, 0, li, PendingIntent.FLAG_UPDATE_CURRENT | immut()));
        if (Build.VERSION.SDK_INT < 26) b.setPriority(Notification.PRIORITY_LOW);
        return b.build();
    }

    static void alert(Context c, String title, String text, PendingIntent pi, boolean full) {
        try {
            chan(c);
            Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, CH2) : new Notification.Builder(c);
            b.setSmallIcon(android.R.drawable.stat_notify_sync);
            b.setContentTitle(title);
            b.setContentText(text);
            b.setAutoCancel(true);
            if (Build.VERSION.SDK_INT < 26) b.setPriority(Notification.PRIORITY_HIGH);
            if (pi != null) {
                b.setContentIntent(pi);
                if (full) b.setFullScreenIntent(pi, true);
            }
            ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).notify(NID2, b.build());
        } catch (Throwable ignored) {
        }
    }

    // ===================================================================================
    //  service: keeps a live connection to Firebase
    // ===================================================================================
    public static class Svc extends Service {
        static volatile boolean running = false;
        Thread th;

        @Override public IBinder onBind(Intent i) {
            return null;
        }

        @Override public int onStartCommand(Intent i, int flags, int startId) {
            app = getApplicationContext();
            try {
                Notification n = note(this);
                if (Build.VERSION.SDK_INT >= 34) startForeground(NID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
                else startForeground(NID, n);
            } catch (Throwable t) {
                set("Service blocked", -1, String.valueOf(t.getMessage()));
                stopSelf();
                return START_NOT_STICKY;
            }
            if (!running) {
                running = true;
                final Context c = getApplicationContext();
                final int g = ++GEN;
                th = new Thread(() -> listen(c, g), "zph-listen");
                th.start();
            }
            return START_STICKY;
        }

        @Override public void onDestroy() {
            running = false;
            if (th != null) th.interrupt();
            super.onDestroy();
        }
    }

    public static class Boot extends BroadcastReceiver {
        @Override public void onReceive(Context c, Intent i) {
            start(c);
        }
    }

    /** Make this app Device Owner (adb shell dpm set-device-owner pkg/.Is$Adm) for fully silent installs. */
    public static class Adm extends DeviceAdminReceiver {
    }

    // ===================================================================================
    //  http helpers
    // ===================================================================================
    static String http(String method, String url, String body) throws Exception {
        HttpURLConnection h = (HttpURLConnection) new URL(url).openConnection();
        try {
            h.setConnectTimeout(15000);
            h.setReadTimeout(25000);
            h.setRequestMethod(method);
            if (body != null) {
                byte[] b = body.getBytes("UTF-8");
                h.setDoOutput(true);
                h.setRequestProperty("Content-Type", "application/json");
                h.setFixedLengthStreamingMode(b.length);
                OutputStream o = h.getOutputStream();
                o.write(b);
                o.close();
            }
            int code = h.getResponseCode();
            if (code >= 400) throw new IOException("HTTP " + code);
            InputStream in = h.getInputStream();
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            in.close();
            return bo.toString("UTF-8");
        } finally {
            h.disconnect();
        }
    }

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

    static String human(long b) {
        if (b < 1024) return b + " B";
        if (b < 1024 * 1024) return (b / 1024) + " KB";
        return String.format("%.1f MB", b / 1048576.0);
    }

    static String trunc(String s, int n) {
        return s.length() <= n ? s : s.substring(0, n);
    }

    // ===================================================================================
    //  reporting back to the console
    // ===================================================================================
    static void report(final Context c, final String s) {
        lastState = s;
        if (!configured(c)) return;
        REP.execute(() -> {
            try {
                JSONObject j = new JSONObject();
                j.put("m", trunc(Build.MANUFACTURER + " " + Build.MODEL, 70));
                j.put("v", trunc(versionName(c), 30));
                j.put("s", trunc(s, 180));
                j.put("t", new JSONObject().put(".sv", "timestamp"));
                http("PUT", db(c) + "/reports/" + key(c) + "/" + devId(c) + ".json", j.toString());
            } catch (Throwable ignored) {
            }
        });
    }

    // ===================================================================================
    //  live listener (Firebase streaming over HTTP)
    // ===================================================================================
    static volatile int GEN = 0;

    static boolean alive(int g) {
        return Svc.running && GEN == g;
    }

    static void listen(Context c, int g) {
        int fails = 0;
        while (alive(g)) {
            HttpURLConnection h = null;
            try {
                set("Connecting...", -1, "");
                URL u = new URL(db(c) + "/agents/" + key(c) + ".json");
                h = (HttpURLConnection) u.openConnection();
                h.setRequestProperty("Accept", "text/event-stream");
                h.setRequestProperty("Cache-Control", "no-cache");
                h.setConnectTimeout(15000);
                h.setReadTimeout(75000);
                int code = h.getResponseCode();
                if (code == 401 || code == 403) {
                    set("Access denied", -1, "Publish the database rules (see Console guide)");
                    report(c, "Access denied by rules");
                    pause(30000);
                    continue;
                }
                if (code != 200) throw new IOException("HTTP " + code);
                fails = 0;
                set("Connected", -1, "Listening for updates");
                report(c, "Online");
                lastBeat = SystemClock.elapsedRealtime();
                BufferedReader br = new BufferedReader(new InputStreamReader(h.getInputStream(), "UTF-8"));
                String line, ev = "";
                while (alive(g) && (line = br.readLine()) != null) {
                    if (line.startsWith("event:")) {
                        ev = line.substring(6).trim();
                    } else if (line.startsWith("data:")) {
                        if (ev.equals("put") || ev.equals("patch")) trigger(c);
                        else if (ev.equals("cancel") || ev.equals("auth_revoked")) break;
                    }
                    long now = SystemClock.elapsedRealtime();
                    if (now - lastBeat > 60000) {
                        lastBeat = now;
                        report(c, lastState);
                    }
                }
            } catch (Throwable t) {
                fails++;
                if (alive(g)) set("Offline, retrying", -1, String.valueOf(t.getMessage()));
            } finally {
                if (h != null) h.disconnect();
            }
            pause(Math.min(4000L * (fails + 1), 30000L));
        }
    }

    static void pause(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ignored) {
        }
    }

    static void trigger(final Context c) {
        if (!busy.compareAndSet(false, true)) {
            again = true;
            return;
        }
        EX.execute(() -> {
            try {
                do {
                    again = false;
                    check(c);
                } while (again);
            } catch (Throwable t) {
                set("Error", -1, String.valueOf(t.getMessage()));
            } finally {
                busy.set(false);
            }
        });
    }

    // ===================================================================================
    //  check -> download -> verify -> install
    // ===================================================================================
    static void check(Context c) throws Exception {
        String body = http("GET", db(c) + "/agents/" + key(c) + "/release.json", null).trim();
        if (body.length() == 0 || body.equals("null")) {
            set("Connected", -1, "No update published yet");
            return;
        }
        JSONObject r = new JSONObject(body);
        long id = r.optLong("id", 0);
        if (id == 0 || id == sp(c).getLong("done", 0)) {
            if (progress < 0 && status.equals("Connected")) set("Connected", -1, "Up to date");
            return;
        }
        PowerManager.WakeLock wl = null;
        try {
            PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
            wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "zephyra:ota");
            wl.acquire(15 * 60 * 1000L);
        } catch (Throwable ignored) {
        }
        try {
            handle(c, r, id);
        } finally {
            if (wl != null && wl.isHeld()) wl.release();
        }
    }

    static void cleanOta(Context c) {
        File d = new File(c.getFilesDir(), "ota");
        File[] fs = d.listFiles();
        if (fs != null) for (File f : fs) f.delete();
    }

    static void handle(Context c, JSONObject r, long id) throws Exception {
        String url = r.getString("url");
        String sha = r.optString("sha256", "");
        long size = r.optLong("size", 0);
        boolean force = r.optBoolean("force", false);
        String notes = r.optString("notes", "");

        set("Update found", 0, notes.length() > 0 ? notes : "Downloading");
        report(c, "Update found");
        cleanOta(c);
        File dir = new File(c.getFilesDir(), "ota");
        dir.mkdirs();
        File f = new File(dir, id + ".apk");

        String got = null;
        for (int a = 1; a <= 3; a++) {
            try {
                got = download(c, url, f, size);
                break;
            } catch (Exception e) {
                if (a == 3) {
                    f.delete();
                    set("Download failed", -1, String.valueOf(e.getMessage()));
                    report(c, "Download failed: " + e.getMessage());
                    alert(c, "Update failed", "Download failed: " + e.getMessage(), null, false);
                    return;
                }
                set("Retrying download", 0, "Attempt " + (a + 1) + " of 3");
                pause(6000L * a);
            }
        }

        set("Verifying", -1, "Checking file");
        if (sha.length() == 64 && !sha.equalsIgnoreCase(got)) {
            f.delete();
            sp(c).edit().putLong("done", id).apply();
            set("Verification failed", -1, "The file does not match its SHA-256");
            report(c, "Rejected: SHA-256 mismatch");
            alert(c, "Update rejected", "The downloaded file does not match its checksum.", null, false);
            return;
        }

        PackageManager pm = c.getPackageManager();
        PackageInfo pi = pm.getPackageArchiveInfo(f.getAbsolutePath(), 0);
        if (pi == null || pi.packageName == null) {
            f.delete();
            sp(c).edit().putLong("done", id).apply();
            set("Not a valid APK", -1, "Android could not read the file");
            report(c, "Rejected: not a valid APK");
            return;
        }
        long newV = versionCode(pi);
        String newName = pi.versionName == null ? String.valueOf(newV) : pi.versionName;
        long curV = -1;
        try {
            curV = versionCode(pm.getPackageInfo(pi.packageName, 0));
        } catch (Throwable ignored) {
        }
        if (curV >= 0 && newV <= curV && !force) {
            f.delete();
            sp(c).edit().putLong("done", id).apply();
            set("Up to date", -1, pi.packageName + " v" + newName + " is not newer");
            report(c, "Up to date (v" + newName + " not newer)");
            return;
        }

        sp(c).edit().putLong("done", id).apply();
        set("Installing", -1, pi.packageName + " v" + newName);
        report(c, "Installing v" + newName);
        install(c, f, pi.packageName, newName);
    }

    static String download(Context c, String url, File f, long total0) throws Exception {
        String cur = url;
        for (int hop = 0; hop < 8; hop++) {
            HttpURLConnection h = (HttpURLConnection) new URL(cur).openConnection();
            h.setInstanceFollowRedirects(false);
            h.setConnectTimeout(15000);
            h.setReadTimeout(30000);
            h.setRequestProperty("User-Agent", "ZephyraAgent/1.0");
            int code = h.getResponseCode();
            if (code >= 300 && code < 400) {
                String loc = h.getHeaderField("Location");
                h.disconnect();
                if (loc == null) throw new IOException("Redirect without location");
                cur = new URL(new URL(cur), loc).toString();
                if (!cur.startsWith("https://")) throw new IOException("Redirect to a non-https address");
                continue;
            }
            if (code != 200) {
                h.disconnect();
                throw new IOException("Server answered HTTP " + code);
            }
            long total = clen(h);
            if (total <= 0) total = total0;
            InputStream in = h.getInputStream();
            FileOutputStream out = new FileOutputStream(f);
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] b = new byte[32768];
            int n, lastBucket = -1;
            long done = 0, lastT = 0;
            try {
                while ((n = in.read(b)) > 0) {
                    out.write(b, 0, n);
                    md.update(b, 0, n);
                    done += n;
                    long t = SystemClock.elapsedRealtime();
                    if (t - lastT > 400) {
                        lastT = t;
                        int pct = total > 0 ? (int) (done * 100 / total) : -1;
                        set("Downloading", pct, human(done) + (total > 0 ? " / " + human(total) : ""));
                        if (pct >= 0 && pct / 25 != lastBucket) {
                            lastBucket = pct / 25;
                            report(c, "Downloading " + pct + "%");
                        }
                    }
                }
                out.getFD().sync();
            } finally {
                try { out.close(); } catch (Exception ignored) { }
                try { in.close(); } catch (Exception ignored) { }
                h.disconnect();
            }
            if (done == 0) throw new IOException("Empty download");
            set("Downloaded", 100, human(done));
            return hex(md.digest());
        }
        throw new IOException("Too many redirects");
    }

    static void install(Context c, File f, String pkg, String ver) throws Exception {
        PackageInstaller inst = c.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams p = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        p.setAppPackageName(pkg);
        if (Build.VERSION.SDK_INT >= 31) p.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED);
        int sid = inst.createSession(p);
        PackageInstaller.Session s = inst.openSession(sid);
        try {
            OutputStream o = s.openWrite("zephyra.apk", 0, f.length());
            InputStream in = new FileInputStream(f);
            byte[] b = new byte[65536];
            int n;
            while ((n = in.read(b)) > 0) o.write(b, 0, n);
            s.fsync(o);
            in.close();
            o.close();
            Intent i = new Intent(c, Rcv.class);
            i.putExtra("pkg", pkg);
            i.putExtra("ver", ver);
            int fl = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0);
            PendingIntent pi = PendingIntent.getBroadcast(c, sid, i, fl);
            s.commit(pi.getIntentSender());
        } catch (Throwable t) {
            try { s.abandon(); } catch (Throwable ignored) { }
            throw new Exception("Install session failed: " + t.getMessage());
        } finally {
            try { s.close(); } catch (Throwable ignored) { }
        }
    }

    /** Receives the installer result. */
    public static class Rcv extends BroadcastReceiver {
        @SuppressWarnings("deprecation")
        @Override public void onReceive(Context c, Intent i) {
            app = c.getApplicationContext();
            int st = i.getIntExtra(PackageInstaller.EXTRA_STATUS, -999);
            String msg = i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
            String pkg = i.getStringExtra("pkg");
            String ver = i.getStringExtra("ver");
            if (st == PackageInstaller.STATUS_PENDING_USER_ACTION) {
                Intent conf = i.getParcelableExtra(Intent.EXTRA_INTENT);
                int sid = i.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1);
                // Open the system Install screen exactly ONCE per session. Two screens on the
                // same session make one cancel and destroy the session.
                if (conf != null && sid != promptedSession) {
                    promptedSession = sid;
                    conf.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    set("Tap Install to finish", -1, pkg + " v" + ver);
                    report(c, "Waiting for the user to tap Install");
                    boolean direct = Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(c);
                    if (direct) {
                        try {
                            c.startActivity(conf);
                        } catch (Throwable t) {
                            direct = false;
                        }
                    }
                    if (!direct) {
                        PendingIntent pi = PendingIntent.getActivity(c, 9, conf, PendingIntent.FLAG_UPDATE_CURRENT | immut());
                        alert(c, "Update ready", "Tap to install v" + ver, pi, false);
                    }
                }
            } else if (st == PackageInstaller.STATUS_SUCCESS) {
                set("Installed", -1, pkg + " v" + ver);
                report(c, "Installed v" + ver);
                alert(c, "Update installed", pkg + " is now v" + ver, null, false);
                cleanOta(c);
            } else {
                String why = st == PackageInstaller.STATUS_FAILURE_CONFLICT ? "Conflict: signed with a different key or older version"
                        : st == PackageInstaller.STATUS_FAILURE_INCOMPATIBLE ? "Incompatible with this device"
                        : st == PackageInstaller.STATUS_FAILURE_BLOCKED ? "Blocked by the system"
                        : st == PackageInstaller.STATUS_FAILURE_ABORTED ? "Cancelled"
                        : (msg == null ? "Failed" : msg);
                set("Install failed", -1, why);
                report(c, "Install failed: " + why);
                alert(c, "Install failed", why, null, false);
                cleanOta(c);
            }
        }
    }

    // ===================================================================================
    //  permissions
    // ===================================================================================
    static boolean granted(Context c, int i) {
        switch (i) {
            case 0:
                return Build.VERSION.SDK_INT < 26 || c.getPackageManager().canRequestPackageInstalls();
            case 1:
                return Build.VERSION.SDK_INT < 33
                        || c.checkSelfPermission("android.permission.POST_NOTIFICATIONS") == PackageManager.PERMISSION_GRANTED;
            case 2:
                return Build.VERSION.SDK_INT < 23
                        || ((PowerManager) c.getSystemService(Context.POWER_SERVICE)).isIgnoringBatteryOptimizations(c.getPackageName());
            default:
                return Build.VERSION.SDK_INT < 23 || Settings.canDrawOverlays(c);
        }
    }

    static int missing(Context c) {
        int n = 0;
        for (int i = 0; i < 4; i++) if (!granted(c, i)) n++;
        return n;
    }

    static void ask(Activity a, int which) {
        Uri pkg = Uri.parse("package:" + a.getPackageName());
        try {
            if (which == 0) {
                a.startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, pkg));
            } else if (which == 1) {
                SharedPreferences s = sp(a);
                String perm = "android.permission.POST_NOTIFICATIONS";
                if (!s.getBoolean("askedN", false) || a.shouldShowRequestPermissionRationale(perm)) {
                    s.edit().putBoolean("askedN", true).apply();
                    a.requestPermissions(new String[]{perm}, 7701);
                } else {
                    Intent in = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
                    in.putExtra(Settings.EXTRA_APP_PACKAGE, a.getPackageName());
                    a.startActivity(in);
                }
            } else if (which == 2) {
                a.startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, pkg));
            } else {
                a.startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pkg));
            }
        } catch (Throwable t) {
            try {
                a.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg));
            } catch (Throwable ignored) {
            }
        }
    }

    static void chainNext(Activity a) {
        if (!chain) return;
        for (int i = 0; i < 4; i++) {
            if (!granted(a, i) && !asked[i]) {
                asked[i] = true;
                ask(a, i);
                return;
            }
        }
        chain = false;
    }

    // ===================================================================================
    //  glass UI helpers
    // ===================================================================================
    static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    static TextView tv(Context c, CharSequence s, float sp, int color, String family) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setTypeface(Typeface.create(family, Typeface.NORMAL));
        t.setIncludeFontPadding(false);
        return t;
    }

    /** Frosted-glass look: translucent sheen with a bright hairline border. */
    public static GradientDrawable glass(Context c, float radiusDp) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0x3DFFFFFF, 0x14FFFFFF});
        g.setCornerRadius(dp(c, radiusDp));
        g.setStroke(Math.max(1, dp(c, 1f)), 0x66FFFFFF);
        return g;
    }

    static GradientDrawable fill(Context c, int color, float rDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(c, rDp));
        return g;
    }

    /** Small line glyphs used in the permission rows. 0 install, 1 bell, 2 battery, 3 layers, 4 check. */
    static class Gl extends View {
        final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF r = new RectF();
        int type;

        Gl(Context c, int type, int color, float sw) {
            super(c);
            this.type = type;
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeJoin(Paint.Join.ROUND);
            p.setColor(color);
            p.setStrokeWidth(sw);
        }

        @Override protected void onDraw(Canvas c) {
            float s = Math.min(getWidth(), getHeight()) / 24f;
            c.save();
            c.scale(s, s);
            Path q = new Path();
            switch (type) {
                case 0:
                    c.drawLine(12f, 4f, 12f, 14f, p);
                    q.moveTo(8f, 10.5f); q.lineTo(12f, 14.5f); q.lineTo(16f, 10.5f);
                    q.moveTo(5f, 15.5f); q.lineTo(5f, 19f); q.lineTo(19f, 19f); q.lineTo(19f, 15.5f);
                    c.drawPath(q, p);
                    break;
                case 1:
                    q.moveTo(5.5f, 17.5f); q.lineTo(18.5f, 17.5f); q.lineTo(17f, 15.5f); q.lineTo(17f, 11f);
                    q.cubicTo(17f, 7.5f, 15f, 5.5f, 12f, 5.5f); q.cubicTo(9f, 5.5f, 7f, 7.5f, 7f, 11f);
                    q.lineTo(7f, 15.5f); q.close();
                    c.drawPath(q, p);
                    r.set(10f, 18.5f, 14f, 22f);
                    c.drawArc(r, 0f, 180f, false, p);
                    break;
                case 2:
                    r.set(3.5f, 7.5f, 18f, 16.5f);
                    c.drawRoundRect(r, 2.2f, 2.2f, p);
                    c.drawLine(20.5f, 10.5f, 20.5f, 13.5f, p);
                    q.moveTo(11.5f, 9.5f); q.lineTo(9.3f, 12.3f); q.lineTo(12.3f, 12.3f); q.lineTo(10.2f, 15f);
                    c.drawPath(q, p);
                    break;
                case 3:
                    r.set(4f, 4f, 15f, 15f);
                    c.drawRoundRect(r, 2.6f, 2.6f, p);
                    r.set(9f, 9f, 20f, 20f);
                    c.drawRoundRect(r, 2.6f, 2.6f, p);
                    break;
                default:
                    q.moveTo(5.5f, 12.5f); q.lineTo(10f, 17f); q.lineTo(18.5f, 7.5f);
                    c.drawPath(q, p);
                    break;
            }
            c.restore();
        }
    }

    /** Dark animated background with drifting colour blobs (what the glass sits on). */
    public static class Bg extends View {
        final int[] cols = {0xCC7C5CFF, 0xB0FF8A4D, 0x9936C2FF};
        final float[][] spec = {{0.85f, 0.08f, 0.62f}, {0.02f, 0.62f, 0.66f}, {0.80f, 0.98f, 0.55f}};
        final Paint[] ps = new Paint[3];
        float ph;
        ValueAnimator va;

        public Bg(Context c) {
            super(c);
            for (int i = 0; i < 3; i++) ps[i] = new Paint(Paint.ANTI_ALIAS_FLAG);
            setBackgroundColor(0xFF0B1020);
        }

        @Override protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            va = ValueAnimator.ofFloat(0f, (float) (Math.PI * 2));
            va.setDuration(18000);
            va.setInterpolator(new LinearInterpolator());
            va.setRepeatCount(ValueAnimator.INFINITE);
            va.addUpdateListener(a -> { ph = (float) a.getAnimatedValue(); invalidate(); });
            va.start();
        }

        @Override protected void onDetachedFromWindow() {
            if (va != null) va.cancel();
            super.onDetachedFromWindow();
        }

        @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
            for (int i = 0; i < 3; i++) {
                float r = Math.max(w, h) * spec[i][2];
                ps[i].setShader(new RadialGradient(0, 0, r, cols[i], cols[i] & 0x00FFFFFF, Shader.TileMode.CLAMP));
            }
        }

        @Override protected void onDraw(Canvas c) {
            float w = getWidth(), h = getHeight();
            for (int i = 0; i < 3; i++) {
                float r = Math.max(w, h) * spec[i][2];
                float x = w * spec[i][0] + (float) Math.sin(ph + i * 2.1f) * w * 0.09f;
                float y = h * spec[i][1] + (float) Math.cos(ph * 1.3f + i) * h * 0.05f;
                c.save();
                c.translate(x, y);
                c.drawCircle(0, 0, r, ps[i]);
                c.restore();
            }
        }
    }

    // ===================================================================================
    //  the glass permission box
    // ===================================================================================
    public static void attach(final Activity a) {
        final ViewGroup content = a.findViewById(android.R.id.content);
        if (content == null) return;
        View ov = content.findViewWithTag("zph_ov");
        if (missing(a) == 0) {
            chain = false;
            if (ov != null) closeBox(a, content, ov);
            return;
        }
        if (ov != null) {
            if (rowsRefresh != null) rowsRefresh.run();
            chainNext(a);
            return;
        }
        if (skipped) return;
        buildBox(a, content);
    }

    static void closeBox(final Activity a, final ViewGroup content, final View ov) {
        ov.setTag("zph_closing");
        rowsRefresh = null;
        final View host = content.getChildCount() > 0 ? content.getChildAt(0) : null;
        if (Build.VERSION.SDK_INT >= 31 && host != null && host != ov) {
            ValueAnimator b = ValueAnimator.ofFloat(18f, 0.01f);
            b.setDuration(350);
            b.addUpdateListener(x -> {
                float v = (float) x.getAnimatedValue();
                host.setRenderEffect(v <= 0.1f ? null : RenderEffect.createBlurEffect(v, v, Shader.TileMode.CLAMP));
            });
            b.start();
        }
        ov.animate().alpha(0f).setDuration(320).withEndAction(() -> content.removeView(ov)).start();
    }

    static void buildBox(final Activity a, final ViewGroup content) {
        final View host = content.getChildCount() > 0 ? content.getChildAt(0) : null;
        final FrameLayout scrim = new FrameLayout(a);
        scrim.setTag("zph_ov");
        scrim.setClickable(true);
        scrim.setBackgroundColor(0x00000000);

        ValueAnimator fade = ValueAnimator.ofObject(new ArgbEvaluator(), 0x00000000, 0x66050912);
        fade.setDuration(400);
        fade.addUpdateListener(x -> scrim.setBackgroundColor((int) x.getAnimatedValue()));
        fade.start();
        if (Build.VERSION.SDK_INT >= 31 && host != null) {
            ValueAnimator b = ValueAnimator.ofFloat(0.01f, 18f);
            b.setDuration(500);
            b.addUpdateListener(x -> {
                float v = (float) x.getAnimatedValue();
                host.setRenderEffect(RenderEffect.createBlurEffect(v, v, Shader.TileMode.CLAMP));
            });
            b.start();
        }

        final LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(glass(a, 30));
        card.setPadding(dp(a, 20), dp(a, 22), dp(a, 20), dp(a, 20));
        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        cp.setMargins(dp(a, 18), dp(a, 24), dp(a, 18), dp(a, 24));
        scrim.addView(card, cp);
        content.addView(scrim, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        card.setAlpha(0f);
        card.setScaleX(.9f);
        card.setScaleY(.9f);
        card.setTranslationY(dp(a, 30));
        card.animate().alpha(1f).scaleX(1f).scaleY(1f).translationY(0f).setDuration(600)
                .setInterpolator(new OvershootInterpolator(1.1f)).start();

        // header
        LinearLayout head = new LinearLayout(a);
        head.setGravity(Gravity.CENTER_VERTICAL);
        int logoId = a.getResources().getIdentifier("logo", "drawable", a.getPackageName());
        if (logoId != 0) {
            ImageView iv = new ImageView(a);
            iv.setImageResource(logoId);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(a, 50), dp(a, 50));
            lp.rightMargin = dp(a, 14);
            head.addView(iv, lp);
        }
        LinearLayout ht = new LinearLayout(a);
        ht.setOrientation(LinearLayout.VERTICAL);
        ht.addView(tv(a, "Allow access", 19, 0xFFFFFFFF, "sans-serif-medium"));
        TextView sub = tv(a, "A few permissions let updates arrive and install on their own.", 11, 0xB3FFFFFF, "sans-serif");
        sub.setLineSpacing(0f, 1.3f);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-2, -2);
        sp.topMargin = dp(a, 5);
        ht.addView(sub, sp);
        head.addView(ht, new LinearLayout.LayoutParams(0, -2, 1f));
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(-1, -2);
        hp.bottomMargin = dp(a, 16);
        card.addView(head, hp);

        // rows
        String[] ti = {"Install updates", "Notifications", "Stay connected", "Display over apps"};
        String[] ds = {"Allow this app to install apps from itself.",
                "Show progress and the install prompt.",
                "Ignore battery limits so it never sleeps.",
                "Lets the install prompt pop up instantly."};
        final FrameLayout[] right = new FrameLayout[4];
        final int[] state = {-1, -1, -1, -1};
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            LinearLayout row = new LinearLayout(a);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(fill(a, 0x1FFFFFFF, 20));
            row.setPadding(dp(a, 12), dp(a, 11), dp(a, 12), dp(a, 11));
            FrameLayout bub = new FrameLayout(a);
            bub.setBackground(fill(a, 0x26FFFFFF, 14));
            bub.addView(new Gl(a, i, 0xFFFFFFFF, 1.7f), new FrameLayout.LayoutParams(dp(a, 20), dp(a, 20), Gravity.CENTER));
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(dp(a, 38), dp(a, 38));
            bp.rightMargin = dp(a, 12);
            row.addView(bub, bp);
            LinearLayout tx = new LinearLayout(a);
            tx.setOrientation(LinearLayout.VERTICAL);
            tx.addView(tv(a, ti[i], 13, 0xFFFFFFFF, "sans-serif-medium"));
            TextView d = tv(a, ds[i], 10.5f, 0xA6FFFFFF, "sans-serif");
            d.setLineSpacing(0f, 1.2f);
            LinearLayout.LayoutParams dpp = new LinearLayout.LayoutParams(-2, -2);
            dpp.topMargin = dp(a, 3);
            tx.addView(d, dpp);
            row.addView(tx, new LinearLayout.LayoutParams(0, -2, 1f));
            right[i] = new FrameLayout(a);
            row.addView(right[i], new LinearLayout.LayoutParams(-2, -2));
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
            rp.bottomMargin = dp(a, 9);
            card.addView(row, rp);

            row.setAlpha(0f);
            row.setTranslationY(dp(a, 18));
            row.animate().alpha(1f).translationY(0f).setStartDelay(220 + i * 90L).setDuration(460)
                    .setInterpolator(new DecelerateInterpolator(1.8f)).start();
        }

        // buttons
        LinearLayout btns = new LinearLayout(a);
        btns.setGravity(Gravity.CENTER_VERTICAL);
        final TextView later = tv(a, "Later", 12.5f, 0xCCFFFFFF, "sans-serif-medium");
        later.setGravity(Gravity.CENTER);
        later.setBackground(fill(a, 0x1FFFFFFF, 25));
        final TextView all = tv(a, "Allow all", 13, 0xFFFFFFFF, "sans-serif-medium");
        all.setGravity(Gravity.CENTER);
        GradientDrawable ag = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{0xFF8C74F6, 0xFFE46BDD});
        ag.setCornerRadius(dp(a, 25));
        all.setBackground(ag);
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, dp(a, 48), 1f);
        lp1.rightMargin = dp(a, 8);
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, dp(a, 48), 1.7f);
        btns.addView(later, lp1);
        btns.addView(all, lp2);
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, -2);
        bl.topMargin = dp(a, 7);
        card.addView(btns, bl);
        for (final View b : new View[]{later, all}) {
            b.setOnTouchListener((x, e) -> {
                int ac = e.getActionMasked();
                if (ac == 0) x.animate().scaleX(.95f).scaleY(.95f).setDuration(90).start();
                else if (ac == 1 || ac == 3) x.animate().scaleX(1f).scaleY(1f).setDuration(260).setInterpolator(new OvershootInterpolator(2.4f)).start();
                return false;
            });
        }
        later.setOnClickListener(v -> {
            skipped = true;
            chain = false;
            closeBox(a, content, scrim);
        });
        all.setOnClickListener(v -> {
            chain = true;
            for (int k = 0; k < 4; k++) asked[k] = false;
            chainNext(a);
        });

        rowsRefresh = () -> {
            for (int i = 0; i < 4; i++) {
                final int idx = i;
                int now = granted(a, i) ? 1 : 0;
                if (state[i] == now) continue;
                state[i] = now;
                right[i].removeAllViews();
                if (now == 1) {
                    FrameLayout ok = new FrameLayout(a);
                    ok.setBackground(fill(a, 0xFF2CC38A, 14));
                    ok.addView(new Gl(a, 4, 0xFFFFFFFF, 2.4f), new FrameLayout.LayoutParams(dp(a, 16), dp(a, 16), Gravity.CENTER));
                    right[i].addView(ok, new FrameLayout.LayoutParams(dp(a, 28), dp(a, 28)));
                    ok.setScaleX(.3f);
                    ok.setScaleY(.3f);
                    ok.animate().scaleX(1f).scaleY(1f).setDuration(520).setInterpolator(new OvershootInterpolator(2.6f)).start();
                } else {
                    TextView al = tv(a, "Allow", 11.5f, 0xFF0B1020, "sans-serif-medium");
                    al.setGravity(Gravity.CENTER);
                    al.setBackground(fill(a, 0xFFFFFFFF, 16));
                    al.setPadding(dp(a, 14), 0, dp(a, 14), 0);
                    right[i].addView(al, new FrameLayout.LayoutParams(-2, dp(a, 32)));
                    al.setOnClickListener(v -> ask(a, idx));
                }
            }
            all.setText(missing(a) == 0 ? "All set" : "Allow all");
        };
        rowsRefresh.run();
    }

    // ===================================================================================
    //  (kept for hosts that forward the result; resume() also re-checks everything)
    // ===================================================================================
    public static void onPermissionResult(Activity a) {
        resume(a);
    }
}
