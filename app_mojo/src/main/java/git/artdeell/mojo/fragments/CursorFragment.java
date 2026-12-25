package git.artdeell.mojo.fragments;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.preference.PreferenceManager;

import git.artdeell.mojo.R;
import git.artdeell.mojo.venom.CursorStyles;
import git.artdeell.mojo.venom.VenomUi;

/** Gallery of virtual-mouse cursors with a live preview and colour picker. */
public class CursorFragment extends Fragment {
    public static final String TAG = "CursorFragment";

    private SharedPreferences mPrefs;
    private String mFilter = "All";
    private LinearLayout mRoot;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle b) {
        Context c = requireContext();
        mPrefs = PreferenceManager.getDefaultSharedPreferences(c);
        ScrollView sv = new ScrollView(c);
        sv.setFillViewport(true);
        mRoot = new LinearLayout(c);
        mRoot.setOrientation(LinearLayout.VERTICAL);
        int p = VenomUi.dp(c, 16);
        mRoot.setPadding(p, p, p, p);
        sv.addView(mRoot);
        build();
        return sv;
    }

    private String style() { return mPrefs.getString(CursorStyles.PREF_STYLE, CursorStyles.DEFAULT_ID); }
    private int color() { return mPrefs.getInt(CursorStyles.PREF_COLOR, CursorStyles.DEFAULT_COLOR); }

    private void build() {
        if (!isAdded()) return;
        Context c = requireContext();
        mRoot.removeAllViews();
        int primary = getResources().getColor(R.color.primary_text);
        int secondary = getResources().getColor(R.color.secondary_text);
        mRoot.addView(VenomUi.text(c, "Cursor", 24, primary, true));
        TextView sub = VenomUi.text(c, "Pick the virtual mouse look. It is used the next time you start the game.", 13, secondary, false);
        sub.setPadding(0, VenomUi.dp(c, 4), 0, VenomUi.dp(c, 8));
        mRoot.addView(sub);

        // preview card
        CursorStyles.Def cur = CursorStyles.find(style());
        LinearLayout prev = VenomUi.card(c);
        prev.addView(VenomUi.text(c, cur.name, 18, primary, true));
        prev.addView(VenomUi.text(c, cur.category, 12, getResources().getColor(R.color.accent_light), false));
        ImageView big = new ImageView(c);
        big.setImageDrawable(CursorStyles.make(cur.id, color()));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(VenomUi.dp(c, 96), VenomUi.dp(c, 96));
        blp.gravity = Gravity.CENTER_HORIZONTAL;
        blp.topMargin = VenomUi.dp(c, 12);
        blp.bottomMargin = VenomUi.dp(c, 8);
        prev.addView(big, blp);

        LinearLayout colors = new LinearLayout(c);
        colors.setGravity(Gravity.CENTER);
        for (int col : CursorStyles.COLORS) {
            View dot = new View(c);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(col);
            g.setStroke(VenomUi.dp(c, col == color() ? 3 : 1), col == color() ? 0xFFFFFFFF : 0x55FFFFFF);
            dot.setBackground(g);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(VenomUi.dp(c, 30), VenomUi.dp(c, 30));
            dlp.setMargins(VenomUi.dp(c, 5), 0, VenomUi.dp(c, 5), 0);
            colors.addView(dot, dlp);
            dot.setOnClickListener(v -> { mPrefs.edit().putInt(CursorStyles.PREF_COLOR, col).apply(); build(); });
        }
        prev.addView(colors);
        mRoot.addView(prev);

        // category chips
        HorizontalScrollView hs = new HorizontalScrollView(c);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = new LinearLayout(c);
        for (String cat : CursorStyles.CATEGORIES) {
            TextView t = VenomUi.text(c, cat, 13, cat.equals(mFilter) ? 0xFFFFFFFF : secondary, true);
            t.setBackgroundResource(cat.equals(mFilter) ? R.drawable.bg_play_button : R.drawable.bg_tile);
            t.setPadding(VenomUi.dp(c, 16), VenomUi.dp(c, 8), VenomUi.dp(c, 16), VenomUi.dp(c, 8));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = VenomUi.dp(c, 8);
            chips.addView(t, lp);
            t.setOnClickListener(v -> { mFilter = cat; build(); });
        }
        hs.addView(chips);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.topMargin = VenomUi.dp(c, 14);
        mRoot.addView(hs, hlp);

        // grid
        int cols = Math.max(2, (int) (getResources().getDisplayMetrics().widthPixels / getResources().getDisplayMetrics().density / 130f));
        LinearLayout row = null;
        int n = 0;
        for (CursorStyles.Def d : CursorStyles.ALL) {
            if (!mFilter.equals("All") && !d.category.equals(mFilter)) continue;
            if (n % cols == 0) {
                row = new LinearLayout(c);
                row.setPadding(0, VenomUi.dp(c, 10), 0, 0);
                mRoot.addView(row);
            }
            row.addView(tile(c, d), VenomUi.weight(c, n % cols == 0 ? 0 : 10));
            n++;
        }
        if (row != null) for (int i = n % cols; i != 0 && i < cols; i++) row.addView(new View(c), VenomUi.weight(c, 10));
    }

    private View tile(Context c, CursorStyles.Def d) {
        boolean sel = d.id.equals(style());
        LinearLayout t = new LinearLayout(c);
        t.setOrientation(LinearLayout.VERTICAL);
        t.setGravity(Gravity.CENTER_HORIZONTAL);
        t.setBackgroundResource(R.drawable.bg_tile);
        if (sel) {
            GradientDrawable g = new GradientDrawable();
            g.setCornerRadius(VenomUi.dp(c, 14));
            g.setColor(0x33A78BFA);
            g.setStroke(VenomUi.dp(c, 2), 0xFFA78BFA);
            t.setBackground(g);
        }
        int p = VenomUi.dp(c, 12);
        t.setPadding(p, p, p, p);
        ImageView iv = new ImageView(c);
        iv.setImageDrawable(CursorStyles.make(d.id, color()));
        t.addView(iv, new LinearLayout.LayoutParams(VenomUi.dp(c, 44), VenomUi.dp(c, 44)));
        TextView name = VenomUi.text(c, d.name, 12, getResources().getColor(R.color.primary_text), true);
        name.setGravity(Gravity.CENTER);
        name.setPadding(0, VenomUi.dp(c, 6), 0, 0);
        t.addView(name);
        t.addView(VenomUi.text(c, d.category, 10, getResources().getColor(R.color.secondary_text), false));
        t.setOnClickListener(v -> { mPrefs.edit().putString(CursorStyles.PREF_STYLE, d.id).apply(); build(); });
        return t;
    }
}
