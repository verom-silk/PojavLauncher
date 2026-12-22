package net.kdt.pojavlaunch.venom;

import android.graphics.Bitmap;
import android.graphics.Color;

/** Builds a flat front-view preview of a Minecraft skin PNG (64x64 or 64x32), fully offline. */
public final class SkinRender {
    private SkinRender() {}

    public static boolean isValid(Bitmap b) {
        return b != null && b.getWidth() == 64 && (b.getHeight() == 64 || b.getHeight() == 32);
    }

    private static void blit(Bitmap src, Bitmap out, int sx, int sy, int w, int h, int dx, int dy, boolean flip) {
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int px = src.getPixel(flip ? sx + w - 1 - x : sx + x, sy + y);
                if (Color.alpha(px) > 10) out.setPixel(dx + x, dy + y, px);
            }
        }
    }

    /** Returns the preview scaled up with crisp pixels. */
    public static Bitmap front(Bitmap skin, int scale) {
        Bitmap out = Bitmap.createBitmap(16, 32, Bitmap.Config.ARGB_8888);
        boolean modern = skin.getHeight() == 64;
        blit(skin, out, 8, 8, 8, 8, 4, 0, false);          // head
        blit(skin, out, 20, 20, 8, 12, 4, 8, false);       // body
        blit(skin, out, 44, 20, 4, 12, 0, 8, false);       // right arm
        blit(skin, out, 4, 20, 4, 12, 4, 20, false);       // right leg
        if (modern) {
            blit(skin, out, 36, 52, 4, 12, 12, 8, false);  // left arm
            blit(skin, out, 20, 52, 4, 12, 8, 20, false);  // left leg
            blit(skin, out, 20, 36, 8, 12, 4, 8, false);   // jacket
        } else {
            blit(skin, out, 44, 20, 4, 12, 12, 8, true);
            blit(skin, out, 4, 20, 4, 12, 8, 20, true);
        }
        blit(skin, out, 40, 8, 8, 8, 4, 0, false);         // hat layer
        return Bitmap.createScaledBitmap(out, 16 * scale, 32 * scale, false);
    }

    public static Bitmap head(Bitmap skin, int scale) {
        Bitmap out = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888);
        blit(skin, out, 8, 8, 8, 8, 0, 0, false);
        blit(skin, out, 40, 8, 8, 8, 0, 0, false);
        return Bitmap.createScaledBitmap(out, 8 * scale, 8 * scale, false);
    }
}
