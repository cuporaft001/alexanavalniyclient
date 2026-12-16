package dev.alexanavalniy.client.module;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public abstract class Module {
    public static final int UNBOUND = -1;

    private final String id;
    private final String name;
    private final String description;
    private final Category category;
    private final List<ModuleSetting> settings = new ArrayList<>();
    private boolean enabled;
    private int keybind = UNBOUND;
    private boolean keybindWasDown;
    private int tickCounter;

    protected Module(String id, String name, String description, Category category, boolean enabledByDefault) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.category = category;
        this.enabled = enabledByDefault;
        addSetting(ModuleSetting.integer("update-interval", "Update interval",
                "How often this module performs its client tick work.", 1, 1, 20, 1));
        addSetting(ModuleSetting.bool("show-in-active-list", "Show in active list",
                "Include this module in the enabled-modules HUD.", true));
        addSetting(ModuleSetting.bool("toggle-notification", "Toggle notification",
                "Show a small status message when this module is enabled or disabled.", false));
    }

    protected final void addSetting(ModuleSetting setting) {
        settings.add(setting);
    }

    public final List<ModuleSetting> settings() {
        return List.copyOf(settings);
    }

    public final ModuleSetting setting(String id) {
        return settings.stream().filter(setting -> setting.id().equals(id)).findFirst().orElse(null);
    }

    public final boolean showInActiveList() {
        ModuleSetting setting = setting("show-in-active-list");
        return setting == null || setting.booleanValue();
    }

    public final boolean shouldRunTick() {
        ModuleSetting interval = setting("update-interval");
        int every = interval == null ? 1 : Math.max(1, interval.intValue());
        tickCounter++;
        if (tickCounter < every) return false;
        tickCounter = 0;
        return true;
    }

    public final String id() { return id; }
    public final String name() { return name; }
    public final String description() { return description; }
    public final Category category() { return category; }
    public final boolean isEnabled() { return enabled; }
    public final int keybind() { return keybind; }

    public final void setKeybind(int keyCode) {
        keybind = keyCode < 0 ? UNBOUND : keyCode;
        keybindWasDown = false;
    }

    public final boolean updateKeybindState(boolean down) {
        boolean pressedNow = down && !keybindWasDown;
        keybindWasDown = down;
        return pressedNow;
    }

    public final void toggle(Minecraft client) {
        setEnabled(!enabled, client);
    }

    public final void setEnabled(boolean value, Minecraft client) {
        if (enabled == value) return;
        enabled = value;
        tickCounter = 0;
        if (enabled) onEnable(client);
        else onDisable(client);
        ModuleSetting notification = setting("toggle-notification");
        if (client != null && client.player != null && notification != null
                && notification.booleanValue()) {
            client.player.displayClientMessage(Component.literal(
                    name + (enabled ? " enabled" : " disabled")), true);
        }
        ModuleManager.refreshCaches();
    }

    public void onEnable(Minecraft client) { }
    public void onDisable(Minecraft client) { }
    public void onClientTick(Minecraft client) { }
}
