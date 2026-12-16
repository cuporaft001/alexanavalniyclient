package dev.alexanavalniy.client.module;

import dev.alexanavalniy.client.modules.DefaultModules;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class ModuleManager {
    private static final List<Module> MODULES = new ArrayList<>();

    private ModuleManager() {
    }

    public static void registerDefaults() {
        MODULES.clear();
        MODULES.addAll(DefaultModules.create());
    }

    public static List<Module> getModules() {
        return List.copyOf(MODULES);
    }

    public static List<Module> getEnabledModules() {
        return MODULES.stream()
                .filter(Module::isEnabled)
                .sorted(Comparator.comparing(Module::name, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    public static List<Module> getModules(Category category) {
        return MODULES.stream().filter(module -> module.category() == category).toList();
    }

    public static Optional<Module> getById(String id) {
        return MODULES.stream().filter(module -> module.id().equals(id)).findFirst();
    }

    public static void shutdown(Minecraft client) {
        for (Module module : MODULES) {
            if (module.isEnabled()) {
                module.setEnabled(false, client);
            }
        }
    }

    public static void tick(Minecraft client) {
        for (Module module : MODULES) {
            if (module.isEnabled()) {
                module.onClientTick(client);
            }
        }
    }
}
