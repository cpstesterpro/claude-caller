package com.ibrahim.claudecaller;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.format.DateUtils;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    private static final int BG = Color.parseColor("#111214"), CARD = Color.parseColor("#1b1d21"),
            INK = Color.WHITE, MUTE = Color.parseColor("#9a968f"), GO = Color.parseColor("#1fa35a"),
            CLAY = Color.parseColor("#d97757"), LINE = Color.parseColor("#2a2d33");
    private TextView status, lastCheck;
    private View dot;

    private int dp(float v) { return (int) (v * getResources().getDisplayMetrics().density); }

    private GradientDrawable shape(int color, float radius, int stroke) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radius));
        if (stroke != 0) g.setStroke(dp(1), stroke);
        return g;
    }

    private TextView text(String s, float size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        return t;
    }

    @Override protected void onCreate(Bundle s) {
        super.onCreate(s);
        Window w = getWindow();
        w.setStatusBarColor(BG);
        w.setNavigationBarColor(BG);
        PollService.channels(this);
        getSharedPreferences("c", MODE_PRIVATE).edit().putBoolean("on", true).apply();
        PollService.startMe(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setBackgroundColor(BG);
        root.setPadding(dp(22), dp(36), dp(22), dp(28));

        TextView app = text("CLAUDE CALLER", 12, MUTE, true);
        app.setLetterSpacing(0.15f);
        root.addView(app);

        TextView title = text("Claude", 44, INK, true);
        title.setPadding(0, dp(4), 0, dp(12));
        root.addView(title);

        // status pill
        LinearLayout pill = new LinearLayout(this);
        pill.setGravity(Gravity.CENTER_VERTICAL);
        pill.setPadding(dp(14), dp(8), dp(16), dp(8));
        pill.setBackground(shape(CARD, 40, LINE));
        dot = new View(this);
        GradientDrawable dg = new GradientDrawable();
        dg.setShape(GradientDrawable.OVAL);
        dg.setColor(MUTE);
        dot.setBackground(dg);
        pill.addView(dot, new LinearLayout.LayoutParams(dp(10), dp(10)));
        status = text("Starting…", 14, INK, false);
        status.setPadding(dp(10), 0, 0, 0);
        pill.addView(status);
        root.addView(pill);

        // big call button
        FrameLayout halo = new FrameLayout(this);
        GradientDrawable hg = new GradientDrawable();
        hg.setShape(GradientDrawable.OVAL);
        hg.setColor(Color.parseColor("#1a1fa35a"));
        halo.setBackground(hg);
        LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(dp(230), dp(230));
        hl.setMargins(0, dp(44), 0, dp(14));
        halo.setLayoutParams(hl);

        LinearLayout call = new LinearLayout(this);
        call.setOrientation(LinearLayout.VERTICAL);
        call.setGravity(Gravity.CENTER);
        GradientDrawable cg = new GradientDrawable();
        cg.setShape(GradientDrawable.OVAL);
        cg.setColor(GO);
        call.setBackground(cg);
        call.setElevation(dp(10));
        call.setClickable(true);
        call.setFocusable(true);
        ImageView icon = new ImageView(this);
        icon.setImageResource(android.R.drawable.sym_action_call);
        icon.setColorFilter(Color.WHITE);
        call.addView(icon, new LinearLayout.LayoutParams(dp(56), dp(56)));
        TextView cl = text("Call Claude", 19, Color.WHITE, true);
        cl.setPadding(0, dp(8), 0, 0);
        call.addView(cl);
        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(dp(178), dp(178), Gravity.CENTER);
        halo.addView(call, cp);
        call.setOnClickListener(v -> {
            v.animate().scaleX(0.94f).scaleY(0.94f).setDuration(80).withEndAction(() -> v.animate().scaleX(1).scaleY(1).setDuration(80)).start();
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(PollService.CALL_URL))); } catch (Exception ignored) {}
        });
        root.addView(halo);

        TextView hint = text("Tap to talk to Claude. Claude can also ring you.", 14, MUTE, false);
        hint.setGravity(Gravity.CENTER);
        root.addView(hint);

        // settings card
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(shape(CARD, 20, LINE));
        card.setPadding(dp(6), dp(6), dp(6), dp(6));
        LinearLayout.LayoutParams kl = new LinearLayout.LayoutParams(-1, -2);
        kl.setMargins(0, dp(34), 0, 0);
        card.setLayoutParams(kl);
        card.addView(row("Test ring", "Make your phone ring now", v -> PollService.ring(this, "This is a test call", PollService.CALL_URL)));
        card.addView(divider());
        card.addView(row("Keep running", "Stop the phone closing the app", v -> battery()));
        card.addView(divider());
        card.addView(row("App settings", "Notifications and Autostart", v -> startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())))));
        root.addView(card);

        lastCheck = text("", 13, MUTE, false);
        lastCheck.setGravity(Gravity.CENTER);
        lastCheck.setPadding(0, dp(18), 0, 0);
        root.addView(lastCheck);

        TextView vivo = text("On vivo: Settings → Battery → Background power consumption → Claude Caller → Allow, and turn on Autostart.", 12, MUTE, false);
        vivo.setGravity(Gravity.CENTER);
        vivo.setPadding(dp(8), dp(8), dp(8), 0);
        root.addView(vivo);

        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(BG);
        sv.setFillViewport(true);
        sv.addView(root);
        setContentView(sv);
    }

    private View divider() {
        View d = new View(this);
        d.setBackgroundColor(LINE);
        LinearLayout.LayoutParams l = new LinearLayout.LayoutParams(-1, dp(1));
        l.setMargins(dp(14), 0, dp(14), 0);
        d.setLayoutParams(l);
        return d;
    }

    private View row(String title, String sub, View.OnClickListener l) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(14), dp(14), dp(14), dp(14));
        r.setMinimumHeight(dp(60));
        r.setClickable(true);
        r.setFocusable(true);
        r.setBackground(shape(Color.TRANSPARENT, 14, 0));
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.addView(text(title, 16, INK, true));
        col.addView(text(sub, 13, MUTE, false));
        r.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView arrow = text("›", 24, CLAY, true);
        r.addView(arrow);
        r.setOnClickListener(l);
        return r;
    }

    @Override protected void onResume() {
        super.onResume();
        SharedPreferences p = getSharedPreferences("c", MODE_PRIVATE);
        long last = p.getLong("lastCheck", 0);
        int code = p.getInt("lastCode", 0);
        boolean ok = code == 200 || code == 304;
        status.setText(ok ? "Ready for Claude's calls" : (code == 0 ? "Connecting…" : "Can't reach Claude (" + code + ")"));
        ((GradientDrawable) dot.getBackground()).setColor(ok ? GO : (code == 0 ? MUTE : Color.parseColor("#e0362c")));
        lastCheck.setText(last == 0 ? "" : "Last checked " + DateUtils.getRelativeTimeSpanString(last));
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
