package git.artdeell.mojo.fragments;

import android.app.AlertDialog;
import android.content.Context;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import git.artdeell.mojo.MojoApplication;
import git.artdeell.mojo.R;
import git.artdeell.mojo.extra.ExtraConstants;
import git.artdeell.mojo.extra.ExtraCore;
import git.artdeell.mojo.servers.ServerJoin;
import git.artdeell.mojo.servers.ServerPing;
import git.artdeell.mojo.servers.ServerStore;
import git.artdeell.mojo.venom.VenomUi;

import java.text.DateFormat;
import java.util.Date;
import java.util.List;

/** Last played + favourite multiplayer servers with live player count, one tap to join. */
public class ServersFragment extends Fragment {
    public static final String TAG = "ServersFragment";

    private ServerStore mStore;
    private LinearLayout mRoot;

    public ServersFragment() { super(); }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle b) {
        Context c = requireContext();
        mStore = new ServerStore(c);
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

    @Override
    public void onResume() {
        super.onResume();
        mStore.recordFromLog();
        build();
    }

    private void build() {
        if (!isAdded()) return;
        Context c = requireContext();
        mRoot.removeAllViews();
        int primary = getResources().getColor(R.color.primary_text);
        int secondary = getResources().getColor(R.color.secondary_text);
        mRoot.addView(VenomUi.text(c, "Servers", 24, primary, true));
        TextView sub = VenomUi.text(c, "Tap Play to launch Minecraft straight into a server.", 13, secondary, false);
        sub.setPadding(0, VenomUi.dp(c, 4), 0, VenomUi.dp(c, 10));
        mRoot.addView(sub);

        TextView add = VenomUi.button(c, "+  Add server", true);
        mRoot.addView(add, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, VenomUi.dp(c, 46)));
        add.setOnClickListener(v -> askAdd(null));

        List<ServerStore.Entry> recents = mStore.recents();
        section("LAST PLAYED");
        if (recents.isEmpty()) hint("Servers you join will show up here.");
        for (ServerStore.Entry e : recents) mRoot.addView(row(e, true));

        List<ServerStore.Entry> favs = mStore.favorites();
        section("FAVORITES");
        if (favs.isEmpty()) hint("Tap the star on a server to keep it here.");
        for (ServerStore.Entry e : favs) mRoot.addView(row(e, false));
    }

    private void section(String s) {
        Context c = requireContext();
        TextView t = VenomUi.text(c, s, 12, getResources().getColor(R.color.secondary_text), true);
        t.setLetterSpacing(0.12f);
        t.setPadding(VenomUi.dp(c, 2), VenomUi.dp(c, 20), 0, VenomUi.dp(c, 6));
        mRoot.addView(t);
    }

    private void hint(String s) {
        Context c = requireContext();
        TextView t = VenomUi.text(c, s, 13, getResources().getColor(R.color.secondary_text), false);
        t.setPadding(VenomUi.dp(c, 2), 0, 0, VenomUi.dp(c, 4));
        mRoot.addView(t);
    }

    private View row(ServerStore.Entry e, boolean recent) {
        Context c = requireContext();
        int primary = getResources().getColor(R.color.primary_text);
        int secondary = getResources().getColor(R.color.secondary_text);
        LinearLayout card = VenomUi.card(c);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.bottomMargin = VenomUi.dp(c, 8);
        card.setLayoutParams(clp);

        LinearLayout top = new LinearLayout(c);
        top.setGravity(Gravity.CENTER_VERTICAL);
        final android.widget.ImageView icon = new android.widget.ImageView(c);
        icon.setImageResource(R.drawable.ic_venom_servers);
        icon.setColorFilter(0xFFC4B5FD);
        icon.setPadding(VenomUi.dp(c, 10), VenomUi.dp(c, 10), VenomUi.dp(c, 10), VenomUi.dp(c, 10));
        icon.setBackgroundResource(R.drawable.bg_pref_icon);
        icon.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(VenomUi.dp(c, 52), VenomUi.dp(c, 52));
        ilp.setMarginEnd(VenomUi.dp(c, 12));
        top.addView(icon, ilp);
        LinearLayout names = new LinearLayout(c);
        names.setOrientation(LinearLayout.VERTICAL);
        TextView name = VenomUi.text(c, e.name, 16, primary, true);
        TextView ip = VenomUi.text(c, e.ip, 12, secondary, false);
        names.addView(name);
        names.addView(ip);
        top.addView(names, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView play = VenomUi.button(c, "Play", true);
        top.addView(play, new LinearLayout.LayoutParams(VenomUi.dp(c, 84), VenomUi.dp(c, 40)));
        card.addView(top);

        final TextView status = VenomUi.text(c, recent ? "Checking…" : "Checking…", 12, secondary, false);
        status.setPadding(0, VenomUi.dp(c, 8), 0, 0);
        card.addView(status);
        if (recent && e.ts > 0) {
            ip.setText(e.ip + "  •  " + DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(new Date(e.ts)));
        }

        MojoApplication.sExecutorService.execute(() -> {
            ServerPing.Result r = ServerPing.ping(e.ip);
            if (getActivity() == null) return;
            getActivity().runOnUiThread(() -> {
                if (!isAdded()) return;
                if (r != null && r.error.isEmpty() && r.favicon.startsWith("data:image")) {
                    try {
                        byte[] raw = android.util.Base64.decode(r.favicon.substring(r.favicon.indexOf(',') + 1), android.util.Base64.DEFAULT);
                        android.graphics.Bitmap bm = android.graphics.BitmapFactory.decodeByteArray(raw, 0, raw.length);
                        if (bm != null) {
                            icon.clearColorFilter();
                            icon.setPadding(0, 0, 0, 0);
                            icon.setBackground(null);
                            icon.setClipToOutline(true);
                            icon.setOutlineProvider(new android.view.ViewOutlineProvider() {
                                @Override public void getOutline(View v, android.graphics.Outline o) {
                                    o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), VenomUi.dp(v.getContext(), 12));
                                }
                            });
                            icon.setImageBitmap(bm);
                        }
                    } catch (Exception ignored) { }
                }
                if (r == null || !r.error.isEmpty()) status.setText("Can't ping: " + (r == null ? "unknown" : r.error) + " (Play may still work)");
                else status.setText("● " + r.online + "/" + r.max + " players   " + r.pingMs + " ms   " + r.version
                        + (r.motd.isEmpty() ? "" : "\n" + r.motd));
            });
        });

        play.setOnClickListener(v -> join(e.ip));
        card.setOnLongClickListener(v -> { menu(e, recent); return true; });
        card.setOnClickListener(v -> menu(e, recent));
        return card;
    }

    private void join(String ip) {
        mStore.recordPlayed(ip, System.currentTimeMillis());
        ServerJoin.queueJoin(ip);
        ExtraCore.setValue(ExtraConstants.LAUNCH_GAME, true);
    }

    private void menu(ServerStore.Entry e, boolean recent) {
        boolean fav = mStore.isFavorite(e.ip);
        String[] items = {"Play", fav ? "Remove from favorites" : "Add to favorites", "Copy IP", recent ? "Remove from history" : "Delete"};
        new AlertDialog.Builder(requireContext()).setTitle(e.name).setItems(items, (d, w) -> {
            if (w == 0) join(e.ip);
            else if (w == 1) {
                if (fav) mStore.removeFavorite(e.ip); else mStore.addFavorite(e.name, e.ip);
                build();
            } else if (w == 2) {
                android.content.ClipboardManager cm = (android.content.ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
                cm.setPrimaryClip(android.content.ClipData.newPlainText("server", e.ip));
                Toast.makeText(requireContext(), "Copied " + e.ip, Toast.LENGTH_SHORT).show();
            } else {
                if (recent) mStore.removeRecent(e.ip); else mStore.removeFavorite(e.ip);
                build();
            }
        }).show();
    }

    private void askAdd(String presetIp) {
        Context c = requireContext();
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = VenomUi.dp(c, 20);
        box.setPadding(p, p / 2, p, 0);
        final EditText name = new EditText(c);
        name.setHint("Name (optional)");
        name.setSingleLine(true);
        final EditText ip = new EditText(c);
        ip.setHint("play.example.com or 1.2.3.4:25565");
        ip.setSingleLine(true);
        if (presetIp != null) ip.setText(presetIp);
        box.addView(name);
        box.addView(ip);
        new AlertDialog.Builder(c).setTitle("Add server").setView(box)
                .setPositiveButton("Save", (d, w) -> {
                    String a = ip.getText().toString().trim();
                    if (!a.matches("[A-Za-z0-9_.\\-:\\[\\]]{1,100}")) {
                        Toast.makeText(c, "Invalid server address", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    mStore.addFavorite(name.getText().toString().trim(), a);
                    build();
                })
                .setNegativeButton(android.R.string.cancel, null).show();
    }
}
