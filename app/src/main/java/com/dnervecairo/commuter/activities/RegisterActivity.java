package com.dnervecairo.commuter.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.dnervecairo.commuter.R;
import com.dnervecairo.commuter.api.ApiClient;
import com.dnervecairo.commuter.api.ApiService;
import com.dnervecairo.commuter.api.requests.CommuterAuthRequest;
import com.dnervecairo.commuter.api.responses.CommuterAuthResponse;
import com.dnervecairo.commuter.databinding.ActivityRegisterBinding;
import com.dnervecairo.commuter.utils.Constants;
import com.dnervecairo.commuter.utils.SessionManager;
import com.google.android.material.snackbar.Snackbar;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import com.google.firebase.messaging.FirebaseMessaging;
import com.dnervecairo.commuter.services.CommuterFirebaseMessagingService;

public class RegisterActivity extends AppCompatActivity {

    private static final String TAG = "RegisterActivity";
    private ActivityRegisterBinding binding;
    private SessionManager sessionManager;
    private ApiService apiService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = SessionManager.getInstance(this);
        apiService = ApiClient.getApiService();

        setupListeners();
    }

    private void setupListeners() {
        binding.btnRegister.setOnClickListener(v -> attemptRegister());

        binding.tvLogin.setOnClickListener(v -> {
            finish();
            overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right);
        });

        binding.toolbar.setNavigationOnClickListener(v -> {
            finish();
            overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right);
        });
    }

    private void attemptRegister() {
        String firstName = binding.etFirstName.getText().toString().trim();
        String lastName = binding.etLastName.getText().toString().trim();
        String email = binding.etEmail.getText().toString().trim();
        String phone = binding.etPhone.getText().toString().trim();
        String password = binding.etPassword.getText().toString().trim();
        String confirmPassword = binding.etConfirmPassword.getText().toString().trim();

        // Validate all fields
        boolean valid = true;

        if (firstName.isEmpty()) {
            binding.tilFirstName.setError(getString(R.string.error_first_name_required));
            valid = false;
        } else {
            binding.tilFirstName.setError(null);
        }

        if (lastName.isEmpty()) {
            binding.tilLastName.setError(getString(R.string.error_last_name_required));
            valid = false;
        } else {
            binding.tilLastName.setError(null);
        }

        if (email.isEmpty()) {
            binding.tilEmail.setError(getString(R.string.error_email_required));
            valid = false;
        } else if (!email.matches(Constants.EMAIL_PATTERN)) {
            binding.tilEmail.setError(getString(R.string.error_email_invalid));
            valid = false;
        } else {
            binding.tilEmail.setError(null);
        }

        if (password.isEmpty()) {
            binding.tilPassword.setError(getString(R.string.error_password_required));
            valid = false;
        } else if (password.length() < Constants.MIN_PASSWORD_LENGTH) {
            binding.tilPassword.setError(getString(R.string.error_password_short));
            valid = false;
        } else {
            binding.tilPassword.setError(null);
        }

        if (!confirmPassword.equals(password)) {
            binding.tilConfirmPassword.setError(getString(R.string.error_password_mismatch));
            valid = false;
        } else {
            binding.tilConfirmPassword.setError(null);
        }

        if (!valid) return;

        setLoading(true);

        CommuterAuthRequest request = CommuterAuthRequest.builder()
                .email(email)
                .password(password)
                .firstName(firstName)
                .lastName(lastName)
                .phone(phone.isEmpty() ? null : phone)
                .build();

        apiService.register(request).enqueue(new Callback<CommuterAuthResponse>() {
            @Override
            public void onResponse(Call<CommuterAuthResponse> call, Response<CommuterAuthResponse> response){
                setLoading(false);
                if (response.isSuccessful() && response.body() != null) {
                    CommuterAuthResponse authResponse = response.body();
                    if (authResponse.isValid()) {
                        sessionManager.createSessionFromResponse(authResponse);
                        ApiClient.resetClients();
                        navigateToMain();
                    } else {
                        showError(authResponse.getMessage());
                    }
                } else if (response.code() == 400) {
                    showError(getString(R.string.error_email_exists));
                } else {
                    showError(getString(R.string.error_register_failed));
                }
            }

            @Override
            public void onFailure(Call<CommuterAuthResponse> call, Throwable t) {
                setLoading(false);
                Log.e(TAG, "Register failed", t);
                if (t.getMessage() != null && t.getMessage().contains("Unable to resolve host")) {
                    showError(getString(R.string.error_network));
                } else {
                    showError(getString(R.string.error_generic));
                }
            }
        });
    }

    private void navigateToMain() {
        // Upload FCM token immediately
        String fcmToken = sessionManager.getFcmToken();
        if (fcmToken != null) {
            CommuterFirebaseMessagingService.uploadTokenToServer(this, fcmToken);
        } else {
            FirebaseMessaging.getInstance().getToken().addOnCompleteListener(task -> {
                if (task.isSuccessful() && task.getResult() != null) {
                    sessionManager.saveFcmToken(task.getResult());
                    CommuterFirebaseMessagingService.uploadTokenToServer(this, task.getResult());
                }
            });
        }

        Toast.makeText(this, R.string.success_register, Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    }

    private void setLoading(boolean loading) {
        binding.btnRegister.setEnabled(!loading);
        binding.progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnRegister.setText(loading ? "" : getString(R.string.auth_register));
    }

    private void showError(String message) {
        Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG)
                .setBackgroundTint(getColor(R.color.error))
                .setTextColor(getColor(R.color.on_error))
                .show();
    }
}
