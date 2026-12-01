package com.ibrahim.claudecaller;

import android.app.NotificationManager;
import android.content.Context;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.Vibrator;

public class Ringer {
    private static MediaPlayer player;
    private static Vibrator vib;
    private static PowerManager.WakeLock lock;
    private static final Handler main = new Handler(Looper.getMainLooper());
    private static final Runnable timeout = new Runnable() { public void run() { stop(null); } };

    public static synchronized void start(Context c) {
        stop(null);
        Context a = c.getApplicationContext();
        try {
            PowerManager pm = (PowerManager) a.getSystemService(Context.POWER_SERVICE);
            lock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "claudecaller:ring");
            lock.acquire(70000);
        } catch (Exception ignored) {}
        try {
            Uri u = RingtoneManager.getActualDefaultRingtoneUri(a, RingtoneManager.TYPE_RINGTONE);
            if (u == null) u = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            player = new MediaPlayer();
            player.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
            player.setDataSource(a, u);
            player.setLooping(true);
            player.prepare();
            player.start();
        } catch (Exception e) { player = null; }
        try {
            vib = (Vibrator) a.getSystemService(Context.VIBRATOR_SERVICE);
            vib.vibrate(new long[]{0, 800, 600}, 0);
        } catch (Exception ignored) {}
        main.postDelayed(timeout, 60000);
    }

    public static synchronized void stop(Context c) {
        main.removeCallbacks(timeout);
        if (player != null) { try { player.stop(); player.release(); } catch (Exception ignored) {} player = null; }
        if (vib != null) { try { vib.cancel(); } catch (Exception ignored) {} vib = null; }
        if (lock != null) { try { if (lock.isHeld()) lock.release(); } catch (Exception ignored) {} lock = null; }
        if (c != null) {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            nm.cancel(PollService.CALL_ID);
        }
    }
}
