package venomlink;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.minecraft.client.gui.screens.Screen;

import java.util.ArrayList;
import java.util.List;

/** Mods loaded in this profile (Fabric API sub-modules and libraries are left out). */
public class ModsListScreen extends PagedScreen {
    public ModsListScreen(Screen parent) { super("Mods in this profile", parent); }

    @Override
    protected List<Row> rows() {
        List<Row> out = new ArrayList<>();
        for (ModContainer mc : FabricLoader.getInstance().getAllMods()) {
            ModMetadata md = mc.getMetadata();
            String id = md.getId();
            if (id.equals("java") || id.equals("minecraft") || id.equals("fabricloader") || id.startsWith("mixinextras")) continue;
            if (id.startsWith("fabric-") && !id.equals("fabric-api")) continue;
            if (id.startsWith("com_") || id.startsWith("org_") || id.contains("jsch")) continue;
            if (mc.getContainingMod().isPresent() && !id.equals("venomlink")) continue;
            out.add(new Row(md.getName(), "v" + md.getVersion().getFriendlyString() + "  (" + id + ")", null));
        }
        out.sort((a, b) -> a.title.compareToIgnoreCase(b.title));
        return out;
    }
}
