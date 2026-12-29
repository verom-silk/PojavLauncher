package git.artdeell.mojo.fragments;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import git.artdeell.mojo.R;
import git.artdeell.mojo.Tools;
import git.artdeell.mojo.venom.VenomUi;

/** Short how-to guide for the main things the launcher does. */
public class TutorialFragment extends Fragment {
    public static final String TAG = "TutorialFragment";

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
        root.addView(VenomUi.text(c, "Everything you need, step by step.", 13, st, false));

        section(root, "1. Start playing",
                "1. Go to Home and tap the profile picker to choose a version.\\n"
                + "2. No version yet? Features > New installation.\\n"
                + "3. Tap PLAY. The first time it downloads the game, so keep internet on.\\n"
                + "The game needs an original Microsoft account to download. Offline accounts work once the files are on the phone.",
                null, null);
        section(root, "2. Boost your FPS",
                "The launcher cannot magically add FPS, but it helps in 3 ways:\\n"
                + "- Performance Tuner checks your phone and sets RAM and resolution (try Battery saver on weak phones).\\n"
                + "- Venom Lite installs light FPS mods in one tap (on a Fabric profile). Open Pack Studio and pick Venom Lite.\\n"
                + "- In the game: lower render distance and set graphics to Fast.\\n"
                + "Results depend on your phone and version.",
                "Open Performance Tuner", () -> go(PerformanceTunerFragment.class, PerformanceTunerFragment.TAG));
        section(root, "3. Install mods",
                "1. Use a Fabric (or Forge) profile. Features > New installation.\\n"
                + "2. Features > Mods and packs: search a mod and tap install. Needed extra mods install by themselves.\\n"
                + "3. Features > Installed mods shows every mod, with switches to turn them off.\\n"
                + "4. Features > Mod Updater updates them all in one tap.",
                "Open Mods and packs", () -> go(BrowseFragment.class, BrowseFragment.TAG));
        section(root, "4. Play with friends",
                "1. Use a Fabric 1.21.11 profile. Venom Link installs itself.\\n"
                + "2. Start the game, open your world, press Esc, tap Venom Link.\\n"
                + "3. Tap Open world to friends, then Copy address and send it to your friend.\\n"
                + "4. Your friend taps Multiplayer, Add Server, pastes the address and joins. Cracked friends can join too.\\n"
                + "The address works for about 1 hour. On the same Wi-Fi or hotspot your friend also sees the world in the LAN list.",
                "Open Host World", () -> go(HostWorldFragment.class, HostWorldFragment.TAG));
        section(root, "5. Command buttons",
                "1. In the game open the controls editor.\\n"
                + "2. Choose Add command button, type a name and a command like /time set day (or tap a template).\\n"
                + "3. Tap the button in the game: it opens chat, types the command and sends it.\\n"
                + "4. In edit mode, long press the button and choose Edit command to change it.\\n"
                + "Cheats must be on in the world.", null, null);
        section(root, "6. Skins",
                "1. Features > Skins: pick a skin image for your account.\\n"
                + "2. Offline account? The launcher offers to install CustomSkinLoader so the skin shows in the game.\\n"
                + "3. Features > Skin Studio lets you paint your own skin.",
                "Open Skins", () -> go(SkinsFragment.class, SkinsFragment.TAG));
        section(root, "7. Game crashed?",
                "Features > Crash Doctor reads the log and tells you why it crashed and how to fix it.",
                "Open Crash Doctor", () -> go(CrashDoctorFragment.class, CrashDoctorFragment.TAG));
        section(root, "8. Keep your worlds safe",
                "Features > Auto Backup saves your worlds after each game session. Features > Worlds lets you back up, restore, share and import worlds. "
                + "Open a world .zip from WhatsApp or Files with Venom Launcher to import it.",
                "Open Worlds", () -> go(WorldsFragment.class, WorldsFragment.TAG));
        section(root, "9. Updates", "The launcher tells you when a new version is ready. You can also use Features > Check for updates.", null, null);
        return sv;
    }

    private void section(LinearLayout root, String title, String body, String actionLabel, Runnable action) {
        Context c = requireContext();
        LinearLayout card = VenomUi.card(c);
        card.addView(VenomUi.text(c, title, 16, getResources().getColor(R.color.accent_light), true));
        android.widget.TextView t = VenomUi.text(c, body, 13, getResources().getColor(R.color.primary_text), false);
        t.setPadding(0, VenomUi.dp(c, 6), 0, 0);
        card.addView(t);
        if (actionLabel != null) {
            Button bt = VenomUi.button(c, actionLabel, false);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.topMargin = VenomUi.dp(c, 10);
            bt.setLayoutParams(lp);
            bt.setOnClickListener(v -> action.run());
            card.addView(bt);
        }
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cp.topMargin = VenomUi.dp(c, 10);
        root.addView(card, cp);
    }

    private void go(Class<? extends Fragment> f, String tag) {
        Tools.swapFragment(requireActivity(), f, tag, null);
    }
}
