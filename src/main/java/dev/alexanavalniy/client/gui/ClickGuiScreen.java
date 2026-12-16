package dev.alexanavalniy.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.alexanavalniy.client.config.ConfigManager;
import dev.alexanavalniy.client.hud.HudRenderUtil;
import dev.alexanavalniy.client.module.Category;
import dev.alexanavalniy.client.module.Module;
import dev.alexanavalniy.client.module.ModuleManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public final class ClickGuiScreen extends Screen {
    private static final int PANEL_WIDTH = 610;
    private static final int PANEL_HEIGHT = 390;
    private static final int PANEL_COLOR = 0xF0101012;
    private static final int CARD_COLOR = 0xFF1D1A1C;
    private static final int ACTIVE_COLOR = 0xFF32171B;
    private static final int MUTED_COLOR = 0xFFB7AEB0;

    private Category selectedCategory = Category.COMBAT;
    private Module bindingModule;
    private int moduleScroll;
    private int panelLeft;
    private int panelTop;

    public ClickGuiScreen() {
        super(Component.literal("ALEXA NAVALNIY CLIENT"));
    }

    @Override
    protected void init() {
        panelLeft = Math.max(10, (width - PANEL_WIDTH) / 2);
        panelTop = Math.max(10, (height - PANEL_HEIGHT) / 2);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics, mouseX, mouseY, delta);

        int right = panelLeft + PANEL_WIDTH;
        int bottom = panelTop + PANEL_HEIGHT;
        graphics.fill(panelLeft, panelTop, right, bottom, PANEL_COLOR);
        graphics.fill(panelLeft, panelTop, right, panelTop + 3, HudRenderUtil.RED);
        graphics.fill(panelLeft + 138, panelTop + 48, panelLeft + 139, bottom - 16, 0xFF393033);

        graphics.drawString(font, "ALEXA NAVALNIY", panelLeft + 18, panelTop + 15,
                HudRenderUtil.WHITE, false);
        graphics.drawString(font, "CLIENT  /  1.21.11  /  FABRIC", panelLeft + 18, panelTop + 30,
                HudRenderUtil.RED, false);

        String headerAction = bindingModule == null
                ? "RIGHT SHIFT"
                : "BIND: " + bindingModule.name();
        graphics.drawString(font, headerAction,
                right - font.width(headerAction) - 18, panelTop + 20,
                bindingModule == null ? MUTED_COLOR : HudRenderUtil.RED, false);

        drawCategories(graphics, mouseX, mouseY);
        drawModules(graphics, mouseX, mouseY);

        graphics.drawString(font, "LMB toggle   •   RMB bind   •   wheel scroll   •   ESC clear",
                panelLeft + 154, bottom - 25, MUTED_COLOR, false);
    }

    private void drawCategories(GuiGraphics graphics, int mouseX, int mouseY) {
        int x = panelLeft + 14;
        int y = panelTop + 62;
        for (Category category : Category.values()) {
            boolean selected = category == selectedCategory;
            boolean hovered = inside(mouseX, mouseY, x, y, 112, 25);
            int background = selected ? ACTIVE_COLOR : (hovered ? 0xFF292326 : 0xFF191719);
            graphics.fill(x, y, x + 112, y + 25, background);
            if (selected) {
                graphics.fill(x, y, x + 3, y + 25, HudRenderUtil.RED);
            }
            graphics.drawString(font, category.title(), x + 11, y + 9,
                    selected ? HudRenderUtil.WHITE : MUTED_COLOR, false);
            y += 31;
        }

        graphics.fill(x, panelTop + PANEL_HEIGHT - 54, x + 112, panelTop + PANEL_HEIGHT - 53, 0xFF393033);
        graphics.drawString(font, ModuleManager.getModules().size() + " MODULES",
                x + 2, panelTop + PANEL_HEIGHT - 41, HudRenderUtil.RED, false);
        graphics.drawString(font, "CRIMSON BUILD", x + 2, panelTop + PANEL_HEIGHT - 27,
                MUTED_COLOR, false);
    }

    private void drawModules(GuiGraphics graphics, int mouseX, int mouseY) {
        List<Module> modules = ModuleManager.getModules(selectedCategory);
        int startX = panelLeft + 154;
        int startY = panelTop + 62;
        int cardWidth = 212;
        int cardHeight = 53;
        int gapX = 12;
        int gapY = 10;
        int totalRows = (modules.size() + 1) / 2;
        int visibleRows = 4;
        int maxScroll = Math.max(0, totalRows - visibleRows);
        moduleScroll = Math.max(0, Math.min(moduleScroll, maxScroll));

        graphics.drawString(font, selectedCategory.title().toUpperCase(), startX, panelTop + 47,
                HudRenderUtil.WHITE, false);
        graphics.drawString(font, modules.size() + " MODULES", panelLeft + PANEL_WIDTH - 100,
                panelTop + 47, MUTED_COLOR, false);

        if (modules.isEmpty()) {
            graphics.drawString(font, "No modules in this category yet.", startX, startY + 8,
                    MUTED_COLOR, false);
            return;
        }

        for (int index = 0; index < modules.size(); index++) {
            Module module = modules.get(index);
            int column = index % 2;
            int row = index / 2 - moduleScroll;
            if (row < 0 || row >= visibleRows) {
                continue;
            }

            int x = startX + column * (cardWidth + gapX);
            int y = startY + row * (cardHeight + gapY);
            boolean hovered = inside(mouseX, mouseY, x, y, cardWidth, cardHeight);
            int background = module.isEnabled() ? ACTIVE_COLOR : CARD_COLOR;
            if (hovered) {
                background = module.isEnabled() ? 0xFF452027 : 0xFF292326;
            }
            graphics.fill(x, y, x + cardWidth, y + cardHeight, background);
            graphics.fill(x, y, x + 2, y + cardHeight,
                    module.isEnabled() ? HudRenderUtil.RED : 0xFF51484B);

            String state = module.isEnabled() ? "ON" : "OFF";
            int stateColor = module.isEnabled() ? HudRenderUtil.RED : MUTED_COLOR;
            graphics.drawString(font, module.name(), x + 11, y + 9, HudRenderUtil.WHITE, false);
            graphics.drawString(font, state, x + cardWidth - font.width(state) - 10,
                    y + 9, stateColor, false);

            String keyName = module.keybind() == Module.UNBOUND
                    ? "UNBOUND"
                    : InputConstants.Type.KEYSYM.getOrCreate(module.keybind()).getDisplayName().getString();
            String keyLabel = "KEY " + keyName;
            graphics.drawString(font, keyLabel,
                    x + cardWidth - font.width(keyLabel) - 10, y + 27, MUTED_COLOR, false);
            drawTrimmedDescription(graphics, module.description(), x + 11, y + 27,
                    cardWidth - font.width(keyLabel) - 34, MUTED_COLOR);
        }

        if (maxScroll > 0) {
            int trackX = panelLeft + PANEL_WIDTH - 7;
            int trackY = startY;
            int trackHeight = visibleRows * (cardHeight + gapY) - gapY;
            int thumbHeight = Math.max(22, trackHeight * visibleRows / totalRows);
            int thumbTravel = trackHeight - thumbHeight;
            int thumbY = trackY + (maxScroll == 0 ? 0
                    : (thumbTravel * moduleScroll / maxScroll));
            graphics.fill(trackX, trackY, trackX + 3, trackY + trackHeight, 0xFF393033);
            graphics.fill(trackX, thumbY, trackX + 3, thumbY + thumbHeight, HudRenderUtil.RED);
        }
    }

    private void drawTrimmedDescription(GuiGraphics graphics, String description,
                                        int x, int y, int maxWidth, int color) {
        String shown = description;
        while (font.width(shown) > maxWidth && shown.length() > 5) {
            shown = shown.substring(0, shown.length() - 2);
        }
        if (!shown.equals(description)) {
            shown = shown.substring(0, Math.max(0, shown.length() - 3)) + "...";
        }
        graphics.drawString(font, shown, x, y, color, false);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        double mouseX = event.x();
        double mouseY = event.y();
        if (event.button() != 0 && event.button() != 1) {
            return super.mouseClicked(event, doubled);
        }

        int categoryX = panelLeft + 14;
        int categoryY = panelTop + 62;
        if (event.button() == 0) {
            for (Category category : Category.values()) {
                if (inside(mouseX, mouseY, categoryX, categoryY, 112, 25)) {
                    selectedCategory = category;
                    bindingModule = null;
                    moduleScroll = 0;
                    return true;
                }
                categoryY += 31;
            }
        }

        List<Module> modules = ModuleManager.getModules(selectedCategory);
        int startX = panelLeft + 154;
        int startY = panelTop + 62;
        int cardWidth = 212;
        int cardHeight = 53;
        int gapX = 12;
        int gapY = 10;
        int visibleRows = 4;
        int totalRows = (modules.size() + 1) / 2;
        int maxScroll = Math.max(0, totalRows - visibleRows);
        moduleScroll = Math.max(0, Math.min(moduleScroll, maxScroll));

        for (int index = 0; index < modules.size(); index++) {
            int column = index % 2;
            int row = index / 2 - moduleScroll;
            if (row < 0 || row >= visibleRows) {
                continue;
            }

            int x = startX + column * (cardWidth + gapX);
            int y = startY + row * (cardHeight + gapY);
            if (inside(mouseX, mouseY, x, y, cardWidth, cardHeight)) {
                Module module = modules.get(index);
                if (event.button() == 1) {
                    bindingModule = module;
                    return true;
                }

                module.toggle(Minecraft.getInstance());
                ConfigManager.save();
                return true;
            }
        }
        return super.mouseClicked(event, doubled);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount,
                                 double verticalAmount) {
        int gridLeft = panelLeft + 145;
        int gridTop = panelTop + 50;
        int gridRight = panelLeft + PANEL_WIDTH - 8;
        int gridBottom = panelTop + PANEL_HEIGHT - 38;
        if (inside(mouseX, mouseY, gridLeft, gridTop,
                gridRight - gridLeft, gridBottom - gridTop)) {
            int totalRows = (ModuleManager.getModules(selectedCategory).size() + 1) / 2;
            int maxScroll = Math.max(0, totalRows - 4);
            if (maxScroll > 0 && verticalAmount != 0.0D) {
                int direction = verticalAmount > 0.0D ? -1 : 1;
                moduleScroll = Math.max(0, Math.min(maxScroll, moduleScroll + direction));
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        ConfigManager.save();
        super.onClose();
    }
}
