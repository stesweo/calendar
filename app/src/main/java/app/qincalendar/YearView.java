package app.qincalendar;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;

import java.time.LocalDate;

/**
 * A whole year as twelve small dot-matrix months (3 x 4). One day is one dot: big and lit when it
 * has an event, small and dim otherwise. A frame marks the cursor month, today is boxed and the
 * selected day is inverted. Dots instead of numbers because digits this small are unreadable on a
 * 2.8 inch screen; open a month for the numbers.
 */
final class YearView extends View {
    interface Listener {
        void onPick(int month); // 1..12
    }

    private static final String[] NAMES = {"JAN", "FEB", "MAR", "APR", "MAY", "JUN",
            "JUL", "AUG", "SEP", "OCT", "NOV", "DEC"};

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final LocalDate selected;
    private final boolean[] marks; // index = day of year - 1
    private final Listener listener;

    YearView(Context c, LocalDate selected, boolean[] marks, Listener listener) {
        super(c);
        this.selected = selected;
        this.marks = marks;
        this.listener = listener;
        setBackground(Theme.shape(Theme.card, Theme.ghost(Theme.text), 1, 4));
        paint.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        paint.setTextAlign(Paint.Align.LEFT);
    }

    @Override
    protected void onDraw(Canvas c) {
        int year = selected.getYear();
        LocalDate today = LocalDate.now();
        float bw = getWidth() / 3f, bh = getHeight() / 4f;
        float pad = Theme.dp(4);
        float label = Math.min(Theme.dp(12), bh * 0.24f);

        for (int m = 1; m <= 12; m++) {
            float x = ((m - 1) % 3) * bw, y = ((m - 1) / 3) * bh;
            boolean cursor = m == selected.getMonthValue();

            if (cursor) {
                rect.set(x + Theme.dp(1), y + Theme.dp(1), x + bw - Theme.dp(1), y + bh - Theme.dp(1));
                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Theme.cardHi);
                c.drawRoundRect(rect, Theme.dp(4), Theme.dp(4), paint);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(Theme.dp(2));
                paint.setColor(Theme.text);
                c.drawRoundRect(rect, Theme.dp(4), Theme.dp(4), paint);
            }

            paint.setStyle(Paint.Style.FILL);
            paint.setTextSize(label * 0.85f);
            paint.setColor(cursor ? Theme.text : Theme.dim);
            c.drawText(NAMES[m - 1], x + pad, y + pad * 0.5f + label * 0.8f, paint);

            LocalDate first = LocalDate.of(year, m, 1);
            int lead = first.getDayOfWeek().getValue() - 1; // Monday first
            int offset = first.getDayOfYear() - 1;
            float gx = x + pad, gy = y + pad * 0.5f + label + pad * 0.5f;
            float cw = (bw - 2 * pad) / 7f, ch = (bh - (gy - y) - pad) / 6f;
            float cs = Math.min(cw, ch);

            for (int d = 1; d <= first.lengthOfMonth(); d++) {
                int cell = lead + d - 1;
                float cx = gx + (cell % 7) * cw + cw / 2, cy = gy + (cell / 7) * ch + ch / 2;
                boolean event = marks[offset + d - 1];
                boolean sel = cursor && d == selected.getDayOfMonth();
                boolean now = year == today.getYear() && m == today.getMonthValue()
                        && d == today.getDayOfMonth();

                paint.setStyle(Paint.Style.FILL);
                if (sel) {
                    paint.setColor(Theme.text);
                    c.drawRect(cx - cs * 0.5f, cy - cs * 0.5f, cx + cs * 0.5f, cy + cs * 0.5f, paint);
                    if (event) { // keep the event mark visible inside the inverted block
                        paint.setColor(Theme.onAccent);
                        float dot = cs * 0.17f;
                        c.drawRect(cx - dot, cy - dot, cx + dot, cy + dot, paint);
                    }
                } else {
                    paint.setColor(event ? Theme.text : Theme.dim);
                    float half = event ? cs * 0.4f : cs * 0.18f;
                    c.drawRect(cx - half, cy - half, cx + half, cy + half, paint);
                }
                if (now && !sel) { // the inverted block already marks today when it is selected
                    paint.setStyle(Paint.Style.STROKE);
                    paint.setStrokeWidth(Theme.dp(1));
                    paint.setColor(Theme.text);
                    float h = cs * 0.5f + Theme.dp(0.5f);
                    c.drawRect(cx - h, cy - h, cx + h, cy + h, paint);
                }
            }
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_DOWN) return true;
        if (e.getAction() != MotionEvent.ACTION_UP) return true;
        int col = Math.min(2, Math.max(0, (int) (e.getX() / (getWidth() / 3f))));
        int row = Math.min(3, Math.max(0, (int) (e.getY() / (getHeight() / 4f))));
        listener.onPick(row * 3 + col + 1);
        return true;
    }
}
