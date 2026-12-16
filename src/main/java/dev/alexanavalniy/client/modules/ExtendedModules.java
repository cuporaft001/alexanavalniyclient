package dev.alexanavalniy.client.modules;

import dev.alexanavalniy.client.hud.HudRenderUtil;
import dev.alexanavalniy.client.module.Category;
import dev.alexanavalniy.client.module.HudModule;
import dev.alexanavalniy.client.module.Module;
import dev.alexanavalniy.client.module.ModuleSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class ExtendedModules {
    private ExtendedModules() {
    }

    public static List<Module> create() {
        return List.of(
                new StorageFinderModule(),
                new OreSurveyorModule(),
                new PlayerRadarModule(),
                new EntityFinderModule(),
                new MovementTelemetryModule(),
                new CrystalPvPHelperModule(),
                new PlacementAssistantModule()
        );
    }

    /**
     * Scans only block states already exposed by the local client world.
     * It does not inspect hidden chunk data or bypass server-side obfuscation.
     */
    private static final class StorageFinderModule extends HudModule {
        private int ticks;
        private int storageCount;
        private int spawnerCount;
        private List<String> nearest = List.of();

        private StorageFinderModule() {
            super("storage-finder", "Storage Finder",
                    "Surveys nearby loaded blocks for chests, barrels, dispensers and spawners.",
                    Category.WORLD, false);
            addSetting(ModuleSetting.integer("scan-radius", "Scan radius",
                    "Horizontal scan radius in loaded client blocks.", 12, 4, 24, 2));
        }

        @Override
        public void onClientTick(Minecraft client) {
            if (client.player == null || client.level == null) {
                storageCount = 0;
                spawnerCount = 0;
                nearest = List.of();
                ticks = 0;
                return;
            }

            if (++ticks < 40) {
                return;
            }
            ticks = 0;

            Player player = client.player;
            List<StorageHit> found = new ArrayList<>();
            int storages = 0;
            int spawners = 0;
            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

            int radius = setting("scan-radius").intValue();
            for (int x = player.getBlockX() - radius; x <= player.getBlockX() + radius; x++) {
                for (int y = player.getBlockY() - 8; y <= player.getBlockY() + 8; y++) {
                    for (int z = player.getBlockZ() - radius; z <= player.getBlockZ() + radius; z++) {
                        cursor.set(x, y, z);
                        BlockState state = client.level.getBlockState(cursor);

                        if (state.is(Blocks.SPAWNER)) {
                            spawners++;
                            found.add(new StorageHit(new BlockPos(x, y, z), "Spawner",
                                    player.distanceToSqr(x + 0.5D, y + 0.5D, z + 0.5D)));
                        } else if (isStorage(state)) {
                            storages++;
                            found.add(new StorageHit(new BlockPos(x, y, z), "Storage",
                                    player.distanceToSqr(x + 0.5D, y + 0.5D, z + 0.5D)));
                        }
                    }
                }
            }

            storageCount = storages;
            spawnerCount = spawners;
            nearest = found.stream()
                    .sorted(Comparator.comparingDouble(StorageHit::distanceSquared))
                    .limit(3)
                    .map(hit -> hit.label() + "  " + hit.position().getX() + " "
                            + hit.position().getY() + " " + hit.position().getZ()
                            + "  " + String.format(Locale.ROOT, "%.1fm", Math.sqrt(hit.distanceSquared())))
                    .toList();
        }

        private static boolean isStorage(BlockState state) {
            return state.is(Blocks.CHEST)
                    || state.is(Blocks.TRAPPED_CHEST)
                    || state.is(Blocks.ENDER_CHEST)
                    || state.is(Blocks.BARREL)
                    || state.is(Blocks.DISPENSER)
                    || state.is(Blocks.DROPPER)
                    || state.is(Blocks.HOPPER)
                    || state.is(Blocks.FURNACE)
                    || state.is(Blocks.BLAST_FURNACE)
                    || state.is(Blocks.SMOKER)
                    || state.is(Blocks.BREWING_STAND)
                    || state.is(Blocks.BEACON)
                    || state.is(Blocks.ENCHANTING_TABLE);
        }

        @Override
        public void render(Minecraft client, GuiGraphics graphics) {
            int x = 8;
            int y = 190;
            HudRenderUtil.line(client, graphics, "WORLD SURVEY", x, y);
            y += 20;
            HudRenderUtil.line(client, graphics, "STORAGE  " + storageCount + "   SPAWNERS  " + spawnerCount, x, y);
            y += 20;
            for (String line : nearest) {
                y = HudRenderUtil.line(client, graphics, line, x, y);
            }
        }

        private record StorageHit(BlockPos position, String label, double distanceSquared) {
        }
    }

    /**
     * Searches the client-known block states around the player. Server-side
     * ore obfuscation remains effective because no hidden data is requested.
     */
    private static final class OreSurveyorModule extends HudModule {
        private int ticks;
        private List<String> nearest = List.of();
        private int oreCount;

        private OreSurveyorModule() {
            super("ore-surveyor", "Ore Surveyor",
                    "Finds ore blocks in nearby loaded client world data; does not bypass anti-xray.",
                    Category.WORLD, false);
            addSetting(ModuleSetting.integer("scan-radius", "Scan radius",
                    "Horizontal scan radius in loaded client blocks.", 8, 4, 16, 2));
        }

        @Override
        public void onClientTick(Minecraft client) {
            if (client.player == null || client.level == null) {
                nearest = List.of();
                oreCount = 0;
                ticks = 0;
                return;
            }

            if (++ticks < 60) {
                return;
            }
            ticks = 0;

            Player player = client.player;
            List<OreHit> found = new ArrayList<>();
            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

            int radius = setting("scan-radius").intValue();
            for (int x = player.getBlockX() - radius; x <= player.getBlockX() + radius; x++) {
                for (int y = player.getBlockY() - 6; y <= player.getBlockY() + 6; y++) {
                    for (int z = player.getBlockZ() - radius; z <= player.getBlockZ() + radius; z++) {
                        cursor.set(x, y, z);
                        BlockState state = client.level.getBlockState(cursor);
                        String name = oreName(state);
                        if (name != null) {
                            found.add(new OreHit(name, new BlockPos(x, y, z),
                                    player.distanceToSqr(x + 0.5D, y + 0.5D, z + 0.5D)));
                        }
                    }
                }
            }

            oreCount = found.size();
            nearest = found.stream()
                    .sorted(Comparator.comparingDouble(OreHit::distanceSquared))
                    .limit(3)
                    .map(hit -> hit.name() + "  " + hit.position().getX() + " "
                            + hit.position().getY() + " " + hit.position().getZ())
                    .toList();
        }

        private static String oreName(BlockState state) {
            if (state.is(Blocks.DIAMOND_ORE) || state.is(Blocks.DEEPSLATE_DIAMOND_ORE)) return "Diamond";
            if (state.is(Blocks.EMERALD_ORE) || state.is(Blocks.DEEPSLATE_EMERALD_ORE)) return "Emerald";
            if (state.is(Blocks.ANCIENT_DEBRIS)) return "Ancient Debris";
            if (state.is(Blocks.GOLD_ORE) || state.is(Blocks.DEEPSLATE_GOLD_ORE)) return "Gold";
            if (state.is(Blocks.IRON_ORE) || state.is(Blocks.DEEPSLATE_IRON_ORE)) return "Iron";
            if (state.is(Blocks.COPPER_ORE) || state.is(Blocks.DEEPSLATE_COPPER_ORE)) return "Copper";
            if (state.is(Blocks.LAPIS_ORE) || state.is(Blocks.DEEPSLATE_LAPIS_ORE)) return "Lapis";
            if (state.is(Blocks.REDSTONE_ORE) || state.is(Blocks.DEEPSLATE_REDSTONE_ORE)) return "Redstone";
            return null;
        }

        @Override
        public void render(Minecraft client, GuiGraphics graphics) {
            int x = 8;
            int y = 284;
            HudRenderUtil.line(client, graphics, "ORE SURVEY  " + oreCount, x, y);
            y += 20;
            for (String line : nearest) {
                y = HudRenderUtil.line(client, graphics, line, x, y);
            }
        }

        private record OreHit(String name, BlockPos position, double distanceSquared) {
        }
    }

    private static final class PlayerRadarModule extends HudModule {
        private int ticks;
        private List<String> players = List.of();
        private List<RadarEntry> radarPlayers = List.of();

        private PlayerRadarModule() {
            super("player-radar", "Player Radar",
                    "Shows a top-down radar and a list of nearby loaded players within 96 blocks.",
                    Category.RENDER, false);
        }

        @Override
        public void onClientTick(Minecraft client) {
            if (client.player == null || client.level == null) {
                players = List.of();
                radarPlayers = List.of();
                ticks = 0;
                return;
            }
            if (++ticks < 10) {
                return;
            }
            ticks = 0;

            Player self = client.player;
            radarPlayers = client.level.players().stream()
                    .filter(player -> player != self && player.isAlive())
                    .map(player -> new RadarEntry(player.getDisplayName().getString(),
                            self.distanceTo(player), player.getBlockX(), player.getBlockY(), player.getBlockZ(),
                            player.getX() - self.getX(), player.getZ() - self.getZ()))
                    .filter(entry -> entry.distance() <= 96.0F)
                    .sorted(Comparator.comparingDouble(RadarEntry::distance))
                    .limit(8)
                    .toList();

            players = radarPlayers.stream()
                    .limit(5)
                    .map(entry -> entry.name() + "  " + String.format(Locale.ROOT, "%.1fm", entry.distance())
                            + "  [" + entry.x() + " " + entry.y() + " " + entry.z() + "]")
                    .toList();
        }

        @Override
        public void render(Minecraft client, GuiGraphics graphics) {
            int screenWidth = client.getWindow().getGuiScaledWidth();
            int radarX = screenWidth - 124;
            int radarY = 42;
            int centerX = radarX + 56;
            int centerY = radarY + 56;
            int radius = 46;

            graphics.fill(radarX, radarY, radarX + 112, radarY + 112, 0xD9101012);
            graphics.fill(radarX, radarY, radarX + 112, radarY + 2, HudRenderUtil.RED);
            graphics.fill(centerX, radarY + 7, centerX + 1, radarY + 105, 0xFF51484B);
            graphics.fill(radarX + 7, centerY, radarX + 105, centerY + 1, 0xFF51484B);
            graphics.drawString(client.font, "N", centerX - 2, radarY + 5, HudRenderUtil.WHITE, false);

            for (RadarEntry entry : radarPlayers) {
                int dotX = centerX + (int) Math.round(entry.offsetX() / 96.0D * radius);
                int dotY = centerY + (int) Math.round(entry.offsetZ() / 96.0D * radius);
                graphics.fill(dotX - 2, dotY - 2, dotX + 3, dotY + 3, HudRenderUtil.RED);
            }

            graphics.fill(centerX - 2, centerY - 2, centerX + 3, centerY + 3, HudRenderUtil.WHITE);

            int x = screenWidth - 210;
            int y = 164;
            HudRenderUtil.line(client, graphics, "PLAYER RADAR  " + radarPlayers.size(), x, y);
            y += 20;
            for (String line : players) {
                y = HudRenderUtil.line(client, graphics, line, x, y);
            }
        }

        private record RadarEntry(String name, float distance, int x, int y, int z,
                                  double offsetX, double offsetZ) {
        }
    }

    /**
     * Lists loaded living entities visible to the client within a small radius.
     * This is a local information panel; it does not inspect remote chunk data.
     */
    private static final class EntityFinderModule extends HudModule {
        private int ticks;
        private List<String> entities = List.of();
        private int total;

        private EntityFinderModule() {
            super("entity-finder", "Entity Finder",
                    "Lists nearby loaded living entities with distance and coordinates.",
                    Category.RENDER, false);
            addSetting(ModuleSetting.decimal("nearby-range", "Nearby range",
                    "Maximum distance for loaded living entities.", 48.0D, 8.0D, 64.0D, 4.0D));
        }

        @Override
        public void onClientTick(Minecraft client) {
            if (client.player == null || client.level == null) {
                ticks = 0;
                entities = List.of();
                total = 0;
                return;
            }

            if (++ticks < 10) {
                return;
            }
            ticks = 0;

            Player self = client.player;
            List<EntityEntry> found = new ArrayList<>();
            for (Entity entity : client.level.entitiesForRendering()) {
                if (!(entity instanceof LivingEntity living) || living == self || !living.isAlive()) {
                    continue;
                }

                double distance = self.distanceTo(living);
                if (distance > setting("nearby-range").doubleValue()) {
                    continue;
                }

                found.add(new EntityEntry(living.getDisplayName().getString(), distance,
                        living.getBlockX(), living.getBlockY(), living.getBlockZ()));
            }

            total = found.size();
            entities = found.stream()
                    .sorted(Comparator.comparingDouble(EntityEntry::distance))
                    .limit(6)
                    .map(entry -> entry.name() + "  "
                            + String.format(Locale.ROOT, "%.1fm", entry.distance())
                            + "  [" + entry.x() + " " + entry.y() + " " + entry.z() + "]")
                    .toList();
        }

        @Override
        public void render(Minecraft client, GuiGraphics graphics) {
            int x = client.getWindow().getGuiScaledWidth() - 230;
            int y = 285;
            HudRenderUtil.line(client, graphics, "ENTITY FINDER  " + total, x, y);
            y += 20;
            for (String line : entities) {
                y = HudRenderUtil.line(client, graphics, line, x, y);
            }
        }

        private record EntityEntry(String name, double distance, int x, int y, int z) {
        }
    }

    private static final class MovementTelemetryModule extends HudModule {
        private MovementTelemetryModule() {
            super("movement-telemetry", "Movement Telemetry",
                    "Displays horizontal and vertical speed, ground state and fall distance.",
                    Category.MOVEMENT, false);
        }

        @Override
        public void render(Minecraft client, GuiGraphics graphics) {
            if (client.player == null) {
                return;
            }

            var velocity = client.player.getDeltaMovement();
            double horizontalSpeed = Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z) * 20.0D;
            double verticalSpeed = velocity.y * 20.0D;
            String state = client.player.onGround() ? "GROUND"
                    : client.player.isFallFlying() ? "ELYTRA"
                    : client.player.isInWater() ? "WATER" : "AIR";

            int x = client.getWindow().getGuiScaledWidth() - 190;
            int y = 222;
            HudRenderUtil.line(client, graphics, "MOVEMENT  " + state, x, y);
            y += 20;
            HudRenderUtil.line(client, graphics,
                    String.format(Locale.ROOT, "H  %.2f m/s   V  %.2f m/s", horizontalSpeed, verticalSpeed), x, y);
            y += 20;
            HudRenderUtil.line(client, graphics,
                    String.format(Locale.ROOT, "FALL  %.1fm   SPRINT  %s",
                            client.player.fallDistance, client.player.isSprinting() ? "ON" : "OFF"), x, y);
        }
    }

    private static final class CrystalPvPHelperModule extends HudModule {
        private CrystalPvPHelperModule() {
            super("crystal-pvp-helper", "Crystal PvP Helper",
                    "Displays core Crystal PvP supplies without automating attacks or packet timing.",
                    Category.COMBAT, false);
        }

        @Override
        public void render(Minecraft client, GuiGraphics graphics) {
            if (client.player == null) {
                return;
            }

            int crystals = count(client, Items.END_CRYSTAL);
            int obsidian = count(client, Items.OBSIDIAN);
            int anchors = count(client, Items.RESPAWN_ANCHOR);
            int glowstone = count(client, Items.GLOWSTONE);
            int totems = count(client, Items.TOTEM_OF_UNDYING);
            int x = 8;
            int y = 222;
            HudRenderUtil.line(client, graphics, "CRYSTAL KIT", x, y);
            y += 20;
            HudRenderUtil.line(client, graphics,
                    "CR  " + crystals + "   OBS  " + obsidian + "   ANCHOR  " + anchors, x, y);
            y += 20;
            HudRenderUtil.line(client, graphics,
                    "GLOW  " + glowstone + "   TOTEM  " + totems, x, y);
        }

        private static int count(Minecraft client, Item item) {
            int total = 0;
            for (int slot = 0; slot < 36; slot++) {
                ItemStack stack = client.player.getInventory().getItem(slot);
                if (stack.is(item)) {
                    total += stack.getCount();
                }
            }
            ItemStack offhand = client.player.getOffhandItem();
            if (offhand.is(item)) {
                total += offhand.getCount();
            }
            return total;
        }
    }

    private static final class PlacementAssistantModule extends HudModule {
        private PlacementAssistantModule() {
            super("placement-assistant", "Placement Assistant",
                    "Shows the targeted block face and the adjacent position for manual building.",
                    Category.AUTOMATION, false);
        }

        @Override
        public void render(Minecraft client, GuiGraphics graphics) {
            if (client.player == null || !(client.hitResult instanceof BlockHitResult hit)) {
                return;
            }

            BlockPos target = hit.getBlockPos().relative(hit.getDirection());
            ItemStack held = client.player.getMainHandItem();
            String itemName = held.isEmpty() ? "Empty hand" : held.getHoverName().getString();

            int x = 8;
            int y = client.getWindow().getGuiScaledHeight() - 82;
            HudRenderUtil.line(client, graphics, "BUILD ASSIST  " + itemName, x, y);
            y += 20;
            HudRenderUtil.line(client, graphics,
                    "FACE  " + hit.getDirection().name() + "   PLACE  "
                            + target.getX() + " " + target.getY() + " " + target.getZ(), x, y);
        }
    }
}
