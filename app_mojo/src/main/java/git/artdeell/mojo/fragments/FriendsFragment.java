package git.artdeell.mojo.fragments;

import android.app.AlertDialog;
import android.content.Context;
import android.os.Bundle;
import android.text.InputType;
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

import git.artdeell.mojo.R;
import git.artdeell.mojo.friends.FriendsClient;
import git.artdeell.mojo.venom.VenomUi;

import java.util.ArrayList;
import java.util.List;

/** Dedicated Friends tab: add by username, see who is online, remove with long-press. */
public class FriendsFragment extends Fragment {
    public static final String TAG = "FriendsFragment";

    private FriendsClient mClient;
    private LinearLayout mList;
    private TextView mNote;
    private EditText mInput;
    private String mUser;

    public FriendsFragment() { super(); }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle b) {
        Context c = requireContext();
        mClient = new FriendsClient(c);
        git.artdeell.mojo.authenticator.accounts.Account acc = VenomUi.currentAccount();
        mUser = acc == null ? null : acc.username;

        ScrollView sv = new ScrollView(c);
        sv.setFillViewport(true);
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        int p = VenomUi.dp(c, 16);
        root.setPadding(p, p, p, p);
        sv.addView(root);

        int primary = getResources().getColor(R.color.primary_text);
        int secondary = getResources().getColor(R.color.secondary_text);
        root.addView(VenomUi.text(c, "Friends", 24, primary, true));
        TextView sub = VenomUi.text(c, mUser == null ? "Log in to an account to use friends."
                : "Playing as " + mUser + ". Add friends by their Minecraft username.", 13, secondary, false);
        sub.setPadding(0, VenomUi.dp(c, 4), 0, VenomUi.dp(c, 8));
        root.addView(sub);

        LinearLayout addCard = VenomUi.card(c);
        LinearLayout addRow = new LinearLayout(c);
        addRow.setGravity(Gravity.CENTER_VERTICAL);
        mInput = new EditText(c);
        mInput.setHint("Friend's username");
        mInput.setHintTextColor(secondary);
        mInput.setTextColor(primary);
        mInput.setSingleLine(true);
        mInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        addRow.addView(mInput, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView addBtn = VenomUi.button(c, "Add", true);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, VenomUi.dp(c, 44));
        blp.setMarginStart(VenomUi.dp(c, 8));
        addRow.addView(addBtn, blp);
        addCard.addView(addRow);
        root.addView(addCard);
        addBtn.setOnClickListener(v -> addFriend());
        mInput.setOnEditorActionListener((v, id, e) -> { addFriend(); return true; });

        mNote = VenomUi.text(c, "", 12, secondary, false);
        mNote.setPadding(VenomUi.dp(c, 4), VenomUi.dp(c, 10), VenomUi.dp(c, 4), 0);
        root.addView(mNote);

        mList = new LinearLayout(c);
        mList.setOrientation(LinearLayout.VERTICAL);
        root.addView(mList);

        TextView server = VenomUi.button(c, "Friends server address", false);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, VenomUi.dp(c, 44));
        slp.topMargin = VenomUi.dp(c, 16);
        root.addView(server, slp);
        server.setOnClickListener(v -> showServerDialog());

        refresh();
        return sv;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (mClient != null) mClient.shutdown();
    }

    private void addFriend() {
        if (mUser == null) { toast("Log in to an account first"); return; }
        String f = mInput.getText().toString().trim();
        if (f.isEmpty()) return;
        mClient.addFriend(mUser, f, new FriendsClient.Callback<Boolean>() {
            @Override public void onResult(Boolean r) {
                if (!isAdded()) return;
                mInput.setText("");
                toast("Friend added");
                refresh();
            }
            @Override public void onError(String m) { if (isAdded()) toast(m); }
        });
    }

    private void refresh() {
        if (mUser == null || !isAdded()) return;
        // show the saved list immediately, then update the online status
        List<FriendsClient.Friend> local = new ArrayList<>();
        for (String n : mClient.localFriends(mUser)) local.add(new FriendsClient.Friend(n, false));
        render(local);
        mClient.refresh(mUser, new FriendsClient.Callback<List<FriendsClient.Friend>>() {
            @Override public void onResult(List<FriendsClient.Friend> l) { if (isAdded()) render(l); }
            @Override public void onError(String m) {
                if (isAdded()) mNote.setText("Can't reach the friends server, so online status is unknown.");
            }
        });
    }

    private void render(List<FriendsClient.Friend> friends) {
        Context c = requireContext();
        mList.removeAllViews();
        boolean configured = FriendsClient.isConfigured(c);
        mNote.setText(!configured
                ? "Friends are saved on this phone. Online status needs a friends server: tap \"Friends server address\" below."
                : (friends.isEmpty() ? "" : "Tap a friend to invite or join. Long-press to remove."));
        if (friends.isEmpty()) {
            TextView t = VenomUi.text(c, "No friends yet. Type a username above and tap Add.", 14,
                    getResources().getColor(R.color.secondary_text), false);
            t.setPadding(VenomUi.dp(c, 4), VenomUi.dp(c, 16), 0, 0);
            mList.addView(t);
            return;
        }
        LayoutInflater inf = LayoutInflater.from(c);
        for (FriendsClient.Friend f : friends) {
            View row = inf.inflate(R.layout.item_friend, mList, false);
            ((TextView) row.findViewById(R.id.friend_name)).setText(f.name);
            TextView st = (TextView) row.findViewById(R.id.friend_status);
            if (f.online && !f.server.isEmpty()) st.setText("Playing on " + f.server);
            else st.setText(f.online ? R.string.friends_online : R.string.friends_offline);
            row.findViewById(R.id.friend_dot).setBackgroundResource(f.online ? R.drawable.bg_dot_online : R.drawable.bg_dot_offline);
            row.setOnClickListener(v -> showFriendMenu(f));
            row.setOnLongClickListener(v -> {
                new AlertDialog.Builder(c)
                        .setTitle(R.string.friends_remove_title)
                        .setMessage(getString(R.string.friends_remove_message, f.name))
                        .setPositiveButton(R.string.global_remove, (d, w) ->
                                mClient.removeFriend(mUser, f.name, new FriendsClient.Callback<Boolean>() {
                                    @Override public void onResult(Boolean r) { if (isAdded()) refresh(); }
                                    @Override public void onError(String m) { if (isAdded()) toast(m); }
                                }))
                        .setNegativeButton(android.R.string.cancel, null)
                        .show();
                return true;
            });
            mList.addView(row);
        }
    }

    private void showFriendMenu(FriendsClient.Friend f) {
        final boolean hasServer = !f.server.isEmpty();
        final String[] items = hasServer
                ? new String[]{"Join " + f.server, "Copy IP", "Invite to a server", "Remove"}
                : new String[]{"Invite to a server", "Remove"};
        new AlertDialog.Builder(requireContext())
                .setTitle(f.name)
                .setItems(items, (d, which) -> {
                    int a = hasServer ? which : which + 2;
                    if (a == 0) {
                        git.artdeell.mojo.friends.FriendsSync.queueJoin(f.server);
                        git.artdeell.mojo.extra.ExtraCore.setValue(git.artdeell.mojo.extra.ExtraConstants.LAUNCH_GAME, true);
                    } else if (a == 1) {
                        android.content.ClipboardManager cm = (android.content.ClipboardManager) requireContext().getSystemService(Context.CLIPBOARD_SERVICE);
                        cm.setPrimaryClip(android.content.ClipData.newPlainText("server", f.server));
                        toast("Copied " + f.server);
                    } else if (a == 2) {
                        askInvite(f.name);
                    } else {
                        mClient.removeFriend(mUser, f.name, new FriendsClient.Callback<Boolean>() {
                            @Override public void onResult(Boolean r) { if (isAdded()) refresh(); }
                            @Override public void onError(String m) { if (isAdded()) toast(m); }
                        });
                    }
                })
                .show();
    }

    private void askInvite(String friend) {
        final EditText ip = new EditText(requireContext());
        ip.setHint("play.example.com or 1.2.3.4:25565");
        ip.setSingleLine(true);
        ip.setText(requireContext().getSharedPreferences("venom_friends", Context.MODE_PRIVATE).getString("last_invite_ip", ""));
        new AlertDialog.Builder(requireContext())
                .setTitle("Invite " + friend)
                .setMessage("Server address to send")
                .setView(ip)
                .setPositiveButton("Send invite", (d, w) -> {
                    String addr = ip.getText().toString().trim();
                    if (addr.isEmpty()) return;
                    requireContext().getSharedPreferences("venom_friends", Context.MODE_PRIVATE).edit().putString("last_invite_ip", addr).apply();
                    mClient.invite(mUser, friend, addr, new FriendsClient.Callback<Boolean>() {
                        @Override public void onResult(Boolean r) { if (isAdded()) toast("Invite sent to " + friend); }
                        @Override public void onError(String m) { if (isAdded()) toast(m); }
                    });
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void showServerDialog() {
        final EditText input = new EditText(requireContext());
        input.setHint("https://your-friends-server.onrender.com");
        input.setSingleLine(true);
        if (FriendsClient.isConfigured(requireContext())) input.setText(FriendsClient.serverUrl(requireContext()));
        new AlertDialog.Builder(requireContext())
                .setTitle("Friends server address")
                .setView(input)
                .setPositiveButton(android.R.string.ok, (d, w) -> {
                    FriendsClient.setServerUrl(requireContext(), input.getText().toString());
                    refresh();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void toast(String s) {
        Toast.makeText(requireContext(), s, Toast.LENGTH_LONG).show();
    }
}
