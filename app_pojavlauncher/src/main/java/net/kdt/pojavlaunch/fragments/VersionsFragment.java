package net.kdt.pojavlaunch.fragments;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import net.kdt.pojavlaunch.JMinecraftVersionList;
import net.kdt.pojavlaunch.R;
import net.kdt.pojavlaunch.Tools;
import net.kdt.pojavlaunch.extra.ExtraConstants;
import net.kdt.pojavlaunch.extra.ExtraCore;
import net.kdt.pojavlaunch.value.launcherprofiles.LauncherProfiles;
import net.kdt.pojavlaunch.value.launcherprofiles.MinecraftProfile;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Versions screen: tabs for Official / Forge / Fabric / OptiFine. */
public class VersionsFragment extends Fragment {
    public static final String TAG = "VersionsFragment";

    private static final int TAB_OFFICIAL = 0, TAB_FORGE = 1, TAB_FABRIC = 2, TAB_OPTIFINE = 3;
    private static final int F_RELEASE = 0, F_SNAPSHOT = 1, F_OLD = 2, F_INSTALLED = 3;

    private int mTab = TAB_OFFICIAL;
    private int mFilter = F_RELEASE;
    private String mQuery = "";

    private TextView[] mTabViews;
    private TextView[] mChipViews;
    private View mOfficialGroup, mInstallerGroup;
    private TextView mInstallerTitle, mInstallerDesc, mEmpty;
    private Button mInstallerButton;
    private final List<JMinecraftVersionList.Version> mShown = new ArrayList<>();
    private VersionAdapter mAdapter;
    private String mLatestRelease;

    public VersionsFragment() {
        super(R.layout.fragment_versions);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        mTabViews = new TextView[]{view.findViewById(R.id.tab_official), view.findViewById(R.id.tab_forge),
                view.findViewById(R.id.tab_fabric), view.findViewById(R.id.tab_optifine)};
        mChipViews = new TextView[]{view.findViewById(R.id.chip_release), view.findViewById(R.id.chip_snapshot),
                view.findViewById(R.id.chip_old), view.findViewById(R.id.chip_installed)};
        mOfficialGroup = view.findViewById(R.id.official_group);
        mInstallerGroup = view.findViewById(R.id.installer_group);
        mInstallerTitle = view.findViewById(R.id.installer_title);
        mInstallerDesc = view.findViewById(R.id.installer_desc);
        mInstallerButton = view.findViewById(R.id.installer_button);
        mEmpty = view.findViewById(R.id.versions_empty);

        RecyclerView list = view.findViewById(R.id.versions_list);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        mAdapter = new VersionAdapter();
        list.setAdapter(mAdapter);

        for (int i = 0; i < mTabViews.length; i++) {
            final int tab = i;
            mTabViews[i].setOnClickListener(v -> setTab(tab));
        }
        for (int i = 0; i < mChipViews.length; i++) {
            final int filter = i;
            mChipViews[i].setOnClickListener(v -> {
                mFilter = filter;
                refresh();
            });
        }
        ((EditText) view.findViewById(R.id.version_search)).addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable s) {
                mQuery = s.toString().trim().toLowerCase(Locale.ROOT);
                refresh();
            }
        });
        setTab(TAB_OFFICIAL);
    }

    private void setTab(int tab) {
        mTab = tab;
        mOfficialGroup.setVisibility(tab == TAB_OFFICIAL ? View.VISIBLE : View.GONE);
        mInstallerGroup.setVisibility(tab == TAB_OFFICIAL ? View.GONE : View.VISIBLE);
        if (tab == TAB_FORGE) {
            showInstaller("Forge", "Install Forge for any Minecraft version to play with the biggest mod library.",
                    ForgeInstallFragment.class, ForgeInstallFragment.TAG);
        } else if (tab == TAB_FABRIC) {
            showInstaller("Fabric", "Lightweight mod loader with fast updates. Pick a Minecraft and Fabric version to install.",
                    FabricInstallFragment.class, FabricInstallFragment.TAG);
        } else if (tab == TAB_OPTIFINE) {
            showInstaller("OptiFine", "Better performance and shader support. Pick a version to install.",
                    OptiFineInstallFragment.class, OptiFineInstallFragment.TAG);
        }
        refresh();
    }

    private void showInstaller(String name, String desc, Class<? extends Fragment> fragment, String tag) {
        mInstallerTitle.setText(name);
        mInstallerDesc.setText(desc);
        mInstallerButton.setText("Open " + name + " installer");
        mInstallerButton.setOnClickListener(v -> {
            Tools.swapFragment(requireActivity(), fragment, tag, null);
        });
    }

    private static int filterOf(JMinecraftVersionList.Version v) {
        if ("release".equals(v.type)) return F_RELEASE;
        if ("snapshot".equals(v.type)) return F_SNAPSHOT;
        if (v.type != null && v.type.startsWith("old")) return F_OLD;
        return F_INSTALLED;
    }

    private void refresh() {
        for (int i = 0; i < mTabViews.length; i++)
            mTabViews[i].setBackgroundResource(i == mTab ? R.drawable.bg_pill_on : R.drawable.bg_pill_off);
        for (int i = 0; i < mChipViews.length; i++)
            mChipViews[i].setBackgroundResource(i == mFilter ? R.drawable.bg_pill_on : R.drawable.bg_pill_off);
        if (mTab != TAB_OFFICIAL) return;

        mShown.clear();
        JMinecraftVersionList table = (JMinecraftVersionList) ExtraCore.getValue(ExtraConstants.RELEASE_TABLE);
        if (table == null || table.versions == null) {
            mEmpty.setText("The version list is still loading. Check your internet connection and reopen this screen.");
            mEmpty.setVisibility(View.VISIBLE);
            mAdapter.notifyDataSetChanged();
            return;
        }
        mLatestRelease = table.latest == null ? null : table.latest.get("release");
        for (JMinecraftVersionList.Version v : table.versions) {
            if (v == null || v.id == null) continue;
            if (filterOf(v) != mFilter) continue;
            if (!mQuery.isEmpty() && !v.id.toLowerCase(Locale.ROOT).contains(mQuery)) continue;
            mShown.add(v);
        }
        mEmpty.setText("No versions found.");
        mEmpty.setVisibility(mShown.isEmpty() ? View.VISIBLE : View.GONE);
        mAdapter.notifyDataSetChanged();
    }

    /** Select an existing profile that uses this version, or create one, then go back home. */
    private void useVersion(String id) {
        if (!net.kdt.pojavlaunch.venom.Pack.isRunnable(id)) {
            Toast.makeText(requireContext(), id + " needs Java 25, which this launcher does not include yet. Pick 1.21.x or older.",
                    Toast.LENGTH_LONG).show();
            return;
        }
        if (LauncherProfiles.mainProfileJson == null) LauncherProfiles.load();
        String key = null;
        for (Map.Entry<String, MinecraftProfile> e : LauncherProfiles.mainProfileJson.profiles.entrySet()) {
            if (e.getValue() != null && id.equals(e.getValue().lastVersionId)) {
                key = e.getKey();
                break;
            }
        }
        if (key == null) {
            MinecraftProfile profile = MinecraftProfile.createTemplate();
            profile.name = id;
            profile.lastVersionId = id;
            key = LauncherProfiles.getFreeProfileKey();
            LauncherProfiles.mainProfileJson.profiles.put(key, profile);
            LauncherProfiles.write();
        }
        ExtraCore.setValue(ExtraConstants.REFRESH_VERSION_SPINNER, key);
        Toast.makeText(requireContext(), "Selected " + id, Toast.LENGTH_SHORT).show();
        requireActivity().getSupportFragmentManager().popBackStack();
    }

    private class VersionAdapter extends RecyclerView.Adapter<VersionAdapter.Holder> {
        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_version_row, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Holder h, int position) {
            JMinecraftVersionList.Version v = mShown.get(position);
            h.id.setText(v.id);
            String type;
            if (v.id.equals(mLatestRelease)) type = "Latest Release";
            else if (v.type == null) type = "Installed";
            else type = Character.toUpperCase(v.type.charAt(0)) + v.type.substring(1).replace('_', ' ');
            h.type.setText(type);
            h.use.setOnClickListener(x -> useVersion(v.id));
        }

        @Override
        public int getItemCount() {
            return mShown.size();
        }

        class Holder extends RecyclerView.ViewHolder {
            final TextView id, type;
            final Button use;
            Holder(@NonNull View itemView) {
                super(itemView);
                id = itemView.findViewById(R.id.version_id);
                type = itemView.findViewById(R.id.version_type);
                use = itemView.findViewById(R.id.version_use);
            }
        }
    }
}
