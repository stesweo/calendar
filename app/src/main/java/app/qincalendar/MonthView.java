package app.qincalendar;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.view.MotionEvent;
import android.view.View;

import java.time.LocalDate;
import java.util.List;

/**
 * Monday-first month grid. The selected day and today are grey fills; a dot marks a day
 * with events.
 */
final class MonthView extends View {
    interface Listener {
        void onPick(LocalDate day);
    }

    private static final String[] HEADS = {"M", "T", "W", "T", "F", "S", "S"};

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final LocalDate selected;
    private final List<Event> events;
    private final Listener listener;

    MonthView(Context c, LocalDate selected, List<Event> events, Listener listener) {
        super(c);
        this.selected = selected;
        this.events = events;
        this.listener = listener;
        paint.setTypeface(Theme.font);
        paint.setTextAlign(Paint.Align.CENTER);
    }

    /** Column (0 = Monday) of the 1st of the month. */
    private int lead() {
        return selected.withDayOfMonth(1).getDayOfWeek().getValue() - 1;
    }

    private float headHeight() {
        return getHeight() * 0.12f;
    }

    @Override
    protected void onDraw(Canvas c) {
        float cw = getWidth() / 7f, head = headHeight(), ch = (getHeight() - head) / 6f;
        float size = Math.min(ch * 0.46f, cw * 0.46f);
        paint.setTextSize(size * 0.8f);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(Theme.dim);
        for (int i = 0; i < 7; i++) c.drawText(HEADS[i], cw * i + cw / 2, head * 0.75f, paint);

        paint.setTextSize(size);
        Rect digit = new Rect();
        paint.getTextBounds("0", 0, 1, digit);
        float baseline = (ch - digit.top - digit.bottom) / 2f; // centres the digits in the cell
        LocalDate today = LocalDate.now();
        int lead = lead();
        float pad = Theme.dp(1);
        for (int n = 1; n <= selected.lengthOfMonth(); n++) {
            LocalDate d = selected.withDayOfMonth(n);
            int cell = lead + n - 1;
            float x = (cell % 7) * cw, y = head + (cell / 7) * ch;
            boolean sel = d.equals(selected);
            paint.setStyle(Paint.Style.FILL);
            // Fills instead of frames: today a step lighter than the cursor.
            if (sel || d.equals(today)) {
                paint.setColor(d.equals(today) ? Theme.line : Theme.cardHi);
                c.drawRoundRect(x + pad * 2, y + pad * 2, x + cw - pad * 2, y + ch - pad * 2,
                        Theme.dp(8), Theme.dp(8), paint);
            }
            paint.setColor(Theme.text);
            c.drawText(n < 10 ? "0" + n : String.valueOf(n), x + cw / 2, y + baseline, paint);
            if (!Store.on(events, d).isEmpty()) {
                float s = Theme.dp(2);
                c.drawCircle(x + cw / 2, y + ch * 0.78f, s, paint);
            }
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_DOWN) return true;
        if (e.getAction() != MotionEvent.ACTION_UP || e.getY() < headHeight()) return true;
        int col = (int) (e.getX() / (getWidth() / 7f));
        int row = (int) ((e.getY() - headHeight()) / ((getHeight() - headHeight()) / 6f));
        int n = row * 7 + col - lead() + 1;
        if (n >= 1 && n <= selected.lengthOfMonth()) listener.onPick(selected.withDayOfMonth(n));
        return true;
    }
}
