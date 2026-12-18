package dev.alexanavalniy.client.module;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import dev.alexanavalniy.client.module.ModuleSetting;

public abstract class HudModule extends Module {
    protected HudModule(String id, String name, String description, Category category, boolean enabledByDefault) {
        super(id, name, description, category, enabledByDefault);
        addSetting(ModuleSetting.integer("hud-offset-x", "HUD X Offset",
                "Moves this HUD element horizontally in the HUD editor.", 0, -1000, 1000, 2));
        addSetting(ModuleSetting.integer("hud-offset-y", "HUD Y Offset",
                "Moves this HUD element vertically in the HUD editor.", 0, -1000, 1000, 2));
    }

    public abstract void render(Minecraft client, GuiGraphics graphics);
}
