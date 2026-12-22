package app.qincalendar;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import java.time.ZoneId;

/**
 * One exact wake-up per event with a reminder. Nothing runs between them. Also receives boot,
 * clock and update broadcasts to set the wake-ups again.
 */
public class Reminders extends BroadcastReceiver {
    private static final String ACTION_REMIND = "app.qincalendar.REMIND";
    private static final String CHANNEL = "events";

    @Override
    public void onReceive(Context c, Intent i) {
        if (!ACTION_REMIND.equals(i.getAction())) {
            for (Event e : Store.events(c)) schedule(c, e);
            return;
        }
        Event e = Store.event(c, i.getIntExtra("id", 0));
        if (e == null) return;
        show(c, e);
        schedule(c, e); // the next repeat, if any
    }

    static void createChannel(Context c) {
        c.getSystemService(NotificationManager.class).createNotificationChannel(
                new NotificationChannel(CHANNEL, "Event reminders", NotificationManager.IMPORTANCE_HIGH));
    }

    private static PendingIntent wake(Context c, int id) {
        Intent i = new Intent(c, Reminders.class).setAction(ACTION_REMIND).putExtra("id", id);
        return PendingIntent.getBroadcast(c, id, i,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    static void schedule(Context c, Event e) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        long t = e.nextReminder(System.currentTimeMillis(), ZoneId.systemDefault());
        if (t < 0) am.cancel(wake(c, e.id));
        else am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, wake(c, e.id));
    }

    static void cancel(Context c, int id) {
        c.getSystemService(AlarmManager.class).cancel(wake(c, id));
    }

    private static void show(Context c, Event e) {
        createChannel(c);
        PendingIntent open = PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class),
                PendingIntent.FLAG_IMMUTABLE);
        String when = e.minute < 0 ? "Today" : String.format(java.util.Locale.US, "Today %02d:%02d",
                e.minute / 60, e.minute % 60);
        c.getSystemService(NotificationManager.class).notify(e.id,
                new Notification.Builder(c, CHANNEL)
                        .setSmallIcon(R.drawable.ic_stat)
                        .setContentTitle(e.title.isEmpty() ? "Event" : e.title)
                        .setContentText(when)
                        .setCategory(Notification.CATEGORY_EVENT)
                        .setContentIntent(open)
                        .setAutoCancel(true)
                        .build());
    }
}
