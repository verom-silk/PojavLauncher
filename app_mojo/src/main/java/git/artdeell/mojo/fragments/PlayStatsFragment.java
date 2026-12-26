package git.artdeell.mojo.fragments;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import git.artdeell.mojo.R;
import git.artdeell.mojo.venom.VenomStats;
import git.artdeell.mojo.venom.VenomUi;

import org.json.JSONObject;

import java.text.DateFormat;
import java.util.Date;
import java.util.Iterator;

/** Play time totals and per-profile time. */
public class PlayStatsFragment extends Fragment {
    public static final String TAG = "PlayStatsFragment";

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle b) {
        Context c = requireContext();
        ScrollView sv = new ScrollView(c);
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        int p = VenomUi.dp(c, 16);
        root.setPadding(p, p, p, p);
        sv.addView(root);
        int pt = getResources().getColor(R.color.primary_text), st = getResources().getColor(R.color.secondary_text);
        root.addView(VenomUi.text(c, "Play Stats", 24, pt, true));
        JSONObject o = VenomStats.read();
        if (o.optInt("sessions") == 0) {
            TextView t = VenomUi.text(c, "Nothing yet. Play a session (at least 15 seconds) and your time shows up here.", 14, st, false);
            t.setPadding(0, VenomUi.dp(c, 10), 0, 0);
            root.addView(t);
            return sv;
        }
        LinearLayout top = VenomUi.card(c);
        top.addView(VenomUi.text(c, VenomStats.hours(o.optLong("total")), 30, getResources().getColor(R.color.accent_light), true));
        top.addView(VenomUi.text(c, "total play time", 13, st, false));
        top.addView(VenomUi.text(c, o.optInt("sessions") + " sessions  |  longest " + VenomStats.hours(o.optLong("longest"))
                + "\nLast played: " + DateFormat.getDateTimeInstance().format(new Date(o.optLong("last"))), 13, pt, false));
        root.addView(top);
        JSONObject per = o.optJSONObject("profiles");
        if (per != null) {
            LinearLayout card = VenomUi.card(c);
            card.addView(VenomUi.text(c, "By profile", 16, pt, true));
            Iterator<String> it = per.keys();
            while (it.hasNext()) {
                String k = it.next();
                JSONObject pr = per.optJSONObject(k);
                if (pr == null) continue;
                TextView t = VenomUi.text(c, (k.isEmpty() ? "Profile" : k) + "  -  " + VenomStats.hours(pr.optLong("ms"))
                        + " (" + pr.optInt("n") + " sessions)", 14, st, false);
                t.setPadding(0, VenomUi.dp(c, 6), 0, 0);
                card.addView(t);
            }
            root.addView(card);
        }
        TextView note = VenomUi.text(c, "Time is counted while the game is open.", 11, st, false);
        note.setPadding(0, VenomUi.dp(c, 10), 0, 0);
        root.addView(note);
        return sv;
    }
}
