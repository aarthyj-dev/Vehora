
package com.example.sample;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Build;

import java.util.Calendar;

public class ReminderReceiver extends BroadcastReceiver {

    private static final String PREF_NAME = "VehoraData";
    private static final String KEY_SERVICE = "service";
    private static final String KEY_DATE = "date";

    private static final String CHANNEL_ID = "vehora_service_channel";
    private static final int NOTIFICATION_ID = 1001;

    private static final int ALARM_REQUEST = 1001;
    private static final int RESOLVED_REQUEST = 1002;
    private static final int OPEN_REQUEST = 1003;

    public static final String ACTION_ALARM =
            "com.example.sample.ACTION_REMINDER_ALARM";

    public static final String ACTION_RESOLVED =
            "com.example.sample.ACTION_REMINDER_RESOLVED";

    public static final String ACTION_REMINDER_UPDATED =
            "com.example.sample.ACTION_REMINDER_UPDATED";
    public static void createNotificationChannel(Context context) {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {

            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Vehora Maintenance Reminders",
                    NotificationManager.IMPORTANCE_HIGH
            );

            channel.setDescription(
                    "Notifications for vehicle maintenance due dates"
            );

            channel.setLockscreenVisibility(
                    Notification.VISIBILITY_PUBLIC
            );

            NotificationManager manager =
                    (NotificationManager) context.getSystemService(
                            Context.NOTIFICATION_SERVICE
                    );

            manager.createNotificationChannel(channel);
        }
    }

    public static void scheduleReminder(Context context, long dueDate) {

        Calendar due = Calendar.getInstance();
        due.setTimeInMillis(dueDate);

        due.set(Calendar.HOUR_OF_DAY, 0);
        due.set(Calendar.MINUTE, 0);
        due.set(Calendar.SECOND, 0);
        due.set(Calendar.MILLISECOND, 0);

        long triggerTime = due.getTimeInMillis();

        // If the due date is today or in the past,
        // show the notification as soon as possible.
        if (triggerTime <= System.currentTimeMillis()) {
            triggerTime = System.currentTimeMillis() + 1000;
        }

        Intent intent = new Intent(context, ReminderReceiver.class);
        intent.setAction(ACTION_ALARM);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                ALARM_REQUEST,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT |
                        PendingIntent.FLAG_IMMUTABLE
        );

        AlarmManager alarmManager =
                (AlarmManager) context.getSystemService(
                        Context.ALARM_SERVICE
                );

        if (alarmManager != null) {

            alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerTime,
                    pendingIntent
            );
        }
    }

    public static void cancelReminder(Context context) {

        Intent intent = new Intent(context, ReminderReceiver.class);
        intent.setAction(ACTION_ALARM);

        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                ALARM_REQUEST,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT |
                        PendingIntent.FLAG_IMMUTABLE
        );

        AlarmManager alarmManager =
                (AlarmManager) context.getSystemService(
                        Context.ALARM_SERVICE
                );

        if (alarmManager != null) {
            alarmManager.cancel(pendingIntent);
        }

        NotificationManager manager =
                (NotificationManager) context.getSystemService(
                        Context.NOTIFICATION_SERVICE
                );

        if (manager != null) {
            manager.cancel(NOTIFICATION_ID);
        }
    }

    @Override
    public void onReceive(Context context, Intent intent) {

        if (intent == null || intent.getAction() == null) {
            return;
        }

        if (ACTION_RESOLVED.equals(intent.getAction())) {

            SharedPreferences preferences =
                    context.getSharedPreferences(
                            PREF_NAME,
                            Context.MODE_PRIVATE
                    );

            // Remove the saved reminder.
            preferences.edit().clear().apply();

            // Cancel the notification and scheduled alarm.
            cancelReminder(context);

            // Tell MainActivity to refresh its dashboard.
            Intent updateIntent = new Intent(ACTION_REMINDER_UPDATED);
            updateIntent.setPackage(context.getPackageName());
            context.sendBroadcast(updateIntent);

            return;
        }

        if (ACTION_ALARM.equals(intent.getAction())) {

            SharedPreferences preferences =
                    context.getSharedPreferences(
                            PREF_NAME,
                            Context.MODE_PRIVATE
                    );

            String service = preferences.getString(KEY_SERVICE, "");
            long dueDate = preferences.getLong(KEY_DATE, -1);

            if (service.isEmpty() || dueDate < 0) {
                cancelReminder(context);
                return;
            }

            // If the alarm fires before the due date,
            // schedule it again for the correct date.
            Calendar due = Calendar.getInstance();
            due.setTimeInMillis(dueDate);
            clearTime(due);

            Calendar today = Calendar.getInstance();
            clearTime(today);

            if (due.after(today)) {
                scheduleReminder(context, dueDate);
                return;
            }

            showNotification(context, service, dueDate);
        }
    }

    private static void showNotification(
            Context context,
            String service,
            long dueDate) {

        createNotificationChannel(context);

        Calendar due = Calendar.getInstance();
        due.setTimeInMillis(dueDate);
        clearTime(due);

        Calendar today = Calendar.getInstance();
        clearTime(today);

        boolean overdue = due.before(today);

        int color = overdue
                ? Color.rgb(220, 38, 38)
                : Color.rgb(249, 115, 22);

        String status = overdue ? "OVERDUE" : "DUE TODAY";

        Intent openIntent = new Intent(context, MainActivity.class);
        openIntent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TOP
        );

        PendingIntent openPendingIntent = PendingIntent.getActivity(
                context,
                OPEN_REQUEST,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT |
                        PendingIntent.FLAG_IMMUTABLE
        );

        Intent resolvedIntent = new Intent(context, ReminderReceiver.class);
        resolvedIntent.setAction(ACTION_RESOLVED);

        PendingIntent resolvedPendingIntent =
                PendingIntent.getBroadcast(
                        context,
                        RESOLVED_REQUEST,
                        resolvedIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT |
                                PendingIntent.FLAG_IMMUTABLE
                );

        Notification.Builder builder;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            builder = new Notification.Builder(context, CHANNEL_ID);
        } else {
            builder = new Notification.Builder(context);
            builder.setPriority(Notification.PRIORITY_HIGH);
        }

        builder.setSmallIcon(R.drawable.ic_notification)
                .setContentTitle("Vehora - " + status)
                .setContentText(service + " maintenance requires attention.")
                .setStyle(
                        new Notification.BigTextStyle()
                                .bigText(
                                        service +
                                                " maintenance is " +
                                                status.toLowerCase() +
                                                ". Tap Resolved after completing the service."
                                )
                )
                .setColor(color)
                .setCategory(Notification.CATEGORY_REMINDER)
                .setContentIntent(openPendingIntent)
                .setAutoCancel(false)
                .setOngoing(true)
                .addAction(
                        android.R.drawable.checkbox_on_background,
                        "Resolved",
                        resolvedPendingIntent
                );

        NotificationManager manager =
                (NotificationManager) context.getSystemService(
                        Context.NOTIFICATION_SERVICE
                );

        if (manager != null) {
            try {
                manager.notify(NOTIFICATION_ID, builder.build());
            } catch (SecurityException ignored) {
                // Notification permission may not have been granted.
            }
        }
    }

    private static void clearTime(Calendar calendar) {

        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
    }
}
