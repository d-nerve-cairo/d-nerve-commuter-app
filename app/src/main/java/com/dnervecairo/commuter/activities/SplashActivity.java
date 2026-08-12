package com.dnervecairo.commuter.activities;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

import com.dnervecairo.commuter.R;
import com.dnervecairo.commuter.utils.Constants;
import com.dnervecairo.commuter.utils.SessionManager;

@SuppressLint("CustomSplashScreen")
public class SplashActivity extends AppCompatActivity {

    private SessionManager sessionManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        sessionManager = SessionManager.getInstance(this);

        if (sessionManager.isDarkMode()) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        }

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        ImageView logoIcon = findViewById(R.id.splash_logo_icon);
        TextView appName = findViewById(R.id.splash_app_name);
        TextView tagline = findViewById(R.id.splash_tagline);

        logoIcon.setAlpha(0f);
        logoIcon.setScaleX(0.5f);
        logoIcon.setScaleY(0.5f);
        appName.setAlpha(0f);
        appName.setTranslationY(30f);
        tagline.setAlpha(0f);
        tagline.setTranslationY(20f);

        AnimatorSet logoAnim = new AnimatorSet();
        logoAnim.playTogether(
                ObjectAnimator.ofFloat(logoIcon, View.ALPHA, 0f, 1f),
                ObjectAnimator.ofFloat(logoIcon, View.SCALE_X, 0.5f, 1f),
                ObjectAnimator.ofFloat(logoIcon, View.SCALE_Y, 0.5f, 1f));
        logoAnim.setDuration(600);
        logoAnim.setInterpolator(new OvershootInterpolator(1.2f));

        AnimatorSet nameAnim = new AnimatorSet();
        nameAnim.playTogether(
                ObjectAnimator.ofFloat(appName, View.ALPHA, 0f, 1f),
                ObjectAnimator.ofFloat(appName, View.TRANSLATION_Y, 30f, 0f));
        nameAnim.setDuration(400);
        nameAnim.setStartDelay(300);

        AnimatorSet tagAnim = new AnimatorSet();
        tagAnim.playTogether(
                ObjectAnimator.ofFloat(tagline, View.ALPHA, 0f, 1f),
                ObjectAnimator.ofFloat(tagline, View.TRANSLATION_Y, 20f, 0f));
        tagAnim.setDuration(400);
        tagAnim.setStartDelay(500);

        logoAnim.start();
        nameAnim.start();
        tagAnim.start();

        new Handler(Looper.getMainLooper()).postDelayed(this::navigateNext, Constants.SPLASH_DURATION);
    }

    private void navigateNext() {
        Intent intent;
        if (sessionManager.isLoggedIn()) {
            intent = new Intent(this, MainActivity.class);
        } else {
            intent = new Intent(this, LoginActivity.class);
        }
        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    }
}
