package git.artdeell.mojo;

import static android.content.res.Configuration.ORIENTATION_PORTRAIT;
import android.Manifest;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.system.Os;
import android.view.View;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentContainerView;
import androidx.fragment.app.FragmentManager;

import com.kdt.mcgui.ProgressLayout;

import git.artdeell.mojo.authenticator.accounts.Accounts;
import git.artdeell.mojo.extra.ExtraConstants;
import git.artdeell.mojo.extra.ExtraCore;
import git.artdeell.mojo.extra.ExtraListener;
import git.artdeell.mojo.fragments.MainMenuFragment;
import git.artdeell.mojo.fragments.MicrosoftLoginFragment;
import git.artdeell.mojo.fragments.SelectAuthFragment;
import git.artdeell.mojo.instances.Instance;
import git.artdeell.mojo.instances.InstanceInstaller;
import git.artdeell.mojo.instances.Instances;
import git.artdeell.mojo.utils.lifecycle.ContextAwareDoneListener;
import git.artdeell.mojo.utils.lifecycle.ContextExecutor;
import git.artdeell.mojo.modding.modpacks.imagecache.IconCacheJanitor;
import git.artdeell.mojo.prefs.LauncherPreferences;
import git.artdeell.mojo.prefs.screens.LauncherPreferenceFragment;
import git.artdeell.mojo.progresskeeper.ProgressKeeper;
import git.artdeell.mojo.progresskeeper.TaskCountListener;
import git.artdeell.mojo.services.ProgressServiceKeeper;
import git.artdeell.mojo.tasks.mojson.MoJsonExtras;
import git.artdeell.mojo.tasks.AsyncVersionList;
import git.artdeell.mojo.tasks.mojson.MoJsonDownloader;
import git.artdeell.mojo.utils.NotificationUtils;

public class LauncherActivity extends BaseActivity {
    public static final String SETTING_FRAGMENT_TAG = "SETTINGS_FRAGMENT";

    private FragmentContainerView mFragmentView;
    private ImageButton mSettingsButton;
    private ProgressLayout mProgressLayout;
    private ProgressServiceKeeper mProgressServiceKeeper;
    private NotificationManager mNotificationManager;
    private static ActivityResultLauncher<String> mRequestPermissionLauncher;

    /* Allows to switch from one button "type" to another */
    private final FragmentManager.FragmentLifecycleCallbacks mFragmentCallbackListener = new FragmentManager.FragmentLifecycleCallbacks() {
        @Override
        public void onFragmentResumed(@NonNull FragmentManager fm, @NonNull Fragment f) {
            updateBottomNav(f);
            mSettingsButton.setImageDrawable(ContextCompat.getDrawable(getBaseContext(), f instanceof MainMenuFragment
                    ? R.drawable.ic_px_sliders : R.drawable.ic_px_home));
        }
    };

    /* Listener for the back button in settings */
    private final ExtraListener<String> mBackPreferenceListener = (key, value) -> {
        if(value.equals("true")) onBackPressed();
        return false;
    };

    /* Listener for the auth method selection screen */
    private final ExtraListener<Boolean> mSelectAuthMethod = (key, value) -> {
        // The "false" value is used to stop auth method selection
        FragmentManager manager = getSupportFragmentManager();
        if(!value || manager.isStateSaved()) return false;
        Fragment fragment = manager.findFragmentById(mFragmentView.getId());
        // Allow starting the add account only from the main menu, should it be moved to fragment itself ?
        if(!(fragment instanceof MainMenuFragment)) return false;

        Tools.swapFragment(this, SelectAuthFragment.class, SelectAuthFragment.TAG, null);
        return false;
    };

    /* Listener for the settings fragment */
    private final View.OnClickListener mSettingButtonListener = v -> {
        FragmentManager manager = getSupportFragmentManager();
        if(manager.isStateSaved()) return;
        Fragment fragment = manager.findFragmentById(mFragmentView.getId());
        if(fragment instanceof MainMenuFragment){
            Tools.swapFragment(this, git.artdeell.mojo.fragments.SettingsHubFragment.class, SETTING_FRAGMENT_TAG, null);
        } else{
            // The setting button doubles as a home button now
            Tools.backToMainMenu(this);
        }
    };

    private final ExtraListener<Boolean> mLaunchGameListener = (key, value) -> {
        if(!ProgressLayout.ensureNoOngoingTasks(this)) return false;

        Instance selectedInstance = Instances.loadSelectedInstance();

        if(selectedInstance == null) {
            Toast.makeText(this, R.string.no_instance, Toast.LENGTH_LONG).show();
            return false;
        }

        if(selectedInstance.installer != null) {
            selectedInstance.installer.start();
            return false;
        }

        if (!Tools.isValidString(selectedInstance.versionId)){
            Toast.makeText(this, R.string.error_no_version, Toast.LENGTH_LONG).show();
            return false;
        }

        if(Accounts.getCurrent() == null){
            Toast.makeText(this, R.string.no_saved_accounts, Toast.LENGTH_LONG).show();
            ExtraCore.setValue(ExtraConstants.SELECT_AUTH_METHOD, true);
            return false;
        }
        if (needsMesaButMissing(selectedInstance.versionId)) {
            showMojoHandoff();
            return false;
        }
        String normalizedVersionId = MoJsonExtras.normalizeVersionId(selectedInstance.versionId);
        JVersionList.Version mcVersion = MoJsonExtras.getListedVersion(normalizedVersionId);
        new MoJsonDownloader().start(
                this.getAssets(),
                mcVersion,
                normalizedVersionId,
                new ContextAwareDoneListener(this, normalizedVersionId)
        );
        return false;
    };

    private final TaskCountListener mDoubleLaunchPreventionListener = taskCount -> {
        // Hide the notification that starts the game if there are tasks executing.
        // Prevents the user from trying to launch the game with tasks ongoing.
        if(taskCount > 0) {
            Tools.runOnUiThread(() ->
                    mNotificationManager.cancel(NotificationUtils.NOTIFICATION_ID_GAME_START)
            );
        }
        return false;
    };
    @Override
    protected boolean shouldIgnoreNotch() {
        return getResources().getConfiguration().orientation == ORIENTATION_PORTRAIT;
    }

    @Override
    public boolean setFullscreen() {
        return false;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        git.artdeell.mojo.customui.ThemeManager.apply(this);
        setContentView(R.layout.activity_mojo_ui);
        MoJsonDownloader.prepareSubstitutionMap(getAssets());

        try {
            Os.setenv("TMPDIR", Tools.DIR_CACHE.getAbsolutePath(), true);
         }
        catch (Exception e) {
            throw new RuntimeException(e);
        }

        IconCacheJanitor.runJanitor();

        getWindow().setBackgroundDrawable(null);
        bindViews();
        setupBottomNav();
        git.artdeell.mojo.venom.UpdateChecker.check(this, false);
        getWindow().getDecorView().post(() -> handleVenomIntent(getIntent()));
        getWindow().getDecorView().postDelayed(() -> {
            try {
                android.content.SharedPreferences sp = androidx.preference.PreferenceManager.getDefaultSharedPreferences(this);
                if (sp.getBoolean("venom_tutorial_seen", false) || isFinishing()) return;
                sp.edit().putBoolean("venom_tutorial_seen", true).apply();
                new android.app.AlertDialog.Builder(this).setTitle("Welcome to Venom Launcher")
                        .setMessage("New here? The tutorial shows how to play, install mods, boost FPS and play with friends. You can open it any time from Features > Tutorial.")
                        .setPositiveButton("Open tutorial", (d, w) -> Tools.swapFragment(this, git.artdeell.mojo.fragments.TutorialFragment.class, git.artdeell.mojo.fragments.TutorialFragment.TAG, null))
                        .setNegativeButton("Later", null).show();
            } catch (Throwable ignored) { }
        }, 1500);
        mRequestPermissionLauncher = this.registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                isAllowed -> {
                    if(!isAllowed) Tools.runOnUiThread(() -> Toast.makeText(this, R.string.notification_permission_toast, Toast.LENGTH_LONG).show());
                }
        );
        checkNotificationPermission();
        if(LauncherPreferences.PREF_MIGRATION_NOTICE)
            MojoApplication.sExecutorService.submit(this::checkPreviousInstalls);

        mNotificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        ProgressKeeper.addTaskCountListener(mDoubleLaunchPreventionListener);
        ProgressKeeper.addTaskCountListener((mProgressServiceKeeper = new ProgressServiceKeeper(this)));

        mSettingsButton.setOnClickListener(mSettingButtonListener);
        ProgressKeeper.addTaskCountListener(mProgressLayout);
        ExtraCore.addExtraListener(ExtraConstants.BACK_PREFERENCE, mBackPreferenceListener);
        ExtraCore.addExtraListener(ExtraConstants.SELECT_AUTH_METHOD, mSelectAuthMethod);

        ExtraCore.addExtraListener(ExtraConstants.LAUNCH_GAME, mLaunchGameListener);

        new AsyncVersionList().getVersionList(versions -> ExtraCore.setValue(ExtraConstants.RELEASE_TABLE, versions));

        mProgressLayout.observe(ProgressLayout.DOWNLOAD_GAME);
        mProgressLayout.observe(ProgressLayout.UNPACK_RUNTIME);
        mProgressLayout.observe(ProgressLayout.INSTALL_MODPACK);
        mProgressLayout.observe(ProgressLayout.AUTHENTICATE);
        mProgressLayout.observe(ProgressLayout.DOWNLOAD_VERSION_LIST);
        mProgressLayout.observe(ProgressLayout.INSTANCE_INSTALL);
        mProgressLayout.observe(ProgressLayout.DATA_MIGRATION);
    }

    @Override
    protected void onResume() {
        super.onResume();
        new git.artdeell.mojo.servers.ServerStore(this).recordFromLog();
        git.artdeell.mojo.venom.VenomStats.finishPending(this);
        git.artdeell.mojo.venom.HostWorld.autoInstall(this);
        java.io.File venomSwitch = new java.io.File(Tools.DIR_GAME_HOME, "venom_switch.txt");
        if (venomSwitch.exists()) {
            String id = null;
            try { id = new String(java.nio.file.Files.readAllBytes(venomSwitch.toPath()), "UTF-8").trim(); } catch (Exception ignored) {}
            venomSwitch.delete();
            if (Accounts.selectById(id)) ExtraCore.setValue(ExtraConstants.LAUNCH_GAME, true);
        }
        ContextExecutor.setActivity(this);
        InstanceInstaller.postInstallCheck(this);
    }

    @Override
    protected void onPause() {
        super.onPause();
        ContextExecutor.clearActivity();
    }

    @Override
    protected void onStart() {
        super.onStart();
        getSupportFragmentManager().registerFragmentLifecycleCallbacks(mFragmentCallbackListener, true);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        mProgressLayout.cleanUpObservers();
        ProgressKeeper.removeTaskCountListener(mProgressLayout);
        ProgressKeeper.removeTaskCountListener(mProgressServiceKeeper);
        ExtraCore.removeExtraListenerFromValue(ExtraConstants.BACK_PREFERENCE, mBackPreferenceListener);
        ExtraCore.removeExtraListenerFromValue(ExtraConstants.SELECT_AUTH_METHOD, mSelectAuthMethod);
        ExtraCore.removeExtraListenerFromValue(ExtraConstants.LAUNCH_GAME, mLaunchGameListener);

        getSupportFragmentManager().unregisterFragmentLifecycleCallbacks(mFragmentCallbackListener);
    }

    /** Custom implementation to feel more natural when a backstack isn't present */
    @Override
    public void onBackPressed() {
        MicrosoftLoginFragment fragment = (MicrosoftLoginFragment) getVisibleFragment(MicrosoftLoginFragment.TAG);
        if(fragment != null){
            if(fragment.canGoBack()){
                fragment.goBack();
                return;
            }
        }

        super.onBackPressed();
    }

    @SuppressWarnings("SameParameterValue")
    private Fragment getVisibleFragment(String tag){
        Fragment fragment = getSupportFragmentManager().findFragmentByTag(tag);
        if(fragment != null && fragment.isVisible()) {
            return fragment;
        }
        return null;
    }

    @SuppressWarnings("unused")
    private Fragment getVisibleFragment(int id){
        Fragment fragment = getSupportFragmentManager().findFragmentById(id);
        if(fragment != null && fragment.isVisible()) {
            return fragment;
        }
        return null;
    }

    public void askForPermission(int minApi, final String permission) {
        if(Build.VERSION.SDK_INT < minApi) return;
        mRequestPermissionLauncher.launch(permission);
    }
    public boolean checkForPermission(int minApi, final String permission) {
        return Build.VERSION.SDK_INT < minApi ||
                ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_DENIED;
    }
    public boolean checkForPermissionRationale(int minApi, final String permission) {
        return checkForPermission(minApi, permission) || ActivityCompat.shouldShowRequestPermissionRationale(this, permission);
    }

    private void checkNotificationPermission() {
        if(LauncherPreferences.PREF_SKIP_NOTIFICATION_PERMISSION_CHECK ||
            this.checkForPermission(33, Manifest.permission.POST_NOTIFICATIONS)) {
            return;
        }
        showNotificationPermissionReasoning();
    }

    // Call async
    private void checkPreviousInstalls(){
        final String[] packages = {"git.artdeell.mojo", "git.artdeell.mojo.debug", "git.artdeell.mojo.pub"};
        for(String s : packages){
            Intent i = getPackageManager().getLaunchIntentForPackage(s);
            if(i == null) continue;
            Tools.runOnUiThread(() ->
                    new AlertDialog.Builder(this)
                        .setTitle(R.string.migration_progress_warning_title)
                        .setMessage(R.string.migration_notice)
                        .setPositiveButton(android.R.string.ok, (d, button) -> LauncherPreferences.DEFAULT_PREF.edit().putBoolean("migrationNotice", false).apply())
                        .setOnDismissListener(d -> LauncherPreferences.PREF_MIGRATION_NOTICE = false)
                        .show());
            break;
        }
    }

    private void showNotificationPermissionReasoning() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.notification_permission_dialog_title)
                .setMessage(R.string.notification_permission_dialog_text)
                .setPositiveButton(android.R.string.ok, (d, w) ->
                        askForPermission(33, Manifest.permission.POST_NOTIFICATIONS))
                .setNegativeButton(android.R.string.cancel, (d, w)-> handleNoNotificationPermission())
                .show();
    }

    private void handleNoNotificationPermission() {
        LauncherPreferences.PREF_SKIP_NOTIFICATION_PERMISSION_CHECK = true;
        LauncherPreferences.DEFAULT_PREF.edit()
                .putBoolean(LauncherPreferences.PREF_KEY_SKIP_NOTIFICATION_CHECK, true)
                .apply();
    }

    /** Stuff all the view boilerplate here */
    private static final int[] NAV = {R.id.nav_home, R.id.nav_mods, R.id.nav_modpacks, R.id.nav_versions, R.id.nav_settings};


    private void setupBottomNav() {
        if (findViewById(R.id.nav_home) == null) return; // layout without the bottom bar
        for (int id : NAV) git.artdeell.mojo.customui.Motion.pressable(findViewById(id));
        findViewById(R.id.nav_home).setOnClickListener(v -> Tools.backToMainMenu(this));
        findViewById(R.id.nav_mods).setOnClickListener(v -> navTo(git.artdeell.mojo.fragments.BrowseFragment.class,
                git.artdeell.mojo.fragments.BrowseFragment.TAG));
        findViewById(R.id.nav_modpacks).setOnClickListener(v -> navTo(git.artdeell.mojo.fragments.ServersFragment.class,
                git.artdeell.mojo.fragments.ServersFragment.TAG));
        findViewById(R.id.nav_versions).setOnClickListener(v -> navTo(git.artdeell.mojo.fragments.FeaturesFragment.class,
                git.artdeell.mojo.fragments.FeaturesFragment.TAG));
        findViewById(R.id.nav_settings).setOnClickListener(v -> navTo(git.artdeell.mojo.fragments.SettingsHubFragment.class, SETTING_FRAGMENT_TAG));
    }

    private void navTo(Class<? extends Fragment> cls, String tag) {
        FragmentManager manager = getSupportFragmentManager();
        if(manager.isStateSaved()) return;
        Fragment cur = manager.findFragmentById(mFragmentView.getId());
        if (cur != null && cls.isInstance(cur)) return;
        Tools.backToMainMenu(this);
        Tools.swapFragment(this, cls, tag, null);
    }

    private void updateBottomNav(Fragment f) {
        int active = R.id.nav_home;
        if (f instanceof git.artdeell.mojo.fragments.SearchModFragment || f instanceof git.artdeell.mojo.fragments.BrowseFragment) active = R.id.nav_mods;
        else if (f instanceof git.artdeell.mojo.fragments.ServersFragment) active = R.id.nav_modpacks;
        else if (f instanceof git.artdeell.mojo.fragments.FeaturesFragment) active = R.id.nav_versions;
        else if (f instanceof LauncherPreferenceFragment || f instanceof git.artdeell.mojo.fragments.SettingsHubFragment || f instanceof git.artdeell.mojo.fragments.CursorFragment) active = R.id.nav_settings;
        else if (!(f instanceof MainMenuFragment)) active = 0;
        int on = ContextCompat.getColor(this, R.color.accent_light);
        int off = ContextCompat.getColor(this, R.color.secondary_text);
        for (int id : NAV) {
            View item = findViewById(id);
            if (item == null) continue;
            String entry = getResources().getResourceEntryName(id);
            int c = id == active ? on : off;
            android.widget.ImageView ic = item.findViewById(getResources().getIdentifier(entry + "_icon", "id", getPackageName()));
            android.widget.TextView label = item.findViewById(getResources().getIdentifier(entry + "_label", "id", getPackageName()));
            ic.animate().scaleX(id == active ? 1.22f : 1f).scaleY(id == active ? 1.22f : 1f)
                    .setDuration(260).setInterpolator(new android.view.animation.OvershootInterpolator(3f)).start();
            ic.setColorFilter(c);
            label.setTextColor(c);
        }
    }

    /** Minecraft 26.x is not supported in this build yet. */
    private boolean needsMesaButMissing(String versionId) {
        if (versionId == null) return false;
        if (!java.util.regex.Pattern.compile("(?<![0-9.])(2[6-9]|[3-9][0-9])\\.[0-9]+").matcher(versionId).find()) return false;
        java.util.List<String> ids = git.artdeell.mojo.game.renderer.RendererCache.getCompatibleRenderers(this).rendererIds;
        for (String id : ids) {
            if (id.equals(git.artdeell.mojo.game.renderer.def.Renderers.MESA_RENDERER)
                    || id.equals(git.artdeell.mojo.game.renderer.def.Renderers.MESA_RENDERER_EXT)
                    || id.equals(git.artdeell.mojo.game.renderer.def.Renderers.ZINK_RENDERER)) return false;
        }
        return true;
    }

    private void showMojoHandoff() {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Minecraft 26.x")
                .setMessage("26.x support is coming soon to Venom Launcher. For now, pick 1.21.11 or any older version.")
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    private void bindViews(){
        mFragmentView = findViewById(R.id.container_fragment);
        mSettingsButton = findViewById(R.id.setting_button);
        mProgressLayout = findViewById(R.id.progress_layout);
    }

    @Override
    protected void onNewIntent(android.content.Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleVenomIntent(intent);
    }

    private void handleVenomIntent(android.content.Intent intent) {
        if (intent == null || !"venom.IMPORT_WORLD".equals(intent.getAction()) || intent.getData() == null) return;
        android.os.Bundle b = new android.os.Bundle();
        b.putString("import_uri", intent.getData().toString());
        intent.setAction(null);
        Tools.swapFragment(this, git.artdeell.mojo.fragments.WorldsFragment.class, git.artdeell.mojo.fragments.WorldsFragment.TAG, b);
    }
}
