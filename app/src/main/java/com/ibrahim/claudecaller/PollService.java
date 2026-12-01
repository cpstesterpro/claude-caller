package com.ibrahim.claudecaller;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class PollService extends Service {
    public static final String CH_RUN = "running", CH_CALL = "calls";
    public static final int RUN_ID = 1, CALL_ID = 2;
    public static final String CALL_URL = "https://claude.ai/artifact/YB4EkM2wD5cTPwbdaCxW8r";
    private static final long EVERY_MS = 60000;
    private HandlerThread thread;
    private Handler handler;

    private final Runnable poll = new Runnable() {
        public void run() {
            check();
            handler.postDelayed(this, EVERY_MS);
        }
    };

    public static void channels(Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = (NotificationManager) c.getSystemService(NOTIFICATION_SERVICE);
        NotificationChannel run = new NotificationChannel(CH_RUN, "Waiting for calls", NotificationManager.IMPORTANCE_MIN);
        nm.createNotificationChannel(run);
        NotificationChannel call = new NotificationChannel(CH_CALL, "Claude calls", NotificationManager.IMPORTANCE_HIGH);
        call.setSound(null, null);
        call.enableVibration(false);
        call.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        nm.createNotificationChannel(call);
    }

    public static void startMe(Context c) {
        Intent i = new Intent(c, PollService.class);
        if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i); else c.startService(i);
    }

    @Override public void onCreate() {
        super.onCreate();
        channels(this);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, CH_RUN) : new Notification.Builder(this);
        PendingIntent open = PendingIntent.getActivity(this, 0, new Intent(this, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        b.setSmallIcon(android.R.drawable.sym_action_call)
                .setContentTitle("Claude can call you")
                .setContentText("Listening for calls")
                .setContentIntent(open)
                .setOngoing(true);
        startForeground(RUN_ID, b.build());
        thread = new HandlerThread("poll");
        thread.start();
        handler = new Handler(thread.getLooper());
        handler.post(poll);
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) { return START_STICKY; }

    @Override public void onDestroy() {
        if (handler != null) handler.removeCallbacks(poll);
        if (thread != null) thread.quitSafely();
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }

    private void check() {
        SharedPreferences p = getSharedPreferences("c", MODE_PRIVATE);
        HttpURLConnection con = null;
        try {
            URL u = new URL("https://api.github.com/repos/" + BuildConfig.REPO + "/contents/call.json?ref=main");
            con = (HttpURLConnection) u.openConnection();
            con.setConnectTimeout(15000);
            con.setReadTimeout(15000);
            con.setRequestProperty("Accept", "application/vnd.github.raw");
            con.setRequestProperty("User-Agent", "ClaudeCaller");
            String etag = p.getString("etag", null);
            if (etag != null) con.setRequestProperty("If-None-Match", etag);
            int code = con.getResponseCode();
            p.edit().putLong("lastCheck", System.currentTimeMillis()).putInt("lastCode", code).apply();
            if (code != 200) return;
            StringBuilder sb = new StringBuilder();
            BufferedReader r = new BufferedReader(new InputStreamReader(con.getInputStream(), "UTF-8"));
            String line;
            while ((line = r.readLine()) != null) sb.append(line);
            r.close();
            JSONObject j = new JSONObject(sb.toString());
            String id = j.optString("id", "");
            String last = p.getString("lastId", null);
            p.edit().putString("etag", con.getHeaderField("ETag")).putString("lastId", id).apply();
            if (last != null && !last.equals(id)) {
                ring(this, j.optString("message", "Claude needs you"), j.optString("url", CALL_URL));
            }
        } catch (Exception ignored) {
        } finally {
            if (con != null) con.disconnect();
        }
    }

    public static void ring(Context c, String msg, String url) {
        Ringer.start(c);
        Intent i = new Intent(c, RingActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra("msg", msg).putExtra("url", url);
        PendingIntent full = PendingIntent.getActivity(c, 1, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Intent ans = new Intent(i).putExtra("act", "answer");
        PendingIntent pa = PendingIntent.getActivity(c, 2, ans, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Intent dec = new Intent(i).putExtra("act", "decline");
        PendingIntent pd = PendingIntent.getActivity(c, 3, dec, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, CH_CALL) : new Notification.Builder(c);
        b.setSmallIcon(android.R.drawable.sym_action_call)
                .setContentTitle("Claude is calling")
                .setContentText(msg)
                .setCategory(Notification.CATEGORY_CALL)
                .setPriority(Notification.PRIORITY_MAX)
                .setFullScreenIntent(full, true)
                .setContentIntent(full)
                .setOngoing(true)
                .addAction(new Notification.Action.Builder(null, "Decline", pd).build())
                .addAction(new Notification.Action.Builder(null, "Answer", pa).build());
        NotificationManager nm = (NotificationManager) c.getSystemService(NOTIFICATION_SERVICE);
        nm.notify(CALL_ID, b.build());
        try { c.startActivity(i); } catch (Exception ignored) {}
    }
}
