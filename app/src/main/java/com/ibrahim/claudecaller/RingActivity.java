package com.ibrahim.claudecaller;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class RingActivity extends Activity {
    private String url = PollService.CALL_URL;
    private String msg = "";

    @Override protected void onCreate(Bundle s) {
        super.onCreate(s);
        if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true); }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        handle(getIntent());
    }

    @Override protected void onNewIntent(Intent i) { super.onNewIntent(i); setIntent(i); handle(i); }

    private void handle(Intent i) {
        String act = i.getStringExtra("act");
        if (i.getStringExtra("url") != null) url = i.getStringExtra("url");
        if (i.getStringExtra("msg") != null) msg = i.getStringExtra("msg");
        if ("answer".equals(act)) { answer(); return; }
        if ("decline".equals(act)) { Ringer.stop(this); finish(); return; }
        build(i.getStringExtra("msg"));
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    private Button round(String label, int color) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(Color.WHITE);
        b.setTextSize(16);
        b.setAllCaps(false);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(color);
        b.setBackground(g);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(96), dp(96));
        lp.setMargins(dp(28), 0, dp(28), 0);
        b.setLayoutParams(lp);
        return b;
    }

    private void build(String msg) {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setBackgroundColor(Color.parseColor("#111214"));
        root.setPadding(dp(24), dp(90), dp(24), dp(60));

        TextView who = new TextView(this);
        who.setText("Claude");
        who.setTextColor(Color.WHITE);
        who.setTextSize(40);
        who.setGravity(Gravity.CENTER);
        root.addView(who);

        TextView sub = new TextView(this);
        sub.setText("is calling…");
        sub.setTextColor(Color.parseColor("#9a968f"));
        sub.setTextSize(18);
        sub.setGravity(Gravity.CENTER);
        root.addView(sub);

        TextView dot = new TextView(this);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(Color.parseColor("#d97757"));
        dot.setBackground(g);
        LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(dp(150), dp(150));
        dl.setMargins(0, dp(50), 0, dp(30));
        dot.setLayoutParams(dl);
        root.addView(dot);

        TextView m = new TextView(this);
        m.setText(msg == null ? "Claude needs you" : msg);
        m.setTextColor(Color.WHITE);
        m.setTextSize(18);
        m.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams ml = new LinearLayout.LayoutParams(-1, 0, 1f);
        m.setLayoutParams(ml);
        root.addView(m);

        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER);
        Button dec = round("Decline", Color.parseColor("#e0362c"));
        Button ans = round("Answer", Color.parseColor("#1fa35a"));
        dec.setOnClickListener(v -> { Ringer.stop(this); finish(); });
        ans.setOnClickListener(v -> answer());
        row.addView(dec);
        row.addView(ans);
        root.addView(row);
        setContentView(root);
    }

    private void answer() {
        Ringer.stop(this);
        try {
            android.content.ClipboardManager cm = (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            cm.setPrimaryClip(android.content.ClipData.newPlainText("Claude", msg));
            android.widget.Toast.makeText(this, "Claude asked: " + msg, android.widget.Toast.LENGTH_LONG).show();
        } catch (Exception ignored) {}
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Exception ignored) {}
        finish();
    }
}
