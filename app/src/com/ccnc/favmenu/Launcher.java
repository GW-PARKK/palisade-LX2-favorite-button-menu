package com.ccnc.favmenu;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

final class Launcher {
    static final String TAG = "FavMenu";
    static boolean launch(Context c, Targets.T t) {
        try {
            c.startActivity(new Intent(Intent.ACTION_MAIN)
                .setComponent(new ComponentName(t.pkg, t.cls))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT));
            if (t.kind == Targets.Kind.MAP) {
                try { c.sendBroadcast(new Intent("com.hkmc.intent.action.NAVI_SHORTCUT")); } catch (Throwable ig) {}
            }
            Log.i(TAG, "launched " + t.label);
            return true;
        } catch (Throwable e1) {
            try {
                Intent li = c.getPackageManager().getLaunchIntentForPackage(t.pkg);
                if (li != null) { li.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); c.startActivity(li); return true; }
            } catch (Throwable ig) {}
            Log.w(TAG, "can't launch " + t.label, e1);
            return false;
        }
    }
}
