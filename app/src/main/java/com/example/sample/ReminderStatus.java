
package com.example.sample;

import java.util.Calendar;

public class ReminderStatus {

    public enum Status {
        UPCOMING,
        DUE_TODAY,
        OVERDUE
    }

    public static Status getStatus(long dueDate, long currentDate) {

        Calendar due = Calendar.getInstance();
        due.setTimeInMillis(dueDate);
        clearTime(due);

        Calendar today = Calendar.getInstance();
        today.setTimeInMillis(currentDate);
        clearTime(today);

        if (due.before(today)) {
            return Status.OVERDUE;
        } else if (due.equals(today)) {
            return Status.DUE_TODAY;
        } else {
            return Status.UPCOMING;
        }
    }

    private static void clearTime(Calendar calendar) {
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
    }
}
