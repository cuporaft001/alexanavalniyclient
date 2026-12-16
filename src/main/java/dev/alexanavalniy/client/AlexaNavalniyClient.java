package dev.alexanavalniy.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.alexanavalniy.client.config.ConfigManager;
import dev.alexanavalniy.client.gui.ClickGuiScreen;
import dev.alexanavalniy.client.hud.HudRenderer;
import dev.alexanavalniy.client.module.ModuleManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

public final class AlexaNavalniyClient implements ClientModInitializer {
    public static final String MOD_ID = "alexanavalniy";
    private static KeyMapping openMenuKey;

    @Override
    public void onInitializeClient() {
        Minecraft client = Minecraft.getInstance();
        ModuleManager.registerDefaults();
        ConfigManager.load(client);
        HudRenderer.register();

        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath(MOD_ID, "general"));
        openMenuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.alexanavalniy.open_menu",
                InputConstants.Type.KEYSYM,
                InputConstants.KEY_RIGHT_SHIFT,
                category
        ));

        ClientTickEvents.END_CLIENT_TICK.register(currentClient -> {
            while (openMenuKey.consumeClick()) {
                if (currentClient.screen == null) {
                    currentClient.setScreen(new ClickGuiScreen());
                }
            }
            ModuleManager.tick(currentClient);
        });

        ClientLifecycleEvents.CLIENT_STOPPING.register(currentClient -> {
            ConfigManager.save();
            ModuleManager.shutdown(currentClient);
        });
    }
}
