package git.artdeell.mojo.fragments;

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

import git.artdeell.mojo.R;
import git.artdeell.mojo.customui.ThemeManager;

/** Theme picker: tapping a card applies the theme to the whole launcher. */
public class ThemesFragment extends Fragment {
    public static final String TAG = "ThemesFragment";

    public ThemesFragment() {
        super(R.layout.fragment_themes);
    }

    private final androidx.activity.result.ActivityResultLauncher<String> mPick =
            registerForActivityResult(new androidx.activity.result.contract.ActivityResultContracts.GetContent(), uri -> {
                if (uri == null || !isAdded()) return;
                try (java.io.InputStream in = requireContext().getContentResolver().openInputStream(uri)) {
                    android.graphics.BitmapFactory.Options o = new android.graphics.BitmapFactory.Options();
                    o.inSampleSize = 1;
                    byte[] raw = org.apache.commons.io.IOUtils.toByteArray(in);
                    android.graphics.BitmapFactory.Options b = new android.graphics.BitmapFactory.Options();
                    b.inJustDecodeBounds = true;
                    android.graphics.BitmapFactory.decodeByteArray(raw, 0, raw.length, b);
                    while (b.outWidth / (o.inSampleSize * 2) >= 2000) o.inSampleSize *= 2;
                    android.graphics.Bitmap bmp = android.graphics.BitmapFactory.decodeByteArray(raw, 0, raw.length, o);
                    if (bmp == null) throw new java.io.IOException("Not an image");
                    ThemeManager.saveCustomImage(requireContext(), bmp);
                    requireActivity().recreate();
                } catch (Exception e) {
                    android.widget.Toast.makeText(requireContext(), "Could not use that picture: " + e.getMessage(), android.widget.Toast.LENGTH_LONG).show();
                }
            });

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

            if (index == ThemeManager.CUSTOM_INDEX) {
                TextView hint = new TextView(requireContext());
                hint.setText(ThemeManager.isCustom(requireContext()) ? "Tap to change your picture" : "Pick a picture from your gallery");
                hint.setTextColor(0xCCFFFFFF);
                hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
                FrameLayout.LayoutParams hlp = new FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                        Gravity.BOTTOM | Gravity.START);
                hlp.leftMargin = dp(20);
                hlp.bottomMargin = dp(8);
                card.addView(hint, hlp);
                card.setOnClickListener(v -> mPick.launch("image/*"));
                container.addView(card);
                continue;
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
