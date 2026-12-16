
package com.example.sample;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {

        if (intent == null ||
                !Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            return;
        }

        SharedPreferences preferences =
                context.getSharedPreferences(
                        "VehoraData",
                        Context.MODE_PRIVATE
                );

        String service = preferences.getString("service", "");
        long dueDate = preferences.getLong("date", -1);

        if (!service.isEmpty() && dueDate >= 0) {

            ReminderReceiver.createNotificationChannel(context);

            ReminderReceiver.scheduleReminder(context, dueDate);
        }
    }
}
