package com.ibrahim.claudecaller;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        if (c.getSharedPreferences("c", Context.MODE_PRIVATE).getBoolean("on", false)) PollService.startMe(c);
    }
}
