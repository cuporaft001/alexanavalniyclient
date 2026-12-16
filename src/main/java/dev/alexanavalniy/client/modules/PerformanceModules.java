package dev.alexanavalniy.client.modules;

import dev.alexanavalniy.client.hud.HudRenderUtil;
import dev.alexanavalniy.client.module.Category;
import dev.alexanavalniy.client.module.HudModule;
import dev.alexanavalniy.client.module.Module;
import dev.alexanavalniy.client.module.ModuleManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.List;
import java.util.Locale;

public final class PerformanceModules {
    private PerformanceModules() {
    }

    public static List<Module> create() {
        return List.of(new PerformanceMonitorModule());
    }

    private static final class PerformanceMonitorModule extends HudModule {
        private PerformanceMonitorModule() {
            super("performance-monitor", "Performance Monitor",
                    "Displays FPS, estimated frame time, Java memory use and active module count.",
                    Category.PERFORMANCE, false);
        }

        @Override
        public void render(Minecraft client, GuiGraphics graphics) {
            int fps = Math.max(0, client.getFps());
            double frameTime = fps > 0 ? 1000.0D / fps : 0.0D;

            Runtime runtime = Runtime.getRuntime();
            long usedMb = (runtime.totalMemory() - runtime.freeMemory()) / (1024L * 1024L);
            long maxMb = runtime.maxMemory() / (1024L * 1024L);

            int x = client.getWindow().getGuiScaledWidth() - 190;
            int y = 58;
            HudRenderUtil.line(client, graphics, "PERFORMANCE", x, y);
            y += 20;
            HudRenderUtil.line(client, graphics,
                    String.format(Locale.ROOT, "FPS  %d  /  %.1f ms", fps, frameTime), x, y);
            y += 20;
            HudRenderUtil.line(client, graphics,
                    String.format(Locale.ROOT, "RAM  %d / %d MB", usedMb, maxMb), x, y);
            y += 20;
            HudRenderUtil.line(client, graphics,
                    "MODULES  " + ModuleManager.getEnabledModules().size()
                            + " / " + ModuleManager.getModules().size(), x, y);
        }
    }
}
