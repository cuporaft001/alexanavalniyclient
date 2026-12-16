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
                String value = properties.getProperty("module." + module.id());
                if (value != null) {
                    module.setEnabled(Boolean.parseBoolean(value), client);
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
        }
        try {
            Files.createDirectories(CONFIG_FILE.getParent());
            try (Writer writer = Files.newBufferedWriter(CONFIG_FILE)) {
                properties.store(writer, "ALEXA NAVALNIY CLIENT module configuration");
            }
        } catch (Exception exception) {
            System.err.println("[ALEXA NAVALNIY] Config save failed: " + exception.getMessage());
        }
    }
}
