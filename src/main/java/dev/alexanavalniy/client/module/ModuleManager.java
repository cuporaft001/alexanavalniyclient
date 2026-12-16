package dev.alexanavalniy.client.module;

import com.mojang.blaze3d.platform.InputConstants;
import dev.alexanavalniy.client.config.ConfigManager;
import dev.alexanavalniy.client.modules.DefaultModules;
import dev.alexanavalniy.client.modules.ExtendedModules;
import dev.alexanavalniy.client.modules.InventoryModules;
import dev.alexanavalniy.client.modules.GameplayModules;
import dev.alexanavalniy.client.modules.MovementModules;
import dev.alexanavalniy.client.modules.PerformanceModules;
import dev.alexanavalniy.client.modules.WorldUtilityModules;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class ModuleManager {
    private static final List<Module> MODULES = new ArrayList<>();
    private static List<Module> enabledModules = List.of();
    private static List<HudModule> enabledHudModules = List.of();

    private ModuleManager() {
    }

    public static void registerDefaults() {
        MODULES.clear();
        MODULES.addAll(DefaultModules.create());
        MODULES.addAll(PerformanceModules.create());
        MODULES.addAll(GameplayModules.create());
        MODULES.addAll(ExtendedModules.create());
        MODULES.addAll(InventoryModules.create());
        MODULES.addAll(WorldUtilityModules.create());
        MODULES.addAll(MovementModules.create());
        refreshCaches();
    }

    public static List<Module> getModules() {
        return List.copyOf(MODULES);
    }

    public static List<Module> getEnabledModules() {
        return enabledModules;
    }

    public static List<HudModule> getEnabledHudModules() {
        return enabledHudModules;
    }

    public static List<Module> getModules(Category category) {
        return MODULES.stream().filter(module -> module.category() == category).toList();
    }

    public static Optional<Module> getById(String id) {
        return MODULES.stream().filter(module -> module.id().equals(id)).findFirst();
    }

    public static void refreshCaches() {
        enabledModules = MODULES.stream()
                .filter(Module::isEnabled)
                .filter(Module::showInActiveList)
                .sorted(Comparator.comparing(Module::name, String.CASE_INSENSITIVE_ORDER))
                .toList();
        enabledHudModules = enabledModules.stream()
                .filter(HudModule.class::isInstance)
                .map(HudModule.class::cast)
                .toList();
    }

    public static void shutdown(Minecraft client) {
        for (Module module : MODULES) {
            if (module.isEnabled()) {
                module.setEnabled(false, client);
            }
        }
    }

    public static void tick(Minecraft client) {
        boolean canReadKeybinds = client.screen == null;
        for (Module module : MODULES) {
            boolean keyDown = canReadKeybinds
                    && module.keybind() != Module.UNBOUND
                    && InputConstants.isKeyDown(client.getWindow(), module.keybind());

            if (module.updateKeybindState(keyDown)) {
                module.toggle(client);
                ConfigManager.save();
            }

            if (module.isEnabled() && module.shouldRunTick()) {
                module.onClientTick(client);
            }
        }
    }
}
