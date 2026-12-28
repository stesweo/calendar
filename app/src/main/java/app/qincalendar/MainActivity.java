package app.qincalendar;

import android.os.SystemClock;
import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputFilter;
import android.text.InputType;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Four screens in one activity: year, month, day and event editor. Everything works from the
 * D-pad and number keys; Back goes up one level (and saves in the editor).
 */
public class MainActivity extends Activity {
    private static final int MONTH = 0, DAY = 1, EDIT = 2, YEAR = 3;

    private LinearLayout root;
    private int screen = MONTH;
    private LocalDate selected = LocalDate.now();
    private LocalDate today = LocalDate.now();

    private Event draft;
    private boolean touched; // a new event is only created if something was changed
    private boolean deleteArmed;
    private int typed; // digits typed into the time row
    private int typedCount;

    private Digits clock;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            LocalTime t = LocalTime.now();
            clock.setText(String.format(Locale.US, "%02d:%02d:%02d", hour(t.getHour()), t.getMinute(), t.getSecond()));
            if (!LocalDate.now().equals(today)) { // midnight passed
                today = LocalDate.now();
                if (screen != EDIT) render();
                return;
            }
            // Tick on uptime seconds, as Android's own clocks do, so both change together.
            handler.postAtTime(this, (SystemClock.uptimeMillis() / 1000 + 1) * 1000);
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        Theme.init(this);
        super.onCreate(b);
        if (b != null) selected = LocalDate.ofEpochDay(b.getLong("day", selected.toEpochDay()));
        getWindow().setStatusBarColor(Theme.surface);
        getWindow().setNavigationBarColor(Theme.surface);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putLong("day", selected.toEpochDay());
    }

    @Override
    protected void onResume() {
        super.onResume();
        today = LocalDate.now();
        render();
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(tick);
        super.onPause();
    }

    // ---- shared pieces ---------------------------------------------------------------------

    private boolean is24() {
        return android.text.format.DateFormat.is24HourFormat(this);
    }

    private int hour(int h24) {
        if (is24()) return h24;
        return h24 % 12 == 0 ? 12 : h24 % 12;
    }

    private String time(int minute) {
        if (minute < 0) return "ALL DAY";
        return String.format(Locale.US, "%02d:%02d", hour(minute / 60), minute % 60)
                + (is24() ? "" : minute < 720 ? " AM" : " PM");
    }

    private static String format(LocalDate d, String pattern) {
        return d.format(DateTimeFormatter.ofPattern(pattern, Locale.US)).toUpperCase(Locale.US);
    }

    private static LinearLayout.LayoutParams wide() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private static LinearLayout.LayoutParams fill() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
    }

    /** Rebuilds the current screen. */
    private void render() {
        root = Ui.column(this);
        root.setBackgroundColor(Theme.surface);
        root.setPadding(Theme.dp(8), Theme.dp(6), Theme.dp(8), Theme.dp(4));

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(Ui.text(this, format(today, "EEE d MMM"), 11, Theme.dim),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        clock = new Digits(this, 16, Theme.text);
        top.addView(clock);
        top.setPadding(0, 0, 0, Theme.dp(4));
        root.addView(top, wide());

        String hint;
        View focus;
        if (screen == MONTH) {
            focus = buildMonth();
            hint = "OK: day  0: new  1/3: mo  *: year  #: now";
        } else if (screen == YEAR) {
            focus = buildYear();
            hint = "Arrows: month  OK: open  7/9: year";
        } else if (screen == DAY) {
            focus = buildDay();
            hint = "OK: edit    0: new    Back: month";
        } else {
            focus = buildEdit();
            hint = "Up/Down: row    Back: save";
        }

        TextView keys = Ui.text(this, hint, 10, Theme.dim);
        keys.setGravity(Gravity.CENTER);
        keys.setPadding(Theme.dp(2), Theme.dp(4), Theme.dp(2), Theme.dp(4));
        root.addView(keys, wide());

        setContentView(root);
        if (focus != null) focus.requestFocus();
        handler.removeCallbacks(tick);
        tick.run();
    }

    /** Framed title block with an optional small status line. */
    private void heading(String big, String small) {
        LinearLayout box = Ui.column(this);
        box.setPadding(Theme.dp(12), Theme.dp(8), Theme.dp(8), Theme.dp(8));
        TextView t = Ui.text(this, big, 21, Theme.text);
        Ui.oneLine(t);
        box.addView(t);
        TextView sub = Ui.text(this, small, 10, Theme.dim);
        sub.setPadding(0, Theme.dp(5), 0, 0);
        box.addView(sub);
        LinearLayout.LayoutParams p = wide();
        p.bottomMargin = Theme.dp(5);
        root.addView(box, p);
    }

    /** Adds a scrolling column that takes the remaining height. */
    private LinearLayout list() {
        LinearLayout col = Ui.column(this);
        ScrollView s = new ScrollView(this);
        s.setVerticalScrollBarEnabled(false);
        s.addView(col);
        s.setBackground(Theme.card());
        s.setPadding(Theme.dp(3), 0, Theme.dp(3), Theme.dp(3));
        root.addView(s, fill());
        return col;
    }

    // ---- month -----------------------------------------------------------------------------

    private View buildMonth() {
        heading(format(selected, "MMMM"), selected.getYear() + "  \u00B7  Week "
                + selected.get(java.time.temporal.IsoFields.WEEK_OF_WEEK_BASED_YEAR));
        List<Event> events = Store.events(this);
        MonthView grid = new MonthView(this, selected, events, d -> {
            if (d.equals(selected)) open(DAY);
            else {
                selected = d;
                render();
            }
        });
        grid.setBackground(Theme.card());
        root.addView(grid, fill());

        // Two-line peek at the selected day
        List<Event> day = Store.on(events, selected);
        LinearLayout peek = Ui.column(this);
        peek.setPadding(Theme.dp(10), Theme.dp(5), Theme.dp(8), Theme.dp(7));
        peek.setBackground(Theme.card());
        for (int i = 0; i < 2; i++) {
            String line = " ";
            if (i < day.size()) {
                line = (day.get(i).minute < 0 ? "\u25A0 " : time(day.get(i).minute) + " ")
                        + (day.get(i).title.isEmpty() ? "Event" : day.get(i).title);
                if (i == 1 && day.size() > 2) line = "+" + (day.size() - 1) + " more";
            } else if (i == 0) {
                line = "> NO EVENTS_";
            }
            TextView t = Ui.text(this, line, 12, i < day.size() ? Theme.text : Theme.dim);
            Ui.oneLine(t);
            t.setPadding(0, Theme.dp(2), 0, 0);
            peek.addView(t);
        }
        LinearLayout.LayoutParams pp = wide();
        pp.topMargin = Theme.dp(4);
        pp.bottomMargin = Theme.dp(4);
        root.addView(peek, pp);
        return null; // the grid's cursor is the selected day, not view focus
    }

    // ---- year ------------------------------------------------------------------------------

    private View buildYear() {
        heading(String.valueOf(selected.getYear()), "CYCLE VIEW // 12 MONTHS");
        boolean[] marks = Store.yearMarks(Store.events(this), selected.getYear());
        root.addView(new YearView(this, selected, marks, month -> {
            if (month == selected.getMonthValue()) {
                open(MONTH);
            } else {
                moveMonth(month - selected.getMonthValue());
            }
        }), fill());
        return null; // the frame around a month is the cursor, not view focus
    }

    // ---- day -------------------------------------------------------------------------------

    private View buildDay() {
        heading(format(selected, "EEE d MMM"), "LOG " + selected.getYear());
        LinearLayout col = list();

        LinearLayout add = Ui.row(this);
        add.addView(Ui.text(this, "+ New event", 14, Theme.text));
        add.setOnClickListener(v -> edit(null));
        col.addView(add, Ui.rowLp());

        for (Event e : Store.on(Store.events(this), selected)) {
            LinearLayout r = Ui.row(this);
            r.setOrientation(LinearLayout.VERTICAL);
            r.setGravity(Gravity.START);
            TextView title = Ui.text(this, e.title.isEmpty() ? "Event" : e.title, 15, Theme.text);
            Ui.oneLine(title);
            r.addView(title);
            TextView sub = Ui.text(this, time(e.minute)
                    + (e.repeat > 0 ? " \u00B7 " + Event.REPEATS[e.repeat] : ""), 11, Theme.dim);
            sub.setPadding(0, Theme.dp(4), 0, 0);
            r.addView(sub);
            r.setOnClickListener(v -> edit(e));
            col.addView(r, Ui.rowLp());
        }
        return add;
    }

    // ---- editor ----------------------------------------------------------------------------

    private void edit(Event e) {
        draft = e == null ? new Event(selected) : e.copy();
        touched = false;
        deleteArmed = false;
        typedCount = 0;
        open(EDIT);
    }

    private TextView field(LinearLayout col, String label, String value) {
        LinearLayout r = Ui.row(this);
        r.addView(Ui.text(this, label, 14, Theme.text));
        TextView v = Ui.text(this, value, 14, Theme.text);
        v.setGravity(Gravity.END);
        Ui.oneLine(v);
        v.setPadding(Theme.dp(8), 0, 0, 0);
        r.addView(v, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        col.addView(r, Ui.rowLp());
        return v;
    }

    private View buildEdit() {
        heading(draft.id == 0 ? "NEW EVENT" : "EDIT EVENT", "> INPUT");
        LinearLayout col = list();

        TextView title = field(col, "Title", draft.title.isEmpty() ? "None" : draft.title);
        View titleRow = (View) title.getParent();
        titleRow.setOnClickListener(v -> askTitle(title));

        TextView date = field(col, "Date", format(draft.date, "d MMM yyyy"));
        ((View) date.getParent()).setOnKeyListener((v, k, ev) -> {
            if (ev.getAction() != KeyEvent.ACTION_DOWN) return false;
            if (k != KeyEvent.KEYCODE_DPAD_LEFT && k != KeyEvent.KEYCODE_DPAD_RIGHT) return false;
            draft.date = draft.date.plusDays(k == KeyEvent.KEYCODE_DPAD_LEFT ? -1 : 1);
            touched = true;
            date.setText(format(draft.date, "d MMM yyyy"));
            return true;
        });

        // Time: OK toggles all day; Left/Right step 5 minutes; four digits type a 24-hour time.
        TextView time = field(col, "Time", time(draft.minute));
        View timeRow = (View) time.getParent();
        timeRow.setOnClickListener(v -> setMinute(time, draft.minute < 0 ? 9 * 60 : -1));
        timeRow.setOnKeyListener((v, k, ev) -> {
            if (ev.getAction() != KeyEvent.ACTION_DOWN) return false;
            if (k == KeyEvent.KEYCODE_DPAD_LEFT || k == KeyEvent.KEYCODE_DPAD_RIGHT) {
                int step = k == KeyEvent.KEYCODE_DPAD_LEFT ? -5 : 5;
                int from = draft.minute < 0 ? 9 * 60 - step : draft.minute;
                setMinute(time, Math.floorMod(from + step, 1440));
                return true;
            }
            if (k >= KeyEvent.KEYCODE_0 && k <= KeyEvent.KEYCODE_9) {
                typed = typed * 10 + (k - KeyEvent.KEYCODE_0);
                if (++typedCount < 4) {
                    String s = String.format(Locale.US, "%0" + typedCount + "d", typed);
                    time.setText((s + "____").substring(0, 4) + " (24H)");
                } else {
                    int h = typed / 100, m = typed % 100;
                    typedCount = 0;
                    typed = 0;
                    if (h < 24 && m < 60) setMinute(time, h * 60 + m);
                    else time.setText(time(draft.minute));
                }
                return true;
            }
            return false;
        });
        timeRow.setOnFocusChangeListener((v, has) -> {
            typed = 0;
            typedCount = 0;
            time.setText(time(draft.minute));
        });

        TextView repeat = field(col, "Repeat", Event.REPEATS[draft.repeat]);
        ((View) repeat.getParent()).setOnClickListener(v -> {
            draft.repeat = (draft.repeat + 1) % Event.REPEATS.length;
            touched = true;
            repeat.setText(Event.REPEATS[draft.repeat]);
        });

        TextView remind = field(col, "Remind", draft.remind ? "ON" : "OFF");
        ((View) remind.getParent()).setOnClickListener(v -> {
            draft.remind = !draft.remind;
            touched = true;
            remind.setText(draft.remind ? "ON" : "OFF");
        });

        if (draft.id != 0) {
            LinearLayout del = Ui.row(this);
            TextView t = Ui.text(this, draft.repeat > 0 ? "Delete all repeats" : "Delete event", 14, Theme.error);
            del.addView(t);
            del.setOnClickListener(v -> {
                if (!deleteArmed) {
                    deleteArmed = true;
                    t.setText("Press OK again");
                } else {
                    Store.delete(this, draft.id);
                    Reminders.cancel(this, draft.id);
                    open(DAY);
                }
            });
            del.setOnFocusChangeListener((v, has) -> {
                if (!has) {
                    deleteArmed = false;
                    t.setText("Delete event");
                }
            });
            col.addView(del, Ui.rowLp());
        }
        return titleRow;
    }

    private void setMinute(TextView view, int minute) {
        draft.minute = minute;
        touched = true;
        view.setText(time(minute));
    }

    private void askTitle(TextView view) {
        EditText in = new EditText(this);
        in.setSingleLine(true);
        in.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        in.setImeOptions(EditorInfo.IME_ACTION_DONE);
        in.setFilters(new InputFilter[]{new InputFilter.LengthFilter(40)});
        in.setText(draft.title);
        in.setSelection(in.length());

        Runnable save = () -> {
            draft.title = in.getText().toString().trim();
            touched = true;
            view.setText(draft.title.isEmpty() ? "None" : draft.title);
        };
        AlertDialog d = new AlertDialog.Builder(this)
                .setTitle("Title")
                .setView(in)
                .setPositiveButton("Save", (x, w) -> save.run())
                .setNegativeButton("Cancel", null)
                .create();
        in.setOnEditorActionListener((v, action, e) -> {
            if (action != EditorInfo.IME_ACTION_DONE
                    && (e == null || e.getAction() != KeyEvent.ACTION_DOWN)) return false;
            save.run();
            d.dismiss();
            return true;
        });
        d.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        d.show();
        Theme.applyFont(d.getWindow().getDecorView());
        in.requestFocus();
    }

    // ---- navigation ------------------------------------------------------------------------

    private void open(int s) {
        screen = s;
        render();
    }

    private void move(LocalDate to) {
        selected = to;
        render();
    }

    /** Year view: step whole months. Landing on the current month selects today. */
    private void moveMonth(int delta) {
        LocalDate to = selected.withDayOfMonth(1).plusMonths(delta);
        LocalDate now = LocalDate.now();
        if (to.getYear() == now.getYear() && to.getMonth() == now.getMonth()) to = now;
        move(to);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        int k = e.getKeyCode();
        if (e.getAction() == KeyEvent.ACTION_DOWN) {
            if (screen == YEAR) {
                switch (k) {
                    case KeyEvent.KEYCODE_DPAD_LEFT: moveMonth(-1); return true;
                    case KeyEvent.KEYCODE_DPAD_RIGHT: moveMonth(1); return true;
                    case KeyEvent.KEYCODE_DPAD_UP: moveMonth(-3); return true;
                    case KeyEvent.KEYCODE_DPAD_DOWN: moveMonth(3); return true;
                    case KeyEvent.KEYCODE_7: move(selected.minusYears(1)); return true;
                    case KeyEvent.KEYCODE_9: move(selected.plusYears(1)); return true;
                    case KeyEvent.KEYCODE_POUND: move(LocalDate.now()); return true;
                    default: break;
                }
            }
            if (screen == MONTH) {
                switch (k) {
                    case KeyEvent.KEYCODE_DPAD_LEFT: move(selected.minusDays(1)); return true;
                    case KeyEvent.KEYCODE_DPAD_RIGHT: move(selected.plusDays(1)); return true;
                    case KeyEvent.KEYCODE_DPAD_UP: move(selected.minusWeeks(1)); return true;
                    case KeyEvent.KEYCODE_DPAD_DOWN: move(selected.plusWeeks(1)); return true;
                    case KeyEvent.KEYCODE_1: move(selected.minusMonths(1)); return true;
                    case KeyEvent.KEYCODE_3: move(selected.plusMonths(1)); return true;
                    case KeyEvent.KEYCODE_7: move(selected.minusYears(1)); return true;
                    case KeyEvent.KEYCODE_9: move(selected.plusYears(1)); return true;
                    case KeyEvent.KEYCODE_POUND: move(LocalDate.now()); return true;
                    case KeyEvent.KEYCODE_STAR: open(YEAR); return true;
                    default: break;
                }
            }
            if (screen != EDIT && screen != YEAR && k == KeyEvent.KEYCODE_0 && e.getRepeatCount() == 0) {
                edit(null);
                return true;
            }
        }
        // Open on release, so the same press cannot also click the first row of the next screen.
        if ((screen == MONTH || screen == YEAR)
                && (k == KeyEvent.KEYCODE_DPAD_CENTER || k == KeyEvent.KEYCODE_ENTER)) {
            if (e.getAction() == KeyEvent.ACTION_UP) open(screen == MONTH ? DAY : MONTH);
            return true;
        }
        return super.dispatchKeyEvent(e);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (screen == EDIT) {
            if (draft.id != 0 || touched) {
                Store.save(this, draft);
                Reminders.schedule(this, draft);
                selected = draft.date;
            }
            open(DAY);
        } else if (screen == DAY || screen == YEAR) {
            open(MONTH);
        } else {
            super.onBackPressed();
        }
    }
}
