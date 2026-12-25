package git.artdeell.mojo.venom;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;

/** Virtual-mouse cursor styles, drawn in code so they stay sharp at any size. */
public final class CursorStyles {
    public static final String PREF_STYLE = "venom_cursor_style";
    public static final String PREF_COLOR = "venom_cursor_color";
    public static final String DEFAULT_ID = "arrow";
    public static final int DEFAULT_COLOR = 0xFFFFFFFF;
    public static final int[] COLORS = {0xFFFFFFFF, 0xFFFF4D6A, 0xFFA78BFA, 0xFF34D399, 0xFF38BDF8, 0xFFFACC15};

    public static final class Def {
        public final String id, name, category;
        public final boolean centered;
        Def(String id, String name, String category, boolean centered) {
            this.id = id; this.name = name; this.category = category; this.centered = centered;
        }
    }

    public static final Def[] ALL = {
            new Def("arrow", "Classic Arrow", "Classic", false),
            new Def("beam", "Precision Beam", "Classic", true),
            new Def("pad", "Gamepad Point", "Gaming", true),
            new Def("cross", "Crosshair", "Gaming", true),
            new Def("sniper", "Sniper Dot", "Gaming", true),
            new Def("focus", "Focus Dot", "Minimal", true),
            new Def("ring", "Pulse Ring", "Minimal", true),
            new Def("void", "Void", "Dark", false),
    };
    public static final String[] CATEGORIES = {"All", "Classic", "Gaming", "Minimal", "Dark"};

    private CursorStyles() {}

    public static Def find(String id) {
        for (Def d : ALL) if (d.id.equals(id)) return d;
        return ALL[0];
    }

    public static Drawable make(String id, int color) {
        return new StyleDrawable(find(id).id, color);
    }

    private static final class StyleDrawable extends Drawable {
        private final String id;
        private final int color;
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();

        StyleDrawable(String id, int color) {
            this.id = id;
            this.color = color;
            line.setStyle(Paint.Style.STROKE);
            line.setStrokeCap(Paint.Cap.ROUND);
            line.setStrokeJoin(Paint.Join.ROUND);
        }

        @Override public int getIntrinsicWidth() { return 48; }
        @Override public int getIntrinsicHeight() { return 48; }

        @Override
        public void draw(@NonNull Canvas c) {
            float x = getBounds().left, y = getBounds().top;
            float w = getBounds().width(), h = getBounds().height();
            float cx = x + w / 2f, cy = y + h / 2f, r = Math.min(w, h) / 2f;
            fill.setStyle(Paint.Style.FILL);
            fill.setColor(color);
            switch (id) {
                case "arrow":
                case "void": {
                    boolean dark = id.equals("void");
                    path.reset();
                    path.moveTo(x, y);
                    path.lineTo(x, y + h * 0.80f);
                    path.lineTo(x + w * 0.21f, y + h * 0.62f);
                    path.lineTo(x + w * 0.37f, y + h * 0.97f);
                    path.lineTo(x + w * 0.52f, y + h * 0.90f);
                    path.lineTo(x + w * 0.36f, y + h * 0.56f);
                    path.lineTo(x + w * 0.62f, y + h * 0.56f);
                    path.close();
                    fill.setColor(dark ? 0xFF14122B : color);
                    c.drawPath(path, fill);
                    line.setColor(dark ? 0xAAA78BFA : 0xFF000000);
                    line.setStrokeWidth(Math.max(1.5f, w / 18f));
                    c.drawPath(path, line);
                    break;
                }
                case "beam": {
                    line.setColor(color);
                    line.setStrokeWidth(Math.max(2f, w / 16f));
                    c.drawLine(cx, y + h * 0.15f, cx, y + h * 0.85f, line);
                    c.drawLine(cx - w * 0.18f, y + h * 0.15f, cx + w * 0.18f, y + h * 0.15f, line);
                    c.drawLine(cx - w * 0.18f, y + h * 0.85f, cx + w * 0.18f, y + h * 0.85f, line);
                    break;
                }
                case "pad": {
                    line.setColor(color);
                    line.setStrokeWidth(Math.max(2f, w / 18f));
                    path.reset();
                    path.moveTo(cx, cy - r * 0.8f);
                    path.lineTo(cx + r * 0.8f, cy);
                    path.lineTo(cx, cy + r * 0.8f);
                    path.lineTo(cx - r * 0.8f, cy);
                    path.close();
                    c.drawPath(path, line);
                    c.drawCircle(cx, cy, r * 0.18f, fill);
                    break;
                }
                case "cross": {
                    line.setColor(color);
                    line.setStrokeWidth(Math.max(2.5f, w / 14f));
                    c.drawLine(cx - r * 0.8f, cy, cx + r * 0.8f, cy, line);
                    c.drawLine(cx, cy - r * 0.8f, cx, cy + r * 0.8f, line);
                    break;
                }
                case "sniper": {
                    fill.setColor(color == DEFAULT_COLOR ? 0xFFFF4D6A : color);
                    c.drawCircle(cx, cy, r * 0.3f, fill);
                    break;
                }
                case "focus": {
                    c.drawCircle(cx, cy, r * 0.26f, fill);
                    break;
                }
                case "ring": {
                    line.setColor(color);
                    line.setStrokeWidth(Math.max(2f, w / 14f));
                    c.drawCircle(cx, cy, r * 0.62f, line);
                    c.drawCircle(cx, cy, r * 0.14f, fill);
                    break;
                }
                default:
                    break;
            }
        }

        @Override public void setAlpha(int a) { fill.setAlpha(a); line.setAlpha(a); }
        @Override public void setColorFilter(ColorFilter f) { fill.setColorFilter(f); line.setColorFilter(f); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}
