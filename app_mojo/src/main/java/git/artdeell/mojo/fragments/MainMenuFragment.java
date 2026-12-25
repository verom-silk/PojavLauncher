package git.artdeell.mojo.fragments;

import static git.artdeell.mojo.Tools.openPath;
import static git.artdeell.mojo.Tools.shareLog;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.kdt.mcgui.ProgressLayout;
import com.kdt.mcgui.mcVersionSpinner;

import git.artdeell.mojo.CustomControlsActivity;
import git.artdeell.mojo.MojoApplication;
import git.artdeell.mojo.R;
import git.artdeell.mojo.Tools;
import git.artdeell.mojo.authenticator.accounts.Account;
import git.artdeell.mojo.authenticator.accounts.Accounts;
import git.artdeell.mojo.contracts.OpenDocumentWithExtension;
import git.artdeell.mojo.customui.Motion;
import git.artdeell.mojo.extra.ExtraConstants;
import git.artdeell.mojo.extra.ExtraCore;
import git.artdeell.mojo.friends.FriendsClient;
import git.artdeell.mojo.instances.Instance;
import git.artdeell.mojo.instances.Instances;
import git.artdeell.mojo.utils.FileUtils;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.List;

public class MainMenuFragment extends Fragment {
    public static final String TAG = "MainMenuFragment";
    public static boolean sShowMoreStrip = false;

    private static final long FRIENDS_REFRESH_MS = 15000;
    private static final long ACCOUNT_CHECK_MS = 3000;

    private mcVersionSpinner mVersionSpinner;
    private android.animation.Animator mPlayPulse;

    private ImageView mSkinView;
    private TextView mUsernameView, mProfileStatusView, mFriendsMessage;
    private LinearLayout mFriendsList;
    private FriendsClient mFriendsClient;
    private String mCurrentUsername;
    private boolean mFirstLoad = true;
    private long mLastFriendsRefresh;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final Runnable mTick = new Runnable() {
        @Override
        public void run() {
            if (!isAdded()) return;
            checkAccount();
            mHandler.postDelayed(this, ACCOUNT_CHECK_MS);
        }
    };

    private final ActivityResultLauncher<Object> mModInstallerLauncher =
            registerForActivityResult(new OpenDocumentWithExtension("jar"), (data)->{
                if(data != null) Tools.launchModInstaller(requireContext(), data);
            });

    public MainMenuFragment(){
        super(R.layout.fragment_launcher);
    }

    private void open(Class<? extends Fragment> f, String tag) {
        Tools.swapFragment(requireActivity(), f, tag, null);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Button mNewsButton = view.findViewById(R.id.news_button);
        Button mDiscordButton = view.findViewById(R.id.social_media_button);
        Button mCustomControlButton = view.findViewById(R.id.custom_control_button);
        Button mInstallJarButton = view.findViewById(R.id.install_jar_button);
        Button mShareLogsButton = view.findViewById(R.id.share_logs_button);
        Button mOpenDirectoryButton = view.findViewById(R.id.open_files_button);

        ImageButton mEditProfileButton = view.findViewById(R.id.edit_profile_button);
        Button mPlayButton = view.findViewById(R.id.play_button);
        mVersionSpinner = view.findViewById(R.id.mc_version_spinner);

        mSkinView = view.findViewById(R.id.profile_skin);
        mUsernameView = view.findViewById(R.id.profile_username);
        mProfileStatusView = view.findViewById(R.id.profile_status);
        mFriendsMessage = view.findViewById(R.id.friends_message);
        mFriendsList = view.findViewById(R.id.friends_list);
        view.findViewById(R.id.friends_add_button).setOnClickListener(v -> showAddFriendDialog());
        mFriendsClient = new FriendsClient(requireContext());
        view.findViewById(R.id.friends_title).setOnLongClickListener(v -> { showServerDialog(); return true; });

        view.findViewById(R.id.modpacks_card).setOnClickListener(v -> open(SearchModFragment.class, SearchModFragment.TAG));
        view.findViewById(R.id.tile_versions).setOnClickListener(v -> mVersionSpinner.performClick());
        view.findViewById(R.id.tile_mods).setOnClickListener(v -> open(SearchModFragment.class, SearchModFragment.TAG));
        view.findViewById(R.id.tile_skins).setOnClickListener(v -> open(SkinsFragment.class, SkinsFragment.TAG));
        view.findViewById(R.id.packs_card).setOnClickListener(v -> open(PacksFragment.class, PacksFragment.TAG));
        view.findViewById(R.id.themes_button).setOnClickListener(v -> open(ThemesFragment.class, ThemesFragment.TAG));
        final View moreStrip = view.findViewById(R.id.more_strip);
        view.findViewById(R.id.tile_more).setOnClickListener(v -> open(FeaturesFragment.class, FeaturesFragment.TAG));
        view.findViewById(R.id.tile_more).setOnLongClickListener(v -> {
            moreStrip.setVisibility(moreStrip.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
            return true;
        });
        if (moreStrip instanceof android.view.ViewGroup) {
            android.view.ViewGroup holder = (android.view.ViewGroup) ((android.view.ViewGroup) moreStrip).getChildAt(0);
            int sz = (int) (30 * getResources().getDisplayMetrics().density);
            for (int bi = 0; bi < holder.getChildCount(); bi++) {
                View bv = holder.getChildAt(bi);
                if (!(bv instanceof android.widget.Button)) continue;
                android.widget.Button bb = (android.widget.Button) bv;
                android.graphics.drawable.Drawable dr = bb.getCompoundDrawables()[1];
                if (dr == null) continue;
                dr = dr.mutate();
                dr.setBounds(0, 0, sz, sz);
                bb.setCompoundDrawables(null, dr, null, null);
                bb.setTextSize(11);
                bb.setSingleLine(true);
                bb.setEllipsize(android.text.TextUtils.TruncateAt.END);
            }
        }
        if (sShowMoreStrip) {
            sShowMoreStrip = false;
            moreStrip.setVisibility(View.VISIBLE);
        }

        mNewsButton.setOnClickListener(v -> Tools.openURL(requireActivity(), Tools.URL_HOME));
        mDiscordButton.setOnClickListener(v -> Tools.openURL(requireActivity(), getString(R.string.social_media_invite)));
        mCustomControlButton.setOnClickListener(v -> startActivity(new Intent(requireContext(), CustomControlsActivity.class)));
        mInstallJarButton.setOnClickListener(v -> runInstallerWithConfirmation());
        mEditProfileButton.setOnClickListener(v -> mVersionSpinner.openProfileEditor(requireActivity()));

        mPlayButton.setOnClickListener(v -> ExtraCore.setValue(ExtraConstants.LAUNCH_GAME, true));

        for (int id : new int[]{R.id.tile_versions, R.id.tile_mods, R.id.tile_skins, R.id.tile_more, R.id.packs_card,
                R.id.modpacks_card, R.id.themes_button, R.id.news_button, R.id.social_media_button,
                R.id.custom_control_button, R.id.install_jar_button, R.id.share_logs_button, R.id.open_files_button,
                R.id.play_button, R.id.friends_add_button}) {
            Motion.pressable(view.findViewById(id));
        }
        Motion.entrance(view.findViewById(R.id.hero_card),
                view.findViewById(R.id.tiles_row), view.findViewById(R.id.modpacks_card),
                view.findViewById(R.id.packs_card), view.findViewById(R.id.friends_panel));
        mPlayPulse = Motion.breathe(mPlayButton, 0.025f);

        mShareLogsButton.setOnClickListener((v) -> shareLog(requireContext()));
        mOpenDirectoryButton.setOnClickListener((v)-> openGameDirectory(v.getContext()));

        mNewsButton.setOnLongClickListener((v)->{
            Tools.swapFragment(requireActivity(), GamepadMapperFragment.class, GamepadMapperFragment.TAG, null);
            return true;
        });
    }

    private void openGameDirectory(Context context) {
        Instance instance = Instances.loadSelectedInstance();
        if(instance == null) {
            Toast.makeText(context, R.string.no_instance, Toast.LENGTH_LONG).show();
            return;
        }
        File gameDirectory = instance.getGameDirectory();
        if(FileUtils.ensureDirectorySilently(gameDirectory)) {
            openPath(context, gameDirectory, false);
        }else {
            Toast.makeText(context, R.string.gamedir_open_failed, Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        ExtraCore.setValue(ExtraConstants.REFRESH_ACCOUNT_SPINNER, true);
        mFirstLoad = true;
        mHandler.post(mTick);
    }

    @Override
    public void onPause() {
        super.onPause();
        mHandler.removeCallbacks(mTick);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (mPlayPulse != null) mPlayPulse.cancel();
        mHandler.removeCallbacks(mTick);
        if (mFriendsClient != null) mFriendsClient.shutdown();
    }

    // ---------------------------------------------------------------- profile

    private interface AccountCb { void got(Account a); }

    private void withAccount(AccountCb cb) {
        MojoApplication.sExecutorService.execute(() -> {
            Account acc = null;
            try {
                Accounts a = Accounts.load();
                if (!a.accounts.isEmpty()) acc = a.accounts.get(Math.min(a.selectionIndex, a.accounts.size() - 1));
            } catch (Exception ignored) { }
            final Account result = acc;
            mHandler.post(() -> { if (isAdded()) cb.got(result); });
        });
    }

    private boolean isFriendsAvailable() {
        return mCurrentUsername != null;
    }

    private void checkAccount() {
        withAccount(acc -> {
            String name = acc == null ? null : acc.username;
            boolean changed = name != null ? !name.equals(mCurrentUsername) : mCurrentUsername != null;
            if (changed || mFirstLoad) { mFirstLoad = false; applyProfile(acc); refreshFriends(); }
            else if (System.currentTimeMillis() - mLastFriendsRefresh >= FRIENDS_REFRESH_MS) refreshFriends();
        });
    }

    private void applyProfile(Account account) {
        if (getContext() == null) return;
        mCurrentUsername = account == null ? null : account.username;
        mUsernameView.setText(mCurrentUsername == null ? "-" : mCurrentUsername);
        mProfileStatusView.setText(R.string.profile_status_online);
        mSkinView.setImageBitmap(account == null ? null : account.getSkinFace());
        if (mCurrentUsername == null) return;
        final String username = mCurrentUsername;
        final File cacheFile = new File(requireContext().getCacheDir(), "skin_body_" + username + ".png");
        final File offlineSkin = new File(requireContext().getFilesDir(), "offline_skin_" + username + ".png");
        if (offlineSkin.exists()) {
            Bitmap sk = BitmapFactory.decodeFile(offlineSkin.getAbsolutePath());
            if (git.artdeell.mojo.venom.SkinRender.isValid(sk)) {
                mSkinView.setImageBitmap(git.artdeell.mojo.venom.SkinRender.front(sk, 8));
                return;
            }
        }
        MojoApplication.sExecutorService.execute(() -> {
            try {
                URL url = new URL("https://mc-heads.net/body/" + URLEncoder.encode(username, "UTF-8") + "/200");
                HttpURLConnection c = (HttpURLConnection) url.openConnection();
                c.setConnectTimeout(6000);
                c.setReadTimeout(6000);
                if (c.getResponseCode() == 200) {
                    try (InputStream in = c.getInputStream(); FileOutputStream out = new FileOutputStream(cacheFile)) {
                        byte[] buf = new byte[4096];
                        int n;
                        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                    }
                }
                c.disconnect();
            } catch (Exception ignored) { }
            if (!cacheFile.exists()) return;
            Bitmap body = BitmapFactory.decodeFile(cacheFile.getAbsolutePath());
            if (body == null) return;
            mHandler.post(() -> {
                if (isAdded() && username.equals(mCurrentUsername)) mSkinView.setImageBitmap(body);
            });
        });
    }

    // ---------------------------------------------------------------- friends

    private void showFriendsMessage(int resId) {
        mFriendsList.removeAllViews();
        mFriendsMessage.setText(resId);
        mFriendsMessage.setVisibility(View.VISIBLE);
    }

    private void refreshFriends() {
        mLastFriendsRefresh = System.currentTimeMillis();
        if (getContext() == null) return;
        if (!isFriendsAvailable()) {
            showFriendsMessage(R.string.friends_unavailable);
            return;
        }
        final String username = mCurrentUsername;
        mFriendsClient.refresh(username, new FriendsClient.Callback<List<FriendsClient.Friend>>() {
            @Override
            public void onResult(List<FriendsClient.Friend> friends) {
                if (!isAdded() || !username.equals(mCurrentUsername)) return;
                showFriends(friends);
                if (!FriendsClient.isConfigured(requireContext())) {
                    mFriendsMessage.setText(R.string.friends_not_configured);
                    mFriendsMessage.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                showFriendsMessage(R.string.friends_offline_error);
            }
        });
    }

    private void showFriends(List<FriendsClient.Friend> friends) {
        mFriendsList.removeAllViews();
        if (friends.isEmpty()) {
            mFriendsMessage.setText(R.string.friends_empty);
            mFriendsMessage.setVisibility(View.VISIBLE);
            return;
        }
        mFriendsMessage.setVisibility(View.GONE);
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        for (FriendsClient.Friend friend : friends) {
            View row = inflater.inflate(R.layout.item_friend, mFriendsList, false);
            ((TextView) row.findViewById(R.id.friend_name)).setText(friend.name);
            ((TextView) row.findViewById(R.id.friend_status))
                    .setText(friend.online ? R.string.friends_online : R.string.friends_offline);
            row.findViewById(R.id.friend_dot).setBackgroundResource(
                    friend.online ? R.drawable.bg_dot_online : R.drawable.bg_dot_offline);
            row.setOnLongClickListener(v -> {
                confirmRemoveFriend(friend.name);
                return true;
            });
            mFriendsList.addView(row);
        }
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
                    refreshFriends();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void showAddFriendDialog() {
        if (!isFriendsAvailable()) {
            Toast.makeText(requireContext(), R.string.friends_unavailable, Toast.LENGTH_SHORT).show();
            return;
        }
        final EditText input = new EditText(requireContext());
        input.setHint(R.string.friends_add_hint);
        input.setSingleLine(true);
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.friends_add)
                .setView(input)
                .setPositiveButton(android.R.string.ok, (d, w) -> {
                    String friend = input.getText().toString().trim();
                    if (friend.isEmpty()) return;
                    mFriendsClient.addFriend(mCurrentUsername, friend, new FriendsClient.Callback<Boolean>() {
                        @Override
                        public void onResult(Boolean result) {
                            if (!isAdded()) return;
                            Toast.makeText(requireContext(), R.string.friends_added, Toast.LENGTH_SHORT).show();
                            refreshFriends();
                        }

                        @Override
                        public void onError(String message) {
                            if (!isAdded()) return;
                            Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                        }
                    });
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void confirmRemoveFriend(String friend) {
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.friends_remove_title)
                .setMessage(getString(R.string.friends_remove_message, friend))
                .setPositiveButton(R.string.global_remove, (d, w) ->
                        mFriendsClient.removeFriend(mCurrentUsername, friend, new FriendsClient.Callback<Boolean>() {
                            @Override
                            public void onResult(Boolean result) {
                                if (isAdded()) refreshFriends();
                            }

                            @Override
                            public void onError(String message) {
                                if (isAdded()) Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                            }
                        }))
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void runInstallerWithConfirmation() {
        if(!ProgressLayout.ensureNoOngoingTasks(requireContext())) return;
        mModInstallerLauncher.launch(null);
    }
}
