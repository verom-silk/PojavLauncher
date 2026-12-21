package net.kdt.pojavlaunch.fragments;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.text.format.Formatter;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import net.kdt.pojavlaunch.JMinecraftVersionList;
import net.kdt.pojavlaunch.PojavApplication;
import net.kdt.pojavlaunch.R;
import net.kdt.pojavlaunch.Tools;
import net.kdt.pojavlaunch.extra.ExtraConstants;
import net.kdt.pojavlaunch.extra.ExtraCore;
import net.kdt.pojavlaunch.value.launcherprofiles.LauncherProfiles;
import net.kdt.pojavlaunch.value.launcherprofiles.MinecraftProfile;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Mods browser (Modrinth). Installs mod jars - plus their required dependencies - straight into
 * the mods folder of the selected profile. Needs a Fabric, Quilt or Forge profile selected.
 */
public class ModsFragment extends Fragment {
    public static final String TAG = "ModsFragment";

    private static final String API = "https://api.modrinth.com/v2";
    private static final String UA = "VenomLauncher/1.0 (github.com/verom-silk/PojavLauncher)";
    private static final int TAB_POPULAR = 0, TAB_ALL = 1, TAB_INSTALLED = 2;

    private static class Row {
        String projectId, title, desc, iconUrl; // online
        File file;                              // installed
    }

    private int mTab = TAB_POPULAR;
    private TextView[] mTabViews;
    private TextView mTarget, mStatus;
    private EditText mSearch;
    private final List<Row> mRows = new ArrayList<>();
    private ModAdapter mAdapter;
    private final Set<String> mInstalledThisSession = new HashSet<>();
    private final Set<String> mBusy = new HashSet<>();
    private final Map<String, Bitmap> mIconCache = new HashMap<>();
    private int mSearchToken = 0;

    private String mLoader;   // fabric / quilt / forge / null
    private String mMcVersion;
    private File mModsDir;

    public ModsFragment() {
        super(R.layout.fragment_mods);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        mTabViews = new TextView[]{view.findViewById(R.id.mods_tab_popular), view.findViewById(R.id.mods_tab_all),
                view.findViewById(R.id.mods_tab_installed)};
        mTarget = view.findViewById(R.id.mods_target);
        mStatus = view.findViewById(R.id.mods_status);
        mSearch = view.findViewById(R.id.mods_search);
        RecyclerView list = view.findViewById(R.id.mods_list);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        mAdapter = new ModAdapter();
        list.setAdapter(mAdapter);

        for (int i = 0; i < mTabViews.length; i++) {
            final int tab = i;
            mTabViews[i].setOnClickListener(v -> setTab(tab));
        }
        mSearch.setOnEditorActionListener((v, actionId, event) -> {
            loadOnline();
            return false;
        });
        mSearch.setOnKeyListener((v, keyCode, event) -> {
            if (keyCode == KeyEvent.KEYCODE_ENTER && event.getAction() == KeyEvent.ACTION_UP) loadOnline();
            return false;
        });

        resolveTarget();
        setTab(TAB_POPULAR);
    }

    // ------------------------------------------------------------ target profile

    private void resolveTarget() {
        mLoader = null;
        mMcVersion = null;
        mModsDir = null;
        try {
            MinecraftProfile profile = LauncherProfiles.getCurrentProfile();
            mModsDir = new File(Tools.getGameDirPath(profile), "mods");
            String id = profile.lastVersionId == null ? "" : profile.lastVersionId;
            if (MinecraftProfile.LATEST_RELEASE.equals(id)) {
                JMinecraftVersionList t = (JMinecraftVersionList) ExtraCore.getValue(ExtraConstants.RELEASE_TABLE);
                if (t != null && t.latest != null && t.latest.get("release") != null) id = t.latest.get("release");
            }
            String lower = id.toLowerCase();
            if (lower.startsWith("fabric-loader") || lower.startsWith("quilt-loader")) {
                mLoader = lower.startsWith("fabric") ? "fabric" : "quilt";
                int i = id.lastIndexOf('-');
                mMcVersion = i >= 0 ? id.substring(i + 1) : null;
            } else if (lower.contains("forge") && !lower.contains("neoforge")) {
                mLoader = "forge";
                Matcher m = Pattern.compile("^(\\d+\\.\\d+(?:\\.\\d+)?)").matcher(id);
                if (m.find()) mMcVersion = m.group(1);
            } else if (id.matches("\\d+\\.\\d+(\\.\\d+)?")) {
                mMcVersion = id; // vanilla
            }
            String label = (mLoader == null ? "Vanilla" : cap(mLoader)) + (mMcVersion == null ? "" : " " + mMcVersion);
            if (mLoader == null) {
                mTarget.setText("Selected: " + label + ". Install Fabric or Forge from Versions to add mods.");
            } else {
                mTarget.setText("Installing for: " + label);
            }
        } catch (Exception e) {
            mTarget.setText("Select a profile on the home screen first.");
        }
    }

    private static String cap(String s) {
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    // ------------------------------------------------------------ tabs & loading

    private void setTab(int tab) {
        mTab = tab;
        for (int i = 0; i < mTabViews.length; i++)
            mTabViews[i].setBackgroundResource(i == tab ? R.drawable.bg_pill_on : R.drawable.bg_pill_off);
        mSearch.setVisibility(tab == TAB_ALL ? View.VISIBLE : View.GONE);
        if (tab == TAB_INSTALLED) loadInstalled(); else loadOnline();
    }

    private void showStatus(String text) {
        mStatus.setText(text);
        mStatus.setVisibility(text == null ? View.GONE : View.VISIBLE);
    }

    private void loadInstalled() {
        mSearchToken++;
        mRows.clear();
        File[] files = mModsDir == null ? null : mModsDir.listFiles((d, n) -> n.endsWith(".jar"));
        if (files != null) {
            Arrays.sort(files);
            for (File f : files) {
                Row r = new Row();
                r.file = f;
                r.title = f.getName();
                r.desc = Formatter.formatShortFileSize(requireContext(), f.length());
                mRows.add(r);
            }
        }
        showStatus(mRows.isEmpty() ? "No mods installed in this profile yet." : null);
        mAdapter.notifyDataSetChanged();
    }

    private void loadOnline() {
        final int token = ++mSearchToken;
        final String query = mTab == TAB_ALL ? mSearch.getText().toString().trim() : "";
        final String index = mTab == TAB_POPULAR ? "downloads" : "relevance";
        mRows.clear();
        mAdapter.notifyDataSetChanged();
        showStatus("Loading...");
        PojavApplication.sExecutorService.execute(() -> {
            try {
                StringBuilder facets = new StringBuilder("[[\"project_type:mod\"]");
                if (mLoader != null) facets.append(",[\"categories:").append(mLoader).append("\"]");
                if (mMcVersion != null) facets.append(",[\"versions:").append(mMcVersion).append("\"]");
                facets.append("]");
                String url = API + "/search?limit=40&index=" + index + "&query=" + URLEncoder.encode(query, "UTF-8")
                        + "&facets=" + URLEncoder.encode(facets.toString(), "UTF-8");
                JSONArray hits = new JSONObject(httpGetString(url)).getJSONArray("hits");
                List<Row> result = new ArrayList<>();
                for (int i = 0; i < hits.length(); i++) {
                    JSONObject h = hits.getJSONObject(i);
                    Row r = new Row();
                    r.projectId = h.getString("project_id");
                    r.title = h.optString("title");
                    r.desc = h.optString("description");
                    r.iconUrl = h.optString("icon_url", "");
                    result.add(r);
                }
                ui(() -> {
                    if (token != mSearchToken) return;
                    mRows.addAll(result);
                    showStatus(result.isEmpty() ? "No mods found." : null);
                    mAdapter.notifyDataSetChanged();
                });
            } catch (Exception e) {
                ui(() -> {
                    if (token == mSearchToken) showStatus("Could not load mods. Check your internet connection.");
                });
            }
        });
    }

    // ------------------------------------------------------------ install

    private void install(Row row) {
        if (mLoader == null || mModsDir == null) {
            Toast.makeText(requireContext(), "Select a Fabric, Quilt or Forge profile first (Versions tab).", Toast.LENGTH_LONG).show();
            return;
        }
        if (mBusy.contains(row.projectId)) return;
        mBusy.add(row.projectId);
        mAdapter.notifyDataSetChanged();
        final String loader = mLoader, mc = mMcVersion;
        final File dir = mModsDir;
        PojavApplication.sExecutorService.execute(() -> {
            String error = null;
            try {
                if (!dir.exists() && !dir.mkdirs()) throw new Exception("Cannot create mods folder");
                installProject(row.projectId, loader, mc, dir, 0, new HashSet<>());
            } catch (Exception e) {
                error = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            }
            final String err = error;
            ui(() -> {
                mBusy.remove(row.projectId);
                if (err == null) {
                    mInstalledThisSession.add(row.projectId);
                    Toast.makeText(requireContext(), row.title + " installed", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(requireContext(), "Install failed: " + err, Toast.LENGTH_LONG).show();
                }
                mAdapter.notifyDataSetChanged();
            });
        });
    }

    private void installProject(String projectId, String loader, String mc, File dir, int depth, Set<String> seen) throws Exception {
        if (!seen.add(projectId) || depth > 3) return;
        StringBuilder url = new StringBuilder(API + "/project/" + projectId + "/version?loaders="
                + URLEncoder.encode("[\"" + loader + "\"]", "UTF-8"));
        if (mc != null) url.append("&game_versions=").append(URLEncoder.encode("[\"" + mc + "\"]", "UTF-8"));
        JSONArray versions = new JSONArray(httpGetString(url.toString()));
        if (versions.length() == 0) throw new Exception("No compatible version for " + loader + (mc == null ? "" : " " + mc));
        JSONObject version = versions.getJSONObject(0);
        JSONArray files = version.getJSONArray("files");
        JSONObject file = files.getJSONObject(0);
        for (int i = 0; i < files.length(); i++) {
            if (files.getJSONObject(i).optBoolean("primary")) { file = files.getJSONObject(i); break; }
        }
        File out = new File(dir, file.getString("filename"));
        if (!out.exists()) {
            File tmp = new File(dir, out.getName() + ".part");
            httpDownload(file.getString("url"), tmp);
            if (!tmp.renameTo(out)) throw new Exception("Could not save " + out.getName());
        }
        JSONArray deps = version.optJSONArray("dependencies");
        if (deps != null) {
            for (int i = 0; i < deps.length(); i++) {
                JSONObject d = deps.getJSONObject(i);
                if ("required".equals(d.optString("dependency_type")) && !d.isNull("project_id")) {
                    installProject(d.getString("project_id"), loader, mc, dir, depth + 1, seen);
                }
            }
        }
    }

    // ------------------------------------------------------------ http helpers

    private static HttpURLConnection open(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(10000);
        c.setReadTimeout(20000);
        c.setRequestProperty("User-Agent", UA);
        return c;
    }

    private static String httpGetString(String url) throws Exception {
        HttpURLConnection c = open(url);
        try {
            if (c.getResponseCode() != 200) throw new Exception("HTTP " + c.getResponseCode());
            try (InputStream in = c.getInputStream()) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                return out.toString("UTF-8");
            }
        } finally {
            c.disconnect();
        }
    }

    private static void httpDownload(String url, File target) throws Exception {
        HttpURLConnection c = open(url);
        try {
            if (c.getResponseCode() != 200) throw new Exception("HTTP " + c.getResponseCode());
            try (InputStream in = c.getInputStream(); FileOutputStream out = new FileOutputStream(target)) {
                byte[] buf = new byte[16384];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            }
        } finally {
            c.disconnect();
        }
    }

    private void ui(Runnable r) {
        if (!isAdded() || getActivity() == null) return;
        requireActivity().runOnUiThread(() -> {
            if (isAdded()) r.run();
        });
    }

    // ------------------------------------------------------------ adapter

    private class ModAdapter extends RecyclerView.Adapter<ModAdapter.Holder> {
        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_mod_row, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Holder h, int position) {
            Row r = mRows.get(position);
            h.title.setText(r.title);
            h.desc.setText(r.desc);
            h.icon.setTag(r.iconUrl);
            h.icon.setImageResource(R.drawable.ic_modpack);
            if (r.file != null) {
                h.action.setText("Delete");
                h.action.setEnabled(true);
                h.action.setOnClickListener(v -> {
                    if (r.file.delete()) loadInstalled();
                    else Toast.makeText(requireContext(), "Could not delete file", Toast.LENGTH_SHORT).show();
                });
                return;
            }
            boolean busy = mBusy.contains(r.projectId);
            boolean done = mInstalledThisSession.contains(r.projectId);
            h.action.setText(busy ? "Installing..." : done ? "Installed" : "Install");
            h.action.setEnabled(!busy && !done);
            h.action.setOnClickListener(v -> install(r));
            loadIcon(r.iconUrl, h.icon);
        }

        @Override
        public int getItemCount() {
            return mRows.size();
        }

        class Holder extends RecyclerView.ViewHolder {
            final ImageView icon;
            final TextView title, desc;
            final Button action;
            Holder(@NonNull View v) {
                super(v);
                icon = v.findViewById(R.id.mod_icon);
                title = v.findViewById(R.id.mod_title);
                desc = v.findViewById(R.id.mod_desc);
                action = v.findViewById(R.id.mod_action);
            }
        }
    }

    private void loadIcon(String url, ImageView target) {
        if (url == null || url.isEmpty()) return;
        Bitmap cached = mIconCache.get(url);
        if (cached != null) {
            target.setImageBitmap(cached);
            return;
        }
        PojavApplication.sExecutorService.execute(() -> {
            try {
                HttpURLConnection c = open(url);
                try (InputStream in = c.getInputStream()) {
                    Bitmap bmp = BitmapFactory.decodeStream(in);
                    if (bmp == null) return;
                    ui(() -> {
                        mIconCache.put(url, bmp);
                        if (url.equals(target.getTag())) target.setImageBitmap(bmp);
                    });
                } finally {
                    c.disconnect();
                }
            } catch (Exception ignored) {
                // keep placeholder icon
            }
        });
    }
}
