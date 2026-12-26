package git.artdeell.mojo.fragments;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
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

/** Host World: one-tap e4mc install and a copyable public address once the world is open to LAN. */
public class HostWorldFragment extends Fragment {
    public static final String TAG = "HostWorldFragment";

    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private LinearLayout mRoot;
    private TextView mProfile, mStatus, mAddress, mAddressHint;
    private TextView mInstall, mCopy, mCracked, mCrackedStatus, mSess, mSessStatus;
    private Instance mInstance;
    private boolean mBusy;

    private final Runnable mPoll = new Runnable() {
        @Override public void run() {
            if (!isAdded()) return;
            new Thread(() -> {
                String a = HostWorld.findAddress();
                if (isAdded()) requireActivity().runOnUiThread(() -> showAddress(a));
            }).start();
            mHandler.postDelayed(this, 2000);
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle b) {
        Context c = requireContext();
        ScrollView sv = new ScrollView(c);
        sv.setFillViewport(true);
        mRoot = new LinearLayout(c);
        mRoot.setOrientation(LinearLayout.VERTICAL);
        int p = VenomUi.dp(c, 16);
        mRoot.setPadding(p, p, p, p);
        sv.addView(mRoot);

        int primary = getResources().getColor(R.color.primary_text);
        int secondary = getResources().getColor(R.color.secondary_text);
        mRoot.addView(VenomUi.text(c, "Host World", 24, primary, true));
        TextView sub = VenomUi.text(c, "Let friends join your single-player world over the internet.", 13, secondary, false);
        sub.setPadding(0, VenomUi.dp(c, 4), 0, VenomUi.dp(c, 10));
        mRoot.addView(sub);

        LinearLayout setup = VenomUi.card(c);
        setup.addView(VenomUi.text(c, "1. Set up", 16, primary, true));
        mProfile = VenomUi.text(c, "", 12, secondary, false);
        mProfile.setPadding(0, VenomUi.dp(c, 4), 0, 0);
        setup.addView(mProfile);
        mStatus = VenomUi.text(c, "", 13, primary, false);
        mStatus.setPadding(0, VenomUi.dp(c, 8), 0, VenomUi.dp(c, 8));
        setup.addView(mStatus);
        mInstall = VenomUi.text(c, "INSTALL E4MC", 13, 0xFFFFFFFF, true);
        mInstall.setGravity(Gravity.CENTER);
        mInstall.setBackgroundResource(R.drawable.bg_play_button);
        mInstall.setPadding(0, VenomUi.dp(c, 12), 0, VenomUi.dp(c, 12));
        setup.addView(mInstall);
        mRoot.addView(setup);

        LinearLayout crack = VenomUi.card(c);
        ((LinearLayout.LayoutParams) crack.getLayoutParams()).topMargin = VenomUi.dp(c, 12);
        crack.addView(VenomUi.text(c, "Cracked friends", 16, primary, true));
        TextView cwhy = VenomUi.text(c, "By default only premium accounts can join a LAN world. This adds an Online Mode switch to Open to LAN "
                + "(Fabric profiles only). Turn Online Mode off there. Then only share the address with people you trust, "
                + "because anyone with it can join under any name.", 12, secondary, false);
        cwhy.setPadding(0, VenomUi.dp(c, 6), 0, VenomUi.dp(c, 8));
        crack.addView(cwhy);
        mCrackedStatus = VenomUi.text(c, "", 13, primary, false);
        mCrackedStatus.setPadding(0, 0, 0, VenomUi.dp(c, 8));
        crack.addView(mCrackedStatus);
        mCracked = VenomUi.text(c, "INSTALL CRACKED-FRIENDS ADD-ON", 13, 0xFFFFFFFF, true);
        mCracked.setGravity(Gravity.CENTER);
        mCracked.setBackgroundResource(R.drawable.bg_play_button);
        mCracked.setPadding(0, VenomUi.dp(c, 12), 0, VenomUi.dp(c, 12));
        crack.addView(mCracked);
        mRoot.addView(crack);
        mCracked.setOnClickListener(v -> installCracked());

        LinearLayout sess = VenomUi.card(c);
        ((LinearLayout.LayoutParams) sess.getLayoutParams()).topMargin = VenomUi.dp(c, 12);
        sess.addView(VenomUi.text(c, "Session ID mode (optional)", 16, primary, true));
        TextView swhy = VenomUi.text(c, "The Local Multiplayer mod by saimafzal1500-droid lets you invite friends one by one: "
                + "you send a one-time Session ID, they paste it in the mod, you press Accept. Up to 8 players. "
                + "Fabric 1.21.11 only, and every friend needs the mod too. While hosting, Minecraft does not check accounts, "
                + "so only accept people you know. Venom downloads it from the author's page when you tap install.", 12, secondary, false);
        swhy.setPadding(0, VenomUi.dp(c, 6), 0, VenomUi.dp(c, 8));
        sess.addView(swhy);
        mSessStatus = VenomUi.text(c, "", 13, primary, false);
        mSessStatus.setPadding(0, 0, 0, VenomUi.dp(c, 8));
        sess.addView(mSessStatus);
        mSess = VenomUi.text(c, "INSTALL LOCAL MULTIPLAYER", 13, 0xFFFFFFFF, true);
        mSess.setGravity(Gravity.CENTER);
        mSess.setBackgroundResource(R.drawable.bg_tile);
        mSess.setPadding(0, VenomUi.dp(c, 12), 0, VenomUi.dp(c, 12));
        sess.addView(mSess);
        mRoot.addView(sess);
        mSess.setOnClickListener(v -> installSession());

        LinearLayout steps = VenomUi.card(c);
        ((LinearLayout.LayoutParams) steps.getLayoutParams()).topMargin = VenomUi.dp(c, 12);
        steps.addView(VenomUi.text(c, "2. Start hosting", 16, primary, true));
        TextView how = VenomUi.text(c, "Start the game with this profile and open your world. "
                + "Press Esc and choose Open to LAN, then Start LAN World. e4mc then creates a public address. "
                + "It shows up below, and in the game menu under Host World address.", 13, secondary, false);
        how.setPadding(0, VenomUi.dp(c, 6), 0, 0);
        steps.addView(how);
        mRoot.addView(steps);

        LinearLayout addr = VenomUi.card(c);
        ((LinearLayout.LayoutParams) addr.getLayoutParams()).topMargin = VenomUi.dp(c, 12);
        addr.addView(VenomUi.text(c, "3. Share the address", 16, primary, true));
        mAddress = VenomUi.text(c, "", 18, 0xFFC4B5FD, true);
        mAddress.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        mAddress.setTextIsSelectable(true);
        mAddress.setPadding(0, VenomUi.dp(c, 10), 0, VenomUi.dp(c, 4));
        addr.addView(mAddress);
        mAddressHint = VenomUi.text(c, "", 12, secondary, false);
        addr.addView(mAddressHint);
        mCopy = VenomUi.text(c, "COPY ADDRESS", 13, 0xFFFFFFFF, true);
        mCopy.setGravity(Gravity.CENTER);
        mCopy.setBackgroundResource(R.drawable.bg_play_button);
        mCopy.setPadding(0, VenomUi.dp(c, 12), 0, VenomUi.dp(c, 12));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.topMargin = VenomUi.dp(c, 10);
        addr.addView(mCopy, clp);
        TextView share = VenomUi.text(c, "SHARE ROOM CODE", 13, 0xFFFFFFFF, true);
        share.setGravity(Gravity.CENTER);
        share.setBackgroundResource(R.drawable.bg_tile);
        share.setPadding(0, VenomUi.dp(c, 12), 0, VenomUi.dp(c, 12));
        share.setOnClickListener(v -> {
            String a = mAddress.getText().toString();
            if (a.isEmpty() || !a.contains(".")) return;
            String mc = null;
            try {
                git.artdeell.mojo.instances.Instance in = git.artdeell.mojo.instances.Instances.loadSelectedInstance();
                if (in != null) mc = git.artdeell.mojo.venom.ProfileInfo.parse(in.versionId).mc;
            } catch (Throwable ignored) { }
            String code = "VENOM:" + a + (mc == null ? "" : "|" + mc);
            String msg = "Join my Minecraft world! Address: " + a + (mc == null ? "" : " (Minecraft " + mc + ")")
                    + "\nIn Venom Launcher: Features > Join Room, paste this code:\n" + code;
            android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(android.content.Intent.EXTRA_TEXT, msg);
            startActivity(android.content.Intent.createChooser(i, "Share room"));
        });
        addr.addView(share, clp);
        mRoot.addView(addr);

        mInstall.setOnClickListener(v -> install());
        mCopy.setOnClickListener(v -> {
            String a = mAddress.getText().toString();
            if (a.isEmpty()) return;
            ((ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("e4mc address", a));
            Toast.makeText(requireContext(), "Copied " + a, Toast.LENGTH_SHORT).show();
        });
        showAddress(null);
        return sv;
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshSetup();
        mHandler.post(mPoll);
    }

    @Override
    public void onPause() {
        super.onPause();
        mHandler.removeCallbacks(mPoll);
    }

    private void refreshSetup() {
        new Thread(() -> {
            Instance inst = Instances.loadSelectedInstance();
            String problem = HostWorld.problem(inst);
            boolean installed = inst != null && HostWorld.isInstalled(inst);
            boolean crackedOn = inst != null && HostWorld.isOfflineLanInstalled(inst);
            boolean sessOn = inst != null && HostWorld.isSessionModInstalled(inst);
            if (!isAdded()) return;
            requireActivity().runOnUiThread(() -> {
                mInstance = inst;
                mSessStatus.setText(sessOn ? "Installed. In game: Local Multiplayer (top left) > Host World." : "Not installed.");
                mSessStatus.setTextColor(sessOn ? 0xFF86EFAC : getResources().getColor(R.color.primary_text));
                mSess.setText(sessOn ? "REINSTALL / UPDATE" : "INSTALL LOCAL MULTIPLAYER");
                mCrackedStatus.setText(crackedOn ? "Add-on installed. In Open to LAN, switch Online Mode off." : "Add-on not installed.");
                mCrackedStatus.setTextColor(crackedOn ? 0xFF86EFAC : getResources().getColor(R.color.primary_text));
                mCracked.setText(crackedOn ? "REINSTALL / UPDATE ADD-ON" : "INSTALL CRACKED-FRIENDS ADD-ON");
                mCracked.setVisibility(problem != null ? View.GONE : View.VISIBLE);
                mProfile.setText(inst == null ? "No profile" : inst.name + "  -  " + ProfileInfo.parse(inst.versionId).label());
                if (problem != null) {
                    mStatus.setText(problem);
                    mStatus.setTextColor(0xFFFF8A8A);
                    mInstall.setVisibility(View.GONE);
                } else if (installed) {
                    mStatus.setText("e4mc is installed in this profile. You are ready to host.");
                    mStatus.setTextColor(0xFF86EFAC);
                    mInstall.setVisibility(View.VISIBLE);
                    mInstall.setText("REINSTALL / UPDATE E4MC");
                } else {
                    mStatus.setText("e4mc is not installed in this profile yet.");
                    mStatus.setTextColor(getResources().getColor(R.color.primary_text));
                    mInstall.setVisibility(View.VISIBLE);
                    mInstall.setText("INSTALL E4MC");
                }
            });
        }).start();
    }

    private void install() {
        if (mBusy || mInstance == null) return;
        mBusy = true;
        mInstall.setText("INSTALLING...");
        mStatus.setTextColor(getResources().getColor(R.color.primary_text));
        mStatus.setText("Downloading e4mc from Modrinth...");
        final Instance inst = mInstance;
        new Thread(() -> {
            String err = null;
            try { HostWorld.install(inst); } catch (Exception e) { err = e.getMessage(); }
            String fail = err;
            if (!isAdded()) { mBusy = false; return; }
            requireActivity().runOnUiThread(() -> {
                mBusy = false;
                if (fail != null) {
                    mStatus.setText(fail);
                    mStatus.setTextColor(0xFFFF8A8A);
                    mInstall.setText("TRY AGAIN");
                } else {
                    Toast.makeText(requireContext(), "e4mc installed.", Toast.LENGTH_LONG).show();
                    refreshSetup();
                }
            });
        }).start();
    }

    private void installSession() {
        if (mBusy || mInstance == null) return;
        final Instance inst = mInstance;
        final java.util.List<java.io.File> dups = HostWorld.sessionModDuplicates(inst);
        if (dups.isEmpty()) { doInstallSession(inst, dups); return; }
        StringBuilder names = new StringBuilder();
        for (java.io.File f : dups) names.append("\n- ").append(f.getName());
        new android.app.AlertDialog.Builder(requireContext()).setTitle("Duplicate mods")
                .setMessage("The Local Multiplayer mod already contains e4mc and Fabric API. Having them separately can crash the game:" + names
                        + "\n\nDisable these files? (They are renamed to .disabled, not deleted.)")
                .setPositiveButton("Disable and install", (d, w) -> doInstallSession(inst, dups))
                .setNegativeButton("Cancel", null).show();
    }

    private void doInstallSession(Instance inst, java.util.List<java.io.File> dups) {
        mBusy = true;
        mSess.setText("INSTALLING...");
        mSessStatus.setTextColor(getResources().getColor(R.color.primary_text));
        mSessStatus.setText("Downloading from the author's page...");
        new Thread(() -> {
            String err = null;
            try { HostWorld.installSessionMod(inst); HostWorld.disableFiles(dups); } catch (Exception e) { err = e.getMessage(); }
            String fail = err;
            if (!isAdded()) { mBusy = false; return; }
            requireActivity().runOnUiThread(() -> {
                mBusy = false;
                if (fail != null) {
                    mSessStatus.setText(fail);
                    mSessStatus.setTextColor(0xFFFF8A8A);
                    mSess.setText("TRY AGAIN");
                } else {
                    Toast.makeText(requireContext(), "Installed.", Toast.LENGTH_LONG).show();
                    refreshSetup();
                }
            });
        }).start();
    }

    private void installCracked() {
        if (mBusy || mInstance == null) return;
        mBusy = true;
        mCracked.setText("INSTALLING...");
        mCrackedStatus.setTextColor(getResources().getColor(R.color.primary_text));
        mCrackedStatus.setText("Downloading OfflineLAN from Modrinth...");
        final Instance inst = mInstance;
        new Thread(() -> {
            String err = null;
            try { HostWorld.installOfflineLan(inst); } catch (Exception e) { err = e.getMessage(); }
            String fail = err;
            if (!isAdded()) { mBusy = false; return; }
            requireActivity().runOnUiThread(() -> {
                mBusy = false;
                if (fail != null) {
                    mCrackedStatus.setText(fail);
                    mCrackedStatus.setTextColor(0xFFFF8A8A);
                    mCracked.setText("TRY AGAIN");
                } else {
                    Toast.makeText(requireContext(), "Add-on installed.", Toast.LENGTH_LONG).show();
                    refreshSetup();
                }
            });
        }).start();
    }

    private void showAddress(@Nullable String a) {
        if (mAddress == null) return;
        if (a == null) {
            mAddress.setText("");
            String problem = HostWorld.lastProblem();
            mAddressHint.setText(problem == null
                    ? "Waiting for the game. No address yet: open your world to LAN first."
                    : "e4mc reported a problem, so there is no address:\n" + problem
                    + "\n\nThis usually means e4mc could not reach its relay. Switch Wi-Fi or mobile data, or set Private DNS "
                    + "to dns.google (Settings, Network), then open the world to LAN again.");
            mCopy.setAlpha(0.4f);
            mCopy.setEnabled(false);
        } else {
            mAddress.setText(a);
            mAddressHint.setText("Friends add this as a server address in Multiplayer.");
            mCopy.setAlpha(1f);
            mCopy.setEnabled(true);
        }
    }
}
