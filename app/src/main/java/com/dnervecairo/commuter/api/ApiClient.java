package com.dnervecairo.commuter.api;

import android.content.Context;

import com.dnervecairo.commuter.utils.Constants;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Singleton API client with Retrofit configuration.
 * Includes auth interceptor and logging.
 */
public class ApiClient {

    private static Retrofit retrofit = null;
    private static Retrofit authenticatedRetrofit = null;
    private static ApiService apiService = null;
    private static ApiService authenticatedApiService = null;

    /**
     * Get basic Retrofit instance (no auth).
     * Use for login/register endpoints.
     */
    public static synchronized Retrofit getClient() {
        if (retrofit == null) {
            HttpLoggingInterceptor loggingInterceptor = new HttpLoggingInterceptor();
            loggingInterceptor.setLevel(HttpLoggingInterceptor.Level.BODY);

            OkHttpClient client = new OkHttpClient.Builder()
                    .connectTimeout(Constants.CONNECT_TIMEOUT, TimeUnit.SECONDS)
                    .readTimeout(Constants.READ_TIMEOUT, TimeUnit.SECONDS)
                    .writeTimeout(Constants.WRITE_TIMEOUT, TimeUnit.SECONDS)
                    .addInterceptor(loggingInterceptor)
                    .build();

            retrofit = new Retrofit.Builder()
                    .baseUrl(Constants.BASE_URL)
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
        }
        return retrofit;
    }

    /**
     * Get authenticated Retrofit instance.
     * Automatically adds Bearer token to requests.
     */
    public static synchronized Retrofit getAuthenticatedClient(Context context) {
        if (authenticatedRetrofit == null) {
            HttpLoggingInterceptor loggingInterceptor = new HttpLoggingInterceptor();
            loggingInterceptor.setLevel(HttpLoggingInterceptor.Level.BODY);

            OkHttpClient client = new OkHttpClient.Builder()
                    .connectTimeout(Constants.CONNECT_TIMEOUT, TimeUnit.SECONDS)
                    .readTimeout(Constants.READ_TIMEOUT, TimeUnit.SECONDS)
                    .writeTimeout(Constants.WRITE_TIMEOUT, TimeUnit.SECONDS)
                    .addInterceptor(new AuthInterceptor(context))
                    .addInterceptor(loggingInterceptor)
                    .build();

            authenticatedRetrofit = new Retrofit.Builder()
                    .baseUrl(Constants.BASE_URL)
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
        }
        return authenticatedRetrofit;
    }

    /**
     * Get ApiService instance (no auth).
     */
    public static synchronized ApiService getApiService() {
        if (apiService == null) {
            apiService = getClient().create(ApiService.class);
        }
        return apiService;
    }

    /**
     * Get authenticated ApiService instance.
     */
    public static synchronized ApiService getAuthenticatedApiService(Context context) {
        if (authenticatedApiService == null) {
            authenticatedApiService = getAuthenticatedClient(context).create(ApiService.class);
        }
        return authenticatedApiService;
    }

    /**
     * Reset clients (call when user logs out or token changes).
     */
    public static synchronized void resetClients() {
        authenticatedRetrofit = null;
        authenticatedApiService = null;
    }

    /**
     * Reset all clients (for testing or complete reset).
     */
    public static synchronized void resetAll() {
        retrofit = null;
        authenticatedRetrofit = null;
        apiService = null;
        authenticatedApiService = null;
    }
}
