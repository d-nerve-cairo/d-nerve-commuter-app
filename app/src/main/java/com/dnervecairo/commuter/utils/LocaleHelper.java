package com.dnervecairo.commuter.utils;

import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.os.Build;
import android.os.LocaleList;

import java.util.Locale;

/**
 * Helper class for managing app locale (Arabic/English).
 */
public class LocaleHelper {

    public static final String LANGUAGE_ENGLISH = "en";
    public static final String LANGUAGE_ARABIC = "ar";

    /**
     * Apply saved language preference to context.
     */
    public static Context applyLanguage(Context context) {
        String language = SessionManager.getInstance(context).getLanguage();
        return setLocale(context, language);
    }

    /**
     * Set specific locale and return updated context.
     */
    public static Context setLocale(Context context, String language) {
        Locale locale = new Locale(language);
        Locale.setDefault(locale);

        Resources resources = context.getResources();
        Configuration config = new Configuration(resources.getConfiguration());

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            config.setLocales(new LocaleList(locale));
        }
        config.setLocale(locale);
        config.setLayoutDirection(locale);

        return context.createConfigurationContext(config);
    }

    /**
     * Check if current locale is RTL (Arabic).
     */
    public static boolean isRtl(Context context) {
        Configuration config = context.getResources().getConfiguration();
        return config.getLayoutDirection() == android.view.View.LAYOUT_DIRECTION_RTL;
    }

    /**
     * Get current language code.
     */
    public static String getCurrentLanguage(Context context) {
        return SessionManager.getInstance(context).getLanguage();
    }

    /**
     * Toggle between Arabic and English.
     */
    public static String toggleLanguage(Context context) {
        SessionManager session = SessionManager.getInstance(context);
        String currentLang = session.getLanguage();
        String newLang = LANGUAGE_ENGLISH.equals(currentLang) ? LANGUAGE_ARABIC : LANGUAGE_ENGLISH;
        session.setLanguage(newLang);
        return newLang;
    }

    /**
     * Get display name of current language.
     */
    public static String getLanguageDisplayName(Context context) {
        String lang = SessionManager.getInstance(context).getLanguage();
        return LANGUAGE_ARABIC.equals(lang) ? "العربية" : "English";
    }

    /**
     * Get the opposite language display name (for switch button).
     */
    public static String getOppositeLanguageDisplayName(Context context) {
        String lang = SessionManager.getInstance(context).getLanguage();
        return LANGUAGE_ARABIC.equals(lang) ? "English" : "العربية";
    }
}
