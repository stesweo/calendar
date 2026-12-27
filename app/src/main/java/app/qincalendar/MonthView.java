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
 * Monday-first month grid. The selected day sits in a grey circle, today in a thin ring,
 * and a dot marks a day with events.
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
            boolean event = !Store.on(events, d).isEmpty();
            float cx = x + cw / 2, cy = y + ch / 2;
            float radius = Math.min(cw, ch) / 2f - pad;
            paint.setStyle(Paint.Style.FILL);
            if (sel) {
                paint.setColor(Theme.cardHi);
                c.drawCircle(cx, cy, radius, paint);
            } else if (d.equals(today)) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(Theme.dp(1));
                paint.setColor(Theme.text);
                c.drawCircle(cx, cy, radius, paint);
                paint.setStyle(Paint.Style.FILL);
            }
            paint.setColor(Theme.text);
            c.drawText(String.valueOf(n), cx, y + baseline, paint);
            if (event) c.drawCircle(cx, cy + radius * 0.66f, Theme.dp(1.5f), paint);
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
