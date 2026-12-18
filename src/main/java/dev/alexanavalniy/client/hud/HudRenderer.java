package dev.alexanavalniy.client.hud;

import dev.alexanavalniy.client.AlexaNavalniyClient;
import dev.alexanavalniy.client.module.HudModule;
import dev.alexanavalniy.client.module.ModuleManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

public final class HudRenderer {
    private HudRenderer() {
    }

    public static void register() {
        Identifier layerId = Identifier.fromNamespaceAndPath(AlexaNavalniyClient.MOD_ID, "client_hud");
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, layerId, HudRenderer::render);
    }

    private static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.level == null) {
            return;
        }
        for (HudModule module : ModuleManager.getEnabledHudModules()) {
            int offsetX = module.setting("hud-offset-x") == null ? 0 : module.setting("hud-offset-x").intValue();
            int offsetY = module.setting("hud-offset-y") == null ? 0 : module.setting("hud-offset-y").intValue();
            graphics.pose().pushMatrix();
            graphics.pose().translate((float) offsetX, (float) offsetY);
            module.render(client, graphics);
            graphics.pose().popMatrix();
        }
    }
}
