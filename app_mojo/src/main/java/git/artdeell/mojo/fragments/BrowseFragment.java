package git.artdeell.mojo.fragments;

import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Outline;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import android.util.LruCache;
import androidx.fragment.app.Fragment;

import org.json.JSONArray;
import org.json.JSONObject;

import git.artdeell.mojo.R;
import git.artdeell.mojo.instances.Instance;
import git.artdeell.mojo.instances.Instances;
import git.artdeell.mojo.venom.ModrinthUtil;
import git.artdeell.mojo.venom.ProfileInfo;
import git.artdeell.mojo.venom.VenomUi;

import java.io.File;
import java.net.URLEncoder;
import java.util.HashSet;
import java.util.Locale;

/** Browse Modrinth: Mods, Resource Packs and Shaders, one tap install into the selected profile. */
public class BrowseFragment extends Fragment {
    public static final String TAG = "BrowseFragment";

    private static final String[] TABS = {"Mods", "Resource Packs", "Shaders"};
    private static final String[] TYPES = {"mod", "resourcepack", "shader"};
    private static final String[] FOLDERS = {"mods", "resourcepacks", "shaderpacks"};
    private static final LruCache<String, Bitmap> CACHE = new LruCache<String, Bitmap>(24 * 1024 * 1024) {
        @Override protected int sizeOf(@NonNull String k, @NonNull Bitmap b) { return b.getByteCount(); }
    };

    private int mTab = 0;
    private String mQuery = "";
    private int mOffset = 0;
    private int mToken = 0;
    private ProfileInfo mInfo = ProfileInfo.parse(null);
    private File mGameDir;
    private LinearLayout mTabs, mList;
    private EditText mSearch;
    private TextView mProfile, mStatus;
    private TextView mMore;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle b) {
        Context c = requireContext();
        ScrollView sv = new ScrollView(c);
        sv.setFillViewport(true);
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        int p = VenomUi.dp(c, 16);
        root.setPadding(p, p, p, p);
        sv.addView(root);

        int primary = getResources().getColor(R.color.primary_text);
        int secondary = getResources().getColor(R.color.secondary_text);
        root.addView(VenomUi.text(c, "Browse Resources", 24, primary, true));
        mProfile = VenomUi.text(c, "Mods, resource packs and shaders for this profile", 12, secondary, false);
        mProfile.setPadding(0, VenomUi.dp(c, 2), 0, VenomUi.dp(c, 10));
        root.addView(mProfile);

        // search row
        LinearLayout sr = new LinearLayout(c);
        sr.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable sbg = new GradientDrawable();
        sbg.setCornerRadius(VenomUi.dp(c, 26));
        sbg.setColor(0x22FFFFFF);
        sbg.setStroke(VenomUi.dp(c, 1), 0x33FFFFFF);
        sr.setBackground(sbg);
        sr.setPadding(VenomUi.dp(c, 16), VenomUi.dp(c, 2), VenomUi.dp(c, 6), VenomUi.dp(c, 2));
        mSearch = new EditText(c);
        mSearch.setHint("Search mods...");
        mSearch.setHintTextColor(secondary);
        mSearch.setTextColor(primary);
        mSearch.setTextSize(14);
        mSearch.setSingleLine(true);
        mSearch.setBackground(null);
        mSearch.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        sr.addView(mSearch, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView go = VenomUi.text(c, "SEARCH", 12, 0xFFFFFFFF, true);
        go.setLetterSpacing(0.08f);
        go.setBackgroundResource(R.drawable.bg_play_button);
        go.setPadding(VenomUi.dp(c, 16), VenomUi.dp(c, 9), VenomUi.dp(c, 16), VenomUi.dp(c, 9));
        sr.addView(go);
        root.addView(sr);
        mSearch.setOnEditorActionListener((v, a, e) -> { startSearch(); return true; });
        go.setOnClickListener(v -> startSearch());

        // segmented tabs
        mTabs = new LinearLayout(c);
        GradientDrawable tbg = new GradientDrawable();
        tbg.setCornerRadius(VenomUi.dp(c, 24));
        tbg.setColor(0x18FFFFFF);
        tbg.setStroke(VenomUi.dp(c, 1), 0x33FFFFFF);
        mTabs.setBackground(tbg);
        mTabs.setPadding(VenomUi.dp(c, 3), VenomUi.dp(c, 3), VenomUi.dp(c, 3), VenomUi.dp(c, 3));
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tlp.topMargin = VenomUi.dp(c, 12);
        root.addView(mTabs, tlp);
        drawTabs();

        mStatus = VenomUi.text(c, "", 13, secondary, false);
        mStatus.setPadding(0, VenomUi.dp(c, 16), 0, 0);
        root.addView(mStatus);
        mList = new LinearLayout(c);
        mList.setOrientation(LinearLayout.VERTICAL);
        root.addView(mList);
        mMore = VenomUi.text(c, "Load more", 13, 0xFFFFFFFF, true);
        mMore.setGravity(Gravity.CENTER);
        mMore.setBackgroundResource(R.drawable.bg_tile);
        mMore.setPadding(0, VenomUi.dp(c, 12), 0, VenomUi.dp(c, 12));
        mMore.setVisibility(View.GONE);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mlp.topMargin = VenomUi.dp(c, 14);
        root.addView(mMore, mlp);
        mMore.setOnClickListener(v -> load(false));

        new Thread(() -> {
            Instance inst = Instances.loadSelectedInstance();
            if (inst != null) {
                mGameDir = inst.getGameDirectory();
                mInfo = ProfileInfo.parse(inst.versionId);
            }
            ui(() -> {
                mProfile.setText(inst == null ? "Create a profile first" : inst.name + "  -  " + mInfo.label());
                startSearch();
            });
        }).start();
        return sv;
    }

    private void ui(Runnable r) { if (isAdded()) requireActivity().runOnUiThread(r); }

    private void drawTabs() {
        Context c = requireContext();
        mTabs.removeAllViews();
        for (int i = 0; i < TABS.length; i++) {
            final int idx = i;
            boolean on = i == mTab;
            TextView t = VenomUi.text(c, TABS[i], 14, on ? 0xFF111111 : getResources().getColor(R.color.secondary_text), true);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, VenomUi.dp(c, 10), 0, VenomUi.dp(c, 10));
            if (on) {
                GradientDrawable g = new GradientDrawable();
                g.setCornerRadius(VenomUi.dp(c, 22));
                g.setColor(0xFFEDE9FE);
                t.setBackground(g);
            }
            mTabs.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            t.setOnClickListener(v -> {
                if (mTab == idx) return;
                mTab = idx;
                mSearch.setHint("Search " + TABS[idx].toLowerCase(Locale.US) + "...");
                drawTabs();
                startSearch();
            });
        }
    }

    private void startSearch() {
        mQuery = mSearch.getText().toString().trim();
        mOffset = 0;
        load(true);
    }

    private void load(boolean fresh) {
        if (!isAdded()) return;
        final int token = ++mToken;
        final int tab = mTab;
        final String q = mQuery;
        final int off = mOffset;
        if (fresh) {
            mList.removeAllViews();
            mMore.setVisibility(View.GONE);
            mStatus.setText("Loading...");
        }
        new Thread(() -> {
            try {
                JSONArray facets = new JSONArray();
                facets.put(new JSONArray().put("project_type:" + TYPES[tab]));
                if (mInfo.mc != null) facets.put(new JSONArray().put("versions:" + mInfo.mc));
                if (tab == 0 && mInfo.loader != null) facets.put(new JSONArray().put("categories:" + mInfo.loader));
                String url = ModrinthUtil.API + "/search?query=" + URLEncoder.encode(q, "UTF-8")
                        + "&facets=" + URLEncoder.encode(facets.toString(), "UTF-8")
                        + "&index=" + (q.isEmpty() ? "downloads" : "relevance") + "&limit=20&offset=" + off;
                JSONObject res = new JSONObject(ModrinthUtil.getString(url));
                JSONArray hits = res.getJSONArray("hits");
                int total = res.optInt("total_hits", 0);
                ui(() -> {
                    if (token != mToken) return;
                    mStatus.setText(hits.length() == 0 && off == 0 ? "Nothing found for this profile." : "");
                    try { addCards(hits, tab); } catch (Exception ignored) {}
                    mOffset = off + hits.length();
                    mMore.setVisibility(mOffset < total ? View.VISIBLE : View.GONE);
                });
            } catch (Exception e) {
                ui(() -> { if (token == mToken) mStatus.setText("Could not load. Check your internet."); });
            }
        }).start();
    }

    private void addCards(JSONArray hits, int tab) throws Exception {
        Context c = requireContext();
        float wdp = getResources().getDisplayMetrics().widthPixels / getResources().getDisplayMetrics().density;
        int cols = wdp >= 600 ? 2 : 1;
        LinearLayout row = null;
        int n = mList.getChildCount() * cols; // approximate; rows hold `cols` cards
        // continue filling an unfinished last row
        if (mList.getChildCount() > 0) {
            View last = mList.getChildAt(mList.getChildCount() - 1);
            if (last instanceof LinearLayout && ((LinearLayout) last).getChildCount() < cols) row = (LinearLayout) last;
        }
        for (int i = 0; i < hits.length(); i++) {
            if (row == null || row.getChildCount() >= cols) {
                row = new LinearLayout(c);
                row.setPadding(0, VenomUi.dp(c, 14), 0, 0);
                mList.addView(row);
            }
            View card = card(c, hits.getJSONObject(i), tab);
            row.addView(card, VenomUi.weight(c, row.getChildCount() == 0 ? 0 : 14));
        }
        if (row != null) {
            while (row.getChildCount() < cols) row.addView(new View(c), VenomUi.weight(c, 14));
        }
    }

    private View card(Context c, JSONObject h, int tab) throws Exception {
        final String id = h.getString("project_id");
        final String slug = h.optString("slug", id);
        final String title = h.optString("title");
        int radius = VenomUi.dp(c, 18);

        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(radius);
        bg.setColor(0xFF151226);
        bg.setStroke(VenomUi.dp(c, 1), 0x33FFFFFF);
        card.setBackground(bg);
        card.setClipToOutline(true);
        card.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View v, Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), radius); }
        });

        // banner
        FrameLayout banner = new FrameLayout(c);
        ImageView bannerImg = new ImageView(c);
        bannerImg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        bannerImg.setBackgroundColor(0xFF1E1A38);
        banner.addView(bannerImg, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        View shade = new View(c);
        shade.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{0x22000000, 0xEE151226}));
        banner.addView(shade, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout info = new LinearLayout(c);
        info.setGravity(Gravity.BOTTOM);
        info.setPadding(VenomUi.dp(c, 12), 0, VenomUi.dp(c, 12), VenomUi.dp(c, 10));
        ImageView icon = new ImageView(c);
        icon.setScaleType(ImageView.ScaleType.CENTER_CROP);
        icon.setBackgroundColor(0xFF2A2548);
        int ir = VenomUi.dp(c, 14);
        icon.setClipToOutline(true);
        icon.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View v, Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), ir); }
        });
        info.addView(icon, new LinearLayout.LayoutParams(VenomUi.dp(c, 60), VenomUi.dp(c, 60)));
        LinearLayout names = new LinearLayout(c);
        names.setOrientation(LinearLayout.VERTICAL);
        names.setPadding(VenomUi.dp(c, 12), 0, 0, 0);
        TextView tt = VenomUi.text(c, title, 17, 0xFFFFFFFF, true);
        tt.setSingleLine(true);
        tt.setEllipsize(TextUtils.TruncateAt.END);
        names.addView(tt);
        TextView by = VenomUi.text(c, "by " + h.optString("author"), 12, 0xFFB8B3D6, false);
        by.setSingleLine(true);
        names.addView(by);
        info.addView(names, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        banner.addView(info, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        TextView share = VenomUi.text(c, "Share", 11, 0xFFFFFFFF, true);
        GradientDrawable sg = new GradientDrawable();
        sg.setCornerRadius(VenomUi.dp(c, 14));
        sg.setColor(0x66000000);
        share.setBackground(sg);
        share.setPadding(VenomUi.dp(c, 12), VenomUi.dp(c, 6), VenomUi.dp(c, 12), VenomUi.dp(c, 6));
        FrameLayout.LayoutParams slp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP | Gravity.END);
        slp.setMargins(0, VenomUi.dp(c, 10), VenomUi.dp(c, 10), 0);
        banner.addView(share, slp);
        share.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_TEXT, title + " https://modrinth.com/" + TYPES[tab] + "/" + slug);
            startActivity(Intent.createChooser(i, "Share"));
        });
        card.addView(banner, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, VenomUi.dp(c, 120)));

        // body
        LinearLayout body = new LinearLayout(c);
        body.setOrientation(LinearLayout.VERTICAL);
        int bp = VenomUi.dp(c, 14);
        body.setPadding(bp, VenomUi.dp(c, 8), bp, bp);
        TextView desc = VenomUi.text(c, h.optString("description"), 13, 0xFFD4D0EC, false);
        desc.setMaxLines(2);
        desc.setEllipsize(TextUtils.TruncateAt.END);
        body.addView(desc);
        JSONArray cats = h.optJSONArray("display_categories");
        if (cats == null) cats = h.optJSONArray("categories");
        StringBuilder sb = new StringBuilder();
        if (cats != null) for (int i = 0; i < Math.min(cats.length(), 4); i++) {
            if (i > 0) sb.append("  \u2022  ");
            String s = cats.getString(i);
            sb.append(Character.toUpperCase(s.charAt(0))).append(s.substring(1));
        }
        TextView ct = VenomUi.text(c, sb.toString(), 11, getResources().getColor(R.color.secondary_text), false);
        ct.setSingleLine(true);
        ct.setPadding(0, VenomUi.dp(c, 8), 0, 0);
        body.addView(ct);

        LinearLayout foot = new LinearLayout(c);
        foot.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout stats = new LinearLayout(c);
        stats.setOrientation(LinearLayout.VERTICAL);
        stats.addView(VenomUi.text(c, count(h.optLong("downloads")) + " downloads", 12, 0xFFD4D0EC, true));
        stats.addView(VenomUi.text(c, count(h.optLong("follows")) + " followers", 11, getResources().getColor(R.color.secondary_text), false));
        foot.addView(stats, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView install = VenomUi.text(c, "INSTALL", 13, 0xFFFFFFFF, true);
        install.setLetterSpacing(0.1f);
        install.setGravity(Gravity.CENTER);
        install.setBackgroundResource(R.drawable.bg_play_button);
        install.setPadding(VenomUi.dp(c, 22), VenomUi.dp(c, 11), VenomUi.dp(c, 22), VenomUi.dp(c, 11));
        foot.addView(install);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        flp.topMargin = VenomUi.dp(c, 10);
        body.addView(foot, flp);
        card.addView(body);

        install.setOnClickListener(v -> install(install, id, title, tab));

        JSONArray gal = h.optJSONArray("gallery");
        String banUrl = h.optString("featured_gallery", "");
        if (banUrl.isEmpty() && gal != null && gal.length() > 0) banUrl = gal.getString(0);
        String iconUrl = h.optString("icon_url", "");
        loadImage(icon, iconUrl, 160);
        loadImage(bannerImg, banUrl.isEmpty() ? iconUrl : banUrl, 700);
        return card;
    }

    private void install(TextView btn, String id, String title, int tab) {
        if (mGameDir == null) { toast("Create a profile first."); return; }
        if (tab == 0 && mInfo.loader == null) { toast("This profile has no mod loader. Install Fabric or Forge for it first."); return; }
        btn.setEnabled(false);
        btn.setText("INSTALLING...");
        final File dir = new File(mGameDir, FOLDERS[tab]);
        final String loader = tab == 0 ? mInfo.loader : null;
        new Thread(() -> {
            try {
                dir.mkdirs();
                ModrinthUtil.installProject(id, loader, mInfo.mc, dir, 0, new HashSet<>());
                ui(() -> { btn.setText("INSTALLED"); btn.setBackgroundResource(R.drawable.bg_tile); toast(title + " installed."); });
            } catch (Exception e) {
                ui(() -> { btn.setEnabled(true); btn.setText("INSTALL"); toast("Could not install: " + e.getMessage()); });
            }
        }).start();
    }

    private void toast(String s) { if (isAdded()) Toast.makeText(requireContext(), s, Toast.LENGTH_LONG).show(); }

    private static String count(long n) {
        if (n >= 1_000_000) return (n / 1_000_000) + "." + ((n % 1_000_000) / 100_000) + "M";
        if (n >= 1_000) return (n / 1_000) + "K";
        return String.valueOf(n);
    }

    private void loadImage(ImageView v, String url, int targetPx) {
        if (url == null || url.isEmpty()) return;
        v.setTag(url);
        Bitmap hit = CACHE.get(url);
        if (hit != null) { v.setImageBitmap(hit); return; }
        new Thread(() -> {
            try {
                byte[] raw = ModrinthUtil.getBytes(url);
                BitmapFactory.Options o = new BitmapFactory.Options();
                o.inJustDecodeBounds = true;
                BitmapFactory.decodeByteArray(raw, 0, raw.length, o);
                int s = 1;
                while (o.outWidth / (s * 2) >= targetPx) s *= 2;
                o = new BitmapFactory.Options();
                o.inSampleSize = s;
                Bitmap bmp = BitmapFactory.decodeByteArray(raw, 0, raw.length, o);
                if (bmp == null) return;
                CACHE.put(url, bmp);
                ui(() -> { if (url.equals(v.getTag())) v.setImageBitmap(bmp); });
            } catch (Exception ignored) {}
        }).start();
    }
}
