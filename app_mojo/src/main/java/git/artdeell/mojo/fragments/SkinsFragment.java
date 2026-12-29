package git.artdeell.mojo.fragments;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import git.artdeell.mojo.MojoApplication;
import git.artdeell.mojo.R;
import git.artdeell.mojo.customui.Motion;
import git.artdeell.mojo.authenticator.accounts.Account;
import git.artdeell.mojo.venom.ModrinthUtil;
import git.artdeell.mojo.venom.SkinRender;
import git.artdeell.mojo.venom.VenomUi;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Arrays;

/** Skin library: import PNGs, copy any player's skin, preview offline, upload to a Microsoft account. */
public class SkinsFragment extends Fragment {
    public static final String TAG = "SkinsFragment";

    private LinearLayout mList;
    private ImageView mCurrentBody;
    private TextView mCurrentName;

    private final ActivityResultLauncher<String> mPicker =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::onPicked);

    public SkinsFragment() { super(); }

    private File libDir() {
        File d = new File(requireContext().getFilesDir(), "skins");
        if (!d.exists()) d.mkdirs();
        return d;
    }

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

        root.addView(VenomUi.text(c, "Skins", 24, getResources().getColor(R.color.primary_text), true));

        LinearLayout me = VenomUi.card(c);
        me.setOrientation(LinearLayout.HORIZONTAL);
        me.setGravity(Gravity.CENTER_VERTICAL);
        mCurrentBody = new ImageView(c);
        mCurrentBody.setLayoutParams(new LinearLayout.LayoutParams(VenomUi.dp(c, 72), VenomUi.dp(c, 120)));
        mCurrentBody.setScaleType(ImageView.ScaleType.FIT_CENTER);
        me.addView(mCurrentBody);
        LinearLayout meText = new LinearLayout(c);
        meText.setOrientation(LinearLayout.VERTICAL);
        meText.setPadding(VenomUi.dp(c, 14), 0, 0, 0);
        mCurrentName = VenomUi.text(c, "", 18, getResources().getColor(R.color.primary_text), true);
        meText.addView(mCurrentName);
        meText.addView(VenomUi.text(c, "Your current skin", 12, getResources().getColor(R.color.accent_light), false));
        me.addView(meText);
        root.addView(me);

        LinearLayout row = new LinearLayout(c);
        row.setPadding(0, VenomUi.dp(c, 12), 0, 0);
        Button imp = VenomUi.button(c, "Import PNG", true);
        Button copy = VenomUi.button(c, "Copy player's skin", false);
        row.addView(imp, VenomUi.weight(c, 0));
        row.addView(copy, VenomUi.weight(c, 8));
        root.addView(row);
        imp.setOnClickListener(v -> mPicker.launch("image/png"));
        copy.setOnClickListener(v -> askPlayer());

        root.addView(VenomUi.spacer(c, 10));
        root.addView(VenomUi.text(c, "My skin library", 16, getResources().getColor(R.color.primary_text), true));
        mList = new LinearLayout(c);
        mList.setOrientation(LinearLayout.VERTICAL);
        root.addView(mList);
        return sv;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadCurrent();
        refresh();
    }

    private void loadCurrent() {
        Account acc = null;
        try { acc = git.artdeell.mojo.venom.VenomUi.currentAccount(); } catch (Exception ignored) { }
        final String name = acc == null || acc.username == null ? "Steve" : acc.username;
        mCurrentName.setText(name);
        MojoApplication.sExecutorService.execute(() -> {
            File off = new File(requireContext().getFilesDir(), "offline_skin_" + name + ".png");
            Bitmap local = off.exists() ? BitmapFactory.decodeFile(off.getAbsolutePath()) : null;
            Bitmap bm = SkinRender.isValid(local) ? SkinRender.front(local, 8)
                    : ModrinthUtil.getBitmap("https://mc-heads.net/body/" + name + "/200");
            if (bm != null && getActivity() != null) getActivity().runOnUiThread(() -> mCurrentBody.setImageBitmap(bm));
        });
    }

    private void refresh() {
        Context c = requireContext();
        mList.removeAllViews();
        File[] files = libDir().listFiles((d, n) -> n.endsWith(".png"));
        if (files == null || files.length == 0) {
            TextView t = VenomUi.text(c, "Empty. Import a PNG or copy a player's skin to start your library.",
                    14, getResources().getColor(R.color.secondary_text), false);
            t.setPadding(0, VenomUi.dp(c, 10), 0, 0);
            mList.addView(t);
            return;
        }
        Arrays.sort(files, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
        for (File f : files) mList.addView(skinCard(f));
        View[] first = new View[Math.min(5, mList.getChildCount())];
        for (int i = 0; i < first.length; i++) first[i] = mList.getChildAt(i);
        Motion.entrance(first);
    }

    private View skinCard(File f) {
        Context c = requireContext();
        LinearLayout card = VenomUi.card(c);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        ImageView iv = new ImageView(c);
        iv.setLayoutParams(new LinearLayout.LayoutParams(VenomUi.dp(c, 56), VenomUi.dp(c, 112)));
        Bitmap skin = BitmapFactory.decodeFile(f.getAbsolutePath());
        if (SkinRender.isValid(skin)) iv.setImageBitmap(SkinRender.front(skin, 8));
        card.addView(iv);

        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(VenomUi.dp(c, 14), 0, 0, 0);
        col.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        String n = f.getName().substring(0, f.getName().length() - 4);
        col.addView(VenomUi.text(c, n, 16, getResources().getColor(R.color.primary_text), true));
        LinearLayout btns = new LinearLayout(c);
        btns.setPadding(0, VenomUi.dp(c, 8), 0, 0);
        Button apply = VenomUi.button(c, "Apply", true);
        Button del = VenomUi.button(c, "Delete", false);
        btns.addView(apply, VenomUi.weight(c, 0));
        btns.addView(del, VenomUi.weight(c, 8));
        col.addView(btns);
        card.addView(col);

        apply.setOnClickListener(v -> askApply(f));
        del.setOnClickListener(v -> { f.delete(); refresh(); });
        return card;
    }

    // ------------------------------------------------------------------ add skins

    private void onPicked(@Nullable Uri uri) {
        if (uri == null) return;
        try (InputStream in = requireContext().getContentResolver().openInputStream(uri)) {
            Bitmap bm = BitmapFactory.decodeStream(in);
            saveSkin(bm, "skin-" + (System.currentTimeMillis() / 1000 % 100000));
        } catch (Exception e) {
            Toast.makeText(requireContext(), "Could not read that image", Toast.LENGTH_LONG).show();
        }
    }

    private void saveSkin(Bitmap bm, String name) throws Exception {
        if (!SkinRender.isValid(bm)) {
            Toast.makeText(requireContext(), "A skin must be a 64x64 or 64x32 PNG", Toast.LENGTH_LONG).show();
            return;
        }
        File out = new File(libDir(), name.replaceAll("[^A-Za-z0-9_-]", "_") + ".png");
        try (FileOutputStream fo = new FileOutputStream(out)) {
            bm.compress(Bitmap.CompressFormat.PNG, 100, fo);
        }
        Toast.makeText(requireContext(), "Added to library", Toast.LENGTH_SHORT).show();
        refresh();
    }

    private void askPlayer() {
        Context c = requireContext();
        EditText et = new EditText(c);
        et.setHint("Minecraft username");
        et.setSingleLine(true);
        new AlertDialog.Builder(c).setTitle("Copy a player's skin").setView(et)
                .setPositiveButton("Copy", (d, w) -> {
                    String user = et.getText().toString().trim();
                    if (!user.matches("[A-Za-z0-9_]{1,16}")) {
                        Toast.makeText(c, "Invalid username", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    MojoApplication.sExecutorService.execute(() -> {
                        Bitmap bm = ModrinthUtil.getBitmap("https://mc-heads.net/skin/" + user);
                        if (getActivity() == null) return;
                        getActivity().runOnUiThread(() -> {
                            try {
                                if (bm == null) Toast.makeText(c, "Could not find that player", Toast.LENGTH_LONG).show();
                                else saveSkin(bm, user);
                            } catch (Exception e) {
                                Toast.makeText(c, "Could not save skin", Toast.LENGTH_LONG).show();
                            }
                        });
                    });
                })
                .setNegativeButton("Cancel", null).show();
    }

    // ------------------------------------------------------------------ apply (upload)

    private void askApply(File f) {
        Context c = requireContext();
        Account acc = null;
        try { acc = git.artdeell.mojo.venom.VenomUi.currentAccount(); } catch (Exception ignored) { }
        if (acc == null || acc.isLocal()) {
            final String user = acc == null || acc.username == null ? "Steve" : acc.username;
            new AlertDialog.Builder(c).setTitle("Use skin offline")
                    .setMessage("This account is offline, so Minecraft's servers can't store a skin. "
                            + "Venom can still use it: the skin shows on your Home card, and it is saved for the "
                            + "CustomSkinLoader mod, which shows it in game (Fabric, Forge or NeoForge). "
                            + "Install that mod once from the Mods tab.")
                    .setPositiveButton("Use this skin", (d, w) -> useOffline(f, user))
                    .setNeutralButton("Get the mod", (d, w) -> startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,
                            Uri.parse("https://modrinth.com/mod/customskinloader"))))
                    .setNegativeButton("Cancel", null).show();
            return;
        }
        final Account account = acc;
        String[] opts = {"Classic (Steve arms)", "Slim (Alex arms)"};
        new AlertDialog.Builder(c).setTitle("Apply to " + acc.username)
                .setItems(opts, (d, which) -> upload(account, f, which == 1 ? "slim" : "classic"))
                .setNegativeButton("Cancel", null).show();
    }

    private void useOffline(File f, String user) {
        try {
            String safe = user.replaceAll("[^A-Za-z0-9_]", "_");
            copyFile(f, new File(requireContext().getFilesDir(), "offline_skin_" + user + ".png"));
            git.artdeell.mojo.instances.Instance inst = git.artdeell.mojo.instances.Instances.loadSelectedInstance();
            if (inst != null) {
                File dir = new File(inst.getGameDirectory(), "CustomSkinLoader/LocalSkin/skins");
                dir.mkdirs();
                copyFile(f, new File(dir, safe + ".png"));
            }
            git.artdeell.mojo.venom.SkinMod.addToLibrary(requireContext(), f);
            Toast.makeText(requireContext(), "Skin saved for " + user, Toast.LENGTH_LONG).show();
            git.artdeell.mojo.venom.SkinMod.offerInstall(requireActivity());
            loadCurrent();
        } catch (Exception e) {
            Toast.makeText(requireContext(), "Could not save skin: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private static void copyFile(File src, File dst) throws Exception {
        try (InputStream in = new java.io.FileInputStream(src); FileOutputStream out = new FileOutputStream(dst)) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        }
    }

    private void upload(Account acc, File f, String variant) {
        Context c = requireContext();
        Toast.makeText(c, "Uploading skin...", Toast.LENGTH_SHORT).show();
        MojoApplication.sExecutorService.execute(() -> {
            String result;
            try {
                String boundary = "----venom" + System.currentTimeMillis();
                HttpURLConnection con = (HttpURLConnection) new URL("https://api.minecraftservices.com/minecraft/profile/skins").openConnection();
                con.setRequestMethod("POST");
                con.setDoOutput(true);
                con.setConnectTimeout(15000);
                con.setReadTimeout(30000);
                con.setRequestProperty("Authorization", "Bearer " + acc.accessToken);
                con.setRequestProperty("User-Agent", ModrinthUtil.UA);
                con.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);
                ByteArrayOutputStream body = new ByteArrayOutputStream();
                String nl = "\r\n";
                body.write(("--" + boundary + nl + "Content-Disposition: form-data; name=\"variant\"" + nl + nl + variant + nl).getBytes("UTF-8"));
                body.write(("--" + boundary + nl + "Content-Disposition: form-data; name=\"file\"; filename=\"skin.png\"" + nl
                        + "Content-Type: image/png" + nl + nl).getBytes("UTF-8"));
                try (InputStream in = new java.io.FileInputStream(f)) {
                    byte[] buf = new byte[8192];
                    int n;
                    while ((n = in.read(buf)) > 0) body.write(buf, 0, n);
                }
                body.write((nl + "--" + boundary + "--" + nl).getBytes("UTF-8"));
                try (OutputStream os = con.getOutputStream()) { os.write(body.toByteArray()); }
                int code = con.getResponseCode();
                if (code == 200) result = "Skin applied! It shows in-game after you restart Minecraft.";
                else if (code == 401) result = "Your login expired. Re-select your account on the top bar (log in again) and retry.";
                else result = "Upload failed (HTTP " + code + ").";
                con.disconnect();
            } catch (Exception e) {
                result = "Upload failed: " + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
            }
            final String msg = result;
            if (getActivity() != null) getActivity().runOnUiThread(() -> {
                Toast.makeText(c, msg, Toast.LENGTH_LONG).show();
                loadCurrent();
            });
        });
    }
}
