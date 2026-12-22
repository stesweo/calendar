package app.qincalendar;

import android.net.Uri;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

/** One event. minute is minutes after midnight, or -1 for all day. */
final class Event {
    static final String[] REPEATS = {"Never", "Weekly", "Monthly", "Yearly"};
    /** All-day events remind at this time. */
    private static final int ALL_DAY_REMINDER = 9 * 60;

    int id;
    LocalDate date;
    int minute = -1;
    int repeat;
    boolean remind = true;
    String title = "";

    Event(LocalDate date) {
        this.date = date;
    }

    Event copy() {
        Event e = new Event(date);
        e.id = id;
        e.minute = minute;
        e.repeat = repeat;
        e.remind = remind;
        e.title = title;
        return e;
    }

    boolean occursOn(LocalDate d) {
        if (d.isBefore(date)) return false;
        switch (repeat) {
            case 1: return d.getDayOfWeek() == date.getDayOfWeek();
            case 2: return d.getDayOfMonth() == date.getDayOfMonth();
            case 3: return d.getDayOfMonth() == date.getDayOfMonth() && d.getMonth() == date.getMonth();
            default: return d.equals(date);
        }
    }

    /** Next reminder strictly after {@code now} (epoch millis), or -1 if none. */
    long nextReminder(long now, ZoneId zone) {
        if (!remind) return -1;
        int at = minute < 0 ? ALL_DAY_REMINDER : minute;
        LocalDate today = java.time.Instant.ofEpochMilli(now).atZone(zone).toLocalDate();
        LocalDate d = date.isAfter(today) ? date : today;
        // A yearly 29 February event can be eight years away.
        for (int i = 0; i <= 366 * 8 + 2; i++, d = d.plusDays(1)) {
            if (!occursOn(d)) continue;
            long t = LocalDateTime.of(d.getYear(), d.getMonthValue(), d.getDayOfMonth(), at / 60, at % 60)
                    .atZone(zone).toInstant().toEpochMilli();
            if (t > now) return t;
        }
        return -1;
    }

    String encode() {
        return id + "," + date.toEpochDay() + "," + minute + "," + repeat + "," + (remind ? 1 : 0)
                + "," + Uri.encode(title); // escapes the , and ; separators
    }

    static Event decode(String s) {
        String[] p = s.split(",");
        Event e = new Event(LocalDate.ofEpochDay(Long.parseLong(p[1])));
        e.id = Integer.parseInt(p[0]);
        e.minute = Integer.parseInt(p[2]);
        e.repeat = Integer.parseInt(p[3]);
        e.remind = p[4].equals("1");
        if (p.length > 5) e.title = Uri.decode(p[5]);
        return e;
    }
}
