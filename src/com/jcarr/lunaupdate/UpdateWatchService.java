package com.jcarr.lunaupdate;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.net.Uri;
import android.view.accessibility.AccessibilityEvent;

/**
 * Watches for Luna opening the Play Store. Luna names the Play Store directly,
 * so this is the only lasting way to notice Update Now without changing which
 * app handles Play Store links. Other apps are left alone.
 */
public class UpdateWatchService extends AccessibilityService {
    private String lastPackage = "";
    private long lastJump;

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event == null || event.getPackageName() == null) return;
        String pkg = event.getPackageName().toString();
        if ("com.android.vending".equals(pkg) && "com.amazon.spiderpork".equals(lastPackage)) {
            long now = System.currentTimeMillis();
            if (now - lastJump > 4000) {
                lastJump = now;
                Intent open = new Intent(this, MainActivity.class);
                open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_SINGLE_TOP
                        | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                open.setData(Uri.parse("https://play.google.com/store/apps/details?id=com.amazon.spiderpork"));
                startActivity(open);
            }
            lastPackage = "com.jcarr.lunaupdate";
            return;
        }
        if (!"com.android.vending".equals(pkg)) {
            lastPackage = pkg;
        }
    }

    @Override
    public void onInterrupt() {
    }
}
