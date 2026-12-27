package git.artdeell.mojo.fragments;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import git.artdeell.mojo.R;
import git.artdeell.mojo.instances.Instance;
import git.artdeell.mojo.instances.Instances;
import git.artdeell.mojo.venom.HostWorld;
import git.artdeell.mojo.venom.ProfileInfo;
import git.artdeell.mojo.venom.VenomUi;

/** Host World: installs Venom Link and explains how to invite friends into your world. */
public class HostWorldFragment extends Fragment {
    public static final String TAG = "HostWorldFragment";

    private TextView mStatus, mButton;
    private boolean mBusy;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle b) {
        Context c = requireContext();
        int primary = getResources().getColor(R.color.primary_text), secondary = getResources().getColor(R.color.secondary_text);
        ScrollView sv = new ScrollView(c);
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        int p = VenomUi.dp(c, 16);
        root.setPadding(p, p, p, p);
        sv.addView(root);

        root.addView(VenomUi.text(c, "Host World", 24, primary, true));
        TextView sub = VenomUi.text(c, "Invite friends into your world, cracked friends too.", 13, secondary, false);
        sub.setPadding(0, VenomUi.dp(c, 4), 0, VenomUi.dp(c, 10));
        root.addView(sub);

        LinearLayout card = VenomUi.card(c);
        card.addView(VenomUi.text(c, "Venom Link", 17, getResources().getColor(R.color.accent_light), true));
        mStatus = VenomUi.text(c, "Checking...", 13, primary, false);
        card.addView(mStatus);
        mButton = VenomUi.text(c, "INSTALL VENOM LINK", 13, 0xFFFFFFFF, true);
        mButton.setGravity(android.view.Gravity.CENTER);
        mButton.setBackgroundResource(R.drawable.bg_tile);
        mButton.setPadding(0, VenomUi.dp(c, 12), 0, VenomUi.dp(c, 12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = VenomUi.dp(c, 10);
        card.addView(mButton, lp);
        mButton.setOnClickListener(v -> install());
        root.addView(card);

        LinearLayout how = VenomUi.card(c);
        how.addView(VenomUi.text(c, "How it works", 15, primary, true));
        how.addView(VenomUi.text(c, "1. Use a Fabric 1.21.11 profile and tap Install Venom Link above (once).\n"
                + "2. Launch the game and open your world.\n"
                + "3. Press Esc, then the Venom Link button.\n"
                + "4. Tap Open world to friends. After a few seconds an address appears. Tap Copy address.\n"
                + "5. Send the address to your friend. They choose Multiplayer, Add Server, paste it and join.\n\n"
                + "Cracked friends can join. The address works for about 1 hour, then open the world again for a new one. "
                + "On the same Wi-Fi or hotspot, friends also see your world in the LAN list.", 13, secondary, false));
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hp.topMargin = VenomUi.dp(c, 10);
        root.addView(how, hp);
        return sv;
    }

    @Override
    public void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        new Thread(() -> {
            Instance inst = Instances.loadSelectedInstance();
            boolean on = inst != null && HostWorld.isVenomLinkInstalled(inst);
            String ver = inst == null ? "" : ProfileInfo.parse(inst.versionId).label();
            if (!isAdded()) return;
            requireActivity().runOnUiThread(() -> {
                if (inst == null) mStatus.setText("No profile selected. Pick one on the Home screen.");
                else mStatus.setText((on ? "Installed" : "Not installed") + " in \"" + inst.name + "\" (" + ver + ").");
                mStatus.setTextColor(on ? 0xFF86EFAC : getResources().getColor(R.color.primary_text));
                mButton.setText(on ? "REINSTALL / UPDATE" : "INSTALL VENOM LINK");
            });
        }).start();
    }

    private void install() {
        if (mBusy) return;
        Instance inst = Instances.loadSelectedInstance();
        if (inst == null) { Toast.makeText(requireContext(), "Select a profile first.", Toast.LENGTH_LONG).show(); return; }
        mBusy = true;
        mStatus.setText("Installing Venom Link...");
        Context app = requireContext().getApplicationContext();
        new Thread(() -> {
            String err = null;
            try { HostWorld.installVenomLink(app, inst); } catch (Exception e) { err = e.getMessage(); }
            final String fe = err;
            mBusy = false;
            if (!isAdded()) return;
            requireActivity().runOnUiThread(() -> {
                Toast.makeText(requireContext(), fe == null ? "Venom Link installed." : fe, Toast.LENGTH_LONG).show();
                refresh();
            });
        }).start();
    }
}
