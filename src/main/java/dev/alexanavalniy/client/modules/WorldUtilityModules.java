package dev.alexanavalniy.client.modules;

import dev.alexanavalniy.client.hud.HudRenderUtil;
import dev.alexanavalniy.client.module.Category;
import dev.alexanavalniy.client.module.HudModule;
import dev.alexanavalniy.client.module.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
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
                new TargetVitalsModule(),
                new SafeHoleFinderModule(),
                new TunnelFinderModule(),
                new LightLevelModule(),
                new StorageClusterFinderModule(),
                new WaypointModule()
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

    /**
     * Finds strict 1x1 holes with obsidian or bedrock floors and four hard
     * walls. Only block states already present in the client world are used.
     */
    private static final class SafeHoleFinderModule extends HudModule {
        private int ticks;
        private List<String> holes = List.of();

        private SafeHoleFinderModule() {
            super("safe-hole-finder", "Safe Hole Finder",
                    "Finds nearby 1x1 holes with resistant floors and walls in loaded client world data.",
                    Category.WORLD, false);
        }

        @Override
        public void onClientTick(Minecraft client) {
            if (client.player == null || client.level == null) {
                ticks = 0;
                holes = List.of();
                return;
            }
            if (++ticks < 40) {
                return;
            }
            ticks = 0;

            var player = client.player;
            List<HoleHit> found = new ArrayList<>();
            for (int x = player.getBlockX() - 12; x <= player.getBlockX() + 12; x++) {
                for (int y = player.getBlockY() - 3; y <= player.getBlockY() + 3; y++) {
                    for (int z = player.getBlockZ() - 12; z <= player.getBlockZ() + 12; z++) {
                        BlockPos pos = new BlockPos(x, y, z);
                        if (!isSafeHole(client, pos)) {
                            continue;
                        }
                        double distance = player.distanceToSqr(
                                x + 0.5D, y + 0.5D, z + 0.5D);
                        found.add(new HoleHit(pos, distance));
                    }
                }
            }

            holes = found.stream()
                    .sorted(Comparator.comparingDouble(HoleHit::distanceSquared))
                    .limit(4)
                    .map(hit -> hit.position().getX() + " "
                            + hit.position().getY() + " " + hit.position().getZ()
                            + "  " + String.format(Locale.ROOT, "%.1fm",
                            Math.sqrt(hit.distanceSquared())))
                    .toList();
        }

        private static boolean isSafeHole(Minecraft client, BlockPos pos) {
            if (!client.level.getBlockState(pos).isAir()
                    || !client.level.getBlockState(pos.above()).isAir()
                    || !isResistant(client.level.getBlockState(pos.below()))) {
                return false;
            }

            for (Direction direction : Direction.Plane.HORIZONTAL) {
                BlockPos wall = pos.relative(direction);
                if (!isResistant(client.level.getBlockState(wall))
                        || !isResistant(client.level.getBlockState(wall.above()))) {
                    return false;
                }
            }
            return true;
        }

        private static boolean isResistant(BlockState state) {
            return state.is(Blocks.OBSIDIAN)
                    || state.is(Blocks.CRYING_OBSIDIAN)
                    || state.is(Blocks.BEDROCK);
        }

        @Override
        public void render(Minecraft client, GuiGraphics graphics) {
            int x = 8;
            int y = 425;
            HudRenderUtil.line(client, graphics, "SAFE HOLES  " + holes.size(), x, y);
            y += 20;
            for (String line : holes) {
                y = HudRenderUtil.line(client, graphics, line, x, y);
            }
        }

        private record HoleHit(BlockPos position, double distanceSquared) {
        }
    }

    /**
     * Looks for tunnel-like cross sections in a small bounded area around the
     * player. This is a local-world heuristic, not a remote chunk scanner.
     */
    private static final class TunnelFinderModule extends HudModule {
        private int ticks;
        private List<String> tunnels = List.of();

        private TunnelFinderModule() {
            super("tunnel-finder", "Tunnel Finder",
                    "Finds long, enclosed 2-block-high passages in nearby loaded blocks.",
                    Category.WORLD, false);
        }

        @Override
        public void onClientTick(Minecraft client) {
            if (client.player == null || client.level == null) {
                ticks = 0;
                tunnels = List.of();
                return;
            }
            if (++ticks < 80) {
                return;
            }
            ticks = 0;

            var player = client.player;
            int minX = player.getBlockX() - 8;
            int maxX = player.getBlockX() + 8;
            int minY = player.getBlockY() - 4;
            int maxY = player.getBlockY() + 2;
            int minZ = player.getBlockZ() - 8;
            int maxZ = player.getBlockZ() + 8;
            List<TunnelHit> hits = new ArrayList<>();

            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    int run = 0;
                    for (int x = minX; x <= maxX; x++) {
                        BlockPos pos = new BlockPos(x, y, z);
                        if (isTunnelCrossSection(client, pos, true)) {
                            run++;
                            if (run == 6) {
                                BlockPos start = new BlockPos(x - 5, y, z);
                                hits.add(new TunnelHit(start,
                                        player.distanceToSqr(start.getX() + 0.5D,
                                                start.getY() + 0.5D, start.getZ() + 0.5D)));
                            }
                        } else {
                            run = 0;
                        }
                    }
                }

                for (int x = minX; x <= maxX; x++) {
                    int run = 0;
                    for (int z = minZ; z <= maxZ; z++) {
                        BlockPos pos = new BlockPos(x, y, z);
                        if (isTunnelCrossSection(client, pos, false)) {
                            run++;
                            if (run == 6) {
                                BlockPos start = new BlockPos(x, y, z - 5);
                                hits.add(new TunnelHit(start,
                                        player.distanceToSqr(start.getX() + 0.5D,
                                                start.getY() + 0.5D, start.getZ() + 0.5D)));
                            }
                        } else {
                            run = 0;
                        }
                    }
                }
            }

            tunnels = hits.stream()
                    .sorted(Comparator.comparingDouble(TunnelHit::distanceSquared))
                    .limit(4)
                    .map(hit -> hit.position().getX() + " "
                            + hit.position().getY() + " " + hit.position().getZ()
                            + "  " + String.format(Locale.ROOT, "%.1fm",
                            Math.sqrt(hit.distanceSquared())))
                    .toList();
        }

        private static boolean isTunnelCrossSection(Minecraft client, BlockPos pos, boolean alongX) {
            if (!client.level.getBlockState(pos).isAir()
                    || !client.level.getBlockState(pos.above()).isAir()
                    || !client.level.getBlockState(pos.below()).blocksMotion()
                    || !client.level.getBlockState(pos.above(2)).blocksMotion()) {
                return false;
            }

            Direction firstSide = alongX ? Direction.NORTH : Direction.WEST;
            Direction secondSide = alongX ? Direction.SOUTH : Direction.EAST;
            return client.level.getBlockState(pos.relative(firstSide)).blocksMotion()
                    && client.level.getBlockState(pos.relative(secondSide)).blocksMotion();
        }

        @Override
        public void render(Minecraft client, GuiGraphics graphics) {
            int x = 8;
            int y = 525;
            HudRenderUtil.line(client, graphics, "TUNNEL CANDIDATES  " + tunnels.size(), x, y);
            y += 20;
            for (String line : tunnels) {
                y = HudRenderUtil.line(client, graphics, line, x, y);
            }
        }

        private record TunnelHit(BlockPos position, double distanceSquared) {
        }
    }

    private static final class LightLevelModule extends HudModule {
        private LightLevelModule() {
            super("light-level", "Light Level",
                    "Shows block and sky light at your current position.",
                    Category.HUD, false);
        }

        @Override
        public void render(Minecraft client, GuiGraphics graphics) {
            if (client.player == null || client.level == null) {
                return;
            }

            BlockPos position = client.player.blockPosition();
            int blockLight = client.level.getBrightness(LightLayer.BLOCK, position);
            int skyLight = client.level.getBrightness(LightLayer.SKY, position);
            String risk = blockLight <= 7 && skyLight <= 7 ? "LOW LIGHT" : "LIT";

            int x = client.getWindow().getGuiScaledWidth() - 150;
            int y = 346;
            HudRenderUtil.line(client, graphics, "LIGHT  BLOCK " + blockLight
                    + "  SKY " + skyLight + "  " + risk, x, y);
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

    /**
     * Finds dense groups of storage-like blocks in the local client world.
     * Each group is derived only from currently available block states.
     */
    private static final class StorageClusterFinderModule extends HudModule {
        private int ticks;
        private List<String> clusters = List.of();

        private StorageClusterFinderModule() {
            super("storage-cluster-finder", "Storage Cluster Finder",
                    "Finds local clusters of three or more storage/workstation blocks.",
                    Category.WORLD, false);
        }

        @Override
        public void onClientTick(Minecraft client) {
            if (client.player == null || client.level == null) {
                ticks = 0;
                clusters = List.of();
                return;
            }
            if (++ticks < 60) {
                return;
            }
            ticks = 0;

            Player player = client.player;
            List<BlockPos> positions = new ArrayList<>();
            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

            for (int x = player.getBlockX() - 16; x <= player.getBlockX() + 16; x++) {
                for (int y = player.getBlockY() - 8; y <= player.getBlockY() + 8; y++) {
                    for (int z = player.getBlockZ() - 16; z <= player.getBlockZ() + 16; z++) {
                        cursor.set(x, y, z);
                        if (isStorageLike(client.level.getBlockState(cursor))) {
                            positions.add(new BlockPos(x, y, z));
                        }
                    }
                }
            }

            List<ClusterHit> found = new ArrayList<>();
            for (BlockPos anchor : positions) {
                int count = 0;
                for (BlockPos candidate : positions) {
                    if (anchor.distSqr(candidate) <= 36.0D) {
                        count++;
                    }
                }
                if (count >= 3) {
                    double distance = player.distanceToSqr(
                            anchor.getX() + 0.5D, anchor.getY() + 0.5D, anchor.getZ() + 0.5D);
                    found.add(new ClusterHit(anchor, count, distance));
                }
            }

            clusters = found.stream()
                    .sorted(Comparator.comparingInt(ClusterHit::count).reversed()
                            .thenComparingDouble(ClusterHit::distanceSquared))
                    .limit(3)
                    .map(hit -> hit.count() + " blocks near "
                            + hit.position().getX() + " " + hit.position().getY() + " " + hit.position().getZ()
                            + "  " + String.format(Locale.ROOT, "%.1fm",
                            Math.sqrt(hit.distanceSquared())))
                    .toList();
        }

        private static boolean isStorageLike(BlockState state) {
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
                    || state.is(Blocks.ENCHANTING_TABLE)
                    || state.getBlock() instanceof ShulkerBoxBlock;
        }

        @Override
        public void render(Minecraft client, GuiGraphics graphics) {
            int x = 8;
            int y = 565;
            HudRenderUtil.line(client, graphics, "STORAGE CLUSTERS  " + clusters.size(), x, y);
            y += 20;
            for (String line : clusters) {
                y = HudRenderUtil.line(client, graphics, line, x, y);
            }
        }

        private record ClusterHit(BlockPos position, int count, double distanceSquared) {
        }
    }

    private static final class WaypointModule extends HudModule {
        private BlockPos waypoint;
        private String dimension;

        private WaypointModule() {
            super("waypoint", "Waypoint",
                    "Marks your current position when enabled and shows the distance to that point.",
                    Category.WORLD, false);
        }

        @Override
        public void onEnable(Minecraft client) {
            capturePosition(client);
        }

        @Override
        public void onClientTick(Minecraft client) {
            if (waypoint == null) {
                capturePosition(client);
            }
        }

        private void capturePosition(Minecraft client) {
            if (client == null || client.player == null || client.level == null) {
                return;
            }
            waypoint = client.player.blockPosition();
            dimension = client.level.dimension().identifier().getPath();
        }

        @Override
        public void onDisable(Minecraft client) {
            waypoint = null;
            dimension = null;
        }

        @Override
        public void render(Minecraft client, GuiGraphics graphics) {
            if (waypoint == null || client.player == null || client.level == null) {
                return;
            }

            String currentDimension = client.level.dimension().identifier().getPath();
            if (!currentDimension.equals(dimension)) {
                HudRenderUtil.line(client, graphics, "WAYPOINT  OTHER DIMENSION", 8, 465);
                return;
            }

            double distance = Math.sqrt(client.player.distanceToSqr(
                    waypoint.getX() + 0.5D, waypoint.getY() + 0.5D, waypoint.getZ() + 0.5D));
            String position = waypoint.getX() + " " + waypoint.getY() + " " + waypoint.getZ();
            HudRenderUtil.line(client, graphics,
                    String.format(Locale.ROOT, "WAYPOINT  %s  %.1fm", position, distance), 8, 465);
        }
    }
}
