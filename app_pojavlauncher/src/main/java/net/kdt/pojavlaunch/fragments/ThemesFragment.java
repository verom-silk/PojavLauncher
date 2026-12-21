package net.kdt.pojavlaunch.fragments;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import net.kdt.pojavlaunch.R;
import net.kdt.pojavlaunch.customui.ThemeManager;

/** Theme picker: tapping a card applies the theme to the whole launcher. */
public class ThemesFragment extends Fragment {
    public static final String TAG = "ThemesFragment";

    public ThemesFragment() {
        super(R.layout.fragment_themes);
    }

    private int dp(float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        LinearLayout container = view.findViewById(R.id.themes_container);
        final int selected = ThemeManager.getIndex(requireContext());
        for (int i = 0; i < ThemeManager.THEMES.length; i++) {
            final int index = i;
            ThemeManager.Theme t = ThemeManager.THEMES[i];

            FrameLayout card = new FrameLayout(requireContext());
            GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{t.colorA, t.colorB});
            bg.setCornerRadius(dp(16));
            if (i == selected) bg.setStroke(dp(3), Color.WHITE);
            card.setBackground(bg);
            card.setClickable(true);
            card.setFocusable(true);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, dp(72));
            lp.bottomMargin = dp(12);
            card.setLayoutParams(lp);

            TextView name = new TextView(requireContext());
            name.setText(t.name);
            name.setTextColor(Color.WHITE);
            name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
            name.setTypeface(name.getTypeface(), android.graphics.Typeface.BOLD);
            FrameLayout.LayoutParams nlp = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.CENTER_VERTICAL | Gravity.START);
            nlp.leftMargin = dp(20);
            card.addView(name, nlp);

            if (i == selected) {
                TextView check = new TextView(requireContext());
                check.setText("Selected");
                check.setTextColor(Color.WHITE);
                check.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                        Gravity.CENTER_VERTICAL | Gravity.END);
                clp.rightMargin = dp(20);
                card.addView(check, clp);
            }

            card.setOnClickListener(v -> {
                if (index == ThemeManager.getIndex(requireContext())) return;
                ThemeManager.setIndex(requireContext(), index);
                requireActivity().recreate();
            });
            container.addView(card);
        }
    }
}
