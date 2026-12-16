
package com.example.sample;

import org.junit.Test;

import java.util.Calendar;

import static org.junit.Assert.assertEquals;

public class ReminderStatusTest {

    private long getDate(int daysFromToday) {

        Calendar calendar = Calendar.getInstance();

        calendar.add(Calendar.DAY_OF_YEAR, daysFromToday);

        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);

        return calendar.getTimeInMillis();
    }

    @Test
    public void futureDateShouldBeUpcoming() {

        long today = getDate(0);
        long tomorrow = getDate(1);

        assertEquals(
                ReminderStatus.Status.UPCOMING,
                ReminderStatus.getStatus(tomorrow, today)
        );
    }

    @Test
    public void todaysDateShouldBeDueToday() {

        long today = getDate(0);

        assertEquals(
                ReminderStatus.Status.DUE_TODAY,
                ReminderStatus.getStatus(today, today)
        );
    }

    @Test
    public void pastDateShouldBeOverdue() {

        long today = getDate(0);
        long yesterday = getDate(-1);

        assertEquals(
                ReminderStatus.Status.OVERDUE,
                ReminderStatus.getStatus(yesterday, today)
        );
    }

    @Test
    public void sameDayWithDifferentTimesShouldBeDueToday() {

        Calendar today = Calendar.getInstance();

        Calendar due = (Calendar) today.clone();
        due.set(Calendar.HOUR_OF_DAY, 23);
        due.set(Calendar.MINUTE, 59);
        due.set(Calendar.SECOND, 0);
        due.set(Calendar.MILLISECOND, 0);

        assertEquals(
                ReminderStatus.Status.DUE_TODAY,
                ReminderStatus.getStatus(
                        due.getTimeInMillis(),
                        today.getTimeInMillis()
                )
        );
    }

    @Test
    public void tomorrowWithDifferentTimeShouldBeUpcoming() {

        Calendar today = Calendar.getInstance();

        Calendar tomorrow = (Calendar) today.clone();
        tomorrow.add(Calendar.DAY_OF_YEAR, 1);
        tomorrow.set(Calendar.HOUR_OF_DAY, 0);
        tomorrow.set(Calendar.MINUTE, 0);
        tomorrow.set(Calendar.SECOND, 0);
        tomorrow.set(Calendar.MILLISECOND, 0);

        assertEquals(
                ReminderStatus.Status.UPCOMING,
                ReminderStatus.getStatus(
                        tomorrow.getTimeInMillis(),
                        today.getTimeInMillis()
                )
        );
    }
}
