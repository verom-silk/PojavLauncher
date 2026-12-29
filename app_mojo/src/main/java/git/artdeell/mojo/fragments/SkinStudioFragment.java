package git.artdeell.mojo.fragments;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import git.artdeell.mojo.R;
import git.artdeell.mojo.instances.Instance;
import git.artdeell.mojo.instances.Instances;
import git.artdeell.mojo.venom.VenomUi;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayDeque;

/** A small 64x64 pixel skin painter. Saves into the same offline-skin locations as the Skins screen. */
public class SkinStudioFragment extends Fragment {
    public static final String TAG = "SkinStudioFragment";
    private static final int[] PALETTE = {0xFF000000, 0xFFFFFFFF, 0xFF7C3AED, 0xFFA78BFA, 0xFF22D3EE, 0xFF16A34A, 0xFFFACC15, 0xFFF97316,
            0xFFDC2626, 0xFFEC4899, 0xFF8B5A2B, 0xFFE8B98F, 0xFF4B5563, 0xFF9CA3AF, 0xFF1E3A8A, 0x00000000};
    private Bitmap mBmp;
    private int mColor = 0xFF7C3AED;
    private int mTool = 0; // 0 pencil, 1 fill, 2 pick
    private PixelView mView;

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle b) {
        Context c = requireContext();
        mBmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888);
        File cur = new File(c.getFilesDir(), "venom_skin_studio.png");
        if (cur.exists()) {
            Bitmap l = BitmapFactory.decodeFile(cur.getAbsolutePath());
            if (l != null && l.getWidth() == 64 && l.getHeight() == 64) mBmp = l.copy(Bitmap.Config.ARGB_8888, true);
        }
        ScrollView sv = new ScrollView(c);
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        int p = VenomUi.dp(c, 16);
        root.setPadding(p, p, p, p);
        sv.addView(root);
        root.addView(VenomUi.text(c, "Skin Studio", 24, getResources().getColor(R.color.primary_text), true));
        root.addView(VenomUi.text(c, "Paint a 64x64 skin. Tip: head is the top-left block, body below it. Use Import to start from a skin PNG.", 12, getResources().getColor(R.color.secondary_text), false));
        mView = new PixelView(c);
        int side = c.getResources().getDisplayMetrics().widthPixels - 2 * p;
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(side, side);
        lp.topMargin = VenomUi.dp(c, 10);
        root.addView(mView, lp);

        LinearLayout tools = new LinearLayout(c);
        tools.setOrientation(LinearLayout.HORIZONTAL);
        String[] names = {"Pencil", "Fill", "Pick"};
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            Button t = VenomUi.button(c, names[i], i == 0);
            t.setOnClickListener(v -> {
                mTool = idx;
                for (int k = 0; k < tools.getChildCount(); k++) tools.getChildAt(k).setAlpha(k == idx ? 1f : 0.55f);
            });
            t.setAlpha(i == 0 ? 1f : 0.55f);
            tools.addView(t, VenomUi.weight(c, i == 0 ? 0 : 6));
        }
        root.addView(tools, topMargin(c, 10));

        LinearLayout pal = new LinearLayout(c);
        pal.setOrientation(LinearLayout.HORIZONTAL);
        for (int col : PALETTE) {
            View sw = new View(c);
            sw.setBackgroundColor(col == 0 ? 0xFF333333 : col);
            if (col == 0) sw.setAlpha(0.5f);
            sw.setOnClickListener(v -> mColor = col);
            LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(0, VenomUi.dp(c, 30), 1f);
            sp.setMargins(1, 0, 1, 0);
            pal.addView(sw, sp);
        }
        root.addView(pal, topMargin(c, 10));
        root.addView(VenomUi.text(c, "Last swatch = eraser (transparent)", 11, getResources().getColor(R.color.secondary_text), false));

        LinearLayout acts = new LinearLayout(c);
        Button clear = VenomUi.button(c, "Clear", false);
        clear.setOnClickListener(v -> { mBmp.eraseColor(0); mView.invalidate(); });
        Button save = VenomUi.button(c, "Save and use", true);
        save.setOnClickListener(v -> save());
        acts.addView(clear, VenomUi.weight(c, 0));
        acts.addView(save, VenomUi.weight(c, 6));
        root.addView(acts, topMargin(c, 12));
        return sv;
    }

    private LinearLayout.LayoutParams topMargin(Context c, int dp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = VenomUi.dp(c, dp);
        return lp;
    }

    private void save() {
        Context c = requireContext();
        try {
            File own = new File(c.getFilesDir(), "venom_skin_studio.png");
            try (FileOutputStream o = new FileOutputStream(own)) { mBmp.compress(Bitmap.CompressFormat.PNG, 100, o); }
            String user = "Steve";
            try {
                git.artdeell.mojo.authenticator.accounts.Account a = VenomUi.currentAccount();
                if (a != null && a.username != null) user = a.username;
            } catch (Exception ignored) { }
            String safe = user.replaceAll("[^A-Za-z0-9_]", "_");
            copy(own, new File(c.getFilesDir(), "offline_skin_" + user + ".png"));
            Instance inst = Instances.loadSelectedInstance();
            if (inst != null) {
                File dir = new File(inst.getGameDirectory(), "CustomSkinLoader/LocalSkin/skins");
                dir.mkdirs();
                copy(own, new File(dir, safe + ".png"));
            }
            git.artdeell.mojo.venom.SkinMod.addToLibrary(c, own);
            Toast.makeText(c, "Saved for " + user, Toast.LENGTH_SHORT).show();
            git.artdeell.mojo.venom.SkinMod.offerInstall(requireActivity());
        } catch (Exception e) {
            Toast.makeText(c, "Could not save: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private static void copy(File s, File d) throws Exception {
        try (java.io.InputStream in = new java.io.FileInputStream(s); FileOutputStream out = new FileOutputStream(d)) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        }
    }

    private void fill(int x, int y, int to) {
        int from = mBmp.getPixel(x, y);
        if (from == to) return;
        ArrayDeque<int[]> q = new ArrayDeque<>();
        q.add(new int[]{x, y});
        while (!q.isEmpty()) {
            int[] pt = q.poll();
            int px = pt[0], py = pt[1];
            if (px < 0 || py < 0 || px > 63 || py > 63 || mBmp.getPixel(px, py) != from) continue;
            mBmp.setPixel(px, py, to);
            q.add(new int[]{px + 1, py}); q.add(new int[]{px - 1, py}); q.add(new int[]{px, py + 1}); q.add(new int[]{px, py - 1});
        }
    }

    private class PixelView extends View {
        private final Paint grid = new Paint();
        private final Paint chk = new Paint();
        PixelView(Context c) { super(c); grid.setColor(0x22FFFFFF); }

        @Override protected void onDraw(Canvas cv) {
            float s = getWidth() / 64f;
            for (int y = 0; y < 64; y++) for (int x = 0; x < 64; x++) {
                chk.setColor(((x + y) & 1) == 0 ? 0xFF2A2A2A : 0xFF3A3A3A);
                cv.drawRect(x * s, y * s, (x + 1) * s, (y + 1) * s, chk);
                int px = mBmp.getPixel(x, y);
                if (Color.alpha(px) > 0) { chk.setColor(px); cv.drawRect(x * s, y * s, (x + 1) * s, (y + 1) * s, chk); }
            }
            for (int i = 0; i <= 64; i += 8) { cv.drawLine(i * s, 0, i * s, getHeight(), grid); cv.drawLine(0, i * s, getWidth(), i * s, grid); }
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            getParent().requestDisallowInterceptTouchEvent(true);
            int x = (int) (e.getX() / (getWidth() / 64f)), y = (int) (e.getY() / (getHeight() / 64f));
            if (x < 0 || y < 0 || x > 63 || y > 63) return true;
            if (mTool == 0) mBmp.setPixel(x, y, mColor);
            else if (mTool == 1 && e.getAction() == MotionEvent.ACTION_DOWN) fill(x, y, mColor);
            else if (mTool == 2 && e.getAction() == MotionEvent.ACTION_DOWN) { int px = mBmp.getPixel(x, y); if (Color.alpha(px) > 0) mColor = px; }
            invalidate();
            return true;
        }
    }
}
