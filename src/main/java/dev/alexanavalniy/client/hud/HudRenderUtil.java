package dev.alexanavalniy.client.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class HudRenderUtil {
    public static final int RED = 0xFFE32636;
    public static final int WHITE = 0xFFF4F0F0;
    public static final int MUTED = 0xFFB7AEB0;
    private static final int PANEL = 0xC9101012;

    private HudRenderUtil() {
    }

    public static int line(Minecraft client, GuiGraphics graphics, String text, int x, int y) {
        int width = client.font.width(text) + 14;
        graphics.fill(x, y, x + width, y + 17, PANEL);
        graphics.fill(x, y, x + 2, y + 17, RED);
        graphics.drawString(client.font, text, x + 7, y + 5, WHITE, false);
        return y + 20;
    }

    public static void key(Minecraft client, GuiGraphics graphics, String label, boolean pressed, int x, int y, int width) {
        int color = pressed ? 0xFFE32636 : 0xC9101012;
        graphics.fill(x, y, x + width, y + 22, color);
        graphics.fill(x, y, x + width, y + 1, pressed ? 0xFFFF7882 : 0xFF40383A);
        int textWidth = client.font.width(label);
        graphics.drawString(client.font, label, x + (width - textWidth) / 2, y + 7, WHITE, false);
    }
}
