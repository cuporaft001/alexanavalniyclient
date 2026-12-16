package dev.alexanavalniy.client.module;

import net.minecraft.client.Minecraft;

public abstract class Module {
    public static final int UNBOUND = -1;

    private final String id;
    private final String name;
    private final String description;
    private final Category category;
    private boolean enabled;
    private int keybind = UNBOUND;
    private boolean keybindWasDown;

    protected Module(String id, String name, String description, Category category, boolean enabledByDefault) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.category = category;
        this.enabled = enabledByDefault;
    }

    public final String id() {
        return id;
    }

    public final String name() {
        return name;
    }

    public final String description() {
        return description;
    }

    public final Category category() {
        return category;
    }

    public final boolean isEnabled() {
        return enabled;
    }

    public final int keybind() {
        return keybind;
    }

    public final void setKeybind(int keyCode) {
        keybind = keyCode < 0 ? UNBOUND : keyCode;
        keybindWasDown = false;
    }

    /**
     * Returns true only on the rising edge, preventing a held key from
     * repeatedly toggling the module on every client tick.
     */
    public final boolean updateKeybindState(boolean down) {
        boolean pressedNow = down && !keybindWasDown;
        keybindWasDown = down;
        return pressedNow;
    }

    public final void toggle(Minecraft client) {
        setEnabled(!enabled, client);
    }

    public final void setEnabled(boolean value, Minecraft client) {
        if (enabled == value) {
            return;
        }
        enabled = value;
        if (enabled) {
            onEnable(client);
        } else {
            onDisable(client);
        }
        ModuleManager.refreshCaches();
    }

    public void onEnable(Minecraft client) {
    }

    public void onDisable(Minecraft client) {
    }

    public void onClientTick(Minecraft client) {
    }
}
