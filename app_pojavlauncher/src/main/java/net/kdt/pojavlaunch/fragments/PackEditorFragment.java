package net.kdt.pojavlaunch.fragments;

import android.content.Context;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import net.kdt.pojavlaunch.PojavApplication;
import net.kdt.pojavlaunch.R;
import net.kdt.pojavlaunch.venom.ModrinthUtil;
import net.kdt.pojavlaunch.venom.Pack;
import net.kdt.pojavlaunch.venom.VenomUi;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Pick mods for one pack: browse Modrinth (filtered to the pack's loader + version) and tick them in. */
public class PackEditorFragment extends Fragment {
    public static final String TAG = "PackEditorFragment";

    private static class Row {
        String id, title, desc, icon;
    }

    private Pack mPack;
    private boolean mBrowse = true;
    private final List<Row> mRows = new ArrayList<>();
    private final Map<String, Bitmap> mIcons = new HashMap<>();
    private Adapter mAdapter;
    private TextView mTabBrowse, mTabPack, mStatus;
    private EditText mSearch;
    private int mToken;

    public PackEditorFragment() { super(); }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle b) {
        Context c = requireContext();
        String name = getArguments() == null ? null : getArguments().getString("name");
        mPack = name == null ? null : Pack.load(c, name);
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        int p = VenomUi.dp(c, 16);
        root.setPadding(p, p, p, p);
        if (mPack == null) {
            root.addView(VenomUi.text(c, "Pack not found.", 16, getResources().getColor(R.color.primary_text), true));
            return root;
        }
        root.addView(VenomUi.text(c, mPack.name, 22, getResources().getColor(R.color.primary_text), true));
        root.addView(VenomUi.text(c, "Minecraft " + mPack.mc + "  -  " + mPack.loader.toUpperCase(),
                12, getResources().getColor(R.color.accent_light), false));

        LinearLayout tabs = new LinearLayout(c);
        tabs.setPadding(0, VenomUi.dp(c, 12), 0, 0);
        mTabBrowse = tab(c, "Browse");
        mTabPack = tab(c, "In pack");
        tabs.addView(mTabBrowse, VenomUi.weight(c, 0));
        tabs.addView(mTabPack, VenomUi.weight(c, 8));
        root.addView(tabs);

        mSearch = new EditText(c);
        mSearch.setHint("Search mods");
        mSearch.setSingleLine(true);
        mSearch.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        mSearch.setTextColor(0xFFFFFFFF);
        mSearch.setHintTextColor(0xFF8B87A8);
        mSearch.setBackgroundResource(R.drawable.bg_input);
        mSearch.setPadding(VenomUi.dp(c, 12), VenomUi.dp(c, 8), VenomUi.dp(c, 12), VenomUi.dp(c, 8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = VenomUi.dp(c, 10);
        root.addView(mSearch, lp);
        mSearch.setOnEditorActionListener((v, id, e) -> { search(); return true; });

        mStatus = VenomUi.text(c, "", 13, getResources().getColor(R.color.secondary_text), false);
        mStatus.setPadding(0, VenomUi.dp(c, 8), 0, 0);
        root.addView(mStatus);

        RecyclerView list = new RecyclerView(c);
        list.setLayoutManager(new LinearLayoutManager(c));
        mAdapter = new Adapter();
        list.setAdapter(mAdapter);
        root.addView(list, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        mTabBrowse.setOnClickListener(v -> setTab(true));
        mTabPack.setOnClickListener(v -> setTab(false));
        setTab(true);
        return root;
    }

    private TextView tab(Context c, String t) {
        TextView v = VenomUi.text(c, t, 13, 0xFFFFFFFF, true);
        v.setGravity(android.view.Gravity.CENTER);
        v.setMinHeight(VenomUi.dp(c, 40));
        return v;
    }

    private void setTab(boolean browse) {
        mBrowse = browse;
        mTabBrowse.setBackgroundResource(browse ? R.drawable.bg_play_button : R.drawable.bg_tile);
        mTabPack.setBackgroundResource(browse ? R.drawable.bg_tile : R.drawable.bg_play_button);
        mTabPack.setText("In pack (" + mPack.mods.size() + ")");
        mSearch.setVisibility(browse ? View.VISIBLE : View.GONE);
        if (browse) {
            search();
        } else {
            mRows.clear();
            for (Pack.Mod m : mPack.mods) {
                Row r = new Row();
                r.id = m.id; r.title = m.title; r.desc = ""; r.icon = m.icon;
                mRows.add(r);
            }
            mStatus.setText(mRows.isEmpty() ? "No mods yet. Use Browse to add some." : "");
            mAdapter.notifyDataSetChanged();
        }
    }

    private void search() {
        final int token = ++mToken;
        final String q = mSearch.getText().toString().trim();
        mRows.clear();
        mAdapter.notifyDataSetChanged();
        mStatus.setText("Loading...");
        PojavApplication.sExecutorService.execute(() -> {
            try {
                String facets = "[[\"project_type:mod\"],[\"categories:" + mPack.loader + "\"],[\"versions:" + mPack.mc + "\"]]";
                String url = ModrinthUtil.API + "/search?limit=40&index=" + (q.isEmpty() ? "downloads" : "relevance")
                        + "&query=" + URLEncoder.encode(q, "UTF-8") + "&facets=" + URLEncoder.encode(facets, "UTF-8");
                JSONArray hits = new JSONObject(ModrinthUtil.getString(url)).getJSONArray("hits");
                List<Row> res = new ArrayList<>();
                for (int i = 0; i < hits.length(); i++) {
                    JSONObject h = hits.getJSONObject(i);
                    Row r = new Row();
                    r.id = h.getString("project_id");
                    r.title = h.optString("title");
                    r.desc = h.optString("description");
                    r.icon = h.optString("icon_url", "");
                    res.add(r);
                }
                ui(() -> {
                    if (token != mToken || !mBrowse) return;
                    mRows.addAll(res);
                    mStatus.setText(res.isEmpty() ? "No mods found." : "");
                    mAdapter.notifyDataSetChanged();
                });
            } catch (Exception e) {
                ui(() -> { if (token == mToken) mStatus.setText("Could not load mods. Check your internet."); });
            }
        });
    }

    private void toggle(Row r) {
        if (mPack.has(r.id)) mPack.remove(r.id);
        else mPack.mods.add(new Pack.Mod(r.id, r.title, r.icon));
        try { mPack.save(requireContext()); } catch (Exception e) {
            Toast.makeText(requireContext(), "Could not save", Toast.LENGTH_SHORT).show();
        }
        mTabPack.setText("In pack (" + mPack.mods.size() + ")");
        if (!mBrowse) setTab(false);
        else mAdapter.notifyDataSetChanged();
    }

    private void ui(Runnable r) {
        if (getActivity() != null) getActivity().runOnUiThread(r);
    }

    private class Adapter extends RecyclerView.Adapter<Adapter.H> {
        @NonNull
        @Override
        public H onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new H(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_mod_row, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull H h, int pos) {
            Row r = mRows.get(pos);
            h.title.setText(r.title);
            h.desc.setText(r.desc);
            h.icon.setTag(r.icon);
            h.icon.setImageResource(R.drawable.ic_tile_mods);
            boolean in = mPack.has(r.id);
            h.action.setText(in ? "Remove" : "Add");
            h.action.setOnClickListener(v -> toggle(r));
            if (r.icon != null && !r.icon.isEmpty()) {
                Bitmap cached = mIcons.get(r.icon);
                if (cached != null) h.icon.setImageBitmap(cached);
                else PojavApplication.sExecutorService.execute(() -> {
                    Bitmap bm = ModrinthUtil.getBitmap(r.icon);
                    if (bm == null) return;
                    ui(() -> {
                        mIcons.put(r.icon, bm);
                        if (r.icon.equals(h.icon.getTag())) h.icon.setImageBitmap(bm);
                    });
                });
            }
        }

        @Override
        public int getItemCount() { return mRows.size(); }

        class H extends RecyclerView.ViewHolder {
            final ImageView icon;
            final TextView title, desc;
            final Button action;
            H(@NonNull View v) {
                super(v);
                icon = v.findViewById(R.id.mod_icon);
                title = v.findViewById(R.id.mod_title);
                desc = v.findViewById(R.id.mod_desc);
                action = v.findViewById(R.id.mod_action);
            }
        }
    }
}
