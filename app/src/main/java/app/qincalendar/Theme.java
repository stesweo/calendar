package app.qincalendar;

import android.content.Context;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.StateListDrawable;

/** The same look as the Clock app: a teal terminal on pitch black. */
final class Theme {
    private Theme() {}

    static final int CARD = 0xFF000000;
    /** The one faint grey at rest: search and text fields, symbol tiles. */
    static final int FIELD = 0xFF141416;

    static final int surface = 0xFF000000;
    static final int cardHi = 0xFF2C2C2E;
    static final int text = 0xFFC7C7CC;
    static final int dim = 0xFF7C7C80;
    static final int line = 0xFF3A3A3C;
    static final int onAccent = 0xFF000000;
    static final int error = 0xFFD9625B;
    private static float density = 2f;
    /** SF Pro Display. */
    static Typeface font = Typeface.DEFAULT, bold = Typeface.DEFAULT_BOLD;

    static void init(Context c) {
        density = c.getResources().getDisplayMetrics().density;
        if (font == Typeface.DEFAULT) {
            font = Typeface.createFromAsset(c.getApplicationContext().getAssets(), "sf_medium.otf");
            bold = Typeface.createFromAsset(c.getApplicationContext().getAssets(), "sf_bold.otf");
        }
    }

    /** For views the system builds, such as a dialog's title and buttons. */
    static void applyFont(View v) {
        if (v instanceof TextView) ((TextView) v).setTypeface(font);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) applyFont(g.getChildAt(i));
        }
    }

    static int dp(float v) {
        return Math.round(v * density);
    }

    static Drawable card() {
        return new Frame(CARD, 0, 0, dp(14));
    }

    /**
     * A rounded panel. Layers of grey do the work of borders: an idle frame ([line]) becomes a
     * card, a cursor frame ([text]) becomes a lighter fill. Other outlines are kept.
     */
    static Drawable shape(int fill, int stroke, float strokeDp, float cutDp) {
        if (stroke == line) {
            if (fill == surface) fill = CARD;
            strokeDp = 0;
        } else if (stroke == text) {
            if (fill == 0) fill = 0x1CFFFFFF;       // drawn over content, so see-through
            else if (fill == surface) fill = cardHi;
            strokeDp = 0;
        }
        float radius = cutDp >= 7 ? 11 : cutDp >= 4 ? 8 : 6;
        return new Frame(fill, stroke, dp(strokeDp), dp(radius));
    }

    /** Terminal panel; a bright heavy frame marks the D-pad cursor. */
    static Drawable rowBg() {
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_focused}, shape(cardHi, text, 2.5f, 6));
        s.addState(new int[]{android.R.attr.state_pressed}, shape(cardHi, text, 2.5f, 6));
        s.addState(new int[]{}, shape(surface, line, 1, 6));
        return s;
    }
}
