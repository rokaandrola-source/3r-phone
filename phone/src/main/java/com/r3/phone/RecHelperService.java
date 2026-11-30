package com.r3.phone;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.Context;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityManager;

import java.util.List;

/**
 * The call audio helper. Android only lets an app keep hearing the microphone
 * during a phone call when that app has an accessibility service turned on.
 * This service reads nothing and reacts to nothing; simply being enabled is
 * what allows recording and live translation to hear the call.
 */
public final class RecHelperService extends AccessibilityService {
    private static volatile boolean running;

    @Override public void onServiceConnected() { running = true; }
    @Override public void onDestroy() { running = false; super.onDestroy(); }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) { }
    @Override public void onInterrupt() { }

    static boolean isEnabled(Context c) {
        if (running) return true;
        try {
            AccessibilityManager am = (AccessibilityManager) c.getSystemService(Context.ACCESSIBILITY_SERVICE);
            if (am == null) return false;
            List<AccessibilityServiceInfo> list = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK);
            for (AccessibilityServiceInfo i : list) {
                if (i.getResolveInfo() != null && c.getPackageName().equals(i.getResolveInfo().serviceInfo.packageName)) return true;
            }
        } catch (Exception ignored) {}
        return false;
    }
}
