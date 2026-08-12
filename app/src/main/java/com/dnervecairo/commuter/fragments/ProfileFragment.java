package com.dnervecairo.commuter.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.dnervecairo.commuter.R;
import com.dnervecairo.commuter.activities.LoginActivity;
import com.dnervecairo.commuter.api.ApiClient;
import com.dnervecairo.commuter.databinding.FragmentProfileBinding;
import com.dnervecairo.commuter.models.CommuterProfile;
import com.dnervecairo.commuter.utils.LocaleHelper;
import com.dnervecairo.commuter.utils.NetworkUtils;
import com.dnervecairo.commuter.utils.SessionManager;
import com.dnervecairo.commuter.utils.ThemeHelper;
import com.google.android.material.snackbar.Snackbar;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Profile fragment with user info, settings, and preferences.
 */
public class ProfileFragment extends Fragment {

    private FragmentProfileBinding binding;
    private SessionManager sessionManager;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        sessionManager = SessionManager.getInstance(requireContext());

        setupSettingsRows();
        setupUI();
        setupListeners();
        loadProfile();
        startEntryAnimations();
    }

    private void setupSettingsRows() {
        configureRow(binding.personalInfoRow.getRoot(),
                R.drawable.ic_person_outline, getString(R.string.profile_personal_info));

        configureRow(binding.tripHistoryRow.getRoot(),
                R.drawable.ic_trip_history, getString(R.string.profile_trip_history));

        configureRow(binding.helpCenterRow.getRoot(),
                R.drawable.ic_help, getString(R.string.profile_help_center));

        configureRow(binding.contactSupportRow.getRoot(),
                R.drawable.ic_email, getString(R.string.profile_contact_support));

        configureRow(binding.privacyPolicyRow.getRoot(),
                R.drawable.ic_privacy, getString(R.string.profile_privacy_policy));

        configureRow(binding.termsRow.getRoot(),
                R.drawable.ic_description, getString(R.string.profile_terms));
    }

    private void configureRow(View rowView, int iconRes, String title) {
        ImageView icon = rowView.findViewById(R.id.row_icon);
        TextView titleView = rowView.findViewById(R.id.row_title);
        if (icon != null) icon.setImageResource(iconRes);
        if (titleView != null) titleView.setText(title);
    }

    private void setupUI() {
        binding.userName.setText(sessionManager.getFullName());
        binding.userEmail.setText(sessionManager.getEmail());

        String initials = getInitials(sessionManager.getFirstName(), sessionManager.getLastName());
        binding.avatarText.setText(initials);

        binding.darkModeSwitch.setChecked(ThemeHelper.isDarkModeEnabled(requireContext()));
        binding.notificationsSwitch.setChecked(sessionManager.isNotificationsEnabled());

        String currentLang = LocaleHelper.getCurrentLanguage(requireContext());
        binding.languageValue.setText(currentLang.equals("ar")
                ? getString(R.string.settings_language_arabic)
                : getString(R.string.settings_language_english));

        try {
            String version = requireContext().getPackageManager()
                    .getPackageInfo(requireContext().getPackageName(), 0).versionName;
            binding.versionValue.setText(version);
        } catch (Exception e) {
            binding.versionValue.setText("1.0.0");
        }
    }

    private void setupListeners() {
        // Edit profile
        binding.editProfileButton.setOnClickListener(v ->
                Snackbar.make(binding.getRoot(),
                        getString(R.string.coming_soon), Snackbar.LENGTH_SHORT).show());

        // Personal info
        binding.personalInfoRow.getRoot().setOnClickListener(v ->
                Snackbar.make(binding.getRoot(),
                        getString(R.string.coming_soon), Snackbar.LENGTH_SHORT).show());

        // Trip history — opens TripHistoryFragment
        binding.tripHistoryRow.getRoot().setOnClickListener(v -> {
            TripHistoryFragment historyFragment = new TripHistoryFragment();
            getParentFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container, historyFragment)
                    .addToBackStack("trip_history")
                    .commit();
        });

        // Dark mode toggle
        binding.darkModeSwitch.setOnCheckedChangeListener((buttonView, isChecked) ->
                ThemeHelper.setDarkMode(requireContext(), isChecked));

        // Notifications toggle
        binding.notificationsSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            sessionManager.setNotificationsEnabled(isChecked);
            Snackbar.make(binding.getRoot(),
                    isChecked ? getString(R.string.profile_notifications_on)
                            : getString(R.string.profile_notifications_off),
                    Snackbar.LENGTH_SHORT).show();
        });

        // Language
        binding.languageRow.setOnClickListener(v -> showLanguageDialog());

        // Help center
        binding.helpCenterRow.getRoot().setOnClickListener(v ->
                Snackbar.make(binding.getRoot(),
                        getString(R.string.coming_soon), Snackbar.LENGTH_SHORT).show());

        // Contact support
        binding.contactSupportRow.getRoot().setOnClickListener(v ->
                Snackbar.make(binding.getRoot(),
                        getString(R.string.coming_soon), Snackbar.LENGTH_SHORT).show());

        // Privacy policy
        binding.privacyPolicyRow.getRoot().setOnClickListener(v ->
                Snackbar.make(binding.getRoot(),
                        getString(R.string.coming_soon), Snackbar.LENGTH_SHORT).show());

        // Terms of service
        binding.termsRow.getRoot().setOnClickListener(v ->
                Snackbar.make(binding.getRoot(),
                        getString(R.string.coming_soon), Snackbar.LENGTH_SHORT).show());

        // Logout
        binding.logoutButton.setOnClickListener(v -> showLogoutDialog());
    }

    private void startEntryAnimations() {
        binding.profileHeader.setAlpha(0f);
        binding.profileHeader.setTranslationY(-30);
        binding.profileHeader.animate()
                .alpha(1f).translationY(0)
                .setDuration(300).start();

        View[] sections = {
                binding.accountSection,
                binding.preferencesSection,
                binding.supportSection,
                binding.aboutSection,
                binding.logoutButton
        };

        for (int i = 0; i < sections.length; i++) {
            View section = sections[i];
            section.setAlpha(0f);
            section.setTranslationY(30);
            section.animate()
                    .alpha(1f).translationY(0)
                    .setDuration(300)
                    .setStartDelay(100L + (i * 50L))
                    .start();
        }
    }

    private void loadProfile() {
        if (!NetworkUtils.isNetworkAvailable(requireContext())) return;

        ApiClient.getAuthenticatedApiService(requireContext())
                .getProfile()
                .enqueue(new Callback<CommuterProfile>() {
                    @Override
                    public void onResponse(Call<CommuterProfile> call, Response<CommuterProfile> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            updateProfileUI(response.body());
                        }
                    }

                    @Override
                    public void onFailure(Call<CommuterProfile> call, Throwable t) {}
                });
    }

    private void updateProfileUI(CommuterProfile profile) {
        if (binding == null) return;

        binding.userName.setText(profile.getFullName());
        binding.userEmail.setText(profile.getEmail());
        binding.avatarText.setText(profile.getInitials());

        if (profile.getTotalTrips() > 0) {
            binding.tripsCount.setText(getString(R.string.profile_trips_count, profile.getTotalTrips()));
            binding.tripsCount.setVisibility(View.VISIBLE);
        }

        sessionManager.updateProfile(
                profile.getFirstName(),
                profile.getLastName(),
                profile.getPhone());
    }

    private String getInitials(String firstName, String lastName) {
        StringBuilder initials = new StringBuilder();
        if (firstName != null && !firstName.isEmpty()) {
            initials.append(firstName.charAt(0));
        }
        if (lastName != null && !lastName.isEmpty()) {
            initials.append(lastName.charAt(0));
        }
        return initials.length() > 0 ? initials.toString().toUpperCase() : "?";
    }

    private void showLanguageDialog() {
        String[] languages = {
                getString(R.string.settings_language_english),
                getString(R.string.settings_language_arabic)
        };

        String currentLang = LocaleHelper.getCurrentLanguage(requireContext());
        int selected = currentLang.equals("ar") ? 1 : 0;

        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.settings_language)
                .setSingleChoiceItems(languages, selected, (dialog, which) -> {
                    dialog.dismiss();
                    String newLang = which == 1 ? "ar" : "en";
                    if (!newLang.equals(currentLang)) {
                        sessionManager.setLanguage(newLang);
                        LocaleHelper.setLocale(requireContext(), newLang);
                        requireActivity().recreate();
                    }
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void showLogoutDialog() {
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.confirm_logout_title)
                .setMessage(R.string.confirm_logout_message)
                .setPositiveButton(R.string.auth_logout, (dialog, which) -> performLogout())
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void performLogout() {
        sessionManager.logout();
        ApiClient.resetClients();

        Intent intent = new Intent(requireContext(), LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        requireActivity().finish();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
