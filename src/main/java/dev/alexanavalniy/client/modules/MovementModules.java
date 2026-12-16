package dev.alexanavalniy.client.modules;

import dev.alexanavalniy.client.module.Category;
import dev.alexanavalniy.client.module.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import dev.alexanavalniy.client.module.HudModule;
import dev.alexanavalniy.client.hud.HudRenderUtil;

import java.util.List;

public final class MovementModules {
    private MovementModules() {
    }

    public static List<Module> create() {
        return List.of(new AutoWalkModule(), new SafeWalkModule(), new ElytraAssistantModule());
    }

    private static final class AutoWalkModule extends Module {
        private boolean previousForward;
        private boolean captured;

        private AutoWalkModule() {
            super("auto-walk", "AutoWalk",
                    "Holds the normal forward input while enabled; stops when a screen is open.",
                    Category.MOVEMENT, false);
        }

        @Override
        public void onEnable(Minecraft client) {
            if (client != null) {
                previousForward = client.options.keyUp.isDown();
                captured = true;
            }
        }

        @Override
        public void onClientTick(Minecraft client) {
            if (client.screen == null && client.player != null) {
                client.options.keyUp.setDown(true);
            } else if (captured) {
                client.options.keyUp.setDown(previousForward);
            }
        }

        @Override
        public void onDisable(Minecraft client) {
            if (client != null && captured) {
                client.options.keyUp.setDown(previousForward);
            }
            captured = false;
        }
    }

    private static final class ElytraAssistantModule extends HudModule {
        private ElytraAssistantModule() {
            super("elytra-assistant", "Elytra Assistant",
                    "Displays equipped elytra durability and firework rocket count.",
                    Category.MOVEMENT, false);
        }

        @Override
        public void render(Minecraft client, net.minecraft.client.gui.GuiGraphics graphics) {
            if (client.player == null) {
                return;
            }

            ItemStack elytra = client.player.getItemBySlot(EquipmentSlot.CHEST);
            if (!elytra.is(Items.ELYTRA)) {
                HudRenderUtil.line(client, graphics, "ELYTRA  NOT EQUIPPED",
                        client.getWindow().getGuiScaledWidth() - 180, 385);
                return;
            }

            int remaining = Math.max(0, elytra.getMaxDamage() - elytra.getDamageValue());
            int percent = elytra.getMaxDamage() > 0
                    ? Math.round(remaining * 100.0F / elytra.getMaxDamage()) : 100;

            int rockets = 0;
            for (int slot = 0; slot < 36; slot++) {
                ItemStack stack = client.player.getInventory().getItem(slot);
                if (stack.is(Items.FIREWORK_ROCKET)) {
                    rockets += stack.getCount();
                }
            }
            ItemStack offhand = client.player.getOffhandItem();
            if (offhand.is(Items.FIREWORK_ROCKET)) {
                rockets += offhand.getCount();
            }

            String state = client.player.isFallFlying() ? "GLIDING" : "READY";
            HudRenderUtil.line(client, graphics,
                    "ELYTRA  " + percent + "%  ROCKETS  " + rockets + "  " + state,
                    client.getWindow().getGuiScaledWidth() - 210, 385);
        }
    }

    private static final class SafeWalkModule extends Module {
        private boolean previousSneak;
        private boolean captured;

        private SafeWalkModule() {
            super("safe-walk", "SafeWalk",
                    "Uses vanilla sneak input near an edge to reduce the chance of walking off a ledge.",
                    Category.MOVEMENT, false);
        }

        @Override
        public void onEnable(Minecraft client) {
            if (client != null) {
                previousSneak = client.options.keyShift.isDown();
                captured = true;
            }
        }

        @Override
        public void onClientTick(Minecraft client) {
            if (client.player == null || client.level == null || client.screen != null
                    || !client.player.onGround()) {
                restoreSneak(client);
                return;
            }

            var movement = client.player.getDeltaMovement();
            double horizontalMotion = movement.x * movement.x + movement.z * movement.z;
            if (horizontalMotion < 0.0004D) {
                restoreSneak(client);
                return;
            }

            BlockPos predictedFloor = BlockPos.containing(
                    client.player.getX() + movement.x * 2.0D,
                    client.player.getY() - 1.0D,
                    client.player.getZ() + movement.z * 2.0D
            );
            boolean approachingEdge = !client.level.getBlockState(predictedFloor).blocksMotion();
            client.options.keyShift.setDown(previousSneak || approachingEdge);
        }

        private void restoreSneak(Minecraft client) {
            if (client != null && captured) {
                client.options.keyShift.setDown(previousSneak);
            }
        }

        @Override
        public void onDisable(Minecraft client) {
            restoreSneak(client);
            captured = false;
        }
    }
}
