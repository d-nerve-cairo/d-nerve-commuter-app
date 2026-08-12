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
import com.dnervecairo.commuter.databinding.ActivityLoginBinding;
import com.dnervecairo.commuter.utils.Constants;
import com.dnervecairo.commuter.utils.SessionManager;
import com.google.android.material.snackbar.Snackbar;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

import com.google.firebase.messaging.FirebaseMessaging;
import com.dnervecairo.commuter.services.CommuterFirebaseMessagingService;

public class LoginActivity extends AppCompatActivity {

    private static final String TAG = "LoginActivity";
    private ActivityLoginBinding binding;
    private SessionManager sessionManager;
    private ApiService apiService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = SessionManager.getInstance(this);
        apiService = ApiClient.getApiService();

        setupUI();
        setupListeners();
    }

    private void setupUI() {
        // Clear errors on typing
        binding.etEmail.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                binding.tilEmail.setError(null);
            }
        });
        binding.etPassword.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                binding.tilPassword.setError(null);
            }
        });
    }

    private void setupListeners() {
        binding.btnLogin.setOnClickListener(v -> attemptLogin());

        binding.tvSignUp.setOnClickListener(v -> {
            startActivity(new Intent(this, RegisterActivity.class));
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left);
        });

        binding.tvForgotPassword.setOnClickListener(v -> {
            Toast.makeText(this, R.string.auth_forgot_password, Toast.LENGTH_SHORT).show();
        });
    }

    private void attemptLogin() {
        String email = binding.etEmail.getText().toString().trim();
        String password = binding.etPassword.getText().toString().trim();

        // Validate
        if (email.isEmpty()) {
            binding.tilEmail.setError(getString(R.string.error_email_required));
            binding.etEmail.requestFocus();
            return;
        }
        if (!email.matches(Constants.EMAIL_PATTERN)) {
            binding.tilEmail.setError(getString(R.string.error_email_invalid));
            binding.etEmail.requestFocus();
            return;
        }
        if (password.isEmpty()) {
            binding.tilPassword.setError(getString(R.string.error_password_required));
            binding.etPassword.requestFocus();
            return;
        }

        setLoading(true);

        CommuterAuthRequest request = new CommuterAuthRequest(email, password);
        apiService.login(request).enqueue(new Callback<CommuterAuthResponse>() {
            @Override
            public void onResponse(Call<CommuterAuthResponse> call, Response<CommuterAuthResponse> response) {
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
                } else {
                    showError(getString(R.string.error_login_failed));
                }
            }

            @Override
            public void onFailure(Call<CommuterAuthResponse> call, Throwable t) {
                setLoading(false);
                Log.e(TAG, "Login failed", t);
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

        Toast.makeText(this, R.string.success_login, Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    }

    private void setLoading(boolean loading) {
        binding.btnLogin.setEnabled(!loading);
        binding.progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnLogin.setText(loading ? "" : getString(R.string.auth_login));
    }

    private void showError(String message) {
        Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG)
                .setBackgroundTint(getColor(R.color.error))
                .setTextColor(getColor(R.color.on_error))
                .show();
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onBackPressed() {
        super.onBackPressed();
        finishAffinity();
    }

    /** Simple TextWatcher that only requires afterTextChanged */
    private abstract static class SimpleTextWatcher implements TextWatcher {
        @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
        @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
    }
}
