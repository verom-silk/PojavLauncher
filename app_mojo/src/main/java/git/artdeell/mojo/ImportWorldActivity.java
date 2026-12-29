package git.artdeell.mojo;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;

/** Receives a world .zip opened or shared from another app (WhatsApp, Files...) and hands it to the launcher's Worlds screen. */
public class ImportWorldActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Intent in = getIntent();
        Uri uri = in.getData();
        if (uri == null && in.hasExtra(Intent.EXTRA_STREAM)) uri = in.getParcelableExtra(Intent.EXTRA_STREAM);
        if (uri != null) {
            Intent go = new Intent(this, LauncherActivity.class);
            go.setAction("venom.IMPORT_WORLD");
            go.setData(uri);
            go.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(go);
        }
        finish();
    }
}
