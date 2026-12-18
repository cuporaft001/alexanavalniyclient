package dev.alexanavalniy.client.config;

import dev.alexanavalniy.client.module.Module;
import dev.alexanavalniy.client.module.ModuleManager;
import dev.alexanavalniy.client.module.ModuleSetting;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

/**
 * Built-in game-mode presets plus portable user profiles.
 *
 * Profiles only toggle client-side features that exist in this build. They do
 * not attempt to automate attacks, spoof packets or bypass server protections.
 */
public final class ProfileManager {
    public record Profile(String id, String title, String description, Set<String> modules) { }

    private static final Path PROFILE_DIR = FabricLoader.getInstance().getConfigDir()
            .resolve("alexanavalniyclient").resolve("profiles");
    private static final List<Profile> BUILT_INS = List.of(
            new Profile("bedwars", "BedWars", "Inventory, resources, timers and compact PvP HUD.",
                    Set.of("coordinates", "fps", "watermark", "active-modules", "attack-cooldown",
                            "target-info", "target-vitals", "auto-tool", "auto-eat", "auto-armor",
                            "auto-replenish", "totem-counter", "armor-status", "item-durability",
                            "food-status", "low-health-alert", "combat-items", "placement-assistant",
                            "keystrokes", "clock")),
            new Profile("skywars", "SkyWars", "Loot, equipment, movement and target information.",
                    Set.of("coordinates", "chunk-coordinates", "fps", "watermark", "active-modules",
                            "attack-cooldown", "target-info", "target-vitals", "auto-tool", "auto-armor",
                            "auto-replenish", "totem-counter", "armor-status", "item-durability",
                            "potion-effects", "food-status", "low-health-alert", "nearby-players",
                            "keystrokes")),
            new Profile("crystal-pvp", "Crystal PvP", "Combat status and crystal inventory helper.",
                    Set.of("coordinates", "fps", "watermark", "active-modules", "attack-cooldown",
                            "target-info", "target-vitals", "crystal-pvp-helper", "combat-items",
                            "auto-totem", "totem-counter", "armor-status", "item-durability",
                            "low-health-alert", "nearby-players", "keystrokes")),
            new Profile("sword-pvp", "Sword PvP", "Weapon, armor, cooldown and opponent status.",
                    Set.of("coordinates", "fps", "watermark", "active-modules", "attack-cooldown",
                            "target-info", "target-vitals", "auto-weapon", "auto-armor",
                            "auto-totem", "armor-status", "item-durability", "potion-effects",
                            "low-health-alert", "nearby-players", "keystrokes")),
            new Profile("anarchy", "Anarchy", "Navigation, local storage discovery and world data.",
                    Set.of("coordinates", "direction", "chunk-coordinates", "world-info", "waypoint",
                            "storage-finder", "storage-cluster-finder", "ore-surveyor", "entity-finder",
                            "player-radar", "safe-hole-finder", "tunnel-finder", "light-level",
                            "fps", "watermark", "active-modules")),
            new Profile("survival", "Survival", "Resource awareness, farming, equipment and QoL.",
                    Set.of("coordinates", "direction", "world-info", "chunk-coordinates", "crop-surveyor",
                            "storage-finder", "ore-surveyor", "auto-tool", "auto-eat", "auto-armor",
                            "auto-replenish", "armor-status", "armor-warning", "item-durability",
                            "food-status", "potion-effects", "totem-counter", "waypoint",
                            "light-level", "fps", "watermark")),
            new Profile("build", "Creative / Build", "Construction helpers and placement information.",
                    Set.of("coordinates", "chunk-coordinates", "placement-assistant", "block-inspector",
                            "light-level", "waypoint", "fps", "watermark", "keystrokes"))
    );

    private static String activeProfile = "custom";

    private ProfileManager() { }

    public static List<Profile> builtIns() { return BUILT_INS; }
    public static String activeProfile() { return activeProfile; }

    public static void applyBuiltIn(String id, Minecraft client) {
        Profile profile = BUILT_INS.stream().filter(p -> p.id().equals(id)).findFirst().orElse(null);
        if (profile == null) return;
        for (Module module : ModuleManager.getModules()) {
            module.setEnabled(profile.modules().contains(module.id()), client);
        }
        activeProfile = profile.id();
        ModuleManager.refreshCaches();
        ConfigManager.save();
    }

    /** Save the current module states and all typed settings as a portable profile. */
    public static boolean exportProfile(String name) {
        String safeName = sanitize(name);
        if (safeName.isBlank()) return false;
        Properties properties = new Properties();
        properties.setProperty("profile.name", safeName);
        properties.setProperty("profile.version", "1");
        for (Module module : ModuleManager.getModules()) {
            properties.setProperty("module." + module.id(), Boolean.toString(module.isEnabled()));
            for (ModuleSetting setting : module.settings()) {
                properties.setProperty("setting." + module.id() + "." + setting.id(), setting.serialize());
            }
        }
        try {
            Files.createDirectories(PROFILE_DIR);
            try (Writer writer = Files.newBufferedWriter(PROFILE_DIR.resolve(safeName + ".properties"))) {
                properties.store(writer, "ALEXA NAVALNIY CLIENT profile");
            }
            return true;
        } catch (Exception exception) {
            System.err.println("[ALEXA NAVALNIY] Profile export failed: " + exception.getMessage());
            return false;
        }
    }

    /** Import a previously exported profile. Unknown module/setting IDs are ignored. */
    public static boolean importProfile(String name, Minecraft client) {
        String safeName = sanitize(name);
        if (safeName.isBlank()) return false;
        Path file = PROFILE_DIR.resolve(safeName + ".properties").normalize();
        if (!file.startsWith(PROFILE_DIR) || !Files.isRegularFile(file)) return false;
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(file)) {
            properties.load(reader);
            for (Module module : ModuleManager.getModules()) {
                String enabled = properties.getProperty("module." + module.id());
                if (enabled != null) module.setEnabled(Boolean.parseBoolean(enabled), client);
                for (ModuleSetting setting : module.settings()) {
                    String value = properties.getProperty("setting." + module.id() + "." + setting.id());
                    if (value != null) setting.deserialize(value);
                }
            }
            activeProfile = safeName;
            ModuleManager.refreshCaches();
            ConfigManager.save();
            return true;
        } catch (Exception exception) {
            System.err.println("[ALEXA NAVALNIY] Profile import failed: " + exception.getMessage());
            return false;
        }
    }

    public static List<String> exportedProfiles() {
        if (!Files.isDirectory(PROFILE_DIR)) return List.of();
        try (var files = Files.list(PROFILE_DIR)) {
            return files.filter(Files::isRegularFile)
                    .map(path -> path.getFileName().toString())
                    .filter(name -> name.endsWith(".properties"))
                    .map(name -> name.substring(0, name.length() - ".properties".length()))
                    .sorted(String.CASE_INSENSITIVE_ORDER).toList();
        } catch (Exception ignored) {
            return List.of();
        }
    }

    public static void markCustom() { activeProfile = "custom"; }

    private static String sanitize(String name) {
        if (name == null) return "";
        String value = name.trim().toLowerCase(java.util.Locale.ROOT)
                .replaceAll("[^a-z0-9_-]", "-")
                .replaceAll("-{2,}", "-");
        return value.length() > 32 ? value.substring(0, 32) : value;
    }
}
