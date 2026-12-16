package dev.alexanavalniy.client.config;

import dev.alexanavalniy.client.module.Module;
import dev.alexanavalniy.client.module.ModuleManager;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class ConfigManager {
    private static final Path CONFIG_FILE = FabricLoader.getInstance()
            .getConfigDir().resolve("alexanavalniyclient.properties");

    private ConfigManager() {
    }

    public static void load(Minecraft client) {
        if (!Files.isRegularFile(CONFIG_FILE)) {
            return;
        }
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(CONFIG_FILE)) {
            properties.load(reader);
            for (Module module : ModuleManager.getModules()) {
                String enabledValue = properties.getProperty("module." + module.id());
                if (enabledValue != null) {
                    module.setEnabled(Boolean.parseBoolean(enabledValue), client);
                }

                String keybindValue = properties.getProperty("keybind." + module.id());
                if (keybindValue != null) {
                    try {
                        module.setKeybind(Integer.parseInt(keybindValue));
                    } catch (NumberFormatException ignored) {
                        System.err.println("[ALEXA NAVALNIY] Ignoring invalid keybind for " + module.id());
                    }
                }
            }
        } catch (Exception exception) {
            System.err.println("[ALEXA NAVALNIY] Config load failed: " + exception.getMessage());
        }
    }

    public static void save() {
        Properties properties = new Properties();
        for (Module module : ModuleManager.getModules()) {
            properties.setProperty("module." + module.id(), Boolean.toString(module.isEnabled()));
            properties.setProperty("keybind." + module.id(), Integer.toString(module.keybind()));
        }
        try {
            Files.createDirectories(CONFIG_FILE.getParent());
            try (Writer writer = Files.newBufferedWriter(CONFIG_FILE)) {
                properties.store(writer, "ALEXA NAVALNIY CLIENT module configuration and keybinds");
            }
        } catch (Exception exception) {
            System.err.println("[ALEXA NAVALNIY] Config save failed: " + exception.getMessage());
        }
    }
}
