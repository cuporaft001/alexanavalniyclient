package dev.alexanavalniy.client.gui;

import dev.alexanavalniy.client.config.ConfigManager;
import dev.alexanavalniy.client.hud.HudRenderUtil;
import dev.alexanavalniy.client.module.HudModule;
import dev.alexanavalniy.client.module.ModuleManager;
import dev.alexanavalniy.client.module.ModuleSetting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.List;

/** A compact HUD layout editor: drag a module row to move that element on-screen. */
public final class HudEditorScreen extends Screen {
    private List<HudModule> modules = List.of();
    private HudModule dragging;
    private int lastMouseX;
    private int lastMouseY;
    private int scroll;

    public HudEditorScreen() {
        super(Component.literal("ALEXA NAVALNIY HUD EDITOR"));
    }

    @Override
    protected void init() {
        modules = ModuleManager.getModules().stream()
                .filter(HudModule.class::isInstance)
                .map(HudModule.class::cast)
                .toList();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics, mouseX, mouseY, delta);
        int left = Math.max(12, (width - 520) / 2);
        int top = Math.max(12, (height - 420) / 2);
        graphics.fill(left, top, left + 520, top + 420, 0xF0101012);
        graphics.fill(left, top, left + 520, top + 3, HudRenderUtil.RED);
        graphics.drawString(font, "HUD LAYOUT EDITOR", left + 16, top + 14, HudRenderUtil.WHITE, false);
        graphics.drawString(font, "DRAG A ROW TO MOVE ITS LIVE HUD ELEMENT  •  ESC TO SAVE",
                left + 16, top + 31, HudRenderUtil.RED, false);

        int rowY = top + 58;
        int rowHeight = 32;
        int visible = 10;
        for (int i = scroll; i < Math.min(modules.size(), scroll + visible); i++) {
            HudModule module = modules.get(i);
            ModuleSetting x = module.setting("hud-offset-x");
            ModuleSetting y = module.setting("hud-offset-y");
            int px = left + 16;
            int py = rowY + (i - scroll) * rowHeight;
            boolean selected = module == dragging;
            graphics.fill(px, py, px + 488, py + 27, selected ? 0xFF482029 : 0xFF201B1D);
            graphics.fill(px, py, px + 2, py + 27, module.isEnabled() ? HudRenderUtil.RED : 0xFF55494C);
            graphics.drawString(font, module.name(), px + 10, py + 9, HudRenderUtil.WHITE, false);
            String position = "X " + (x == null ? 0 : x.intValue()) + "   Y " + (y == null ? 0 : y.intValue());
            graphics.drawString(font, position, px + 360, py + 9, HudRenderUtil.RED, false);
        }
        graphics.drawString(font, "ENABLED HUD MODULES: " + ModuleManager.getEnabledHudModules().size()
                + " / " + modules.size(), left + 16, top + 394, 0xFFB7AEB0, false);
    }

    @Override
    public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubled) {
        if (event.button() != 0) return super.mouseClicked(event, doubled);
        int left = Math.max(12, (width - 520) / 2);
        int top = Math.max(12, (height - 420) / 2);
        int rowY = top + 58;
        int rowHeight = 32;
        for (int i = scroll; i < Math.min(modules.size(), scroll + 10); i++) {
            int py = rowY + (i - scroll) * rowHeight;
            if (event.x() >= left + 16 && event.x() <= left + 504
                    && event.y() >= py && event.y() <= py + 27) {
                dragging = modules.get(i);
                lastMouseX = (int) event.x();
                lastMouseY = (int) event.y();
                return true;
            }
        }
        return super.mouseClicked(event, doubled);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (dragging != null && button == 0) {
            ModuleSetting x = dragging.setting("hud-offset-x");
            ModuleSetting y = dragging.setting("hud-offset-y");
            if (x != null) x.setNumber(x.intValue() + (int) Math.round(mouseX - lastMouseX));
            if (y != null) y.setNumber(y.intValue() + (int) Math.round(mouseY - lastMouseY));
            lastMouseX = (int) mouseX;
            lastMouseY = (int) mouseY;
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && dragging != null) {
            dragging = null;
            ConfigManager.save();
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        scroll = Math.max(0, Math.min(Math.max(0, modules.size() - 10),
                scroll + (verticalAmount < 0 ? 1 : -1)));
        return true;
    }

    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
        if (event.key() == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) {
            ConfigManager.save();
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
