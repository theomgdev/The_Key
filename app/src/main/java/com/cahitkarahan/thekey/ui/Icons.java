package com.cahitkarahan.thekey.ui;

import android.annotation.TargetApi;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.os.Build;

/**
 * Tiny stroked icon set drawn from SVG-like path strings on a 24x24 grid.
 * Supports M L H V C Q Z (absolute and relative) plus a custom "O cx cy r" circle.
 * Original line icons: no icon font, no PNGs, a few hundred bytes each.
 */
public final class Icons {
    private Icons() {}

    public static final String
        KEY = "O7.6 12 3.6M11.2 12H19.6M14.6 12L16.1 14.6L19.2 12",
        SUN = "O12 12 4M12 2.5V4.5M12 19.5V21.5M2.5 12H4.5M19.5 12H21.5M5.3 5.3L6.7 6.7M17.3 17.3L18.7 18.7M5.3 18.7L6.7 17.3M17.3 6.7L18.7 5.3",
        TARGET = "O12 12 9O12 12 5O12 12 1",
        PLAN = "M4 6H6M9 6H20M4 12H6M9 12H20M4 18H6M9 18H16",
        COMPASS = "O12 12 9M15.5 8.5L13.5 13.5L8.5 15.5L10.5 10.5Z",
        REVIEW = "M4 20V10M10 20V4M16 20V13M22 20H2",
        SPARK = "M12 3L13.8 9.2L20 11L13.8 12.8L12 19L10.2 12.8L4 11L10.2 9.2ZM19 3V7M17 5H21",
        SLIDERS = "M4 7H14M18 7H20O16 7 2M4 17H6M10 17H20O8 17 2",
        PLUS = "M12 5V19M5 12H19",
        CHECK = "M5 12.5L10 17.5L19.5 7",
        CLOSE = "M6 6L18 18M18 6L6 18",
        BACK = "M15 5L8 12L15 19",
        NEXT = "M9 5L16 12L9 19",
        DOWN = "M5 9L12 16L19 9",
        MORE = "O5 12 0.6O12 12 0.6O19 12 0.6",
        TRASH = "M4 7H20M9 7V4H15V7M6 7L7 20H17L18 7M10 11V16M14 11V16",
        EDIT = "M4 20H8L19 9L15 5L4 16ZM13 7L17 11",
        CLOCK = "O12 12 9M12 7V12L15 14",
        REPEAT = "M4 11V9C4 7.3 5.3 6 7 6H19M16 3L19 6L16 9M20 13V15C20 16.7 18.7 18 17 18H5M8 21L5 18L8 15",
        FLAG = "M5 21V4M5 4H17L14.5 8L17 12H5",
        STAR = "M12 3.5L14.6 8.9L20.5 9.6L16.1 13.6L17.3 19.5L12 16.6L6.7 19.5L7.9 13.6L3.5 9.6L9.4 8.9Z",
        BELL = "M6 16V11C6 7.7 8.7 5 12 5C15.3 5 18 7.7 18 11V16L20 18H4ZM10 21H14",
        SEARCH = "O11 11 6.5M16 16L21 21",
        SORT = "M7 4V20M3.5 16.5L7 20L10.5 16.5M17 20V4M13.5 7.5L17 4L20.5 7.5",
        TIMER = "O12 13 8M12 13V9M9.5 2.5H14.5M19 6L20.5 4.5",
        GRID = "M4 4H11V11H4ZM13 4H20V11H13ZM4 13H11V20H4ZM13 13H20V20H13Z",
        SEND = "M4 12L20 4L14 20L11.5 13.5Z",
        UNDO = "M9 7L4 12L9 17M4 12H15C18 12 20 14 20 17V19",
        CAL = "M4 6H20V20H4ZM4 10H20M8 3V7M16 3V7",
        BOLT = "M13 2.5L5 13.5H11.5L10.5 21.5L19 10H12.5Z",
        HEART = "M12 20C12 20 3.5 14.5 3.5 9C3.5 6.5 5.5 4.5 8 4.5C9.7 4.5 11.1 5.4 12 6.8C12.9 5.4 14.3 4.5 16 4.5C18.5 4.5 20.5 6.5 20.5 9C20.5 14.5 12 20 12 20Z",
        USER = "O12 8 4M4 21C4 16.6 7.6 14 12 14C16.4 14 20 16.6 20 21",
        WHY = "M9 9C9 7.3 10.3 6 12 6C13.7 6 15 7.3 15 9C15 11 12 11.5 12 14M12 17.5V18",
        LINK = "M10 14L14 10M8.5 12.5L6.5 14.5C5 16 5 18 6.5 19.5C8 21 10 21 11.5 19.5L13.5 17.5M10.5 6.5L12.5 4.5C14 3 16 3 17.5 4.5C19 6 19 8 17.5 9.5L15.5 11.5",
        MOUNTAIN = "M2 20L9 7L13 14L15.5 10.5L22 20ZM9 7V3.5H13",
        LEAF = "M5 19C5 10 10 5 20 4C19 14 14 19 5 19ZM5 19L13 11",
        FIRE = "M12 21C8 21 5.5 18.3 5.5 15C5.5 10.5 10 8.5 10 4C13 6 14.5 8.5 14.5 11C15.5 10.5 16.3 9.3 16.5 8.5C17.8 10 18.5 12.3 18.5 15C18.5 18.3 16 21 12 21Z",
        PLAY = "M7 4.5V19.5L19 12Z",
        PAUSE = "M8 5V19M16 5V19",
        BOX = "M4 8L12 4L20 8V16L12 20L4 16ZM4 8L12 12L20 8M12 12V20",
        DOWNLOAD = "M12 4V15M7.5 10.5L12 15L16.5 10.5M4 19H20",
        UPLOAD = "M12 15V4M7.5 8.5L12 4L16.5 8.5M4 19H20",
        EYE = "M2.5 12C4.5 7.8 8 5.5 12 5.5C16 5.5 19.5 7.8 21.5 12C19.5 16.2 16 18.5 12 18.5C8 18.5 4.5 16.2 2.5 12ZO12 12 3",
        GLOBE = "O12 12 9M3 12H21M12 3C14.5 5.5 15.5 8.7 15.5 12C15.5 15.3 14.5 18.5 12 21C9.5 18.5 8.5 15.3 8.5 12C8.5 8.7 9.5 5.5 12 3Z",
        MOON = "M20 14.5C18.9 15 17.7 15.2 16.5 15.2C12 15.2 8.8 12 8.8 7.5C8.8 6.3 9 5.1 9.5 4C6.2 5.2 4 8.3 4 12C4 16.4 7.6 20 12 20C15.7 20 18.8 17.8 20 14.5Z",
        TROPHY = "M8 4H16V10C16 12.2 14.2 14 12 14C9.8 14 8 12.2 8 10ZM8 6H4.5C4.5 8.6 6 10.2 8.2 10.4M16 6H19.5C19.5 8.6 18 10.2 15.8 10.4M12 14V17.5M8.5 20.5H15.5L15 17.5H9Z",
        LOCK = "M5 11H19V21H5ZM8 11V8C8 5.8 9.8 4 12 4C14.2 4 16 5.8 16 8V11",
        GHOST = "M5 21V10C5 6.1 8.1 3 12 3C15.9 3 19 6.1 19 10V21L16.5 19L14 21L12 19L10 21L7.5 19ZM9.5 10V11M14.5 10V11";

    public static Drawable get(String path, int color) { return new Icon(path, color, 2f); }

    /** Arrows that point "forward" or "back" flip in right-to-left layouts, like the rest of the page. */
    static boolean flips(String d) {
        return (BACK.equals(d) || NEXT.equals(d) || UNDO.equals(d) || SEND.equals(d)) && rtl();
    }

    private static boolean rtl() { return Build.VERSION.SDK_INT >= 17 && U.ctx != null && rtl17(); }

    @TargetApi(17)
    private static boolean rtl17() {
        return U.ctx.getResources().getConfiguration().getLayoutDirection() == android.view.View.LAYOUT_DIRECTION_RTL;
    }

    public static Drawable get(String path, int color, float stroke) { return new Icon(path, color, stroke); }

    /** Filled variant (used for small solid marks like the brand key in the header). */
    public static Drawable fill(String path, int color) {
        Icon i = new Icon(path, color, 2f);
        i.paint.setStyle(Paint.Style.FILL_AND_STROKE);
        return i;
    }

    public static Path parse(String d) {
        Path p = new Path();
        int n = d.length(), i = 0;
        char cmd = 'M';
        float x = 0, y = 0, sx = 0, sy = 0;
        float[] a = new float[6];
        while (i < n) {
            char c = d.charAt(i);
            if (Character.isLetter(c)) { cmd = c; i++; }
            int need;
            switch (Character.toUpperCase(cmd)) {
                case 'Z': p.close(); x = sx; y = sy; continue;
                case 'H': case 'V': need = 1; break;
                case 'M': case 'L': need = 2; break;
                case 'Q': need = 4; break;
                case 'C': need = 6; break;
                case 'O': need = 3; break;
                default: return p;
            }
            for (int k = 0; k < need; k++) {
                while (i < n && (d.charAt(i) == ' ' || d.charAt(i) == ',')) i++;
                int st = i;
                if (i < n && (d.charAt(i) == '-' || d.charAt(i) == '+')) i++;
                while (i < n && (Character.isDigit(d.charAt(i)) || d.charAt(i) == '.')) i++;
                a[k] = st == i ? 0 : Float.parseFloat(d.substring(st, i));
            }
            boolean rel = Character.isLowerCase(cmd);
            float ox = rel ? x : 0, oy = rel ? y : 0;
            switch (Character.toUpperCase(cmd)) {
                case 'M': x = ox + a[0]; y = oy + a[1]; p.moveTo(x, y); sx = x; sy = y; cmd = rel ? 'l' : 'L'; break;
                case 'L': x = ox + a[0]; y = oy + a[1]; p.lineTo(x, y); break;
                case 'H': x = ox + a[0]; p.lineTo(x, y); break;
                case 'V': y = oy + a[0]; p.lineTo(x, y); break;
                case 'Q': p.quadTo(ox + a[0], oy + a[1], ox + a[2], oy + a[3]); x = ox + a[2]; y = oy + a[3]; break;
                case 'C': p.cubicTo(ox + a[0], oy + a[1], ox + a[2], oy + a[3], ox + a[4], oy + a[5]); x = ox + a[4]; y = oy + a[5]; break;
                case 'O': p.addCircle(a[0], a[1], Math.max(a[2], 0.01f), Path.Direction.CW); break;
                default: break;
            }
            while (i < n && (d.charAt(i) == ' ' || d.charAt(i) == ',')) i++;
        }
        return p;
    }

    static final class Icon extends Drawable {
        final Path src, path = new Path();
        final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final float stroke;
        final boolean flip;
        final Matrix m = new Matrix();

        Icon(String d, int color, float stroke) {
            src = parse(d);
            this.stroke = stroke;
            flip = flips(d);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeJoin(Paint.Join.ROUND);
            paint.setColor(color);
        }

        @Override protected void onBoundsChange(Rect b) {
            float s = Math.min(b.width(), b.height()) / 24f;
            m.reset();
            m.setScale(s, s);
            m.postTranslate(b.left + (b.width() - 24 * s) / 2f, b.top + (b.height() - 24 * s) / 2f);
            if (flip) m.postScale(-1, 1, b.exactCenterX(), b.exactCenterY());
            src.transform(m, path);
            paint.setStrokeWidth(stroke * s);
        }

        @Override public void draw(Canvas c) { c.drawPath(path, paint); }
        @Override public void setAlpha(int a) { paint.setAlpha(a); invalidateSelf(); }
        @Override public void setColorFilter(ColorFilter cf) { paint.setColorFilter(cf); invalidateSelf(); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
        @Override public int getIntrinsicWidth() { return -1; }
        @Override public int getIntrinsicHeight() { return -1; }
        public void setColor(int c) { paint.setColor(c); invalidateSelf(); }
    }
}
