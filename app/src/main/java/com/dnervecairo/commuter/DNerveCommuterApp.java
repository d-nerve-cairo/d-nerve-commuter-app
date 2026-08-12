package com.dnervecairo.commuter;

import android.app.Application;

import com.dnervecairo.commuter.utils.LocaleHelper;
import com.dnervecairo.commuter.utils.ThemeHelper;

/**
 * Application class for D-Nerve Commuter app.
 * Handles global initialization of theme and locale.
 */
public class DNerveCommuterApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();

        // Apply saved theme
        ThemeHelper.applyTheme(this);

        // Apply saved locale
        LocaleHelper.applyLanguage(this);
    }
}
