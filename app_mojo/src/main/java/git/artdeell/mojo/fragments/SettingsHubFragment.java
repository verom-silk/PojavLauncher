package git.artdeell.mojo.fragments;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import git.artdeell.mojo.R;
import git.artdeell.mojo.Tools;
import git.artdeell.mojo.prefs.screens.LauncherPreferenceControlFragment;
import git.artdeell.mojo.prefs.screens.LauncherPreferenceExperimentalFragment;
import git.artdeell.mojo.prefs.screens.LauncherPreferenceFragment;
import git.artdeell.mojo.prefs.screens.LauncherPreferenceJavaFragment;
import git.artdeell.mojo.prefs.screens.LauncherPreferenceMiscellaneousFragment;
import git.artdeell.mojo.prefs.screens.LauncherPreferenceVideoFragment;
import git.artdeell.mojo.venom.VenomUi;

import java.util.ArrayList;
import java.util.List;

/** One searchable home for every setting: big cards, group tabs and a search box. */
public class SettingsHubFragment extends Fragment {
    public static final String TAG = "SettingsHubFragment";

    private static final class Item {
        final int icon;
        final String title, desc, tag, group;
        final Runnable action;
        Item(int icon, String title, String desc, String tag, String group, Runnable action) {
            this.icon = icon; this.title = title; this.desc = desc; this.tag = tag; this.group = group; this.action = action;
        }
    }

    private static final String[] GROUPS = {"All", "Launcher", "Customise", "Graphics", "Controls", "Java", "Experimental", "Misc"};

    private final List<Item> mItems = new ArrayList<>();
    private String mGroup = "All";
    private String mQuery = "";
    private LinearLayout mGrid, mChips;
    private TextView mCount;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle b) {
        Context c = requireContext();
        mItems.clear();
        mItems.add(new Item(R.drawable.ic_tile_settings, "Launcher Settings", "Language, notifications and general options", "CORE", "Launcher",
                () -> open(LauncherPreferenceFragment.class)));
        mItems.add(new Item(R.drawable.ic_tile_theme, "Customisation", "Themes, colours and backgrounds", "STYLE", "Customise",
                () -> open(ThemesFragment.class)));
        mItems.add(new Item(R.drawable.ic_px_image, "Video & Graphics", "Renderer, resolution and frame rate", "GPU", "Graphics",
                () -> open(LauncherPreferenceVideoFragment.class)));
        mItems.add(new Item(R.drawable.ic_px_gamepad, "Controls", "Touch overlay, gamepad and gyroscope", "INPUT", "Controls",
                () -> open(LauncherPreferenceControlFragment.class)));
        mItems.add(new Item(R.drawable.ic_px_mouse, "Cursor", "Virtual mouse style and colour", "MOUSE", "Controls",
                () -> open(CursorFragment.class)));
        mItems.add(new Item(R.drawable.ic_px_java, "Java Runtime", "Memory, JRE and Java options", "JVM", "Java",
                () -> open(LauncherPreferenceJavaFragment.class)));
        mItems.add(new Item(R.drawable.ic_px_experiment, "Experimental", "Features that are still being tested", "LAB", "Experimental",
                () -> open(LauncherPreferenceExperimentalFragment.class)));
        mItems.add(new Item(R.drawable.ic_px_alt_sliders, "Miscellaneous", "Library checks, drivers and extras", "EXTRA", "Misc",
                () -> open(LauncherPreferenceMiscellaneousFragment.class)));
        mItems.add(new Item(R.drawable.ic_social_media, "Community", "Join the Venom Discord server", "DISCORD", "Misc",
                () -> Tools.openURL(requireActivity(), getString(R.string.social_media_invite))));

        ScrollView sv = new ScrollView(c);
        sv.setFillViewport(true);
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        int p = VenomUi.dp(c, 16);
        root.setPadding(p, p, p, p);
        sv.addView(root);

        int primary = getResources().getColor(R.color.primary_text);
        int secondary = getResources().getColor(R.color.secondary_text);

        LinearLayout head = new LinearLayout(c);
        head.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout titles = new LinearLayout(c);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.addView(VenomUi.text(c, "Settings Hub", 24, primary, true));
        titles.addView(VenomUi.text(c, "Everything that shapes your launcher", 12, secondary, false));
        head.addView(titles, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        mCount = VenomUi.text(c, "", 11, getResources().getColor(R.color.accent_light), true);
        mCount.setBackgroundResource(R.drawable.bg_tile);
        mCount.setPadding(VenomUi.dp(c, 12), VenomUi.dp(c, 6), VenomUi.dp(c, 12), VenomUi.dp(c, 6));
        head.addView(mCount);
        root.addView(head);

        EditText search = new EditText(c);
        search.setHint("Search every setting");
        search.setHintTextColor(secondary);
        search.setTextColor(primary);
        search.setTextSize(14);
        search.setSingleLine(true);
        GradientDrawable sbg = new GradientDrawable();
        sbg.setCornerRadius(VenomUi.dp(c, 24));
        sbg.setColor(0x22FFFFFF);
        sbg.setStroke(VenomUi.dp(c, 1), 0x33FFFFFF);
        search.setBackground(sbg);
        search.setPadding(VenomUi.dp(c, 18), VenomUi.dp(c, 10), VenomUi.dp(c, 18), VenomUi.dp(c, 10));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.topMargin = VenomUi.dp(c, 12);
        root.addView(search, slp);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b2, int c2) {}
            @Override public void onTextChanged(CharSequence s, int a, int b2, int c2) {}
            @Override public void afterTextChanged(Editable e) { mQuery = e.toString().trim().toLowerCase(); render(); }
        });

        HorizontalScrollView hs = new HorizontalScrollView(c);
        hs.setHorizontalScrollBarEnabled(false);
        mChips = new LinearLayout(c);
        hs.addView(mChips);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.topMargin = VenomUi.dp(c, 12);
        root.addView(hs, hlp);

        mGrid = new LinearLayout(c);
        mGrid.setOrientation(LinearLayout.VERTICAL);
        root.addView(mGrid);
        render();
        return sv;
    }

    private void open(Class<? extends Fragment> cls) {
        Tools.swapFragment(requireActivity(), cls, cls.getSimpleName(), null);
    }

    private void render() {
        if (!isAdded()) return;
        Context c = requireContext();
        int secondary = getResources().getColor(R.color.secondary_text);

        mChips.removeAllViews();
        for (String g : GROUPS) {
            boolean on = g.equals(mGroup);
            TextView t = VenomUi.text(c, g, 13, on ? 0xFFFFFFFF : secondary, true);
            t.setBackgroundResource(on ? R.drawable.bg_play_button : R.drawable.bg_tile);
            t.setPadding(VenomUi.dp(c, 16), VenomUi.dp(c, 8), VenomUi.dp(c, 16), VenomUi.dp(c, 8));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = VenomUi.dp(c, 8);
            mChips.addView(t, lp);
            t.setOnClickListener(v -> { mGroup = g; render(); });
        }

        mGrid.removeAllViews();
        int cols = Math.max(1, Math.min(3, (int) (getResources().getDisplayMetrics().widthPixels / getResources().getDisplayMetrics().density / 300f)));
        LinearLayout row = null;
        int n = 0;
        for (Item it : mItems) {
            if (!mGroup.equals("All") && !it.group.equals(mGroup)) continue;
            if (!mQuery.isEmpty() && !(it.title + " " + it.desc + " " + it.group).toLowerCase().contains(mQuery)) continue;
            if (n % cols == 0) {
                row = new LinearLayout(c);
                row.setPadding(0, VenomUi.dp(c, 12), 0, 0);
                mGrid.addView(row);
            }
            row.addView(card(c, it), VenomUi.weight(c, n % cols == 0 ? 0 : 12));
            n++;
        }
        if (row != null) for (int i = n % cols; i != 0 && i < cols; i++) row.addView(new View(c), VenomUi.weight(c, 12));
        if (n == 0) {
            TextView none = VenomUi.text(c, "No settings match that search.", 13, secondary, false);
            none.setPadding(0, VenomUi.dp(c, 24), 0, 0);
            mGrid.addView(none);
        }
        mCount.setText(n + (n == 1 ? " SECTION" : " SECTIONS"));
    }

    private View card(Context c, Item it) {
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_glass_panel);
        int p = VenomUi.dp(c, 14);
        card.setPadding(p, p, p, p);
        card.setClickable(true);
        card.setFocusable(true);

        LinearLayout top = new LinearLayout(c);
        top.setGravity(Gravity.CENTER_VERTICAL);
        ImageView icon = new ImageView(c);
        icon.setImageResource(it.icon);
        icon.setColorFilter(0xFFC4B5FD);
        int ip = VenomUi.dp(c, 10);
        icon.setPadding(ip, ip, ip, ip);
        GradientDrawable ibg = new GradientDrawable();
        ibg.setCornerRadius(VenomUi.dp(c, 14));
        ibg.setColor(0x22FFFFFF);
        icon.setBackground(ibg);
        top.addView(icon, new LinearLayout.LayoutParams(VenomUi.dp(c, 52), VenomUi.dp(c, 52)));

        LinearLayout txt = new LinearLayout(c);
        txt.setOrientation(LinearLayout.VERTICAL);
        txt.setPadding(VenomUi.dp(c, 12), 0, 0, 0);
        txt.addView(VenomUi.text(c, it.title, 16, getResources().getColor(R.color.primary_text), true));
        TextView d = VenomUi.text(c, it.desc, 12, getResources().getColor(R.color.secondary_text), false);
        d.setPadding(0, VenomUi.dp(c, 2), 0, 0);
        txt.addView(d);
        top.addView(txt, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        card.addView(top);

        LinearLayout bottom = new LinearLayout(c);
        bottom.setGravity(Gravity.CENTER_VERTICAL);
        TextView tag = VenomUi.text(c, it.tag, 10, getResources().getColor(R.color.accent_light), true);
        tag.setLetterSpacing(0.1f);
        tag.setBackgroundResource(R.drawable.bg_tile);
        tag.setPadding(VenomUi.dp(c, 10), VenomUi.dp(c, 4), VenomUi.dp(c, 10), VenomUi.dp(c, 4));
        bottom.addView(tag);
        View sp = new View(c);
        bottom.addView(sp, new LinearLayout.LayoutParams(0, 1, 1f));
        bottom.addView(VenomUi.text(c, "›", 20, getResources().getColor(R.color.secondary_text), true));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        blp.topMargin = VenomUi.dp(c, 10);
        card.addView(bottom, blp);

        git.artdeell.mojo.customui.Motion.pressable(card);
        card.setOnClickListener(v -> it.action.run());
        return card;
    }
}
