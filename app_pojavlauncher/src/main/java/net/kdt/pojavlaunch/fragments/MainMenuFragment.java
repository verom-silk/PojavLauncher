package net.kdt.pojavlaunch.fragments;

import static net.kdt.pojavlaunch.Tools.openPath;
import static net.kdt.pojavlaunch.Tools.shareLog;

import android.app.AlertDialog;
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

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.kdt.mcgui.mcVersionSpinner;

import net.kdt.pojavlaunch.CustomControlsActivity;
import net.kdt.pojavlaunch.LauncherActivity;
import net.kdt.pojavlaunch.PojavProfile;
import net.kdt.pojavlaunch.R;
import net.kdt.pojavlaunch.Tools;
import net.kdt.pojavlaunch.extra.ExtraConstants;
import net.kdt.pojavlaunch.extra.ExtraCore;
import net.kdt.pojavlaunch.prefs.screens.LauncherPreferenceFragment;
import net.kdt.pojavlaunch.friends.FriendsClient;
import net.kdt.pojavlaunch.prefs.LauncherPreferences;
import net.kdt.pojavlaunch.progresskeeper.ProgressKeeper;
import net.kdt.pojavlaunch.value.launcherprofiles.LauncherProfiles;
import net.kdt.pojavlaunch.value.MinecraftAccount;
import net.kdt.pojavlaunch.value.launcherprofiles.MinecraftProfile;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.List;

public class MainMenuFragment extends Fragment {
    public static final String TAG = "MainMenuFragment";
    private android.animation.Animator mPlayPulse;
    public static boolean sShowMoreStrip = false;

    private static final long FRIENDS_REFRESH_MS = 15000;
    private static final long ACCOUNT_CHECK_MS = 2000;

    private mcVersionSpinner mVersionSpinner;

    // Profile card + friends panel
    private ImageView mSkinView;
    private TextView mUsernameView, mProfileStatusView, mFriendsMessage;
    private LinearLayout mFriendsList;
    private FriendsClient mFriendsClient;
    private String mCurrentUsername;
    private long mLastFriendsRefresh;
    private final Handler mHandler = new Handler(Looper.getMainLooper());
    private final Runnable mTick = new Runnable() {
        @Override
        public void run() {
            if (!isAdded()) return;
            String name = getCurrentUsername();
            boolean changed = name != null ? !name.equals(mCurrentUsername) : mCurrentUsername != null;
            long now = System.currentTimeMillis();
            if (changed) {
                loadProfile();
                refreshFriends();
            } else if (now - mLastFriendsRefresh >= FRIENDS_REFRESH_MS) {
                refreshFriends();
            }
            mHandler.postDelayed(this, ACCOUNT_CHECK_MS);
        }
    };

    public MainMenuFragment(){
        super(R.layout.fragment_launcher);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Button mNewsButton = view.findViewById(R.id.news_button);
        Button mDiscordButton = view.findViewById(R.id.discord_button);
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

        view.findViewById(R.id.modpacks_card).setOnClickListener(v -> openOnlineFeature(SearchModFragment.class, SearchModFragment.TAG));
        view.findViewById(R.id.tile_versions).setOnClickListener(v ->
                Tools.swapFragment(requireActivity(), VersionsFragment.class, VersionsFragment.TAG, null));
        view.findViewById(R.id.tile_mods).setOnClickListener(v -> openOnlineFeature(ModsFragment.class, ModsFragment.TAG));
        view.findViewById(R.id.tile_skins).setOnClickListener(v ->
                Tools.swapFragment(requireActivity(), SkinsFragment.class, SkinsFragment.TAG, null));
        view.findViewById(R.id.packs_card).setOnClickListener(v ->
                Tools.swapFragment(requireActivity(), PacksFragment.class, PacksFragment.TAG, null));
        view.findViewById(R.id.themes_button).setOnClickListener(v ->
                Tools.swapFragment(requireActivity(), ThemesFragment.class, ThemesFragment.TAG, null));
        view.findViewById(R.id.about_button).setOnClickListener(v ->
                Tools.swapFragment(requireActivity(), AboutFragment.class, AboutFragment.TAG, null));
        final View moreStrip = view.findViewById(R.id.more_strip);
        view.findViewById(R.id.tile_more).setOnClickListener(v ->
                Tools.swapFragment(requireActivity(), FeaturesFragment.class, FeaturesFragment.TAG, null));
        view.findViewById(R.id.tile_more).setOnLongClickListener(v -> {
            moreStrip.setVisibility(moreStrip.getVisibility() == View.VISIBLE ? View.GONE : View.VISIBLE);
            return true;
        });
        if (sShowMoreStrip) {
            sShowMoreStrip = false;
            moreStrip.setVisibility(View.VISIBLE);
        }

        mNewsButton.setOnClickListener(v -> Tools.openURL(requireActivity(), Tools.URL_HOME));
        mDiscordButton.setOnClickListener(v -> Tools.openURL(requireActivity(), getString(R.string.discord_invite)));
        mCustomControlButton.setOnClickListener(v -> startActivity(new Intent(requireContext(), CustomControlsActivity.class)));
        mInstallJarButton.setOnClickListener(v -> runInstallerWithConfirmation(false));
        mInstallJarButton.setOnLongClickListener(v->{
            runInstallerWithConfirmation(true);
            return true;
        });
        mEditProfileButton.setOnClickListener(v -> mVersionSpinner.openProfileEditor(requireActivity()));

        mPlayButton.setOnClickListener(v -> ExtraCore.setValue(ExtraConstants.LAUNCH_GAME, true));

        for (int id : new int[]{R.id.tile_versions, R.id.tile_mods, R.id.tile_skins, R.id.tile_more, R.id.packs_card,
                R.id.modpacks_card, R.id.themes_button, R.id.about_button, R.id.news_button, R.id.discord_button,
                R.id.custom_control_button, R.id.install_jar_button, R.id.share_logs_button, R.id.open_files_button,
                R.id.play_button, R.id.friends_add_button}) {
            net.kdt.pojavlaunch.customui.Motion.pressable(view.findViewById(id));
        }
        net.kdt.pojavlaunch.customui.Motion.entrance(view.findViewById(R.id.hero_card),
                view.findViewById(R.id.tiles_row), view.findViewById(R.id.modpacks_card),
                view.findViewById(R.id.packs_card), view.findViewById(R.id.friends_panel));
        mPlayPulse = net.kdt.pojavlaunch.customui.Motion.breathe(mPlayButton, 0.025f);

        mShareLogsButton.setOnClickListener((v) -> shareLog(requireContext()));

        mOpenDirectoryButton.setOnClickListener((v)-> {
            Tools.switchDemo(Tools.isDemoProfile(v.getContext())); // avoid switching accounts being able to access
            if(Tools.isDemoProfile(v.getContext())){
                Toast.makeText(v.getContext(), R.string.toast_not_available_demo, Toast.LENGTH_LONG).show();
                return;
            }

            openPath(v.getContext(), getCurrentProfileDirectory(), false);
        });


        mNewsButton.setOnLongClickListener((v)->{
            Tools.swapFragment(requireActivity(), GamepadMapperFragment.class, GamepadMapperFragment.TAG, null);
            return true;
        });
    }

    private File getCurrentProfileDirectory() {
        String currentProfile = LauncherPreferences.DEFAULT_PREF.getString(LauncherPreferences.PREF_KEY_CURRENT_PROFILE, null);
        if(!Tools.isValidString(currentProfile)) return new File(Tools.DIR_GAME_NEW);
        LauncherProfiles.load();
        MinecraftProfile profileObject = LauncherProfiles.mainProfileJson.profiles.get(currentProfile);
        if(profileObject == null) return new File(Tools.DIR_GAME_NEW);
        return Tools.getGameDirPath(profileObject);
    }

    @Override
    public void onResume() {
        super.onResume();
        mVersionSpinner.reloadProfiles();
        loadProfile();
        refreshFriends();
        mHandler.postDelayed(mTick, ACCOUNT_CHECK_MS);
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

    private void openOnlineFeature(Class<? extends androidx.fragment.app.Fragment> fragment, String tag) {
        Tools.swapFragment(requireActivity(), fragment, tag, null);
    }

    // ---------------------------------------------------------------- profile

    private String getCurrentUsername() {
        if (getContext() == null) return null;
        // The stored profile name is the account's username; cheap SharedPreferences read
        String name = PojavProfile.getCurrentProfileName(requireContext());
        return Tools.isValidString(name) ? name : null;
    }

    private boolean isFriendsAvailable() {
        if (mCurrentUsername == null) return false;
        MinecraftAccount account = PojavProfile.getCurrentProfileContent(requireContext(), null);
        return account != null && !account.isDemo();
    }

    private void loadProfile() {
        if (getContext() == null) return;
        MinecraftAccount account = PojavProfile.getCurrentProfileContent(requireContext(), null);
        mCurrentUsername = account == null ? null : account.username;
        mUsernameView.setText(mCurrentUsername == null ? "-" : mCurrentUsername);
        mProfileStatusView.setText(R.string.profile_status_online);

        // Show the cached head right away, then try to load the full-body skin
        mSkinView.setImageBitmap(account == null ? null : account.getSkinFace());
        if (mCurrentUsername == null) return;

        final String username = mCurrentUsername;
        final File cacheFile = new File(requireContext().getCacheDir(), "skin_body_" + username + ".png");
        new Thread(() -> {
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
            } catch (Exception ignored) {
                // offline: fall back to whatever is cached
            }
            if (!cacheFile.exists()) return;
            Bitmap body = BitmapFactory.decodeFile(cacheFile.getAbsolutePath());
            if (body == null) return;
            mHandler.post(() -> {
                if (isAdded() && username.equals(mCurrentUsername)) mSkinView.setImageBitmap(body);
            });
        }).start();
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

    private void runInstallerWithConfirmation(boolean isCustomArgs) {
        // avoid using custom installers to install a version
        if(Tools.isLocalProfile(requireContext()) || Tools.isDemoProfile(requireContext())){
            Toast.makeText(requireContext(), R.string.toast_not_available_demo, Toast.LENGTH_LONG).show();
            return;
        }

        if (ProgressKeeper.getTaskCount() == 0)
            Tools.installMod(requireActivity(), isCustomArgs);
        else
            Toast.makeText(requireContext(), R.string.tasks_ongoing, Toast.LENGTH_LONG).show();
    }
}
