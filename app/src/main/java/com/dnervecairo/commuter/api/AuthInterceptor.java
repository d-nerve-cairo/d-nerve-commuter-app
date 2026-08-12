package com.dnervecairo.commuter.api;

import android.content.Context;

import androidx.annotation.NonNull;

import com.dnervecairo.commuter.utils.SessionManager;

import java.io.IOException;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

/**
 * OkHttp Interceptor that automatically adds auth token to requests.
 */
public class AuthInterceptor implements Interceptor {

    private final SessionManager sessionManager;

    public AuthInterceptor(Context context) {
        this.sessionManager = SessionManager.getInstance(context);
    }

    @NonNull
    @Override
    public Response intercept(@NonNull Chain chain) throws IOException {
        Request originalRequest = chain.request();
        
        // Skip auth for login/register endpoints
        String path = originalRequest.url().encodedPath();
        if (isAuthEndpoint(path)) {
            return chain.proceed(originalRequest);
        }

        // Add token if available
        String token = sessionManager.getToken();
        if (token != null && !token.isEmpty()) {
            Request authenticatedRequest = originalRequest.newBuilder()
                    .header("Authorization", "Bearer " + token)
                    .build();
            return chain.proceed(authenticatedRequest);
        }

        return chain.proceed(originalRequest);
    }

    private boolean isAuthEndpoint(String path) {
        return path.contains("/login") || 
               path.contains("/register") ||
               path.contains("/refresh");
    }
}
