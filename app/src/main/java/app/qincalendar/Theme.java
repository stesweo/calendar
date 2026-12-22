package app.qincalendar;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;

/** The same two LCD palettes as the Clock app: teal "backlight" (dark) and grey-green (light). */
final class Theme {
    private Theme() {}

    static int surface, card, cardHi, text, dim, onAccent, error;
    static boolean dark;
    private static float density = 2f;

    static void init(Context c) {
        density = c.getResources().getDisplayMetrics().density;
        int mode = Store.theme(c);
        boolean night = (c.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        dark = mode == 0 || (mode == 2 && night);
        surface = dark ? 0xFF03110F : 0xFFAEBB97;
        card = dark ? 0xFF08201C : 0xFFC2CEAB;
        cardHi = dark ? 0xFF0F332C : 0xFFD0DBBB;
        text = dark ? 0xFF7CF5D0 : 0xFF1B2416;
        dim = dark ? 0xFF4FAF99 : 0xFF3F4A34;
        onAccent = dark ? 0xFF03110F : 0xFFC9D5B2;
        error = dark ? 0xFFFF9C85 : 0xFF8C1D12;
    }

    /** The faint "unlit" shade of an LCD element. */
    static int ghost(int color) {
        return (color & 0x00FFFFFF) | 0x1C000000;
    }

    static int dp(float v) {
        return Math.round(v * density);
    }

    static GradientDrawable shape(int fill, int stroke, float strokeDp, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(radiusDp));
        if (strokeDp > 0) g.setStroke(dp(strokeDp), stroke);
        return g;
    }

    /** LCD panel; a heavy ink frame marks the D-pad cursor. */
    static Drawable rowBg() {
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_focused}, shape(cardHi, text, 3, 4));
        s.addState(new int[]{android.R.attr.state_pressed}, shape(cardHi, text, 3, 4));
        s.addState(new int[]{}, shape(card, ghost(text), 1, 4));
        return s;
    }
}
