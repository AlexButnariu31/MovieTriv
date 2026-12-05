package com.example.myapplication.util;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.example.myapplication.R;

/**
 * Notificarea zilnică de reamintire: canalul de notificări și notificarea propriu-zisă.
 * Atingerea notificării deschide aplicația ca iconița din launcher (ecranul de pornire trece
 * singur la ecranul principal dacă utilizatorul este autentificat).
 */
public final class NotificationHelper {

    public static final String CHANNEL_REMINDER = "daily_reminder";
    private static final int REMINDER_NOTIFICATION_ID = 1;

    private NotificationHelper() {
    }

    /** Creează canalul (o singură dată; apelurile următoare nu schimbă nimic). */
    public static void createChannel(@NonNull Context context) {
        NotificationChannel channel = new NotificationChannel(CHANNEL_REMINDER,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT);
        channel.setDescription(context.getString(R.string.notification_channel_description));
        NotificationManager manager = context.getSystemService(NotificationManager.class);
        if (manager != null) {
            manager.createNotificationChannel(channel);
        }
    }

    /**
     * Spune dacă aplicația poate afișa notificări: de la Android 13 trebuie permisiunea
     * POST_NOTIFICATIONS, iar utilizatorul le poate opri oricând din setările telefonului.
     */
    public static boolean canPostNotifications(@NonNull Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled();
    }

    /** Afișează notificarea „Este timpul pentru o rundă de trivia!”, dacă este permis. */
    public static void showReminder(@NonNull Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        Intent open = context.getPackageManager().getLaunchIntentForPackage(context.getPackageName());
        if (open == null) {
            return;
        }
        // ca atingerea iconiței: aduce în față aplicația deja deschisă, fără să întrerupă un joc
        open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        PendingIntent contentIntent = PendingIntent.getActivity(context, 0, open,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_REMINDER)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(context.getString(R.string.app_name))
                .setContentText(context.getString(R.string.notification_reminder_text))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(contentIntent)
                .setAutoCancel(true);
        NotificationManagerCompat.from(context).notify(REMINDER_NOTIFICATION_ID, builder.build());
    }
}
