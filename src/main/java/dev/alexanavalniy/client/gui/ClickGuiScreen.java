package dev.alexanavalniy.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.alexanavalniy.client.config.ConfigManager;\nimport dev.alexanavalniy.client.config.ProfileManager;
import dev.alexanavalniy.client.hud.HudRenderUtil;
import dev.alexanavalniy.client.module.Category;
import dev.alexanavalniy.client.module.Module;
import dev.alexanavalniy.client.module.ModuleManager;
import dev.alexanavalniy.client.module.ModuleSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public final class ClickGuiScreen extends Screen {
    private static final int PANEL_WIDTH = 800;
    private static final int PANEL_HEIGHT = 440;
    private static final int PANEL_COLOR = 0xF0101012;
    private static final int CARD_COLOR = 0xFF1B191B;
    private static final int ACTIVE_COLOR = 0xFF35171D;
    private static final int MUTED_COLOR = 0xFFB7AEB0;
    private static final int LINE_COLOR = 0xFF393033;

    private Category selectedCategory = Category.COMBAT;
    private Module selectedModule;
    private Module bindingModule;
    private int moduleScroll;
    private int settingScroll;
    private int panelLeft;
    private int panelTop;
    private String searchQuery = "";
    private boolean searchActive;

    public ClickGuiScreen() {
        super(Component.literal("ALEXA NAVALNIY CLIENT"));
    }

    @Override
    protected void init() {
        panelLeft = Math.max(8, (width - PANEL_WIDTH) / 2);
        panelTop = Math.max(8, (height - PANEL_HEIGHT) / 2);
        List<Module> modules = ModuleManager.getModules(selectedCategory);
        if (selectedModule == null || selectedModule.category() != selectedCategory) {
            selectedModule = modules.isEmpty() ? null : modules.getFirst();
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderBackground(graphics, mouseX, mouseY, delta);

        int right = panelLeft + PANEL_WIDTH;
        int bottom = panelTop + PANEL_HEIGHT;
        graphics.fill(panelLeft, panelTop, right, bottom, PANEL_COLOR);
        graphics.fill(panelLeft, panelTop, right, panelTop + 3, HudRenderUtil.RED);
        graphics.fill(panelLeft + 132, panelTop + 52, panelLeft + 133, bottom - 16, LINE_COLOR);
        graphics.fill(panelLeft + 478, panelTop + 52, panelLeft + 479, bottom - 16, LINE_COLOR);

        graphics.drawString(font, "ALEXA NAVALNIY", panelLeft + 18, panelTop + 13,
                HudRenderUtil.WHITE, false);
        graphics.drawString(font, "CLIENT  /  1.21.11  /  FABRIC", panelLeft + 18, panelTop + 29,
                HudRenderUtil.RED, false);

        String headerAction = bindingModule == null
                ? "CRIMSON INTERFACE  •  RIGHT SHIFT"
                : "PRESS A KEY  •  ESC TO CLEAR";
        graphics.drawString(font, headerAction,
                right - font.width(headerAction) - 18, panelTop + 21,
                bindingModule == null ? MUTED_COLOR : HudRenderUtil.RED, false);

        drawCategories(graphics, mouseX, mouseY);
        drawModules(graphics, mouseX, mouseY);
        drawSettings(graphics, mouseX, mouseY);

        graphics.fill(panelLeft + 14, bottom - 38, right - 14, bottom - 37, LINE_COLOR);
        graphics.drawString(font, "LMB  TOGGLE", panelLeft + 18, bottom - 25, MUTED_COLOR, false);
        graphics.drawString(font, "RMB  SETTINGS", panelLeft + 126, bottom - 25, HudRenderUtil.RED, false);
        graphics.drawString(font, "WHEEL  SCROLL", panelLeft + 260, bottom - 25, MUTED_COLOR, false);
        graphics.drawString(font, ModuleManager.getModules().size() + " MODULES",
                right - 112, bottom - 25, HudRenderUtil.RED, false);
        String profileLabel = "PROFILE  " + ProfileManager.activeProfile().toUpperCase(java.util.Locale.ROOT);
        graphics.drawString(font, profileLabel, panelLeft + 365, bottom - 25, HudRenderUtil.RED, false);
        graphics.drawString(font, "SAVE", panelLeft + 500, bottom - 25, MUTED_COLOR, false);
        graphics.drawString(font, "LOAD", panelLeft + 550, bottom - 25, MUTED_COLOR, false);
        graphics.drawString(font, "HUD EDITOR", panelLeft + 600, bottom - 25, HudRenderUtil.RED, false);
    }

    private void drawCategories(GuiGraphics graphics, int mouseX, int mouseY) {
        int x = panelLeft + 14;
        int y = panelTop + 66;
        for (Category category : Category.values()) {
            boolean selected = category == selectedCategory;
            boolean hovered = inside(mouseX, mouseY, x, y, 108, 27);
            graphics.fill(x, y, x + 108, y + 27,
                    selected ? ACTIVE_COLOR : hovered ? 0xFF292326 : 0xFF191719);
            if (selected) graphics.fill(x, y, x + 3, y + 27, HudRenderUtil.RED);
            graphics.drawString(font, category.title(), x + 11, y + 10,
                    selected ? HudRenderUtil.WHITE : MUTED_COLOR, false);
            y += 34;
        }

        graphics.fill(x, panelTop + PANEL_HEIGHT - 68, x + 108,
                panelTop + PANEL_HEIGHT - 67, LINE_COLOR);
        graphics.drawString(font, "48 MODULES", x + 2, panelTop + PANEL_HEIGHT - 54,
                HudRenderUtil.RED, false);
        graphics.drawString(font, "RED / BLACK UI", x + 2, panelTop + PANEL_HEIGHT - 39,
                MUTED_COLOR, false);
    }

    private void drawModules(GuiGraphics graphics, int mouseX, int mouseY) {
        List<Module> modules = visibleModules();
        int startX = panelLeft + 145;
        int startY = panelTop + 66;
        int cardWidth = 158;
        int cardHeight = 50;
        int gapX = 9;
        int gapY = 4;
        int visibleRows = 5;
        int totalRows = (modules.size() + 1) / 2;
        int maxScroll = Math.max(0, totalRows - visibleRows);
        moduleScroll = Math.max(0, Math.min(moduleScroll, maxScroll));

        String searchLabel = (searchActive ? "SEARCH*  " : "SEARCH  ")
                + (searchQuery.isEmpty() ? "click here and type..." : searchQuery);
        graphics.drawString(font, searchLabel, startX, panelTop + 49, searchActive ? HudRenderUtil.RED : HudRenderUtil.WHITE, false);
        graphics.drawString(font, modules.size() + " ITEMS",
                panelLeft + 397, panelTop + 49, MUTED_COLOR, false);

        if (modules.isEmpty()) {
            graphics.drawString(font, "No modules in this category.",
                    startX, startY + 10, MUTED_COLOR, false);
            return;
        }

        for (int index = 0; index < modules.size(); index++) {
            Module module = modules.get(index);
            int column = index % 2;
            int row = index / 2 - moduleScroll;
            if (row < 0 || row >= visibleRows) continue;

            int x = startX + column * (cardWidth + gapX);
            int y = startY + row * (cardHeight + gapY);
            boolean hovered = inside(mouseX, mouseY, x, y, cardWidth, cardHeight);
            boolean selected = module == selectedModule;
            int background = module.isEnabled() ? ACTIVE_COLOR : CARD_COLOR;
            if (hovered) background = module.isEnabled() ? 0xFF482029 : 0xFF292326;
            graphics.fill(x, y, x + cardWidth, y + cardHeight, background);
            graphics.fill(x, y, x + 2, y + cardHeight,
                    selected ? 0xFFFF7A84 : module.isEnabled() ? HudRenderUtil.RED : 0xFF51484B);
            if (selected) graphics.fill(x, y, x + cardWidth, y + 1, HudRenderUtil.RED);

            graphics.drawString(font, module.name(), x + 9, y + 8,
                    HudRenderUtil.WHITE, false);
            String state = module.isEnabled() ? "ON" : "OFF";
            graphics.drawString(font, state,
                    x + cardWidth - font.width(state) - 8, y + 8,
                    module.isEnabled() ? HudRenderUtil.RED : MUTED_COLOR, false);

            String keyName = module.keybind() == Module.UNBOUND ? "UNBOUND"
                    : InputConstants.Type.KEYSYM.getOrCreate(module.keybind())
                    .getDisplayName().getString();
            graphics.drawString(font, "KEY  " + keyName, x + 9, y + 27,
                    MUTED_COLOR, false);
            graphics.drawString(font, module.settings().size() + " SETTINGS",
                    x + cardWidth - font.width(module.settings().size() + " SETTINGS") - 8,
                    y + 27, 0xFF958A8D, false);
        }

        drawScrollBar(graphics, panelLeft + 466, startY, visibleRows * 54 - 4,
                totalRows, visibleRows, moduleScroll, maxScroll);
    }

    private void drawSettings(GuiGraphics graphics, int mouseX, int mouseY) {
        int x = panelLeft + 493;
        int y = panelTop + 49;
        int width = 287;
        graphics.drawString(font, "MODULE SETTINGS", x, y, HudRenderUtil.WHITE, false);
        y += 18;

        if (selectedModule == null) {
            graphics.drawString(font, "Select a module with RMB.",
                    x, y + 8, MUTED_COLOR, false);
            return;
        }

        graphics.drawString(font, selectedModule.name(), x, y,
                HudRenderUtil.RED, false);
        y += 19;
        drawTrimmed(graphics, selectedModule.description(), x, y, width - 8, MUTED_COLOR);
        y += 24;

        boolean bindHovered = inside(mouseX, mouseY, x, y, 122, 25);
        graphics.fill(x, y, x + 122, y + 25,
                bindingModule == selectedModule ? ACTIVE_COLOR : bindHovered ? 0xFF3A252A : CARD_COLOR);
        graphics.fill(x, y, x + 2, y + 25, HudRenderUtil.RED);
        graphics.drawString(font, bindingModule == selectedModule ? "PRESS KEY..." : "SET KEYBIND",
                x + 10, y + 9, HudRenderUtil.WHITE, false);
        String bound = selectedModule.keybind() == Module.UNBOUND ? "UNBOUND"
                : InputConstants.Type.KEYSYM.getOrCreate(selectedModule.keybind())
                .getDisplayName().getString();
        graphics.drawString(font, bound, x + 135, y + 9, MUTED_COLOR, false);
        y += 34;

        List<ModuleSetting> settings = selectedModule.settings();
        int rowHeight = 43;
        int visible = 5;
        int maxScroll = Math.max(0, settings.size() - visible);
        settingScroll = Math.max(0, Math.min(settingScroll, maxScroll));
        graphics.drawString(font, "OPTIONS  " + settings.size(), x, y,
                MUTED_COLOR, false);
        y += 16;

        for (int i = settingScroll; i < Math.min(settings.size(), settingScroll + visible); i++) {
            ModuleSetting setting = settings.get(i);
            int rowY = y + (i - settingScroll) * rowHeight;
            boolean hovered = inside(mouseX, mouseY, x, rowY, width - 8, 37);
            graphics.fill(x, rowY, x + width - 8, rowY + 37,
                    hovered ? 0xFF292326 : CARD_COLOR);
            graphics.drawString(font, setting.name(), x + 8, rowY + 5,
                    HudRenderUtil.WHITE, false);
            drawTrimmed(graphics, setting.description(), x + 8, rowY + 20,
                    158, 0xFF92898B);

            String value = setting.displayValue();
            int valueX = x + width - 16 - font.width(value);
            graphics.drawString(font, value, valueX, rowY + 5,
                    HudRenderUtil.RED, false);
            if (setting.type() == ModuleSetting.Type.INTEGER
                    || setting.type() == ModuleSetting.Type.DECIMAL) {
                graphics.fill(x + width - 62, rowY + 20, x + width - 39, rowY + 34, 0xFF3A3033);
                graphics.fill(x + width - 34, rowY + 20, x + width - 11, rowY + 34, 0xFF3A3033);
                graphics.drawString(font, "-", x + width - 54, rowY + 23, HudRenderUtil.WHITE, false);
                graphics.drawString(font, "+", x + width - 27, rowY + 23, HudRenderUtil.WHITE, false);
            } else {
                graphics.drawString(font, "CLICK TO CHANGE", x + width - 110, rowY + 23,
                        MUTED_COLOR, false);
            }
        }

        drawScrollBar(graphics, x + width - 4, y, visible * rowHeight - 5,
                settings.size(), visible, settingScroll, maxScroll);
    }

    private void drawScrollBar(GuiGraphics graphics, int x, int y, int height,
                               int total, int visible, int offset, int maxOffset) {
        if (maxOffset <= 0) return;
        int thumbHeight = Math.max(20, height * visible / total);
        int thumbY = y + (height - thumbHeight) * offset / maxOffset;
        graphics.fill(x, y, x + 3, y + height, LINE_COLOR);
        graphics.fill(x, thumbY, x + 3, thumbY + thumbHeight, HudRenderUtil.RED);
    }

    private void drawTrimmed(GuiGraphics graphics, String value, int x, int y,
                             int maxWidth, int color) {
        String shown = value;
        while (font.width(shown) > maxWidth && shown.length() > 5) {
            shown = shown.substring(0, shown.length() - 2);
        }
        if (!shown.equals(value)) shown = shown.substring(0, Math.max(0, shown.length() - 3)) + "...";
        graphics.drawString(font, shown, x, y, color, false);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        double mouseX = event.x();
        double mouseY = event.y();
        if (event.button() != 0 && event.button() != 1) {
            return super.mouseClicked(event, doubled);
        }

        if (event.button() == 0 && inside(mouseX, mouseY, panelLeft + 145, panelTop + 42, 330, 20)) {
            searchActive = true;
            return true;
        }
        if (event.button() == 0 && !inside(mouseX, mouseY, panelLeft + 145, panelTop + 42, 330, 20)) {
            searchActive = false;
        }
        int categoryX = panelLeft + 14;
        int categoryY = panelTop + 66;
        if (event.button() == 0) {
            for (Category category : Category.values()) {
                if (inside(mouseX, mouseY, categoryX, categoryY, 108, 27)) {
                    selectedCategory = category;
                    List<Module> modules = ModuleManager.getModules(category);
                    selectedModule = modules.isEmpty() ? null : modules.getFirst();
                    moduleScroll = 0;
                    settingScroll = 0;
                    bindingModule = null;
                    return true;
                }
                categoryY += 34;
            }
        }

        int bottom = panelTop + PANEL_HEIGHT;
        if (event.button() == 0 && inside(mouseX, mouseY, panelLeft + 355, bottom - 38, 135, 24)) {
            List<ProfileManager.Profile> profiles = ProfileManager.builtIns();
            int current = -1;
            for (int i = 0; i < profiles.size(); i++) {
                if (profiles.get(i).id().equals(ProfileManager.activeProfile())) current = i;
            }
            ProfileManager.Profile next = profiles.get((current + 1) % profiles.size());
            ProfileManager.applyBuiltIn(next.id(), Minecraft.getInstance());
            selectedModule = null;
            return true;
        }
        if (event.button() == 0 && inside(mouseX, mouseY, panelLeft + 493, bottom - 38, 45, 24)) {
            ProfileManager.exportProfile("custom");
            return true;
        }
        if (event.button() == 0 && inside(mouseX, mouseY, panelLeft + 543, bottom - 38, 45, 24)) {
            List<String> profiles = ProfileManager.exportedProfiles();
            if (!profiles.isEmpty()) ProfileManager.importProfile(profiles.getLast(), Minecraft.getInstance());
            return true;
        }
        if (event.button() == 0 && inside(mouseX, mouseY, panelLeft + 593, bottom - 38, 78, 24)) {
            Minecraft.getInstance().setScreen(new HudEditorScreen());
            return true;
        }

        int settingsX = panelLeft + 493;
        int settingsY = panelTop + 49 + 18 + 19 + 24;
        if (selectedModule != null && inside(mouseX, mouseY, settingsX, settingsY, 122, 25)) {
            bindingModule = selectedModule;
            return true;
        }

        if (selectedModule != null) {
            List<ModuleSetting> settings = selectedModule.settings();
            int listY = panelTop + 49 + 18 + 19 + 24 + 34 + 16;
            int visible = 5;
            for (int i = settingScroll; i < Math.min(settings.size(), settingScroll + visible); i++) {
                int rowY = listY + (i - settingScroll) * 43;
                if (inside(mouseX, mouseY, settingsX, rowY, 279, 37)) {
                    ModuleSetting setting = settings.get(i);
                    if (setting.type() == ModuleSetting.Type.INTEGER
                            || setting.type() == ModuleSetting.Type.DECIMAL) {
                        int plusStart = settingsX + 287 - 34;
                        int minusStart = settingsX + 287 - 62;
                        if (mouseX >= plusStart) setting.adjust(1);
                        else if (mouseX >= minusStart) setting.adjust(-1);
                        else return true;
                    } else {
                        setting.adjust(1);
                    }
                    ModuleManager.refreshCaches();
                    ProfileManager.markCustom();
                    ConfigManager.save();
                    return true;
                }
            }
        }

        List<Module> modules = visibleModules();
        int startX = panelLeft + 145;
        int startY = panelTop + 66;
        int cardWidth = 158;
        int cardHeight = 50;
        int gapX = 9;
        int gapY = 4;
        int visibleRows = 5;
        for (int index = 0; index < modules.size(); index++) {
            int column = index % 2;
            int row = index / 2 - moduleScroll;
            if (row < 0 || row >= visibleRows) continue;
            int x = startX + column * (cardWidth + gapX);
            int y = startY + row * (cardHeight + gapY);
            if (!inside(mouseX, mouseY, x, y, cardWidth, cardHeight)) continue;

            Module module = modules.get(index);
            if (event.button() == 1) {
                selectedModule = module;
                settingScroll = 0;
                bindingModule = null;
            } else {
                module.toggle(Minecraft.getInstance());
                ProfileManager.markCustom();
                selectedModule = module;
                ConfigManager.save();
            }
            return true;
        }

        return super.mouseClicked(event, doubled);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY,
                                 double horizontalAmount, double verticalAmount) {
        if (verticalAmount == 0.0D) return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
        int direction = verticalAmount > 0.0D ? -1 : 1;

        if (inside(mouseX, mouseY, panelLeft + 140, panelTop + 58, 335, 330)) {
            int rows = (visibleModules().size() + 1) / 2;
            moduleScroll = Math.max(0, Math.min(Math.max(0, rows - 5), moduleScroll + direction));
            return true;
        }
        if (inside(mouseX, mouseY, panelLeft + 490, panelTop + 150, 292, 270)
                && selectedModule != null) {
            settingScroll = Math.max(0, Math.min(
                    Math.max(0, selectedModule.settings().size() - 5), settingScroll + direction));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (searchActive && bindingModule == null) {
            if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
                searchActive = false;
                return true;
            }
            if (event.key() == GLFW.GLFW_KEY_BACKSPACE) {
                if (!searchQuery.isEmpty()) searchQuery = searchQuery.substring(0, searchQuery.length() - 1);
                moduleScroll = 0;
                return true;
            }
            char typed = searchCharacter(event.key());
            if (typed != 0 && searchQuery.length() < 32) {
                searchQuery += typed;
                moduleScroll = 0;
                return true;
            }
            return true;
        }
        if (bindingModule != null) {
            if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
                bindingModule.setKeybind(Module.UNBOUND);
            } else {
                bindingModule.setKeybind(event.key());
            }
            bindingModule = null;
            ConfigManager.save();
            return true;
        }
        if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    private List<Module> visibleModules() {
        String query = searchQuery.trim().toLowerCase(java.util.Locale.ROOT);
        return ModuleManager.getModules(selectedCategory).stream()
                .filter(module -> query.isEmpty()
                        || module.name().toLowerCase(java.util.Locale.ROOT).contains(query)
                        || module.id().contains(query)
                        || module.description().toLowerCase(java.util.Locale.ROOT).contains(query))
                .toList();
    }

    private static char searchCharacter(int key) {
        if (key >= GLFW.GLFW_KEY_A && key <= GLFW.GLFW_KEY_Z) return (char) ('a' + key - GLFW.GLFW_KEY_A);
        if (key >= GLFW.GLFW_KEY_0 && key <= GLFW.GLFW_KEY_9) return (char) ('0' + key - GLFW.GLFW_KEY_0);
        if (key == GLFW.GLFW_KEY_SPACE || key == GLFW.GLFW_KEY_MINUS || key == GLFW.GLFW_KEY_UNDERSCORE) return ' ';
        return 0;
    }

    private static boolean inside(double mouseX, double mouseY,
                                  int x, int y, int width, int height) {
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
