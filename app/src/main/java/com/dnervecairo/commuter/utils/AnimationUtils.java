package com.dnervecairo.commuter.utils;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.AnticipateOvershootInterpolator;
import android.view.animation.BounceInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;

import androidx.recyclerview.widget.RecyclerView;

/**
 * Animation utilities for smooth UI transitions.
 */
public class AnimationUtils {

    public static final long DURATION_SHORT = 200;
    public static final long DURATION_MEDIUM = 300;
    public static final long DURATION_LONG = 500;
    public static final long DURATION_SPLASH = 1500;

    // ============ Fade Animations ============

    public static void fadeIn(View view, long duration) {
        view.setAlpha(0f);
        view.setVisibility(View.VISIBLE);
        view.animate()
                .alpha(1f)
                .setDuration(duration)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    public static void fadeOut(View view, long duration) {
        view.animate()
                .alpha(0f)
                .setDuration(duration)
                .setInterpolator(new AccelerateInterpolator())
                .withEndAction(() -> view.setVisibility(View.GONE))
                .start();
    }

    public static void crossFade(View fadeOut, View fadeIn, long duration) {
        fadeIn(fadeIn, duration);
        fadeOut(fadeOut, duration);
    }

    // ============ Scale Animations ============

    public static void scaleIn(View view, long duration) {
        view.setScaleX(0f);
        view.setScaleY(0f);
        view.setVisibility(View.VISIBLE);
        view.animate()
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(duration)
                .setInterpolator(new OvershootInterpolator(1.2f))
                .start();
    }

    public static void scaleOut(View view, long duration) {
        view.animate()
                .scaleX(0f)
                .scaleY(0f)
                .setDuration(duration)
                .setInterpolator(new AccelerateInterpolator())
                .withEndAction(() -> view.setVisibility(View.GONE))
                .start();
    }

    public static void pulse(View view) {
        ObjectAnimator scaleX = ObjectAnimator.ofFloat(view, "scaleX", 1f, 1.1f, 1f);
        ObjectAnimator scaleY = ObjectAnimator.ofFloat(view, "scaleY", 1f, 1.1f, 1f);
        
        AnimatorSet animatorSet = new AnimatorSet();
        animatorSet.playTogether(scaleX, scaleY);
        animatorSet.setDuration(DURATION_MEDIUM);
        animatorSet.setInterpolator(new AccelerateDecelerateInterpolator());
        animatorSet.start();
    }

    public static void bounce(View view) {
        ObjectAnimator animator = ObjectAnimator.ofFloat(view, "translationY", 0f, -30f, 0f);
        animator.setDuration(DURATION_MEDIUM);
        animator.setInterpolator(new BounceInterpolator());
        animator.start();
    }

    // ============ Slide Animations ============

    public static void slideInFromBottom(View view, long duration) {
        view.setTranslationY(view.getHeight() > 0 ? view.getHeight() : 300);
        view.setAlpha(0f);
        view.setVisibility(View.VISIBLE);
        view.animate()
                .translationY(0)
                .alpha(1f)
                .setDuration(duration)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    public static void slideOutToBottom(View view, long duration) {
        view.animate()
                .translationY(view.getHeight() > 0 ? view.getHeight() : 300)
                .alpha(0f)
                .setDuration(duration)
                .setInterpolator(new AccelerateInterpolator())
                .withEndAction(() -> view.setVisibility(View.GONE))
                .start();
    }

    public static void slideInFromRight(View view, long duration) {
        view.setTranslationX(view.getWidth() > 0 ? view.getWidth() : 300);
        view.setAlpha(0f);
        view.setVisibility(View.VISIBLE);
        view.animate()
                .translationX(0)
                .alpha(1f)
                .setDuration(duration)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    public static void slideInFromLeft(View view, long duration) {
        view.setTranslationX(view.getWidth() > 0 ? -view.getWidth() : -300);
        view.setAlpha(0f);
        view.setVisibility(View.VISIBLE);
        view.animate()
                .translationX(0)
                .alpha(1f)
                .setDuration(duration)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    // ============ RecyclerView Item Animations ============

    public static void animateRecyclerViewItem(View itemView, int position) {
        itemView.setAlpha(0f);
        itemView.setTranslationY(50);

        itemView.animate()
                .alpha(1f)
                .translationY(0)
                .setDuration(DURATION_MEDIUM)
                .setStartDelay(position * 50L)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    public static void animateRecyclerViewItemScale(View itemView, int position) {
        itemView.setScaleX(0.8f);
        itemView.setScaleY(0.8f);
        itemView.setAlpha(0f);

        itemView.animate()
                .scaleX(1f)
                .scaleY(1f)
                .alpha(1f)
                .setDuration(DURATION_MEDIUM)
                .setStartDelay(position * 75L)
                .setInterpolator(new OvershootInterpolator(1.1f))
                .start();
    }

    // ============ Splash Screen Animations ============

    public static void animateSplashLogo(View logoView, Runnable onComplete) {
        // Initial state
        logoView.setScaleX(0.3f);
        logoView.setScaleY(0.3f);
        logoView.setAlpha(0f);

        // Animate in with overshoot
        logoView.animate()
                .scaleX(1f)
                .scaleY(1f)
                .alpha(1f)
                .setDuration(800)
                .setInterpolator(new AnticipateOvershootInterpolator(1.5f))
                .withEndAction(() -> {
                    // Hold for a moment, then callback
                    logoView.postDelayed(onComplete, 700);
                })
                .start();
    }

    public static void animateSplashText(View textView, long delay) {
        textView.setAlpha(0f);
        textView.setTranslationY(30);

        textView.animate()
                .alpha(1f)
                .translationY(0)
                .setDuration(DURATION_MEDIUM)
                .setStartDelay(delay)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    // ============ Button Animations ============

    public static void animateButtonClick(View button) {
        button.animate()
                .scaleX(0.95f)
                .scaleY(0.95f)
                .setDuration(100)
                .withEndAction(() -> 
                    button.animate()
                            .scaleX(1f)
                            .scaleY(1f)
                            .setDuration(100)
                            .start()
                )
                .start();
    }

    // ============ Shake Animation (for errors) ============

    public static void shake(View view) {
        ObjectAnimator animator = ObjectAnimator.ofFloat(view, "translationX",
                0, 15, -15, 10, -10, 5, -5, 0);
        animator.setDuration(DURATION_MEDIUM);
        animator.start();
    }

    // ============ ETA Number Animation ============

    public static void animateNumber(android.widget.TextView textView, int from, int to, String suffix) {
        ValueAnimator animator = ValueAnimator.ofInt(from, to);
        animator.setDuration(DURATION_LONG);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(animation -> {
            int value = (int) animation.getAnimatedValue();
            textView.setText(value + suffix);
        });
        animator.start();
    }

    // ============ Card Elevation Animation ============

    public static void animateCardElevation(View card, float fromElevation, float toElevation) {
        ObjectAnimator animator = ObjectAnimator.ofFloat(card, "elevation", fromElevation, toElevation);
        animator.setDuration(DURATION_SHORT);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.start();
    }

    // ============ Rotation Animation ============

    public static void rotate(View view, float fromDegrees, float toDegrees, long duration) {
        ObjectAnimator animator = ObjectAnimator.ofFloat(view, "rotation", fromDegrees, toDegrees);
        animator.setDuration(duration);
        animator.setInterpolator(new AccelerateDecelerateInterpolator());
        animator.start();
    }

    public static void rotateIndefinitely(View view) {
        ObjectAnimator animator = ObjectAnimator.ofFloat(view, "rotation", 0f, 360f);
        animator.setDuration(1000);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setInterpolator(new android.view.animation.LinearInterpolator());
        animator.start();
    }
}
