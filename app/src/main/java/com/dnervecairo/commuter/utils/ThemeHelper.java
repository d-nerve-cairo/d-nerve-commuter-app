package com.dnervecairo.commuter.utils;

import android.content.Context;
import android.content.res.Configuration;
import androidx.appcompat.app.AppCompatDelegate;

/**
 * Helper class for managing app theme (Dark/Light mode).
 */
public class ThemeHelper {

    public static final int MODE_LIGHT = AppCompatDelegate.MODE_NIGHT_NO;
    public static final int MODE_DARK = AppCompatDelegate.MODE_NIGHT_YES;
    public static final int MODE_SYSTEM = AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM;

    /**
     * Apply saved theme preference.
     */
    public static void applyTheme(Context context) {
        boolean isDarkMode = SessionManager.getInstance(context).isDarkMode();
        AppCompatDelegate.setDefaultNightMode(
                isDarkMode ? MODE_DARK : MODE_LIGHT
        );
    }

    /**
     * Set specific theme mode.
     */
    public static void setDarkMode(Context context, boolean enabled) {
        SessionManager.getInstance(context).setDarkMode(enabled);
        AppCompatDelegate.setDefaultNightMode(
                enabled ? MODE_DARK : MODE_LIGHT
        );
    }

    /**
     * Toggle dark mode on/off.
     */
    public static boolean toggleDarkMode(Context context) {
        SessionManager session = SessionManager.getInstance(context);
        boolean newMode = !session.isDarkMode();
        session.setDarkMode(newMode);
        AppCompatDelegate.setDefaultNightMode(
                newMode ? MODE_DARK : MODE_LIGHT
        );
        return newMode;
    }

    /**
     * Check if current configuration is dark mode.
     */
    public static boolean isDarkMode(Context context) {
        int nightModeFlags = context.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK;
        return nightModeFlags == Configuration.UI_MODE_NIGHT_YES;
    }

    /**
     * Check saved preference for dark mode.
     */
    public static boolean isDarkModeEnabled(Context context) {
        return SessionManager.getInstance(context).isDarkMode();
    }
}
