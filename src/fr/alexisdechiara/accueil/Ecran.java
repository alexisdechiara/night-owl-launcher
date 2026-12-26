package fr.alexisdechiara.accueil;

import android.accessibilityservice.AccessibilityService;
import android.content.ComponentName;
import android.content.Context;
import android.provider.Settings;
import android.view.accessibility.AccessibilityEvent;

public final class Ecran extends AccessibilityService {
    static boolean actif(Context c) {
        String s = Settings.Secure.getString(c.getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        if (s == null) return false;
        ComponentName n = new ComponentName(c, Ecran.class);
        for (String x : s.split(":")) if (n.equals(ComponentName.unflattenFromString(x))) return true;
        return false;
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) { }
    @Override public void onInterrupt() { }
}
