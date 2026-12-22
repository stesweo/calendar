package app.qincalendar;

import android.content.Context;
import android.content.SharedPreferences;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** All persistence: one SharedPreferences file, no database, nothing leaves the phone. */
final class Store {
    private Store() {}

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences("cal", Context.MODE_PRIVATE);
    }

    static List<Event> events(Context c) {
        List<Event> out = new ArrayList<>();
        String s = sp(c).getString("events", "");
        if (!s.isEmpty()) {
            for (String part : s.split(";")) {
                try {
                    out.add(Event.decode(part));
                } catch (Exception ignored) {
                    // skip corrupt entry
                }
            }
        }
        out.sort((a, b) -> a.minute != b.minute ? a.minute - b.minute : a.id - b.id);
        return out;
    }

    static List<Event> on(List<Event> all, LocalDate d) {
        List<Event> out = new ArrayList<>();
        for (Event e : all) if (e.occursOn(d)) out.add(e);
        return out;
    }

    static Event event(Context c, int id) {
        for (Event e : events(c)) if (e.id == id) return e;
        return null;
    }

    /** Saves a new (id 0) or existing event. */
    static void save(Context c, Event event) {
        List<Event> list = events(c);
        if (event.id == 0) {
            event.id = sp(c).getInt("next_id", 1);
            sp(c).edit().putInt("next_id", event.id + 1).apply();
        }
        list.removeIf(e -> e.id == event.id);
        list.add(event);
        write(c, list);
    }

    static void delete(Context c, int id) {
        List<Event> list = events(c);
        list.removeIf(e -> e.id == id);
        write(c, list);
    }

    private static void write(Context c, List<Event> list) {
        StringBuilder sb = new StringBuilder();
        for (Event e : list) {
            if (sb.length() > 0) sb.append(';');
            sb.append(e.encode());
        }
        sp(c).edit().putString("events", sb.toString()).apply();
    }

    /** 0 = dark, 1 = light, 2 = follow system. */
    static int theme(Context c) { return sp(c).getInt("theme", 0); }
    static void setTheme(Context c, int v) { sp(c).edit().putInt("theme", v).apply(); }
}
