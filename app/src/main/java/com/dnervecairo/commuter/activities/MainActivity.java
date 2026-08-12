package com.dnervecairo.commuter.activities;

import android.os.Bundle;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.dnervecairo.commuter.R;
import com.dnervecairo.commuter.databinding.ActivityMainBinding;
import com.dnervecairo.commuter.fragments.FavoritesFragment;
import com.dnervecairo.commuter.fragments.HomeFragment;
import com.dnervecairo.commuter.fragments.ProfileFragment;
import com.dnervecairo.commuter.fragments.RouteDetailsFragment;
import com.dnervecairo.commuter.fragments.SearchFragment;
import com.dnervecairo.commuter.fragments.TripHistoryFragment;
import com.dnervecairo.commuter.utils.SessionManager;
import com.dnervecairo.commuter.services.CommuterFirebaseMessagingService;
import com.google.firebase.messaging.FirebaseMessaging;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.util.Log;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private SessionManager sessionManager;

    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    Log.d("MainActivity", "Notification permission granted.");
                } else {
                    Log.w("MainActivity", "Notification permission denied. Push alerts will be blocked by OS.");
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = SessionManager.getInstance(this);

        setupBottomNavigation();
        setupBackPressHandler();
        setupBackStackListener();

        if (savedInstanceState == null) {
            loadFragment(new HomeFragment());
        }

        askNotificationPermission();
        syncFcmToken();
    }

    private void askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                // Already granted
            } else {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
            }
        }
    }

    private void syncFcmToken() {
        // Sync the latest Firebase token only if the commuter is actively logged in
        if (sessionManager != null && sessionManager.getCommuterId() != null) {
            FirebaseMessaging.getInstance().getToken().addOnCompleteListener(task -> {
                if (!task.isSuccessful() || task.getResult() == null) {
                    Log.w("MainActivity", "Fetching FCM registration token failed", task.getException());
                    return;
                }
                String token = task.getResult();
                sessionManager.saveFcmToken(token);
                CommuterFirebaseMessagingService.uploadTokenToServer(this, token);
                Log.d("MainActivity", "Cold-boot FCM Token synced to backend");
            });
        }
    }

    private void setupBottomNavigation() {
        binding.bottomNav.setOnItemSelectedListener(item -> {
            // Clear back stack when switching tabs
            getSupportFragmentManager().popBackStack(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);

            Fragment fragment = null;
            int itemId = item.getItemId();

            if (itemId == R.id.nav_home) {
                fragment = new HomeFragment();
            } else if (itemId == R.id.nav_search) {
                fragment = new SearchFragment();
            } else if (itemId == R.id.nav_favorites) {
                fragment = new FavoritesFragment();
            } else if (itemId == R.id.nav_trips) {
                fragment = new TripHistoryFragment();
            } else if (itemId == R.id.nav_profile) {
                fragment = new ProfileFragment();
            }

            if (fragment != null) {
                loadFragment(fragment);
                return true;
            }
            return false;
        });
    }

    /**
     * Handle back press:
     * - If RouteDetails is showing (back stack has entries), pop it and show bottom nav
     * - Otherwise, default behavior (exit app)
     */
    private void setupBackPressHandler() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (getSupportFragmentManager().getBackStackEntryCount() > 0) {
                    getSupportFragmentManager().popBackStack();
                } else {
                    finish();
                }
            }
        });
    }

    /**
     * Listen for back stack changes to show/hide bottom nav.
     * Bottom nav is hidden when RouteDetailsFragment is showing.
     */
    private void setupBackStackListener() {
        getSupportFragmentManager().addOnBackStackChangedListener(() -> {
            Fragment current = getSupportFragmentManager().findFragmentById(R.id.fragment_container);
            if (current instanceof RouteDetailsFragment) {
                binding.bottomNav.setVisibility(View.GONE);
            } else {
                binding.bottomNav.setVisibility(View.VISIBLE);
            }
        });
    }

    private void loadFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .commit();
    }
}
