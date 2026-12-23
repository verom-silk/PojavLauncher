package git.artdeell.mojo.venom;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import git.artdeell.mojo.R;
import git.artdeell.mojo.customui.Motion;

/** Tiny view factory so the new screens share one look. */
public final class VenomUi {
    private VenomUi() {}

    public static int dp(Context c, float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics());
    }

    public static TextView text(Context c, String s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    public static Button button(Context c, String label, boolean primary) {
        Button b = new Button(c);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setTextSize(13);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setBackgroundResource(primary ? R.drawable.bg_play_button : R.drawable.bg_tile);
        b.setPadding(dp(c, 14), 0, dp(c, 14), 0);
        b.setMinHeight(0);
        b.setMinimumHeight(dp(c, 40));
        Motion.pressable(b);
        return b;
    }

    public static LinearLayout card(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setBackgroundResource(R.drawable.bg_glass_panel);
        int p = dp(c, 14);
        l.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(c, 10);
        l.setLayoutParams(lp);
        return l;
    }

    public static LinearLayout.LayoutParams weight(Context c, int marginStartDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMarginStart(dp(c, marginStartDp));
        return lp;
    }

    public static View spacer(Context c, int dpH) {
        View v = new View(c);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(c, dpH)));
        return v;
    }

    public static int gravityCenter() { return Gravity.CENTER; }

    /** The account currently picked in the top bar, or null. Reads a small file, so avoid hot paths. */
    public static git.artdeell.mojo.authenticator.accounts.Account currentAccount() {
        try {
            git.artdeell.mojo.authenticator.accounts.Accounts a = git.artdeell.mojo.authenticator.accounts.Accounts.load();
            if (a.accounts.isEmpty()) return null;
            return a.accounts.get(Math.min(a.selectionIndex, a.accounts.size() - 1));
        } catch (Exception e) {
            return null;
        }
    }
}
