package net.kdt.pojavlaunch.fragments;

import android.content.pm.PackageInfo;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import net.kdt.pojavlaunch.R;
import net.kdt.pojavlaunch.Tools;

public class AboutFragment extends Fragment {
    public static final String TAG = "AboutFragment";

    public AboutFragment() {
        super(R.layout.fragment_about);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        String version = "1.0";
        try {
            PackageInfo info = requireContext().getPackageManager().getPackageInfo(requireContext().getPackageName(), 0);
            if (info.versionName != null) version = info.versionName;
        } catch (Exception ignored) {
        }
        ((TextView) view.findViewById(R.id.about_version)).setText("v" + version);
        view.findViewById(R.id.about_github).setOnClickListener(v ->
                Tools.openURL(requireActivity(), "https://github.com/verom-silk/PojavLauncher"));
        view.findViewById(R.id.about_upstream).setOnClickListener(v ->
                Tools.openURL(requireActivity(), "https://github.com/PojavLauncherTeam/PojavLauncher"));
    }
}
