package git.artdeell.mojo.venom;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;

import git.artdeell.mojo.R;

import java.util.List;
import java.util.Locale;

/** Card-style rows (icon, title, chevron) for the in-game side menu. Row order and count are unchanged. */
public class VenomDrawerAdapter extends ArrayAdapter<String> {
    public VenomDrawerAdapter(Context c, List<String> items) {
        super(c, 0, items);
    }

    private static int iconFor(String label) {
        String l = label.toLowerCase(Locale.ROOT);
        if (l.contains("force")) return R.drawable.ic_px_trash;
        if (l.contains("log")) return R.drawable.ic_px_console;
        if (l.contains("keycode")) return R.drawable.ic_px_letters;
        if (l.contains("quick")) return R.drawable.ic_px_sliders;
        if (l.contains("switch")) return R.drawable.ic_px_switch_arrows_x;
        if (l.contains("host")) return R.drawable.ic_venom_servers;
        if (l.contains("controls") || l.contains("joystick")) return R.drawable.ic_px_gamepad;
        if (l.contains("add")) return R.drawable.ic_px_edit;
        if (l.contains("load")) return R.drawable.ic_px_folder;
        if (l.contains("save")) return R.drawable.ic_px_data_import;
        if (l.contains("controlmap")) return R.drawable.ic_px_file;
        if (l.contains("leave")) return R.drawable.ic_px_arrow_left;
        return R.drawable.ic_tile_more;
    }

    @NonNull
    @Override
    public View getView(int position, View convert, @NonNull ViewGroup parent) {
        Context c = getContext();
        String label = getItem(position);
        LinearLayout row = new LinearLayout(c);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int p = VenomUi.dp(c, 10);
        row.setPadding(p, p, p, p);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(VenomUi.dp(c, 16));
        bg.setColor(0xFF1E1B2E);
        row.setBackground(bg);

        ImageView icon = new ImageView(c);
        icon.setImageResource(iconFor(label == null ? "" : label));
        icon.setColorFilter(0xFFC4B5FD);
        int ip = VenomUi.dp(c, 8);
        icon.setPadding(ip, ip, ip, ip);
        GradientDrawable ibg = new GradientDrawable();
        ibg.setCornerRadius(VenomUi.dp(c, 12));
        ibg.setColor(0x22FFFFFF);
        icon.setBackground(ibg);
        row.addView(icon, new LinearLayout.LayoutParams(VenomUi.dp(c, 36), VenomUi.dp(c, 36)));

        TextView t = new TextView(c);
        t.setText(label);
        t.setTextColor(0xFFFFFFFF);
        t.setTextSize(14);
        t.setTypeface(t.getTypeface(), android.graphics.Typeface.BOLD);
        t.setPadding(VenomUi.dp(c, 10), 0, 0, 0);
        row.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView chev = new TextView(c);
        chev.setText("\u203A");
        chev.setTextColor(0xFF9890C0);
        chev.setTextSize(20);
        row.addView(chev);
        return row;
    }

    /** Gives a side-menu ListView the Venom look: dark panel, card rows, 260dp wide. */
    public static void style(android.widget.ListView lv) {
        Context c = lv.getContext();
        lv.setBackgroundColor(0xF20D0B1A);
        lv.setDivider(null);
        lv.setDividerHeight(VenomUi.dp(c, 8));
        int pad = VenomUi.dp(c, 12);
        lv.setPadding(pad, pad, pad, pad);
        lv.setClipToPadding(false);
        ViewGroup.LayoutParams lp = lv.getLayoutParams();
        if (lp != null) { lp.width = VenomUi.dp(c, 260); lv.setLayoutParams(lp); }
    }
}
