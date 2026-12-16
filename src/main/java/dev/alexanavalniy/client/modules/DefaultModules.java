package dev.alexanavalniy.client.modules;

import dev.alexanavalniy.client.hud.HudRenderUtil;
import dev.alexanavalniy.client.module.Category;
import dev.alexanavalniy.client.module.HudModule;
import dev.alexanavalniy.client.module.Module;
import dev.alexanavalniy.client.module.ModuleManager;
import dev.alexanavalniy.client.module.ModuleSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public final class DefaultModules {
    private DefaultModules() {
    }

    public static List<Module> create() {
        return List.of(
                new TargetInfoModule(),
                new AttackCooldownModule(),
                new SprintAssistModule(),
                new FullBrightModule(),
                new ZoomModule(),
                new ArmorStatusModule(),
                new PotionEffectsModule(),
                new ItemDurabilityModule(),
                new FoodStatusModule(),
                new CoordinatesModule(),
                new DirectionModule(),
                new WatermarkModule(),
                new FpsModule(),
                new KeystrokesModule(),
                new ActiveModulesModule(),
                new ClockModule()
        );
    }

    private static final class TargetInfoModule extends HudModule {
        private TargetInfoModule() {
            super("target-info", "Target Info", "Shows the entity currently under your crosshair and its distance.", Category.COMBAT, false);
        }

        @Override
        public void render(Minecraft client, GuiGraphics graphics) {
            if (!(client.hitResult instanceof EntityHitResult hit) || client.player == null) {
                return;
            }
            Entity target = hit.getEntity();
            if (target == client.player || !target.isAlive()) {
                return;
            }
            String name = target.getDisplayName().getString();
            String distance = String.format(Locale.ROOT, "%.1fm", client.player.distanceTo(target));
            HudRenderUtil.line(client, graphics, "TARGET  " + name + "  " + distance,
                    8, client.getWindow().getGuiScaledHeight() - 82);
        }
    }

    private static final class AttackCooldownModule extends HudModule {
        private AttackCooldownModule() {
            super("attack-cooldown", "Attack Cooldown", "Displays vanilla attack recharge as a percentage.", Category.COMBAT, false);
        }

        @Override
        public void render(Minecraft client, GuiGraphics graphics) {
            if (client.player == null) {
                return;
            }
            int percent = Math.round(client.player.getAttackStrengthScale(0.0F) * 100.0F);
            HudRenderUtil.line(client, graphics, "ATTACK  " + percent + "%",
                    client.getWindow().getGuiScaledWidth() - 130, client.getWindow().getGuiScaledHeight() - 42);
        }
    }

    private static final class SprintAssistModule extends Module {
        private SprintAssistModule() {
            super("sprint-assist", "Sprint Assist", "Uses vanilla sprinting while the forward key is held and movement is allowed.", Category.MOVEMENT, false);
        }

        @Override
        public void onClientTick(Minecraft client) {
            Player player = client.player;
            if (player == null || client.screen != null || player.isPassenger() || player.isCrouching()
                    || player.isUsingItem() || player.getFoodData().getFoodLevel() <= 6) {
                return;
            }
            if (client.options.keyUp.isDown()) {
                player.setSprinting(true);
            }
        }
    }

    private static final class FullBrightModule extends Module {
        private double previousGamma = 1.0D;
        private boolean captured;

        private FullBrightModule() {
            super("fullbright", "FullBright", "Temporarily raises the local gamma setting for better visibility.", Category.RENDER, false);
            addSetting(ModuleSetting.decimal("brightness", "Brightness",
                    "Local gamma intensity while enabled.", 16.0D, 4.0D, 16.0D, 1.0D));
        }

        @Override
        public void onClientTick(Minecraft client) {
            ModuleSetting brightness = setting("brightness");
            if (client != null && brightness != null) {
                client.options.gamma().set(brightness.doubleValue());
            }
        }

        @Override
        public void onEnable(Minecraft client) {
            if (client == null) {
                return;
            }
            previousGamma = client.options.gamma().get();
            captured = true;
            client.options.gamma().set(setting("brightness").doubleValue());
        }

        @Override
        public void onDisable(Minecraft client) {
            if (client != null && captured) {
                client.options.gamma().set(previousGamma);
            }
            captured = false;
        }
    }

    private static final class ZoomModule extends Module {
        private int previousFov = 70;
        private boolean captured;

        private ZoomModule() {
            super("zoom", "Zoom", "Sets a tighter vanilla field of view while enabled; restores your previous FOV when disabled.", Category.RENDER, false);
            addSetting(ModuleSetting.integer("zoom-fov", "Zoom FOV",
                    "Field of view used while zoom is enabled.", 30, 10, 70, 2));
        }

        @Override
        public void onClientTick(Minecraft client) {
            ModuleSetting zoomFov = setting("zoom-fov");
            if (client != null && zoomFov != null) {
                client.options.fov().set(zoomFov.intValue());
            }
        }

        @Override
        public void onEnable(Minecraft client) {
            if (client == null) {
                return;
            }
            previousFov = client.options.fov().get();
            captured = true;
            client.options.fov().set(setting("zoom-fov").intValue());
        }

        @Override
        public void onDisable(Minecraft client) {
            if (client != null && captured) {
                client.options.fov().set(previousFov);
            }
            captured = false;
        }
    }

    private static final class ArmorStatusModule extends HudModule {
        private ArmorStatusModule() {
            super("armor-status", "Armor Status", "Shows the durability of each equipped armor piece.", Category.PLAYER, false);
        }

        @Override
        public void render(Minecraft client, GuiGraphics graphics) {
            if (client.player == null) {
                return;
            }
            int y = 96;
            for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                    EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
                ItemStack stack = client.player.getItemBySlot(slot);
                if (!stack.isEmpty() && stack.getMaxDamage() > 0) {
                    int remaining = Math.max(0, stack.getMaxDamage() - stack.getDamageValue());
                    int percent = Math.round(remaining * 100.0F / stack.getMaxDamage());
                    y = HudRenderUtil.line(client, graphics,
                            stack.getHoverName().getString() + "  " + percent + "%", 8, y);
                }
            }
        }
    }

    private static final class PotionEffectsModule extends HudModule {
        private PotionEffectsModule() {
            super("potion-effects", "Potion Effects", "Lists active effects with level and remaining duration.", Category.PLAYER, false);
        }

        @Override
        public void render(Minecraft client, GuiGraphics graphics) {
            if (client.player == null || client.player.getActiveEffects().isEmpty()) {
                return;
            }
            int x = 8;
            int y = 160;
            for (MobEffectInstance effect : client.player.getActiveEffects()) {
                String name = effect.getEffect().value().getDisplayName().getString();
                String level = effect.getAmplifier() > 0 ? " " + toRoman(effect.getAmplifier() + 1) : "";
                String duration = effect.isInfiniteDuration() ? "∞" : formatDuration(effect.getDuration());
                y = HudRenderUtil.line(client, graphics, name + level + "  " + duration, x, y);
            }
        }

        private static String formatDuration(int ticks) {
            int totalSeconds = Math.max(0, ticks) / 20;
            return String.format(Locale.ROOT, "%d:%02d", totalSeconds / 60, totalSeconds % 60);
        }

        private static String toRoman(int value) {
            return switch (value) {
                case 2 -> "II";
                case 3 -> "III";
                case 4 -> "IV";
                case 5 -> "V";
                case 6 -> "VI";
                case 7 -> "VII";
                case 8 -> "VIII";
                case 9 -> "IX";
                case 10 -> "X";
                default -> Integer.toString(value);
            };
        }
    }

    private static final class ItemDurabilityModule extends HudModule {
        private ItemDurabilityModule() {
            super("item-durability", "Item Durability", "Tracks main-hand and off-hand item durability.", Category.PLAYER, false);
        }

        @Override
        public void render(Minecraft client, GuiGraphics graphics) {
            if (client.player == null) {
                return;
            }
            int y = client.getWindow().getGuiScaledHeight() - 62;
            ItemStack mainHand = client.player.getMainHandItem();
            if (!mainHand.isEmpty() && mainHand.getMaxDamage() > 0) {
                y = HudRenderUtil.line(client, graphics, durabilityText("MAIN", mainHand), 8, y);
            }
            ItemStack offHand = client.player.getOffhandItem();
            if (!offHand.isEmpty() && offHand.getMaxDamage() > 0) {
                HudRenderUtil.line(client, graphics, durabilityText("OFF", offHand), 8, y);
            }
        }

        private static String durabilityText(String label, ItemStack stack) {
            int remaining = Math.max(0, stack.getMaxDamage() - stack.getDamageValue());
            return label + "  " + stack.getHoverName().getString() + "  " + remaining + "/" + stack.getMaxDamage();
        }
    }

    private static final class FoodStatusModule extends HudModule {
        private FoodStatusModule() {
            super("food-status", "Food Status", "Shows hunger and saturation values.", Category.PLAYER, false);
        }

        @Override
        public void render(Minecraft client, GuiGraphics graphics) {
            if (client.player == null) {
                return;
            }
            int food = client.player.getFoodData().getFoodLevel();
            float saturation = client.player.getFoodData().getSaturationLevel();
            HudRenderUtil.line(client, graphics,
                    String.format(Locale.ROOT, "FOOD  %d/20   SAT  %.1f", food, saturation),
                    client.getWindow().getGuiScaledWidth() - 170, client.getWindow().getGuiScaledHeight() - 22);
        }
    }

    private static final class CoordinatesModule extends HudModule {
        private CoordinatesModule() {
            super("coordinates", "Coordinates", "Displays precise player XYZ coordinates and block coordinates.", Category.WORLD, true);
        }

        @Override
        public void render(Minecraft client, GuiGraphics graphics) {
            if (client.player == null) {
                return;
            }
            String text = String.format(Locale.ROOT, "XYZ  %.1f  %.1f  %.1f  (%d %d %d)",
                    client.player.getX(), client.player.getY(), client.player.getZ(),
                    client.player.getBlockX(), client.player.getBlockY(), client.player.getBlockZ());
            HudRenderUtil.line(client, graphics, text, 8, 28);
        }
    }

    private static final class DirectionModule extends HudModule {
        private DirectionModule() {
            super("direction", "Direction", "Shows the cardinal direction the player is facing.", Category.WORLD, false);
        }

        @Override
        public void render(Minecraft client, GuiGraphics graphics) {
            if (client.player != null) {
                HudRenderUtil.line(client, graphics, "FACING  " + client.player.getDirection().name(), 8, 72);
            }
        }
    }

    private static final class WatermarkModule extends HudModule {
        private WatermarkModule() {
            super("watermark", "Watermark", "Displays the ALEXA NAVALNIY CLIENT brand mark.", Category.HUD, true);
        }

        @Override
        public void render(Minecraft client, GuiGraphics graphics) {
            String title = "ALEXA NAVALNIY CLIENT";
            int width = client.font.width(title) + 22;
            graphics.fill(8, 8, 8 + width, 29, 0xD7101012);
            graphics.fill(8, 8, 11, 29, HudRenderUtil.RED);
            graphics.drawString(client.font, title, 16, 15, HudRenderUtil.WHITE, false);
            graphics.drawString(client.font, "1.21.11", 16 + client.font.width(title) + 5, 15,
                    HudRenderUtil.RED, false);
        }
    }

    private static final class FpsModule extends HudModule {
        private FpsModule() {
            super("fps", "FPS Counter", "Displays the current Minecraft frame rate.", Category.HUD, true);
        }

        @Override
        public void render(Minecraft client, GuiGraphics graphics) {
            HudRenderUtil.line(client, graphics, "FPS  " + client.getFps(), 8, 52);
        }
    }

    private static final class KeystrokesModule extends HudModule {
        private KeystrokesModule() {
            super("keystrokes", "Keystrokes", "Shows live WASD, jump and sneak key states.", Category.HUD, false);
        }

        @Override
        public void render(Minecraft client, GuiGraphics graphics) {
            int x = client.getWindow().getGuiScaledWidth() - 76;
            int y = 34;
            HudRenderUtil.key(client, graphics, "W", client.options.keyUp.isDown(), x + 26, y, 22);
            HudRenderUtil.key(client, graphics, "A", client.options.keyLeft.isDown(), x, y + 24, 22);
            HudRenderUtil.key(client, graphics, "S", client.options.keyDown.isDown(), x + 26, y + 24, 22);
            HudRenderUtil.key(client, graphics, "D", client.options.keyRight.isDown(), x + 52, y + 24, 22);
            HudRenderUtil.key(client, graphics, "JUMP", client.options.keyJump.isDown(), x, y + 48, 48);
            HudRenderUtil.key(client, graphics, "SHIFT", client.options.keyShift.isDown(), x, y + 72, 74);
        }
    }

    private static final class ActiveModulesModule extends HudModule {
        private ActiveModulesModule() {
            super("active-modules", "Active Modules", "Lists currently enabled client modules in the right-side HUD column.", Category.HUD, false);
        }

        @Override
        public void render(Minecraft client, GuiGraphics graphics) {
            int screenWidth = client.getWindow().getGuiScaledWidth();
            int y = 146;
            for (Module module : ModuleManager.getEnabledModules()) {
                if (module.id().equals(id())) {
                    continue;
                }
                String text = module.name();
                int x = screenWidth - client.font.width(text) - 18;
                int width = client.font.width(text) + 10;
                graphics.fill(x - 4, y - 3, x + width, y + 14, 0xC9101012);
                graphics.fill(x + width - 2, y - 3, x + width, y + 14, HudRenderUtil.RED);
                graphics.drawString(client.font, text, x, y, HudRenderUtil.WHITE, false);
                y += 19;
            }
        }
    }

    private static final class ClockModule extends HudModule {
        private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

        private ClockModule() {
            super("clock", "Clock", "Displays the local system time.", Category.MISC, false);
        }

        @Override
        public void render(Minecraft client, GuiGraphics graphics) {
            String text = "LOCAL  " + LocalTime.now().format(FORMAT);
            int x = client.getWindow().getGuiScaledWidth() - client.font.width(text) - 20;
            HudRenderUtil.line(client, graphics, text, x, 8);
        }
    }
}
