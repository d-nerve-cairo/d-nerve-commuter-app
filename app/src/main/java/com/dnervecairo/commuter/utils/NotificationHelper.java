package com.dnervecairo.commuter.utils;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;

import androidx.core.app.NotificationCompat;

import com.dnervecairo.commuter.R;
import com.dnervecairo.commuter.activities.MainActivity;

/**
 * Helper class for showing local notifications from within the app.
 * Adopted structural improvement from the driver app.
 */
public class NotificationHelper {

    private final Context context;
    private final NotificationManager notificationManager;

    public NotificationHelper(Context context) {
        this.context = context;
        this.notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        createChannels();
    }

    /**
     * Create notification channels for Android O+
     */
    private void createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // ETA channel
            NotificationChannel etaChannel = new NotificationChannel(
                    Constants.CHANNEL_ID_ETA,
                    "ETA Updates",
                    NotificationManager.IMPORTANCE_HIGH
            );
            etaChannel.setDescription("Notifications about route estimated arrival times");
            notificationManager.createNotificationChannel(etaChannel);

            // Trip channel
            NotificationChannel tripChannel = new NotificationChannel(
                    Constants.CHANNEL_ID_TRIP,
                    "Trip Notifications",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            tripChannel.setDescription("Notifications about your active trips");
            notificationManager.createNotificationChannel(tripChannel);

            // General channel
            NotificationChannel generalChannel = new NotificationChannel(
                    Constants.CHANNEL_ID_GENERAL,
                    "General",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            generalChannel.setDescription("General app notifications");
            notificationManager.createNotificationChannel(generalChannel);
        }
    }

    /**
     * Show an ETA update notification
     */
    public void showEtaNotification(String routeName, String etaText) {
        String title = "Bus Arriving Soon! 🚌";
        String body = routeName + " is arriving in " + etaText;
        
        showNotification(title, body, Constants.CHANNEL_ID_ETA, 2001);
    }

    /**
     * Show a trip started notification
     */
    public void showTripStartedNotification(String destination) {
        String title = "Trip Started 📍";
        String body = "Heading to " + destination;
        
        // Show ongoing notification
        showNotification(title, body, Constants.CHANNEL_ID_TRIP, 2002);
    }

    /**
     * Show a generic notification
     */
    public void showNotification(String title, String body, String channelId, int notificationId) {
        Intent intent = new Intent(context, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_ONE_SHOT | PendingIntent.FLAG_IMMUTABLE
        );

        Uri defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.mipmap.ic_launcher) // Use app icon for now
                .setContentTitle(title)
                .setContentText(body)
                .setAutoCancel(true)
                .setSound(defaultSoundUri)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent);

        notificationManager.notify(notificationId, builder.build());
    }
}
