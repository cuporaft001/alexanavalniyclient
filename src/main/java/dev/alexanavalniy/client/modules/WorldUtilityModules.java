package dev.alexanavalniy.client.modules;

import dev.alexanavalniy.client.hud.HudRenderUtil;
import dev.alexanavalniy.client.module.Category;
import dev.alexanavalniy.client.module.HudModule;
import dev.alexanavalniy.client.module.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.EntityHitResult;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public final class WorldUtilityModules {
    private WorldUtilityModules() {
    }

    public static List<Module> create() {
        return List.of(
                new CropSurveyorModule(),
                new WorldInfoModule(),
                new ChunkCoordinatesModule(),
                new TargetVitalsModule()
        );
    }

    /**
     * Finds mature crops in the locally available world around the player.
     * The scan runs every two seconds and never requests unloaded chunks.
     */
    private static final class CropSurveyorModule extends HudModule {
        private int ticks;
        private int matureCrops;
        private List<String> nearest = List.of();

        private CropSurveyorModule() {
            super("crop-surveyor", "Crop Surveyor",
                    "Counts mature crops within 10 blocks and lists the nearest harvest positions.",
                    Category.WORLD, false);
        }

        @Override
        public void onClientTick(Minecraft client) {
            if (client.player == null || client.level == null) {
                ticks = 0;
                matureCrops = 0;
                nearest = List.of();
                return;
            }

            if (++ticks < 40) {
                return;
            }
            ticks = 0;

            var player = client.player;
            List<CropHit> found = new ArrayList<>();
            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

            for (int x = player.getBlockX() - 10; x <= player.getBlockX() + 10; x++) {
                for (int y = player.getBlockY() - 5; y <= player.getBlockY() + 5; y++) {
                    for (int z = player.getBlockZ() - 10; z <= player.getBlockZ() + 10; z++) {
                        cursor.set(x, y, z);
                        BlockState state = client.level.getBlockState(cursor);
                        if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)) {
                            double distance = player.distanceToSqr(
                                    x + 0.5D, y + 0.5D, z + 0.5D);
                            found.add(new CropHit(new BlockPos(x, y, z), distance));
                        }
                    }
                }
            }

            matureCrops = found.size();
            nearest = found.stream()
                    .sorted(Comparator.comparingDouble(CropHit::distanceSquared))
                    .limit(3)
                    .map(hit -> hit.position().getX() + " "
                            + hit.position().getY() + " " + hit.position().getZ()
                            + "  " + String.format(Locale.ROOT, "%.1fm",
                            Math.sqrt(hit.distanceSquared())))
                    .toList();
        }

        @Override
        public void render(Minecraft client, GuiGraphics graphics) {
            int x = 8;
            int y = 365;
            HudRenderUtil.line(client, graphics, "CROP SURVEY  " + matureCrops + " READY", x, y);
            y += 20;
            for (String line : nearest) {
                y = HudRenderUtil.line(client, graphics, line, x, y);
            }
        }

        private record CropHit(BlockPos position, double distanceSquared) {
        }
    }

    private static final class WorldInfoModule extends HudModule {
        private WorldInfoModule() {
            super("world-info", "World Info",
                    "Displays dimension, biome, world time and weather.",
                    Category.WORLD, false);
        }

        @Override
        public void render(Minecraft client, GuiGraphics graphics) {
            if (client.player == null || client.level == null) {
                return;
            }

            var level = client.level;
            var biomeKey = level.getBiome(client.player.blockPosition()).unwrapKey();
            String biome = biomeKey.map(key -> key.identifier().getPath()).orElse("unknown");
            String dimension = level.dimension().identifier().getPath();
            long time = Math.floorMod(level.getDayTime(), 24000L);
            long hour = (time / 1000L + 6L) % 24L;
            long minute = (time % 1000L) * 60L / 1000L;
            String weather = level.isThundering() ? "THUNDER"
                    : level.isRaining() ? "RAIN" : "CLEAR";

            String info = String.format(Locale.ROOT, "%02d:%02d  %s", hour, minute, weather);
            int x = client.getWindow().getGuiScaledWidth() - 190;
            int y = 306;
            HudRenderUtil.line(client, graphics, "DIM  " + dimension, x, y);
            y += 20;
            HudRenderUtil.line(client, graphics, "BIOME  " + biome, x, y);
            y += 20;
            HudRenderUtil.line(client, graphics, info, x, y);
        }
    }

    private static final class ChunkCoordinatesModule extends HudModule {
        private ChunkCoordinatesModule() {
            super("chunk-coordinates", "Chunk Coordinates",
                    "Shows chunk, region and in-chunk coordinates for your current position.",
                    Category.WORLD, false);
        }

        @Override
        public void render(Minecraft client, GuiGraphics graphics) {
            if (client.player == null) {
                return;
            }

            int blockX = client.player.getBlockX();
            int blockZ = client.player.getBlockZ();
            int chunkX = Math.floorDiv(blockX, 16);
            int chunkZ = Math.floorDiv(blockZ, 16);
            int regionX = Math.floorDiv(chunkX, 32);
            int regionZ = Math.floorDiv(chunkZ, 32);
            int localX = Math.floorMod(blockX, 16);
            int localZ = Math.floorMod(blockZ, 16);

            String line = "CHUNK  " + chunkX + " " + chunkZ
                    + "   LOCAL  " + localX + " " + localZ;
            String region = "REGION  " + regionX + " " + regionZ;
            int x = 8;
            int y = 306;
            HudRenderUtil.line(client, graphics, line, x, y);
            HudRenderUtil.line(client, graphics, region, x, y + 20);
        }
    }

    private static final class TargetVitalsModule extends HudModule {
        private TargetVitalsModule() {
            super("target-vitals", "Target Vitals",
                    "Shows the targeted living entity's health, absorption, armor and distance.",
                    Category.COMBAT, false);
        }

        @Override
        public void render(Minecraft client, GuiGraphics graphics) {
            if (client.player == null || !(client.hitResult instanceof EntityHitResult hit)
                    || !(hit.getEntity() instanceof LivingEntity target)
                    || !target.isAlive() || target == client.player) {
                return;
            }

            String name = target.getDisplayName().getString();
            int health = Math.max(0, Math.round(target.getHealth()));
            int maxHealth = Math.max(1, Math.round(target.getMaxHealth()));
            int absorption = Math.max(0, Math.round(target.getAbsorptionAmount()));
            int armor = Math.max(0, (int) Math.round(target.getAttributeValue(
                    net.minecraft.world.entity.ai.attributes.Attributes.ARMOR)));
            double distance = client.player.distanceTo(target);

            int x = 8;
            int y = client.getWindow().getGuiScaledHeight() / 2 - 24;
            HudRenderUtil.line(client, graphics, "VITALS  " + name, x, y);
            y += 20;
            HudRenderUtil.line(client, graphics,
                    "HP  " + health + "/" + maxHealth + "  ABS  " + absorption
                            + "  ARMOR  " + armor, x, y);
            HudRenderUtil.line(client, graphics,
                    String.format(Locale.ROOT, "DISTANCE  %.1fm", distance), x, y + 20);
        }
    }
}
