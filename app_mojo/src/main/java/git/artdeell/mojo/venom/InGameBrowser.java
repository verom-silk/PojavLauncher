package git.artdeell.mojo.venom;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.LruCache;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import git.artdeell.mojo.instances.Instance;
import git.artdeell.mojo.instances.Instances;

import java.io.File;
import java.net.URLEncoder;
import java.util.HashSet;

public final class InGameBrowser {
    private static final String[] TABS = {"Mods", "Resource packs", "Shaders"};
    private static final String[] TYPES = {"mod", "resourcepack", "shader"};
    private static final String[] FOLDERS = {"mods", "resourcepacks", "shaderpacks"};
    private static final String[] AFTER = {
            "Restart the game to use it.",
            "Open Options > Resource Packs to switch it on.",
            "Needs Iris or OptiFine. Pick it in Video Settings > Shader Packs."};
    private static final LruCache<String, Bitmap> CACHE = new LruCache<String, Bitmap>(8 * 1024 * 1024) {
        @Override protected int sizeOf(String k, Bitmap b) { return b.getByteCount(); }
    };

    private final Activity act;
    private final Dialog dialog;
    private int tab = 0;
    private int offset = 0;
    private int token = 0;
    private String query = "";
    private ProfileInfo info = ProfileInfo.parse(null);
    private File gameDir;
    private LinearLayout tabsRow, list;
    private EditText search;
    private TextView status, more, profile;

    public static void show(Activity a) { new InGameBrowser(a).start(); }

    private InGameBrowser(Activity a) {
        act = a;
        dialog = new Dialog(a);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
    }

    private void start() {
        Context c = act;
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(VenomUi.dp(c, 22));
        bg.setColor(0xFF0F0D1C);
        bg.setStroke(VenomUi.dp(c, 1), 0x44A78BFA);
        root.setBackground(bg);
        int p = VenomUi.dp(c, 14);
        root.setPadding(p, p, p, p);

        LinearLayout head = new LinearLayout(c);
        head.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout titles = new LinearLayout(c);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.addView(VenomUi.text(c, "Browse and download", 18, 0xFFFFFFFF, true));
        profile = VenomUi.text(c, "", 11, 0xFF9890C0, false);
        titles.addView(profile);
        head.addView(titles, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView close = VenomUi.text(c, "CLOSE", 12, 0xFFFFFFFF, true);
        close.setPadding(VenomUi.dp(c, 16), VenomUi.dp(c, 9), VenomUi.dp(c, 16), VenomUi.dp(c, 9));
        close.setBackground(pill(0x22FFFFFF));
        close.setOnClickListener(v -> dialog.dismiss());
        head.addView(close);
        root.addView(head);

        LinearLayout bar = new LinearLayout(c);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.topMargin = VenomUi.dp(c, 10);
        root.addView(bar, blp);

        search = new EditText(c);
        search.setHint("Search...");
        search.setHintTextColor(0xFF9890C0);
        search.setTextColor(0xFFFFFFFF);
        search.setTextSize(14);
        search.setSingleLine(true);
        search.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        search.setBackground(pill(0x22FFFFFF));
        search.setPadding(VenomUi.dp(c, 16), VenomUi.dp(c, 8), VenomUi.dp(c, 16), VenomUi.dp(c, 8));
        bar.addView(search, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        search.setOnEditorActionListener((v, a, e) -> { runSearch(); return true; });

        tabsRow = new LinearLayout(c);
        tabsRow.setBackground(pill(0x18FFFFFF));
        tabsRow.setPadding(VenomUi.dp(c, 3), VenomUi.dp(c, 3), VenomUi.dp(c, 3), VenomUi.dp(c, 3));
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.3f);
        tl.leftMargin = VenomUi.dp(c, 10);
        bar.addView(tabsRow, tl);
        drawTabs();

        ScrollView sv = new ScrollView(c);
        LinearLayout body = new LinearLayout(c);
        body.setOrientation(LinearLayout.VERTICAL);
        sv.addView(body);
        status = VenomUi.text(c, "", 13, 0xFF9890C0, false);
        status.setPadding(0, VenomUi.dp(c, 12), 0, VenomUi.dp(c, 4));
        body.addView(status);
        list = new LinearLayout(c);
        list.setOrientation(LinearLayout.VERTICAL);
        body.addView(list);
        more = VenomUi.text(c, "Load more", 13, 0xFFFFFFFF, true);
        more.setGravity(Gravity.CENTER);
        more.setBackground(pill(0x22FFFFFF));
        more.setPadding(0, VenomUi.dp(c, 11), 0, VenomUi.dp(c, 11));
        more.setVisibility(View.GONE);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        mlp.topMargin = VenomUi.dp(c, 10);
        body.addView(more, mlp);
        more.setOnClickListener(v -> load(false));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        root.addView(sv, slp);

        dialog.setContentView(root);
        Window w = dialog.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            int sw = act.getResources().getDisplayMetrics().widthPixels;
            int sh = act.getResources().getDisplayMetrics().heightPixels;
            w.setLayout((int) (sw * 0.9f), (int) (sh * 0.92f));
        }
        dialog.show();

        new Thread(() -> {
            Instance inst = null;
            try { inst = Instances.loadSelectedInstance(); } catch (Exception ignored) {}
            if (inst != null) {
                gameDir = inst.getGameDirectory();
                info = ProfileInfo.parse(inst.versionId);
            }
            final Instance fi = inst;
            act.runOnUiThread(() -> {
                profile.setText(fi == null ? "No profile found" : fi.name + "  -  " + info.label());
                runSearch();
            });
        }).start();
    }

    private static GradientDrawable pill(int color) {
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(1000);
        g.setColor(color);
        return g;
    }

    private void drawTabs() {
        Context c = act;
        tabsRow.removeAllViews();
        for (int i = 0; i < TABS.length; i++) {
            final int idx = i;
            boolean on = i == tab;
            TextView t = VenomUi.text(c, TABS[i], 12, on ? 0xFF111111 : 0xFFB8B3D6, true);
            t.setGravity(Gravity.CENTER);
            t.setSingleLine(true);
            t.setPadding(0, VenomUi.dp(c, 8), 0, VenomUi.dp(c, 8));
            if (on) t.setBackground(pill(0xFFEDE9FE));
            tabsRow.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            t.setOnClickListener(v -> {
                if (tab == idx) return;
                tab = idx;
                drawTabs();
                runSearch();
            });
        }
    }

    private void runSearch() {
        query = search.getText().toString().trim();
        offset = 0;
        load(true);
    }

    private void load(boolean fresh) {
        final int my = ++token;
        final int tb = tab;
        final String q = query;
        final int off = offset;
        if (fresh) {
            list.removeAllViews();
            more.setVisibility(View.GONE);
            status.setText("Loading...");
        }
        new Thread(() -> {
            try {
                JSONArray facets = new JSONArray();
                facets.put(new JSONArray().put("project_type:" + TYPES[tb]));
                if (info.mc != null) facets.put(new JSONArray().put("versions:" + info.mc));
                if (tb == 0 && info.loader != null) facets.put(new JSONArray().put("categories:" + info.loader));
                String url = ModrinthUtil.API + "/search?query=" + URLEncoder.encode(q, "UTF-8")
                        + "&facets=" + URLEncoder.encode(facets.toString(), "UTF-8")
                        + "&index=" + (q.isEmpty() ? "downloads" : "relevance") + "&limit=15&offset=" + off;
                JSONObject res = new JSONObject(ModrinthUtil.getString(url));
                JSONArray hits = res.getJSONArray("hits");
                int total = res.optInt("total_hits", 0);
                act.runOnUiThread(() -> {
                    if (my != token) return;
                    status.setText(hits.length() == 0 && off == 0 ? "Nothing found for this profile." : "");
                    try {
                        for (int i = 0; i < hits.length(); i++) list.addView(row(hits.getJSONObject(i), tb));
                    } catch (Exception ignored) {}
                    offset = off + hits.length();
                    more.setVisibility(offset < total ? View.VISIBLE : View.GONE);
                });
            } catch (Exception e) {
                act.runOnUiThread(() -> { if (my == token) status.setText("Could not load. Check your internet."); });
            }
        }).start();
    }

    private View row(JSONObject h, int tb) throws Exception {
        Context c = act;
        final String id = h.getString("project_id");
        final String title = h.optString("title");
        LinearLayout row = new LinearLayout(c);
        row.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(VenomUi.dp(c, 16));
        bg.setColor(0xFF171428);
        row.setBackground(bg);
        int p = VenomUi.dp(c, 10);
        row.setPadding(p, p, p, p);
        LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rlp.topMargin = VenomUi.dp(c, 8);
        row.setLayoutParams(rlp);

        ImageView icon = new ImageView(c);
        icon.setScaleType(ImageView.ScaleType.CENTER_CROP);
        icon.setBackgroundColor(0xFF2A2548);
        icon.setClipToOutline(true);
        int r = VenomUi.dp(c, 12);
        icon.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View v, Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), r); }
        });
        row.addView(icon, new LinearLayout.LayoutParams(VenomUi.dp(c, 52), VenomUi.dp(c, 52)));
        loadIcon(icon, h.optString("icon_url", ""));

        LinearLayout mid = new LinearLayout(c);
        mid.setOrientation(LinearLayout.VERTICAL);
        mid.setPadding(VenomUi.dp(c, 12), 0, VenomUi.dp(c, 8), 0);
        TextView tt = VenomUi.text(c, title, 15, 0xFFFFFFFF, true);
        tt.setSingleLine(true);
        tt.setEllipsize(TextUtils.TruncateAt.END);
        mid.addView(tt);
        TextView d = VenomUi.text(c, h.optString("description"), 12, 0xFFB8B3D6, false);
        d.setMaxLines(2);
        d.setEllipsize(TextUtils.TruncateAt.END);
        mid.addView(d);
        TextView meta = VenomUi.text(c, "by " + h.optString("author") + "  \u2022  " + count(h.optLong("downloads")) + " downloads", 11, 0xFF8179B0, false);
        meta.setSingleLine(true);
        mid.addView(meta);
        row.addView(mid, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView btn = VenomUi.text(c, "GET", 12, 0xFFFFFFFF, true);
        btn.setGravity(Gravity.CENTER);
        btn.setBackground(pill(0xFF7C3AED));
        btn.setPadding(VenomUi.dp(c, 20), VenomUi.dp(c, 10), VenomUi.dp(c, 20), VenomUi.dp(c, 10));
        row.addView(btn);
        btn.setOnClickListener(v -> install(btn, id, title, tb));
        return row;
    }

    private void install(TextView btn, String id, String title, int tb) {
        if (gameDir == null) { toast("No profile found."); return; }
        if (tb == 0 && info.loader == null) { toast("This profile has no mod loader (Fabric or Forge needed)."); return; }
        btn.setEnabled(false);
        btn.setText("...");
        final File dir = new File(gameDir, FOLDERS[tb]);
        final String loader = tb == 0 ? info.loader : null;
        new Thread(() -> {
            try {
                dir.mkdirs();
                ModrinthUtil.installProject(id, loader, info.mc, dir, 0, new HashSet<>());
                act.runOnUiThread(() -> {
                    btn.setText("DONE");
                    btn.setBackground(pill(0xFF2A2548));
                    toast(title + " downloaded. " + AFTER[tb]);
                });
            } catch (Exception e) {
                act.runOnUiThread(() -> { btn.setEnabled(true); btn.setText("GET"); toast("Could not download: " + e.getMessage()); });
            }
        }).start();
    }

    private void toast(String s) { Toast.makeText(act, s, Toast.LENGTH_LONG).show(); }

    private static String count(long n) {
        if (n >= 1_000_000) return (n / 1_000_000) + "." + ((n % 1_000_000) / 100_000) + "M";
        if (n >= 1_000) return (n / 1_000) + "K";
        return String.valueOf(n);
    }

    private void loadIcon(ImageView v, String url) {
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
                while (o.outWidth / (s * 2) >= 128) s *= 2;
                o = new BitmapFactory.Options();
                o.inSampleSize = s;
                Bitmap bmp = BitmapFactory.decodeByteArray(raw, 0, raw.length, o);
                if (bmp == null) return;
                CACHE.put(url, bmp);
                act.runOnUiThread(() -> { if (url.equals(v.getTag())) v.setImageBitmap(bmp); });
            } catch (Exception ignored) {}
        }).start();
    }
}
