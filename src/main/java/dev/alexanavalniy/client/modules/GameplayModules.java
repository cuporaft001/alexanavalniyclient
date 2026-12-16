package dev.alexanavalniy.client.modules;

import dev.alexanavalniy.client.hud.HudRenderUtil;
import dev.alexanavalniy.client.module.Category;
import dev.alexanavalniy.client.module.HudModule;
import dev.alexanavalniy.client.module.Module;
import dev.alexanavalniy.client.module.ModuleSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.List;

public final class GameplayModules {
    private static final int NO_FOOD = -2;
    private static final int OFFHAND = -1;

    private GameplayModules() {
    }

    public static List<Module> create() {
        return List.of(
                new AutoToolModule(),
                new AutoEatModule(),
                new TotemCounterModule(),
                new NearbyPlayersModule(),
                new CombatItemsModule()
        );
    }

    /**
     * Selects the best hotbar tool for the block currently being mined.
     * Returns to the previously selected slot when mining ends, unless the
     * player has manually changed away from the slot selected by this module.
     */
    private static final class AutoToolModule extends Module {
        private int previousSlot = -1;
        private int selectedByModule = -1;

        private AutoToolModule() {
            super("auto-tool", "AutoTool",
                    "Automatically selects the strongest suitable hotbar tool while mining.",
                    Category.PLAYER, false);
        }

        @Override
        public void onClientTick(Minecraft client) {
            if (client.player == null || client.level == null) {
                clearState();
                return;
            }

            if (client.screen != null || !client.options.keyAttack.isDown()
                    || !(client.hitResult instanceof BlockHitResult hit)) {
                restoreSlot(client);
                return;
            }

            Player player = client.player;
            BlockState state = client.level.getBlockState(hit.getBlockPos());
            if (state.isAir()) {
                return;
            }

            var inventory = player.getInventory();
            int currentSlot = inventory.getSelectedSlot();
            int bestSlot = currentSlot;
            double bestScore = score(inventory.getItem(currentSlot), state);

            for (int slot = 0; slot < 9; slot++) {
                ItemStack stack = inventory.getItem(slot);
                if (stack.isEmpty()) {
                    continue;
                }

                double candidateScore = score(stack, state);
                if (candidateScore > bestScore) {
                    bestScore = candidateScore;
                    bestSlot = slot;
                }
            }

            if (bestSlot != currentSlot) {
                if (previousSlot == -1) {
                    previousSlot = currentSlot;
                }
                inventory.setSelectedSlot(bestSlot);
                selectedByModule = bestSlot;
            }
        }

        private static double score(ItemStack stack, BlockState state) {
            if (stack.isEmpty()) {
                return 0.0D;
            }

            double score = stack.getDestroySpeed(state);
            if (stack.isCorrectToolForDrops(state)) {
                score += 1000.0D;
            }

            if (stack.getMaxDamage() > 0) {
                int remaining = Math.max(0, stack.getMaxDamage() - stack.getDamageValue());
                score += (remaining / (double) stack.getMaxDamage()) * 0.01D;
            }

            return score;
        }

        private void restoreSlot(Minecraft client) {
            if (client.player != null && previousSlot >= 0
                    && client.player.getInventory().getSelectedSlot() == selectedByModule) {
                client.player.getInventory().setSelectedSlot(previousSlot);
            }
            clearState();
        }

        private void clearState() {
            previousSlot = -1;
            selectedByModule = -1;
        }

        @Override
        public void onDisable(Minecraft client) {
            restoreSlot(client);
        }
    }

    /**
     * Keeps the use action active while eating from the offhand or hotbar.
     * This deliberately avoids inventory packet tricks and never moves items.
     */
    private static final class AutoEatModule extends Module {
        private boolean eating;
        private boolean usingOffhand;
        private boolean previousUsePressed;
        private int foodSlot = NO_FOOD;
        private int previousSlot = -1;

        private AutoEatModule() {
            super("auto-eat", "AutoEat",
                    "Eats food from the offhand or hotbar when hunger reaches the configured threshold.",
                    Category.PLAYER, false);
            addSetting(ModuleSetting.integer("hunger-threshold", "Hunger threshold",
                    "Start eating at or below this hunger level.", 16, 1, 19, 1));
        }

        @Override
        public void onClientTick(Minecraft client) {
            if (client.player == null || client.gameMode == null) {
                resetState();
                return;
            }

            Player player = client.player;
            if (client.screen != null) {
                stopEating(client);
                return;
            }

            if (!eating) {
                if (player.isUsingItem() || player.getFoodData().getFoodLevel() > setting("hunger-threshold").intValue()) {
                    return;
                }

                int found = findFood(player);
                if (found == NO_FOOD) {
                    return;
                }

                previousSlot = player.getInventory().getSelectedSlot();
                previousUsePressed = client.options.keyUse.isDown();
                usingOffhand = found == OFFHAND;
                foodSlot = found;
                if (!usingOffhand && foodSlot != previousSlot) {
                    player.getInventory().setSelectedSlot(foodSlot);
                }
                eating = true;
            }

            if (player.getFoodData().getFoodLevel() >= 20) {
                stopEating(client);
                return;
            }

            if (!usingOffhand && player.getInventory().getSelectedSlot() != foodSlot) {
                player.getInventory().setSelectedSlot(foodSlot);
            }

            ItemStack selectedFood = usingOffhand
                    ? player.getOffhandItem()
                    : player.getInventory().getItem(foodSlot);

            if (!isFood(selectedFood)) {
                int found = findFood(player);
                if (found == NO_FOOD) {
                    stopEating(client);
                    return;
                }

                usingOffhand = found == OFFHAND;
                foodSlot = found;
                if (!usingOffhand) {
                    player.getInventory().setSelectedSlot(foodSlot);
                }
                selectedFood = usingOffhand ? player.getOffhandItem()
                        : player.getInventory().getItem(foodSlot);
            }

            client.options.keyUse.setDown(true);
            if (!player.isUsingItem() && isFood(selectedFood)) {
                client.gameMode.useItem(player,
                        usingOffhand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
            }
        }

        private static int findFood(Player player) {
            if (isFood(player.getOffhandItem())) {
                return OFFHAND;
            }

            for (int slot = 0; slot < 9; slot++) {
                if (isFood(player.getInventory().getItem(slot))) {
                    return slot;
                }
            }

            return NO_FOOD;
        }

        private static boolean isFood(ItemStack stack) {
            return !stack.isEmpty() && stack.get(DataComponents.FOOD) != null;
        }

        private void stopEating(Minecraft client) {
            if (client.player != null) {
                client.options.keyUse.setDown(previousUsePressed);
                if (!usingOffhand && previousSlot >= 0
                        && client.player.getInventory().getSelectedSlot() == foodSlot) {
                    client.player.getInventory().setSelectedSlot(previousSlot);
                }
            }
            resetState();
        }

        private void resetState() {
            eating = false;
            usingOffhand = false;
            previousUsePressed = false;
            foodSlot = NO_FOOD;
            previousSlot = -1;
        }

        @Override
        public void onDisable(Minecraft client) {
            stopEating(client);
        }
    }

    private static final class TotemCounterModule extends HudModule {
        private TotemCounterModule() {
            super("totem-counter", "Totem Counter",
                    "Counts Totems of Undying in the full inventory and offhand.",
                    Category.HUD, false);
        }

        @Override
        public void render(Minecraft client, GuiGraphics graphics) {
            if (client.player == null) {
                return;
            }

            int count = 0;
            for (int slot = 0; slot < 36; slot++) {
                ItemStack stack = client.player.getInventory().getItem(slot);
                if (stack.is(Items.TOTEM_OF_UNDYING)) {
                    count += stack.getCount();
                }
            }

            ItemStack offhand = client.player.getOffhandItem();
            if (offhand.is(Items.TOTEM_OF_UNDYING)) {
                count += offhand.getCount();
            }

            int x = client.getWindow().getGuiScaledWidth() - 112;
            HudRenderUtil.line(client, graphics, "TOTEMS  " + count, x, 98);
        }
    }

    private static final class NearbyPlayersModule extends HudModule {
        private NearbyPlayersModule() {
            super("nearby-players", "Nearby Players",
                    "Shows other loaded players within 64 blocks.",
                    Category.HUD, false);
        }

        @Override
        public void render(Minecraft client, GuiGraphics graphics) {
            if (client.player == null || client.level == null) {
                return;
            }

            long count = client.level.players().stream()
                    .filter(player -> player != client.player)
                    .filter(player -> player.distanceToSqr(client.player) <= 4096.0D)
                    .count();

            int x = client.getWindow().getGuiScaledWidth() - 160;
            HudRenderUtil.line(client, graphics, "PLAYERS NEAR  " + count, x, 118);
        }
    }

    private static final class CombatItemsModule extends HudModule {
        private CombatItemsModule() {
            super("combat-items", "Combat Item Counter",
                    "Counts Ender Pearls, End Crystals and Golden Apples in your inventory.",
                    Category.HUD, false);
        }

        @Override
        public void render(Minecraft client, GuiGraphics graphics) {
            if (client.player == null) {
                return;
            }

            int pearls = count(client.player, Items.ENDER_PEARL);
            int crystals = count(client.player, Items.END_CRYSTAL);
            int apples = count(client.player, Items.GOLDEN_APPLE);

            String text = "PEARLS " + pearls + "   CRYSTALS " + crystals + "   GAPS " + apples;
            int x = client.getWindow().getGuiScaledWidth() - client.font.width(text) - 20;
            HudRenderUtil.line(client, graphics, text, x, 138);
        }

        private static int count(Player player, net.minecraft.world.item.Item item) {
            int total = 0;
            for (int slot = 0; slot < 36; slot++) {
                ItemStack stack = player.getInventory().getItem(slot);
                if (stack.is(item)) {
                    total += stack.getCount();
                }
            }
            ItemStack offhand = player.getOffhandItem();
            if (offhand.is(item)) {
                total += offhand.getCount();
            }
            return total;
        }
    }
}
