package dev.criticalx;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public final class CriticalXScreen extends Screen {
    private static final int PANEL_WIDTH = 540;
    private static final int PANEL_HEIGHT = 360;
    private static final int SIDEBAR_WIDTH = 112;
    private static final String[] CATEGORIES = {"Visual", "Combat", "Movement", "Player"};
    private String selectedCategory = "Visual";
    private ModuleState bindingTarget;
    private ModuleState settingsTarget;

    public CriticalXScreen() {
        super(Component.literal("CriticalX"));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        renderBackground(g, mouseX, mouseY, delta);
        int left = (width - PANEL_WIDTH) / 2;
        int top = (height - PANEL_HEIGHT) / 2;

        // Main window, header and sidebar.
        g.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xF00B101B);
        g.fill(left, top, left + PANEL_WIDTH, top + 42, 0xFF111B2B);
        g.fill(left, top + 42, left + SIDEBAR_WIDTH, top + PANEL_HEIGHT, 0xFF0E1624);
        g.fill(left + 12, top + 11, left + 15, top + 31, 0xFF52D6FF);
        g.drawString(font, "CRITICAL", left + 23, top + 11, 0xFFF1F6FC, false);
        g.drawString(font, "X", left + 82, top + 11, 0xFF52D6FF, false);
        g.drawString(font, "CLIENT  /  1.0", left + PANEL_WIDTH - 104, top + 15, 0xFF8192A8, false);

        if (settingsTarget != null) {
            renderSettings(g, left, top, mouseX, mouseY);
        } else {
            renderSidebar(g, left, top, mouseX, mouseY);
            renderModules(g, left, top, mouseX, mouseY);
        }

        if (bindingTarget != null) {
            g.fill(left + 125, top + PANEL_HEIGHT - 34, left + PANEL_WIDTH - 12, top + PANEL_HEIGHT - 12, 0xFF26364D);
            g.drawString(font, "PRESS A KEY OR MOUSE BUTTON  •  ESC TO CLEAR", left + 137,
                    top + PANEL_HEIGHT - 27, 0xFFFFD166, false);
        } else if (settingsTarget == null) {
            g.drawString(font, "LMB  Toggle     RMB  Settings     MMB  Bind", left + 125,
                    top + PANEL_HEIGHT - 25, 0xFF71839A, false);
        }
        super.render(g, mouseX, mouseY, delta);
    }

    private void renderSidebar(GuiGraphics g, int left, int top, int mouseX, int mouseY) {
        g.drawString(font, "CATEGORIES", left + 12, top + 56, 0xFF657A94, false);
        for (int i = 0; i < CATEGORIES.length; i++) {
            String category = CATEGORIES[i];
            int y = top + 76 + i * 34;
            boolean active = selectedCategory.equals(category);
            boolean hover = mouseX >= left + 7 && mouseX <= left + SIDEBAR_WIDTH - 7
                    && mouseY >= y - 5 && mouseY <= y + 20;
            if (active) {
                g.fill(left + 7, y - 5, left + SIDEBAR_WIDTH - 7, y + 20, 0xFF20354A);
                g.fill(left + 7, y - 5, left + 10, y + 20, 0xFF52D6FF);
            } else if (hover) {
                g.fill(left + 7, y - 5, left + SIDEBAR_WIDTH - 7, y + 20, 0xFF172538);
            }
            g.drawString(font, category, left + 17, y + 2, active ? 0xFF52D6FF : 0xFFB6C3D2, false);
        }
    }

    private void renderModules(GuiGraphics g, int left, int top, int mouseX, int mouseY) {
        g.drawString(font, selectedCategory.toUpperCase() + " MODULES", left + SIDEBAR_WIDTH + 14,
                top + 57, 0xFF8295AC, false);
        List<ModuleState> modules = modulesFor(selectedCategory);
        int startX = left + SIDEBAR_WIDTH + 12;
        int startY = top + 78;
        int cardW = 196;
        int cardH = 34;
        int gapX = 10;
        int gapY = 7;
        for (int i = 0; i < modules.size(); i++) {
            ModuleState module = modules.get(i);
            int col = i % 2;
            int row = i / 2;
            int x = startX + col * (cardW + gapX);
            int y = startY + row * (cardH + gapY);
            boolean hover = mouseX >= x && mouseX <= x + cardW && mouseY >= y && mouseY <= y + cardH;
            int bg = module.enabled ? 0xFF1B2B3D : (hover ? 0xFF1A2636 : 0xFF131E2C);
            g.fill(x, y, x + cardW, y + cardH, bg);
            g.fill(x, y, x + 3, y + cardH, module.enabled ? 0xFF52D6FF : 0xFF344357);
            g.drawString(font, module.displayName, x + 12, y + 5,
                    module.enabled ? 0xFFF1F6FC : 0xFFB2BECC, false);
            String bind = bindName(module);
            int bindW = font.width(bind);
            g.drawString(font, bind, x + cardW - bindW - 10, y + 5, 0xFF8295AC, false);
            g.fill(x + 12, y + 24, x + 32, y + 27, module.enabled ? 0xFF52D6FF : 0xFF3A4A5E);
            g.drawString(font, module.enabled ? "ON" : "OFF", x + 39, y + 21,
                    module.enabled ? 0xFF52D6FF : 0xFF718198, false);
            g.drawString(font, "›", x + cardW - 14, y + 20, 0xFF718198, false);
        }
        if (modules.isEmpty()) g.drawString(font, "No modules", startX, startY, 0xFF8192A8, false);
    }

    private void renderSettings(GuiGraphics g, int left, int top, int mouseX, int mouseY) {
        g.drawString(font, "‹  " + settingsTarget.displayName.toUpperCase(), left + 14, top + 57,
                0xFF52D6FF, false);
        g.drawString(font, "MODULE SETTINGS", left + 14, top + 75, 0xFF8295AC, false);
        int y = top + 101;
        for (ModuleSetting setting : settingsTarget.settings) {
            boolean hover = mouseY >= y - 4 && mouseY <= y + 21
                    && mouseX >= left + 12 && mouseX <= left + PANEL_WIDTH - 12;
            g.fill(left + 12, y - 4, left + PANEL_WIDTH - 12, y + 21,
                    hover ? 0xFF203248 : 0xFF131E2C);
            g.drawString(font, setting.name, left + 23, y + 5, 0xFFE1EAF4, false);
            String value = setting.displayValue();
            int valueW = font.width(value);
            g.drawString(font, value, left + PANEL_WIDTH - valueW - 24, y + 5, 0xFF52D6FF, false);
            y += 31;
        }
        g.drawString(font, "CLICK  +1 / NEXT     SHIFT + CLICK  -1 / PREVIOUS     ESC  BACK",
                left + 14, top + PANEL_HEIGHT - 25, 0xFF71839A, false);
    }

    private static List<ModuleState> modulesFor(String category) {
        List<ModuleState> result = new ArrayList<>();
        for (ModuleState module : ModuleState.values()) {
            boolean include = switch (category) {
                case "Visual" -> switch (module) {
                    case HUD, ARRAY_LIST, COORDS, FPS, NAMETAGS, PLAYER_ESP, CHEST_ESP, TRACERS,
                            ARMOR_HUD, POTION_HUD, KEYSTROKES -> true;
                    default -> false;
                };
                case "Combat" -> module == ModuleState.AUTO_CRIT;
                case "Movement" -> switch (module) {
                    case AUTO_SPRINT, NO_FALL, SPEED, FLY, SPIDER -> true;
                    default -> false;
                };
                case "Player" -> module == ModuleState.CHEST_STEALER || module == ModuleState.NO_INTERACT;
                default -> false;
            };
            if (include) result.add(module);
        }
        return result;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int left = (width - PANEL_WIDTH) / 2;
        int top = (height - PANEL_HEIGHT) / 2;
        if (bindingTarget != null) {
            bindingTarget.keyCode = GLFW.GLFW_KEY_UNKNOWN;
            bindingTarget.mouseButton = button;
            CriticalXConfig.save();
            bindingTarget = null;
            return true;
        }
        if (settingsTarget != null) {
            int y = top + 101;
            for (ModuleSetting setting : settingsTarget.settings) {
                if (mouseY >= y - 4 && mouseY <= y + 21 && mouseX >= left + 12 && mouseX <= left + PANEL_WIDTH - 12) {
                    setting.adjust((hasShiftDown() || button == 1) ? -1 : 1);
                    CriticalXConfig.save();
                    return true;
                }
                y += 31;
            }
            if (mouseY < top + 96 && mouseX < left + 180) settingsTarget = null;
            return true;
        }
        if (mouseX >= left + 7 && mouseX <= left + SIDEBAR_WIDTH - 7) {
            for (int i = 0; i < CATEGORIES.length; i++) {
                int y = top + 76 + i * 34;
                if (mouseY >= y - 5 && mouseY <= y + 20) {
                    selectedCategory = CATEGORIES[i];
                    return true;
                }
            }
        }
        List<ModuleState> modules = modulesFor(selectedCategory);
        int startX = left + SIDEBAR_WIDTH + 12;
        int startY = top + 78;
        int cardW = 196, cardH = 34, gapX = 10, gapY = 7;
        for (int i = 0; i < modules.size(); i++) {
            int col = i % 2, row = i / 2;
            int x = startX + col * (cardW + gapX), y = startY + row * (cardH + gapY);
            if (mouseX >= x && mouseX <= x + cardW && mouseY >= y && mouseY <= y + cardH) {
                if (button == 0) modules.get(i).toggle();
                else if (button == 1) settingsTarget = modules.get(i);
                else if (button == 2) bindingTarget = modules.get(i);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (bindingTarget != null) {
            bindingTarget.keyCode = keyCode == GLFW.GLFW_KEY_ESCAPE ? GLFW.GLFW_KEY_UNKNOWN : keyCode;
            bindingTarget.mouseButton = -1;
            CriticalXConfig.save();
            bindingTarget = null;
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            if (settingsTarget != null) settingsTarget = null;
            else onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private static String bindName(ModuleState m) {
        if (m.mouseButton >= 0) return switch (m.mouseButton) {
            case 0 -> "MOUSE1";
            case 1 -> "MOUSE2";
            case 2 -> "MMB";
            default -> "MOUSE" + (m.mouseButton + 1);
        };
        if (m.keyCode == GLFW.GLFW_KEY_UNKNOWN) return "UNBOUND";
        String name = GLFW.glfwGetKeyName(m.keyCode, 0);
        return name == null ? "KEY-" + m.keyCode : name.toUpperCase();
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
