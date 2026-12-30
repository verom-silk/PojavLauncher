package git.artdeell.mojo.fragments;

import android.content.Context;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import git.artdeell.mojo.R;
import git.artdeell.mojo.Tools;
import git.artdeell.mojo.venom.VenomUi;

/** Short, tap-to-open guide. Every topic is one line until you open it, then a few numbered steps. */
public class TutorialFragment extends Fragment {
    public static final String TAG = "TutorialFragment";

    private static final class Topic {
        final int icon; final String title, tagline; final String[] steps; final String action; final Class<? extends Fragment> target; final String tag;
        Topic(int icon, String title, String tagline, String[] steps, String action, Class<? extends Fragment> target, String tag) {
            this.icon = icon; this.title = title; this.tagline = tagline; this.steps = steps; this.action = action; this.target = target; this.tag = tag;
        }
    }

    private Topic[] topics() {
        return new Topic[]{
            new Topic(R.drawable.ic_px_zap, "Start playing", "Pick a version, press PLAY", new String[]{
                "On Home, tap the profile picker and choose a version.",
                "No version yet? Features > New installation.",
                "Tap PLAY. First time it downloads the game (internet on).",
                "Download needs an original Microsoft account."}, null, null, null),
            new Topic(R.drawable.ic_px_speed, "More FPS", "3 easy ways, one tap each", new String[]{
                "Performance Tuner: sets RAM and resolution for your phone.",
                "Venom Lite: light FPS mods in one tap (Fabric profile). Find it in Pack Studio.",
                "In game: lower render distance, graphics on Fast.",
                "The launcher helps, it can't promise a number. It depends on your phone."},
                "Open Performance Tuner", PerformanceTunerFragment.class, PerformanceTunerFragment.TAG),
            new Topic(R.drawable.ic_tile_mods, "Install mods", "Search, tap, done", new String[]{
                "Use a Fabric profile.",
                "Features > Mods and packs: search a mod, tap install.",
                "Installed mods: see all, switch off, delete.",
                "Mod Updater: update everything in one tap."},
                "Open Mods and packs", BrowseFragment.class, BrowseFragment.TAG),
            new Topic(R.drawable.ic_venom_servers, "Play with friends", "Cracked friends can join too", new String[]{
                "Use Fabric 1.21.11. Venom Link installs by itself.",
                "In game: open your world, press Esc, tap Venom Link.",
                "Tap Open world to friends, then Copy address.",
                "Friend: Multiplayer > Add Server > paste > join.",
                "The address lasts about 1 hour."},
                "Open Host World", HostWorldFragment.class, HostWorldFragment.TAG),
            new Topic(R.drawable.ic_px_book, "Command buttons", "Run /day with one tap", new String[]{
                "Open the controls editor in game.",
                "Add command button, type a name and a command like /time set day.",
                "Tap it in game: chat opens, the command is sent.",
                "Long press in edit mode to change it. Cheats must be on."}, null, null, null),
            new Topic(R.drawable.ic_px_home, "Skins", "Use or paint your own", new String[]{
                "Features > Skins: choose a skin image.",
                "Offline account? Tap Install when asked, so the skin shows in game.",
                "Skin Studio lets you paint a new one."},
                "Open Skins", SkinsFragment.class, SkinsFragment.TAG),
            new Topic(R.drawable.ic_px_memory_warning, "Game crashed?", "Crash Doctor tells you why", new String[]{
                "Features > Crash Doctor.",
                "It reads the log and shows the fix in plain words."},
                "Open Crash Doctor", CrashDoctorFragment.class, CrashDoctorFragment.TAG),
            new Topic(R.drawable.ic_modpack, "Worlds and backup", "Never lose a world", new String[]{
                "Auto Backup saves worlds after each session.",
                "Features > Worlds: backup, restore, share, import.",
                "Open a world .zip from WhatsApp with Venom Launcher to import it."},
                "Open Worlds", WorldsFragment.class, WorldsFragment.TAG),
        };
    }

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle b) {
        Context c = requireContext();
        int pt = getResources().getColor(R.color.primary_text), st = getResources().getColor(R.color.secondary_text);
        ScrollView sv = new ScrollView(c);
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        int p = VenomUi.dp(c, 16);
        root.setPadding(p, p, p, p);
        sv.addView(root);
        root.addView(VenomUi.text(c, "Tutorial", 24, pt, true));
        TextView sub = VenomUi.text(c, "Tap a topic to open it.", 13, st, false);
        sub.setPadding(0, VenomUi.dp(c, 2), 0, VenomUi.dp(c, 4));
        root.addView(sub);
        for (Topic t : topics()) root.addView(topicCard(c, t), cardParams(c));
        return sv;
    }

    private LinearLayout.LayoutParams cardParams(Context c) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = VenomUi.dp(c, 10);
        return lp;
    }

    private View topicCard(Context c, Topic t) {
        int pt = getResources().getColor(R.color.primary_text), st = getResources().getColor(R.color.secondary_text), ac = getResources().getColor(R.color.accent_light);
        LinearLayout card = VenomUi.card(c);

        LinearLayout head = new LinearLayout(c);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        ImageView icon = new ImageView(c);
        icon.setImageResource(t.icon);
        icon.setBackgroundResource(R.drawable.bg_icon_chip);
        int pad = VenomUi.dp(c, 9);
        icon.setPadding(pad, pad, pad, pad);
        head.addView(icon, new LinearLayout.LayoutParams(VenomUi.dp(c, 44), VenomUi.dp(c, 44)));
        LinearLayout txt = new LinearLayout(c);
        txt.setOrientation(LinearLayout.VERTICAL);
        txt.setPadding(VenomUi.dp(c, 12), 0, 0, 0);
        txt.addView(VenomUi.text(c, t.title, 16, pt, true));
        txt.addView(VenomUi.text(c, t.tagline, 12, st, false));
        head.addView(txt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView arrow = VenomUi.text(c, "+", 22, ac, true);
        head.addView(arrow);
        card.addView(head);

        LinearLayout body = new LinearLayout(c);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setVisibility(View.GONE);
        body.setPadding(0, VenomUi.dp(c, 10), 0, 0);
        for (int i = 0; i < t.steps.length; i++) {
            LinearLayout row = new LinearLayout(c);
            row.setOrientation(LinearLayout.HORIZONTAL);
            TextView n = VenomUi.text(c, String.valueOf(i + 1), 12, pt, true);
            n.setGravity(Gravity.CENTER);
            n.setBackgroundResource(R.drawable.bg_icon_chip);
            row.addView(n, new LinearLayout.LayoutParams(VenomUi.dp(c, 24), VenomUi.dp(c, 24)));
            TextView s = VenomUi.text(c, t.steps[i], 14, pt, false);
            s.setPadding(VenomUi.dp(c, 10), 0, 0, 0);
            row.addView(s, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rp.topMargin = VenomUi.dp(c, 8);
            body.addView(row, rp);
        }
        if (t.action != null) {
            Button bt = VenomUi.button(c, t.action, true);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = VenomUi.dp(c, 12);
            bt.setLayoutParams(lp);
            bt.setOnClickListener(v -> Tools.swapFragment(requireActivity(), t.target, t.tag, null));
            body.addView(bt);
        }
        card.addView(body);
        card.setOnClickListener(v -> {
            boolean open = body.getVisibility() != View.VISIBLE;
            body.setVisibility(open ? View.VISIBLE : View.GONE);
            arrow.setText(open ? "-" : "+");
        });
        return card;
    }
}
