package com.ibrahim.claudecaller;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.format.DateUtils;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    private TextView status;

    @Override protected void onCreate(Bundle s) {
        super.onCreate(s);
        PollService.channels(this);
        SharedPreferences p = getSharedPreferences("c", MODE_PRIVATE);
        p.edit().putBoolean("on", true).apply();
        PollService.startMe(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.parseColor("#111214"));
        int pad = (int) (24 * getResources().getDisplayMetrics().density);
        root.setPadding(pad, pad * 2, pad, pad);

        TextView t = new TextView(this);
        t.setText("Claude Caller");
        t.setTextColor(Color.WHITE);
        t.setTextSize(32);
        root.addView(t);

        status = new TextView(this);
        status.setTextColor(Color.parseColor("#9a968f"));
        status.setTextSize(16);
        status.setPadding(0, pad / 2, 0, pad);
        root.addView(status);

        Button call = btn("📞  Call Claude", v -> {
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(PollService.CALL_URL))); } catch (Exception ignored) {}
        });
        call.setTextSize(20);
        call.setTextColor(Color.WHITE);
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(Color.parseColor("#1fa35a"));
        g.setCornerRadius(pad);
        call.setBackground(g);
        call.setMinHeight(pad * 3);
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-1, -2);
        cl.setMargins(0, 0, 0, pad);
        call.setLayoutParams(cl);
        root.addView(call);
        root.addView(btn("Test ring now", v -> PollService.ring(this, "This is a test call", PollService.CALL_URL)));
        root.addView(btn("Stop phone killing the app (battery)", v -> battery()));
        root.addView(btn("Open app settings", v -> startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())))));

        TextView help = new TextView(this);
        help.setText("Keep this app allowed to run in the background. On vivo: Settings → Battery → Background power consumption → Claude Caller → Allow, and turn on Autostart.\n\nChecks for calls every minute from " + BuildConfig.REPO + ".");
        help.setTextColor(Color.parseColor("#9a968f"));
        help.setTextSize(14);
        help.setPadding(0, pad, 0, 0);
        root.addView(help);

        ScrollView sv = new ScrollView(this);
        sv.addView(root);
        setContentView(sv);
    }

    @Override protected void onResume() {
        super.onResume();
        SharedPreferences p = getSharedPreferences("c", MODE_PRIVATE);
        long last = p.getLong("lastCheck", 0);
        int code = p.getInt("lastCode", 0);
        String when = last == 0 ? "not yet" : DateUtils.getRelativeTimeSpanString(last).toString();
        String ok = code == 200 || code == 304 ? "connected" : (code == 0 ? "starting…" : "problem (" + code + ")");
        status.setText("Listening for calls: " + ok + "\nLast check: " + when);
    }

    private Button btn(String label, android.view.View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setGravity(Gravity.CENTER);
        b.setOnClickListener(l);
        return b;
    }

    private void battery() {
        try {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            if (Build.VERSION.SDK_INT >= 23 && !pm.isIgnoringBatteryOptimizations(getPackageName())) {
                startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getPackageName())));
            } else {
                startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
            }
        } catch (Exception ignored) {}
    }
}
