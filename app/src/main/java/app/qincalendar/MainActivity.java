package app.qincalendar;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.graphics.drawable.GradientDrawable;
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

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (!LocalDate.now().equals(today)) { // midnight passed
                today = LocalDate.now();
                if (screen != EDIT) render();
                return;
            }
            handler.postDelayed(this, 30_000);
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
        if (minute < 0) return "All day";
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
        root.setPadding(Theme.dp(10), Theme.dp(8), Theme.dp(10), Theme.dp(4));

        String hint;
        View focus;
        if (screen == MONTH) {
            focus = buildMonth();
            hint = null;
        } else if (screen == YEAR) {
            focus = buildYear();
            hint = "Arrows:month OK:open 7/9:year";
        } else if (screen == DAY) {
            focus = buildDay();
            hint = "OK: edit    0: new    Back: month";
        } else {
            focus = buildEdit();
            hint = "Up/Down: row    Back: save";
        }

        if (hint != null) {
            TextView keys = Ui.text(this, hint, 10, Theme.dim);
            keys.setGravity(Gravity.CENTER);
            keys.setPadding(Theme.dp(2), Theme.dp(4), Theme.dp(2), Theme.dp(4));
            root.addView(keys, wide());
        }

        setContentView(root);
        if (focus != null) focus.requestFocus();
        handler.removeCallbacks(tick);
        tick.run();
    }

    /** A large title with a small line under it. */
    private void heading(String big, String small) {
        LinearLayout box = Ui.column(this);
        box.setPadding(Theme.dp(4), Theme.dp(2), Theme.dp(4), Theme.dp(6));
        TextView t = Ui.text(this, big, 27, Theme.text);
        Ui.oneLine(t);
        box.addView(t);
        TextView sub = Ui.text(this, small, 11, Theme.dim);
        sub.setPadding(0, Theme.dp(4), 0, 0);
        box.addView(sub);
        root.addView(box, wide());
    }

    /** Adds a scrolling column that takes the remaining height. */
    private LinearLayout list() {
        LinearLayout col = Ui.column(this);
        ScrollView s = new ScrollView(this);
        s.setVerticalScrollBarEnabled(false);
        s.addView(col);
        root.addView(s, fill());
        return col;
    }

    // ---- month -----------------------------------------------------------------------------

    private View buildMonth() {
        List<Event> events = Store.events(this);
        dayCard(Store.on(events, selected));
        monthBar();
        MonthView grid = new MonthView(this, selected, events, d -> {
            if (d.equals(selected)) open(DAY);
            else {
                selected = d;
                render();
            }
        });
        root.addView(grid, fill());
        return null; // the grid's cursor is the selected day, not view focus
    }

    /** The selected day: weekday and date on the left, what is on that day on the right. */
    private void dayCard(List<Event> day) {
        LinearLayout box = new LinearLayout(this);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setPadding(Theme.dp(4), Theme.dp(6), Theme.dp(10), Theme.dp(6));
        box.setBackground(new Frame(Theme.card, 0, 0, Theme.dp(16)));

        LinearLayout date = Ui.column(this);
        date.setGravity(Gravity.CENTER_HORIZONTAL);
        date.addView(Ui.text(this, format(selected, "EEE"), 13, Theme.text), wrap());
        TextView n = Ui.text(this, String.valueOf(selected.getDayOfMonth()), 40, Theme.text);
        n.setPadding(0, Theme.dp(4), 0, 0);
        date.addView(n, wrap());
        box.addView(date, new LinearLayout.LayoutParams(Theme.dp(70), ViewGroup.LayoutParams.WRAP_CONTENT));

        View rule = new View(this);
        rule.setBackgroundColor(Theme.line);
        box.addView(rule, new LinearLayout.LayoutParams(Theme.dp(1), ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout list = Ui.column(this);
        list.setPadding(Theme.dp(10), 0, 0, 0);
        int shown = day.size() > 2 ? 1 : day.size();
        for (int i = 0; i < shown; i++) {
            Event e = day.get(i);
            TextView title = Ui.text(this, e.title.isEmpty() ? "Event" : e.title, 13, Theme.text);
            Ui.oneLine(title);
            title.setPadding(0, i == 0 ? 0 : Theme.dp(7), 0, 0);
            list.addView(title);
            TextView at = Ui.text(this, e.minute < 0 ? "All day" : time(e.minute), 11, Theme.dim);
            at.setPadding(0, Theme.dp(3), 0, 0);
            list.addView(at);
        }
        if (day.size() > shown) {
            TextView more = Ui.text(this, "+" + (day.size() - shown) + " more", 11, Theme.dim);
            more.setPadding(0, Theme.dp(7), 0, 0);
            list.addView(more);
        }
        if (day.isEmpty()) list.addView(Ui.text(this, "No events", 13, Theme.dim));
        box.addView(list, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        box.setOnClickListener(v -> open(DAY));
        root.addView(box, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Theme.dp(92)));
    }

    /** "< December >" with the menu at the end. */
    private void monthBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(0, Theme.dp(6), 0, Theme.dp(2));
        bar.addView(tapText("\u2039", 26, () -> move(selected.minusMonths(1))));
        String month = selected.getYear() == today.getYear() ? "MMMM" : "MMM yyyy";
        TextView name = Ui.text(this, selected.format(DateTimeFormatter.ofPattern(month, Locale.US)), 23, Theme.text);
        name.setGravity(Gravity.CENTER);
        name.setOnClickListener(v -> open(YEAR));
        bar.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        bar.addView(tapText("\u203A", 26, () -> move(selected.plusMonths(1))));
        bar.addView(tapText("\u22EE", 22, this::menu));
        root.addView(bar, wide());
    }

    private TextView tapText(String s, float sp, Runnable run) {
        TextView t = Ui.text(this, s, sp, Theme.text);
        t.setGravity(Gravity.CENTER);
        t.setPadding(Theme.dp(10), Theme.dp(2), Theme.dp(10), Theme.dp(2));
        t.setOnClickListener(v -> run.run());
        return t;
    }

    private void menu() {
        AlertDialog d = new AlertDialog.Builder(this)
                .setItems(new String[]{"New event  (0)", "Today  (#)", "Year view  (*)"}, (x, which) -> {
                    if (which == 0) edit(null);
                    else if (which == 1) move(LocalDate.now());
                    else open(YEAR);
                })
                .create();
        d.show();
        d.getWindow().setBackgroundDrawable(new Frame(Theme.card, 0, 0, Theme.dp(16)));
        d.getListView().post(() -> Theme.applyFont(d.getWindow().getDecorView()));
    }

    private static LinearLayout.LayoutParams wrap() {
        return new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    // ---- year ------------------------------------------------------------------------------

    private View buildYear() {
        heading(String.valueOf(selected.getYear()), "12 months");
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
        heading(selected.format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.US)),
                String.valueOf(selected.getYear()));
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
        Kit.group(col);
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
        heading(draft.id == 0 ? "New event" : "Edit event",
                selected.format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.US)));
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

        TextView remind = field(col, "Remind", "");
        LinearLayout remindRow = (LinearLayout) remind.getParent();
        View sw = Kit.toggle(this, draft.remind);
        remindRow.addView(sw);
        remindRow.setOnClickListener(v -> {
            draft.remind = !draft.remind;
            touched = true;
            sw.setBackground(Kit.switchDrawable(draft.remind));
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
        Kit.group(col);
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
        d.getWindow().setBackgroundDrawable(new Frame(Theme.card, 0, 0, Theme.dp(16)));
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
