package dev.alexanavalniy.client.module;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public abstract class HudModule extends Module {
    protected HudModule(String id, String name, String description, Category category, boolean enabledByDefault) {
        super(id, name, description, category, enabledByDefault);
    }

    public abstract void render(Minecraft client, GuiGraphics graphics);
}
