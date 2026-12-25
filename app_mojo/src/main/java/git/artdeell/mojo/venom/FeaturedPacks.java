package git.artdeell.mojo.venom;

/** Ready-made packs shipped with Venom Launcher. Mods are resolved from Modrinth for whatever version the player picks. */
public final class FeaturedPacks {
    private FeaturedPacks() {}

    public static final class Def {
        public final String name, tagline, desc;
        public final String[][] fabric, forge; // {slug, title}
        Def(String name, String tagline, String desc, String[][] fabric, String[][] forge) {
            this.name = name; this.tagline = tagline; this.desc = desc; this.fabric = fabric; this.forge = forge;
        }
        public String[][] mods(String loader) { return "forge".equals(loader) ? forge : fabric; }
    }

    private static String[] m(String slug, String title) { return new String[]{slug, title}; }

    public static final Def[] ALL = {
            new Def("Venom Lite", "Best FPS on the weakest phones",
                    "Only the six mods that matter most for FPS and RAM. Smallest download, lowest memory use, vanilla look.",
                    new String[][]{m("sodium", "Sodium"), m("lithium", "Lithium"), m("ferrite-core", "FerriteCore"),
                            m("modernfix", "ModernFix"), m("immediatelyfast", "ImmediatelyFast"),
                            m("entityculling", "Entity Culling")},
                    new String[][]{m("embeddium", "Embeddium"), m("ferrite-core", "FerriteCore"),
                            m("modernfix", "ModernFix"), m("entityculling", "Entity Culling")}),
            new Def("Venom Client", "Custom menu + FPS",
                    "FancyMenu for a custom main menu (needs Fabric API, Konkrete and Melody, added for you) plus a light FPS set. "
                            + "Uses a little more RAM than Venom Lite.",
                    new String[][]{m("fabric-api", "Fabric API"), m("fancymenu", "FancyMenu"), m("konkrete", "Konkrete"),
                            m("melody", "Melody"), m("sodium", "Sodium"), m("lithium", "Lithium"),
                            m("ferrite-core", "FerriteCore"), m("immediatelyfast", "ImmediatelyFast"),
                            m("entityculling", "Entity Culling")},
                    new String[][]{m("fancymenu", "FancyMenu"), m("konkrete", "Konkrete"), m("melody", "Melody"),
                            m("embeddium", "Embeddium"), m("ferrite-core", "FerriteCore"),
                            m("entityculling", "Entity Culling")}),
            new Def("Venom FPS Boost", "Maximum FPS on any phone",
                    "Rendering, memory, entity and network optimisations. Vanilla gameplay, just much faster.",
                    new String[][]{m("sodium", "Sodium"), m("lithium", "Lithium"), m("ferrite-core", "FerriteCore"),
                            m("modernfix", "ModernFix"), m("immediatelyfast", "ImmediatelyFast"),
                            m("entityculling", "Entity Culling"), m("moreculling", "More Culling"),
                            m("krypton", "Krypton"), m("badoptimizations", "BadOptimizations"),
                            m("dynamic-fps", "Dynamic FPS"), m("sodium-extra", "Sodium Extra"),
                            m("enhanced-block-entities", "Enhanced Block Entities")},
                    new String[][]{m("embeddium", "Embeddium"), m("ferrite-core", "FerriteCore"),
                            m("modernfix", "ModernFix"), m("immediatelyfast", "ImmediatelyFast"),
                            m("entityculling", "Entity Culling"), m("moreculling", "More Culling"),
                            m("saturn", "Saturn"), m("dynamic-fps", "Dynamic FPS")}),
            new Def("Venom PvP + FPS", "Fast, clean and fair for PvP",
                    "All the FPS mods plus fair-play PvP comfort: zoom, mod menu, hunger preview, voice chat. "
                            + "No cheat mods, so it is fine on most servers (always check your server's rules).",
                    new String[][]{m("sodium", "Sodium"), m("lithium", "Lithium"), m("ferrite-core", "FerriteCore"),
                            m("immediatelyfast", "ImmediatelyFast"), m("entityculling", "Entity Culling"),
                            m("moreculling", "More Culling"), m("krypton", "Krypton"), m("dynamic-fps", "Dynamic FPS"),
                            m("sodium-extra", "Sodium Extra"), m("zoomify", "Zoomify"), m("modmenu", "Mod Menu"),
                            m("appleskin", "AppleSkin"), m("mouse-tweaks", "Mouse Tweaks"),
                            m("simple-voice-chat", "Simple Voice Chat"), m("no-chat-reports", "No Chat Reports"),
                            m("sound-controller", "Sound Controller")},
                    new String[][]{m("embeddium", "Embeddium"), m("ferrite-core", "FerriteCore"),
                            m("immediatelyfast", "ImmediatelyFast"), m("entityculling", "Entity Culling"),
                            m("moreculling", "More Culling"), m("appleskin", "AppleSkin"),
                            m("mouse-tweaks", "Mouse Tweaks"), m("simple-voice-chat", "Simple Voice Chat"),
                            m("no-chat-reports", "No Chat Reports")}),
            new Def("Venom Creator", "For YouTubers and streamers",
                    "Record and replay your gameplay, shoot cinematic camera paths, use shaders, and keep FPS high while recording.",
                    new String[][]{m("sodium", "Sodium"), m("lithium", "Lithium"), m("iris", "Iris Shaders"),
                            m("flashback", "Flashback"), m("replaymod", "Replay Mod"), m("freecam", "Freecam"),
                            m("zoomify", "Zoomify"), m("bobby", "Bobby"), m("immediatelyfast", "ImmediatelyFast"),
                            m("entityculling", "Entity Culling"), m("ferrite-core", "FerriteCore"),
                            m("modmenu", "Mod Menu"), m("sound-controller", "Sound Controller")},
                    new String[][]{m("embeddium", "Embeddium"), m("replaymod", "Replay Mod"), m("freecam", "Freecam"),
                            m("ferrite-core", "FerriteCore"), m("modernfix", "ModernFix"),
                            m("immediatelyfast", "ImmediatelyFast"), m("entityculling", "Entity Culling")}),
    };
}
