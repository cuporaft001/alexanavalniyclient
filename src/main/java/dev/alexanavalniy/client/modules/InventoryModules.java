package dev.alexanavalniy.client.modules;

import dev.alexanavalniy.client.hud.HudRenderUtil;
import dev.alexanavalniy.client.module.Category;
import dev.alexanavalniy.client.module.HudModule;
import dev.alexanavalniy.client.module.Module;
import dev.alexanavalniy.client.module.ModuleSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class InventoryModules {
    private static final EquipmentSlot[] ARMOR_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private InventoryModules() {
    }

    public static List<Module> create() {
        return List.of(
                new AutoArmorModule(),
                new AutoTotemModule(),
                new ArmorWarningModule(),
                new LowHealthModule(),
                new BlockInspectorModule(),
                new AutoReplenishModule(),
                new AutoWeaponModule()
        );
    }

    /**
     * Only uses the normal player inventory menu and vanilla inventory clicks.
     * It never changes slots while another container is open or while the
     * player's cursor is carrying an item.
     */
    private static InventoryMenu playerInventoryMenu(Minecraft client) {
        if (client.player == null || client.screen != null
                || !(client.player.containerMenu instanceof InventoryMenu menu)
                || menu.containerId != InventoryMenu.CONTAINER_ID
                || !menu.getCarried().isEmpty()) {
            return null;
        }
        return menu;
    }

    private static int toMenuSlot(int inventoryIndex) {
        if (inventoryIndex >= 0 && inventoryIndex < 9) {
            return InventoryMenu.USE_ROW_SLOT_START + inventoryIndex;
        }
        if (inventoryIndex >= 9 && inventoryIndex < 36) {
            return InventoryMenu.INV_SLOT_START + inventoryIndex - 9;
        }
        return -1;
    }

    private static int armorMenuSlot(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> InventoryMenu.ARMOR_SLOT_START;
            case CHEST -> InventoryMenu.ARMOR_SLOT_START + 1;
            case LEGS -> InventoryMenu.ARMOR_SLOT_START + 2;
            case FEET -> InventoryMenu.ARMOR_SLOT_START + 3;
            default -> -1;
        };
    }

    private static double armorScore(ItemStack stack, EquipmentSlot slot) {
        if (stack.isEmpty()) {
            return 0.0D;
        }

        ItemAttributeModifiers modifiers = stack.get(DataComponents.ATTRIBUTE_MODIFIERS);
        if (modifiers == null) {
            modifiers = ItemAttributeModifiers.EMPTY;
        }

        double armor = modifiers.compute(Attributes.ARMOR, 0.0D, slot);
        double toughness = modifiers.compute(Attributes.ARMOR_TOUGHNESS, 0.0D, slot);
        double knockbackResistance = modifiers.compute(Attributes.KNOCKBACK_RESISTANCE, 0.0D, slot);
        double durability = stack.getMaxDamage() > 0
                ? (stack.getMaxDamage() - stack.getDamageValue()) / (double) stack.getMaxDamage()
                : 1.0D;

        return armor * 1000.0D + toughness * 100.0D
                + knockbackResistance * 100.0D + durability * 0.1D;
    }

    private static final class AutoArmorModule extends Module {
        private int ticks;

        private AutoArmorModule() {
            super("auto-armor", "AutoArmor",
                    "Equips better armor using regular player-inventory clicks. Does not act inside other containers.",
                    Category.PLAYER, false);
        }

        @Override
        public void onClientTick(Minecraft client) {
            if (client.player == null || client.gameMode == null) {
                ticks = 0;
                return;
            }

            if (++ticks < 10) {
                return;
            }
            ticks = 0;

            InventoryMenu menu = playerInventoryMenu(client);
            if (menu == null) {
                return;
            }

            Player player = client.player;
            for (EquipmentSlot slot : ARMOR_SLOTS) {
                ItemStack equipped = player.getItemBySlot(slot);
                double currentScore = armorScore(equipped, slot);
                int bestInventoryIndex = -1;
                double bestScore = currentScore;

                for (int inventoryIndex = 0; inventoryIndex < 36; inventoryIndex++) {
                    ItemStack candidate = player.getInventory().getItem(inventoryIndex);
                    if (candidate.isEmpty()) {
                        continue;
                    }

                    Equippable equippable = candidate.get(DataComponents.EQUIPPABLE);
                    if (equippable == null || equippable.slot() != slot) {
                        continue;
                    }

                    double candidateScore = armorScore(candidate, slot);
                    if (candidateScore > bestScore + 0.01D) {
                        bestScore = candidateScore;
                        bestInventoryIndex = inventoryIndex;
                    }
                }

                if (bestInventoryIndex >= 0) {
                    int sourceSlot = toMenuSlot(bestInventoryIndex);
                    int destinationSlot = armorMenuSlot(slot);
                    if (sourceSlot < 0 || destinationSlot < 0) {
                        return;
                    }

                    client.gameMode.handleInventoryMouseClick(menu.containerId, sourceSlot,
                            0, ClickType.PICKUP, player);
                    client.gameMode.handleInventoryMouseClick(menu.containerId, destinationSlot,
                            0, ClickType.PICKUP, player);
                    client.gameMode.handleInventoryMouseClick(menu.containerId, sourceSlot,
                            0, ClickType.PICKUP, player);
                    return;
                }
            }
        }
    }

    private static final class AutoTotemModule extends Module {
        private int ticks;

        private AutoTotemModule() {
            super("auto-totem", "AutoTotem",
                    "Moves a totem from inventory to the offhand when health is low or the offhand is empty.",
                    Category.COMBAT, false);
            addSetting(ModuleSetting.integer("health-threshold", "Health threshold",
                    "Switch to a totem below this health value.", 16, 4, 19, 1));
        }

        @Override
        public void onClientTick(Minecraft client) {
            if (client.player == null || client.gameMode == null) {
                ticks = 0;
                return;
            }
            if (++ticks < 4) {
                return;
            }
            ticks = 0;

            Player player = client.player;
            ItemStack offhand = player.getOffhandItem();
            if (offhand.is(Items.TOTEM_OF_UNDYING)) {
                return;
            }
            if (player.getHealth() > setting("health-threshold").intValue() && !offhand.isEmpty()) {
                return;
            }

            InventoryMenu menu = playerInventoryMenu(client);
            if (menu == null) {
                return;
            }

            for (int inventoryIndex = 0; inventoryIndex < 36; inventoryIndex++) {
                ItemStack candidate = player.getInventory().getItem(inventoryIndex);
                if (!candidate.is(Items.TOTEM_OF_UNDYING)) {
                    continue;
                }

                int sourceSlot = toMenuSlot(inventoryIndex);
                if (sourceSlot >= 0) {
                    // Vanilla SWAP button 40 represents the offhand slot.
                    client.gameMode.handleInventoryMouseClick(menu.containerId, sourceSlot,
                            40, ClickType.SWAP, player);
                }
                return;
            }
        }
    }

    private static final class AutoReplenishModule extends Module {
        private int ticks;

        private AutoReplenishModule() {
            super("auto-replenish", "AutoReplenish",
                    "Refills a low selected hotbar stack from the player inventory using vanilla inventory swaps.",
                    Category.PLAYER, false);
        }

        @Override
        public void onClientTick(Minecraft client) {
            if (client.player == null || client.gameMode == null || ++ticks < 8) {
                return;
            }
            ticks = 0;

            InventoryMenu menu = playerInventoryMenu(client);
            if (menu == null) {
                return;
            }

            Player player = client.player;
            int hotbarSlot = player.getInventory().getSelectedSlot();
            ItemStack selected = player.getInventory().getItem(hotbarSlot);
            if (selected.isEmpty() || selected.getCount() > 3 || selected.getMaxStackSize() <= 1) {
                return;
            }

            int bestInventoryIndex = -1;
            int largestStack = selected.getCount();
            for (int inventoryIndex = 9; inventoryIndex < 36; inventoryIndex++) {
                ItemStack candidate = player.getInventory().getItem(inventoryIndex);
                if (candidate.is(selected.getItem()) && candidate.getCount() > largestStack) {
                    bestInventoryIndex = inventoryIndex;
                    largestStack = candidate.getCount();
                }
            }

            if (bestInventoryIndex >= 0) {
                int sourceSlot = toMenuSlot(bestInventoryIndex);
                if (sourceSlot >= 0) {
                    client.gameMode.handleInventoryMouseClick(menu.containerId, sourceSlot,
                            hotbarSlot, ClickType.SWAP, player);
                }
            }
        }
    }

    private static final class AutoWeaponModule extends Module {
        private int previousSlot = -1;
        private int selectedByModule = -1;

        private AutoWeaponModule() {
            super("auto-weapon", "AutoWeapon",
                    "Selects the strongest weapon in the hotbar while attacking a living target.",
                    Category.COMBAT, false);
        }

        @Override
        public void onClientTick(Minecraft client) {
            if (client.player == null) {
                clearState();
                return;
            }

            if (client.screen != null || !client.options.keyAttack.isDown()
                    || !(client.hitResult instanceof EntityHitResult hit)
                    || !(hit.getEntity() instanceof LivingEntity target)
                    || !target.isAlive()) {
                restoreSlot(client);
                return;
            }

            var inventory = client.player.getInventory();
            int currentSlot = inventory.getSelectedSlot();
            int bestSlot = currentSlot;
            double bestScore = weaponScore(inventory.getItem(currentSlot));

            for (int slot = 0; slot < 9; slot++) {
                double candidateScore = weaponScore(inventory.getItem(slot));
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

        private static double weaponScore(ItemStack stack) {
            if (stack.isEmpty()) {
                return 0.0D;
            }
            ItemAttributeModifiers modifiers = stack.get(DataComponents.ATTRIBUTE_MODIFIERS);
            if (modifiers == null) {
                return 0.0D;
            }
            double damage = modifiers.compute(Attributes.ATTACK_DAMAGE, 0.0D, EquipmentSlot.MAINHAND);
            double durability = stack.getMaxDamage() > 0
                    ? (stack.getMaxDamage() - stack.getDamageValue()) / (double) stack.getMaxDamage()
                    : 1.0D;
            return damage + durability * 0.001D;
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

    private static final class ArmorWarningModule extends HudModule {
        private ArmorWarningModule() {
            super("armor-warning", "Armor Warning",
                    "Displays armor and elytra durability when a piece falls below 35 percent.",
                    Category.HUD, false);
        }

        @Override
        public void render(Minecraft client, GuiGraphics graphics) {
            if (client.player == null) {
                return;
            }

            List<String> warnings = new ArrayList<>();
            for (EquipmentSlot slot : ARMOR_SLOTS) {
                ItemStack stack = client.player.getItemBySlot(slot);
                if (stack.isEmpty() || stack.getMaxDamage() <= 0) {
                    continue;
                }

                int remaining = Math.max(0, stack.getMaxDamage() - stack.getDamageValue());
                int percent = Math.round(remaining * 100.0F / stack.getMaxDamage());
                if (percent <= 35) {
                    warnings.add(slot.getName().toUpperCase(Locale.ROOT) + "  " + percent + "%");
                }
            }

            if (warnings.isEmpty()) {
                return;
            }

            int x = 8;
            int y = client.getWindow().getGuiScaledHeight() - 150;
            HudRenderUtil.line(client, graphics, "DURABILITY WARNING", x, y);
            y += 20;
            for (String warning : warnings) {
                y = HudRenderUtil.line(client, graphics, warning, x, y);
            }
        }
    }

    private static final class LowHealthModule extends HudModule {
        private LowHealthModule() {
            super("low-health-alert", "Low Health Alert",
                    "Shows a prominent health warning when health reaches six hearts or less.",
                    Category.HUD, false);
        }

        @Override
        public void render(Minecraft client, GuiGraphics graphics) {
            if (client.player == null || client.player.getHealth() > 12.0F) {
                return;
            }

            int health = Math.max(0, Math.round(client.player.getHealth()));
            int absorption = Math.max(0, Math.round(client.player.getAbsorptionAmount()));
            int x = (client.getWindow().getGuiScaledWidth() - 150) / 2;
            int y = client.getWindow().getGuiScaledHeight() / 2 + 38;
            HudRenderUtil.line(client, graphics,
                    "LOW HEALTH  " + health + "/20  +" + absorption, x, y);
        }
    }

    private static final class BlockInspectorModule extends HudModule {
        private BlockInspectorModule() {
            super("block-inspector", "Block Inspector",
                    "Displays the targeted block, coordinates, face and current block state.",
                    Category.RENDER, false);
        }

        @Override
        public void render(Minecraft client, GuiGraphics graphics) {
            if (client.player == null || client.level == null
                    || !(client.hitResult instanceof BlockHitResult hit)) {
                return;
            }

            var position = hit.getBlockPos();
            var state = client.level.getBlockState(position);
            String blockName = state.getBlock().getName().getString();
            String coordinates = position.getX() + " " + position.getY() + " " + position.getZ();
            String face = hit.getDirection().getName().toUpperCase(Locale.ROOT);
            int x = 8;
            int y = client.getWindow().getGuiScaledHeight() - 48;

            HudRenderUtil.line(client, graphics, "BLOCK  " + blockName, x, y);
            HudRenderUtil.line(client, graphics, "POS  " + coordinates + "   FACE  " + face, x, y + 20);
        }
    }
}
