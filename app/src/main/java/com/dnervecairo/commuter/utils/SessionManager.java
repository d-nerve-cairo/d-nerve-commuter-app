package com.dnervecairo.commuter.utils;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

import com.dnervecairo.commuter.api.responses.CommuterAuthResponse;
import com.dnervecairo.commuter.models.CommuterProfile;

public class SessionManager {

    private static final String PREF_NAME = "dnerve_commuter_session";
    private static final String KEY_TOKEN = "auth_token";
    private static final String KEY_COMMUTER_ID = "commuter_id";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_FIRST_NAME = "first_name";
    private static final String KEY_LAST_NAME = "last_name";
    private static final String KEY_PHONE = "phone";
    private static final String KEY_IS_LOGGED_IN = "is_logged_in";
    private static final String KEY_LANGUAGE = "language";
    private static final String KEY_DARK_MODE = "dark_mode";
    private static final String KEY_NOTIFICATIONS_ENABLED = "notifications_enabled";
    private static final String KEY_PROFILE_IMAGE_URL = "profile_image_url";
    private static final String KEY_FCM_TOKEN = "fcm_token";


    private static SessionManager instance;
    private final SharedPreferences prefs;
    private final SharedPreferences.Editor editor;

    private SessionManager(Context context) {
        SharedPreferences tempPrefs;
        try {
            MasterKey masterKey = new MasterKey.Builder(context)
                    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                    .build();
            tempPrefs = EncryptedSharedPreferences.create(
                    context, PREF_NAME, masterKey,
                    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
        } catch (Exception e) {
            tempPrefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        }
        this.prefs = tempPrefs;
        this.editor = prefs.edit();
    }

    public static synchronized SessionManager getInstance(Context context) {
        if (instance == null) {
            instance = new SessionManager(context.getApplicationContext());
        }
        return instance;
    }

    public void createSessionFromResponse(CommuterAuthResponse response) {
        editor.putString(KEY_TOKEN, response.getToken());
        editor.putString(KEY_COMMUTER_ID, response.getCommuterId());
        editor.putBoolean(KEY_IS_LOGGED_IN, true);
        CommuterProfile profile = response.getCommuter();
        if (profile != null) {
            editor.putString(KEY_EMAIL, profile.getEmail());
            editor.putString(KEY_FIRST_NAME, profile.getFirstName());
            editor.putString(KEY_LAST_NAME, profile.getLastName());
            editor.putString(KEY_PHONE, profile.getPhone());
            editor.putString(KEY_PROFILE_IMAGE_URL, profile.getProfileImageUrl());
            if (profile.getPreferredLanguage() != null) {
                editor.putString(KEY_LANGUAGE, profile.getPreferredLanguage());
            }
            editor.putBoolean(KEY_DARK_MODE, profile.isDarkModeEnabled());
            editor.putBoolean(KEY_NOTIFICATIONS_ENABLED, profile.isNotificationsEnabled());
        }
        editor.apply();
    }

    public void logout() {
        String language = getLanguage();
        boolean darkMode = isDarkMode();
        editor.clear();
        editor.putString(KEY_LANGUAGE, language);
        editor.putBoolean(KEY_DARK_MODE, darkMode);
        editor.apply();
    }

    public boolean isLoggedIn() { return prefs.getBoolean(KEY_IS_LOGGED_IN, false); }
    public String getToken() { return prefs.getString(KEY_TOKEN, null); }
    public String getCommuterId() { return prefs.getString(KEY_COMMUTER_ID, null); }
    public String getEmail() { return prefs.getString(KEY_EMAIL, null); }
    public String getFirstName() { return prefs.getString(KEY_FIRST_NAME, ""); }
    public String getLastName() { return prefs.getString(KEY_LAST_NAME, ""); }
    public String getPhone() { return prefs.getString(KEY_PHONE, null); }
    public String getProfileImageUrl() { return prefs.getString(KEY_PROFILE_IMAGE_URL, null); }

    public String getFullName() {
        String first = getFirstName();
        String last = getLastName();
        if (first.isEmpty() && last.isEmpty()) return "";
        return (first + " " + last).trim();
    }

    public void setLanguage(String lang) { editor.putString(KEY_LANGUAGE, lang).apply(); }
    public String getLanguage() { return prefs.getString(KEY_LANGUAGE, "en"); }
    public boolean isArabic() { return "ar".equals(getLanguage()); }
    public void setDarkMode(boolean v) { editor.putBoolean(KEY_DARK_MODE, v).apply(); }
    public boolean isDarkMode() { return prefs.getBoolean(KEY_DARK_MODE, false); }
    public void setNotificationsEnabled(boolean v) { editor.putBoolean(KEY_NOTIFICATIONS_ENABLED, v).apply(); }
    public boolean isNotificationsEnabled() { return prefs.getBoolean(KEY_NOTIFICATIONS_ENABLED, true); }

    public void updateProfile(String firstName, String lastName, String phone) {
        editor.putString(KEY_FIRST_NAME, firstName);
        editor.putString(KEY_LAST_NAME, lastName);
        editor.putString(KEY_PHONE, phone);
        editor.apply();
    }

    public void saveFcmToken(String token) {
        editor.putString(KEY_FCM_TOKEN, token).apply();
    }

    public String getFcmToken() {
        return prefs.getString(KEY_FCM_TOKEN, null);
    }

    public void updateToken(String token) { editor.putString(KEY_TOKEN, token).apply(); }
}
