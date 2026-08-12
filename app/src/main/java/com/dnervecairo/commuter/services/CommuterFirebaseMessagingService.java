package com.dnervecairo.commuter.services;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;

import com.dnervecairo.commuter.R;
import com.dnervecairo.commuter.activities.MainActivity;
import com.dnervecairo.commuter.api.ApiClient;
import com.dnervecairo.commuter.api.responses.ApiResponse;
import com.dnervecairo.commuter.utils.Constants;
import com.dnervecairo.commuter.utils.SessionManager;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

import java.util.Map;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Handles incoming FCM push messages for commuters.
 * Channels: ETA alerts, trip updates, general (favorite route driver active).
 */
public class CommuterFirebaseMessagingService extends FirebaseMessagingService {

    private static final String TAG = "CommuterFCM";

    @Override
    public void onNewToken(@NonNull String token) {
        super.onNewToken(token);
        Log.d(TAG, "FCM Token refreshed");

        // Save locally
        SessionManager session = SessionManager.getInstance(this);
        session.saveFcmToken(token);

        // Upload to backend if already logged in
        String commuterId = session.getCommuterId();
        if (commuterId != null) {
            uploadTokenToServer(this, token);
        }
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage remoteMessage) {
        super.onMessageReceived(remoteMessage);
        Log.d(TAG, "Message from: " + remoteMessage.getFrom());

        // Notification payload (sent when app is in foreground only)
        if (remoteMessage.getNotification() != null) {
            String title = remoteMessage.getNotification().getTitle();
            String body  = remoteMessage.getNotification().getBody();
            showNotification(title, body, Constants.CHANNEL_ID_GENERAL, 3001);
        }

        // Data payload (always delivered regardless of app state)
        if (!remoteMessage.getData().isEmpty()) {
            handleDataMessage(remoteMessage.getData());
        }
    }

    private void handleDataMessage(Map<String, String> data) {
        String type  = data.get("type");
        String title = data.get("title");
        String body  = data.get("body");

        if (type == null) {
            showNotification(title, body, Constants.CHANNEL_ID_GENERAL, 3001);
            return;
        }

        switch (type) {
            case "favorite_route_active":
                // C6: driver went active on a route the commuter favorited
                handleFavoriteRouteActive(data);
                break;
            case "eta_update":
                showNotification(title, body, Constants.CHANNEL_ID_ETA, 3002);
                break;
            case "trip_update":
                showNotification(title, body, Constants.CHANNEL_ID_TRIP, 3003);
                break;
            default:
                showNotification(title, body, Constants.CHANNEL_ID_GENERAL, 3001);
        }
    }

    private void handleFavoriteRouteActive(Map<String, String> data) {
        String routeName  = data.get("route_name");
        String driverName = data.get("driver_name");
        String notifTitle = "🚐 Bus on your route!";
        String notifBody  = driverName + " is now driving " + routeName;
        showNotification(notifTitle, notifBody, Constants.CHANNEL_ID_ETA, 3004);
    }

    // =========================================================================

    private void showNotification(String title, String body, String channelId, int notifId) {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                this, 0, intent,
                PendingIntent.FLAG_ONE_SHOT | PendingIntent.FLAG_IMMUTABLE);

        Uri soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, channelId)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title != null ? title : getString(R.string.app_name))
                .setContentText(body)
                .setAutoCancel(true)
                .setSound(soundUri)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent);

        NotificationManager nm =
                (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            createChannels(nm);
        }

        nm.notify(notifId, builder.build());
    }

    private void createChannels(NotificationManager nm) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;

        NotificationChannel eta = new NotificationChannel(
                Constants.CHANNEL_ID_ETA, "ETA Updates", NotificationManager.IMPORTANCE_HIGH);
        eta.setDescription("Driver ETA and arrival alerts");
        nm.createNotificationChannel(eta);

        NotificationChannel trip = new NotificationChannel(
                Constants.CHANNEL_ID_TRIP, "Trip Updates", NotificationManager.IMPORTANCE_DEFAULT);
        trip.setDescription("Trip status notifications");
        nm.createNotificationChannel(trip);

        NotificationChannel general = new NotificationChannel(
                Constants.CHANNEL_ID_GENERAL, "General", NotificationManager.IMPORTANCE_DEFAULT);
        general.setDescription("General app notifications");
        nm.createNotificationChannel(general);
    }

    // =========================================================================

    /**
     * Fire-and-forget FCM token upload. Called on token refresh and after login.
     * Uses authenticated client since PUT /commuters/fcm-token requires Bearer token.
     */
    public static void uploadTokenToServer(android.content.Context ctx, String token) {
        ApiClient.getAuthenticatedApiService(ctx)
                .updateFcmToken(token)
                .enqueue(new Callback<ApiResponse>() {
                    @Override
                    public void onResponse(Call<ApiResponse> call, Response<ApiResponse> response) {
                        Log.d(TAG, "Commuter FCM token uploaded: " + response.isSuccessful());
                    }

                    @Override
                    public void onFailure(Call<ApiResponse> call, Throwable t) {
                        Log.w(TAG, "Token upload failed (retried on next refresh)", t);
                    }
                });
    }
}
