package venomlink;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.Screen;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Skins you applied in the launcher; pick one to use it for your username (needs the CustomSkinLoader mod). */
public class SkinsListScreen extends PagedScreen {
    public SkinsListScreen(Screen parent) { super("Your skins", parent); }

    private File root() { return FabricLoader.getInstance().getGameDir().resolve("CustomSkinLoader/LocalSkin").toFile(); }

    @Override
    protected List<Row> rows() {
        List<Row> out = new ArrayList<>();
        if (!FabricLoader.getInstance().isModLoaded("customskinloader")) {
            out.add(new Row("CustomSkinLoader is not installed", "Install it from the launcher: Skins > Use offline", null));
            return out;
        }
        File[] files = new File(root(), "venom_library").listFiles((d, n) -> n.endsWith(".png"));
        if (files == null || files.length == 0) {
            out.add(new Row("No skins yet", "Apply a skin in the launcher (Skins or Skin Studio)", null));
            return out;
        }
        Arrays.sort(files, (a, b) -> Long.compare(b.lastModified(), a.lastModified()));
        for (File f : files) {
            out.add(new Row(f.getName().replace(".png", ""), "Tap to use this skin", () -> use(f)));
        }
        return out;
    }

    private void use(File f) {
        try {
            String safe = minecraft.getUser().getName().replaceAll("[^A-Za-z0-9_]", "_");
            File dir = new File(root(), "skins");
            dir.mkdirs();
            Files.copy(f.toPath(), new File(dir, safe + ".png").toPath(), StandardCopyOption.REPLACE_EXISTING);
            message = "Skin set. Rejoin the world to see it.";
        } catch (Exception e) {
            message = "Could not set skin: " + e.getMessage();
        }
    }
}
